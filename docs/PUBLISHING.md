# Publishing Padel Scoreboard

## Set up the signing key

Builds for distribution use a local PKCS#12 key. Use the same release key to sign updates to the `pt.padel.marcador` Android package. Keep an encrypted backup of the keystore and its password.

Restore `padel-release.p12` and its one-line password file into `.release-signing/`, or set `PADEL_SIGNING_DIR` to an absolute path outside the checkout.

For a separate distribution that needs its own release identity, run these commands once in Bash with JDK 17 and OpenSSL installed. The commands stop if either signing file already exists.

```bash
(
  set -euo pipefail
  umask 077
  mkdir -p .release-signing
  cd .release-signing
  test ! -e padel-release.p12 && test ! -e password || exit 1
  openssl rand -hex 32 > password
  keytool -genkeypair -storetype PKCS12 -keystore padel-release.p12 \
    -storepass:file password -alias padel-release -keyalg RSA -keysize 3072 \
    -validity 14600 -dname 'CN=Padel Scoreboard Release'
)
```

Android requires the same signing identity to update the same package in place. If you're testing with a build signed with a different key, use a spare device or emulator. Uninstalling an existing build can erase its local data.

## How a release happens

Releases are automated with [release-please](https://github.com/googleapis/release-please) and follow [Semantic Versioning](https://semver.org/). Never edit the version or `CHANGELOG.md` by hand.

1. Every change lands on `main` through a squash-merged pull request whose title follows [Conventional Commits](https://www.conventionalcommits.org/) (`fix:` → patch, `feat:` → minor, `!` or `BREAKING CHANGE:` → major).
2. release-please keeps a release PR open (`chore(main): release X.Y.Z`). It bumps `appVersion` in [app/build.gradle](../app/build.gradle) and updates the changelog. The Android `versionCode` is derived from the version (`MAJOR * 10000 + MINOR * 100 + PATCH`), so it always increases.
3. Merging the release PR creates the `vX.Y.Z` tag and a **draft** GitHub Release with the generated notes.
4. On the signing machine, run:

   ```sh
   git switch main && git pull
   bash scripts/publish-release.sh
   ```

   The script checks out the tagged commit in a temporary worktree, builds and signs the APK with [build-release.sh](../scripts/build-release.sh), verifies the signature, writes `SHA256SUMS`, and asks for confirmation. It then attaches `padel-scoreboard.apk` and `SHA256SUMS` to the draft and publishes it with the checksum in the notes. Published releases are immutable, so the APK is attached before publication.

## Verify a release

Before confirming the upload, install the signed APK from `build/releases/vX.Y.Z/` on a test device:

- A fresh installation opens with an empty player list and history.
- Using fictional match data, an in-place update from the latest public release keeps history and device mappings.
- After an Android backup restore, newly generated credentials work for Wi-Fi and Gadgetbridge controls. Follow the [update and restore instructions](USER_GUIDE.md#update-or-restore-the-app).

After publishing, check that the release points to the expected tag and that the downloaded APK matches the checksum.

## Build a signed APK manually

```sh
bash scripts/build-release.sh
sha256sum build/releases/padel-scoreboard.apk
```

The script builds the APK, aligns it, signs it with the local key, verifies its signature, and writes it to `build/releases/padel-scoreboard.apk`. Use it for local testing; public releases go through `publish-release.sh`.
