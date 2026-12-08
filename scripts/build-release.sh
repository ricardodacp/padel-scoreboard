#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
umask 077

sdk_dir=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
build_tools="$sdk_dir/build-tools/35.0.0"
if [[ -z "$sdk_dir" || ! -x "$build_tools/zipalign" || ! -x "$build_tools/apksigner" ]]; then
    printf '%s\n' 'Set ANDROID_HOME and install Android SDK Build-Tools 35.0.0.' >&2
    exit 1
fi

signing_dir=${PADEL_SIGNING_DIR:-.release-signing}
keystore="$signing_dir/padel-release.p12"
password_file="$signing_dir/password"
if [[ ! -s "$keystore" || ! -s "$password_file" ]]; then
    printf '%s\n' 'Set up the local signing key and password as described in docs/PUBLISHING.md.' >&2
    exit 1
fi

gradle --no-daemon assembleRelease

release_dir=build/releases
mkdir -p "$release_dir"
staging_dir=$(mktemp -d "$release_dir/.signing.XXXXXX")
trap 'rm -rf -- "$staging_dir"' EXIT

"$build_tools/zipalign" -P 16 -f 4 \
    app/build/outputs/apk/release/app-release-unsigned.apk "$staging_dir/aligned.apk"
"$build_tools/apksigner" sign --ks "$keystore" --ks-key-alias padel-release \
    --ks-pass "file:$password_file" --out "$staging_dir/padel-scoreboard.apk" "$staging_dir/aligned.apk"
"$build_tools/apksigner" verify --verbose --print-certs "$staging_dir/padel-scoreboard.apk"
mv -- "$staging_dir/padel-scoreboard.apk" "$release_dir/padel-scoreboard.apk"
printf 'Signed APK: %s/padel-scoreboard.apk\n' "$release_dir"
