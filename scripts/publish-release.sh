#!/usr/bin/env bash
# Build the signed APK for a draft release created by release-please, attach it with its
# checksum, and publish the release. The signing key stays on this machine.
#
# Usage: bash scripts/publish-release.sh [vX.Y.Z]   (defaults to the newest draft release)
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
die() { printf '%s\n' "$*" >&2; exit 1; }
command -v gh >/dev/null || die 'Install and authenticate the GitHub CLI (gh).'

tag=${1:-$(gh release list --limit 20 --json tagName,isDraft --jq '[.[] | select(.isDraft)][0].tagName // empty')}
[[ -n "$tag" ]] || die 'No draft release found. Merge the release PR opened by release-please first.'
[[ "$(gh release view "$tag" --json isDraft --jq .isDraft)" == true ]] || die "$tag is already published."
version=${tag#v}

git fetch --quiet --tags origin
commit=$(git rev-parse --verify --quiet "refs/tags/$tag^{commit}" || true)
if [[ -z "$commit" ]]; then
    target=$(gh release view "$tag" --json targetCommitish --jq .targetCommitish)
    commit=$(git rev-parse --verify --quiet "origin/$target^{commit}" || git rev-parse --verify "$target^{commit}")
fi

signing_dir=$(realpath "${PADEL_SIGNING_DIR:-.release-signing}")
worktree=$(mktemp -d)
trap 'git worktree remove --force "$worktree" >/dev/null 2>&1 || rm -rf -- "$worktree"' EXIT
git worktree add --quiet --detach "$worktree" "$commit"

grep -q "appVersion = '$version'" "$worktree/app/build.gradle" \
    || die "app/build.gradle at $commit does not declare version $version."

printf 'Building %s from %s\n' "$tag" "$commit"
(cd "$worktree" && PADEL_SIGNING_DIR="$signing_dir" bash scripts/build-release.sh)

out=build/releases/$tag
mkdir -p "$out"
cp -- "$worktree/build/releases/padel-scoreboard.apk" "$out/padel-scoreboard.apk"
(cd "$out" && sha256sum padel-scoreboard.apk >SHA256SUMS)
checksum=$(cut -d' ' -f1 "$out/SHA256SUMS")
printf '\nSHA-256: %s\n' "$checksum"

read -r -p "Upload the APK and publish $tag? [y/N] " answer
[[ "$answer" =~ ^[Yy]$ ]] || die 'Aborted. The draft release was not changed.'

gh release upload "$tag" "$out/padel-scoreboard.apk" "$out/SHA256SUMS" --clobber
notes=$(gh release view "$tag" --json body --jq .body)
gh release edit "$tag" --draft=false --latest \
    --notes "$(printf '%s\n\n**APK SHA-256:** `%s`\n' "$notes" "$checksum")"
printf 'Published %s\n' "$(gh release view "$tag" --json url --jq .url)"
