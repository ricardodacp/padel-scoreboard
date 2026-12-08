# Padel Scoreboard for Android

[![CI](https://github.com/ricardodacp/padel-scoreboard/actions/workflows/ci.yml/badge.svg)](https://github.com/ricardodacp/padel-scoreboard/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/ricardodacp/padel-scoreboard?sort=semver)](https://github.com/ricardodacp/padel-scoreboard/releases/latest)
[![License: MIT](https://img.shields.io/github/license/ricardodacp/padel-scoreboard)](LICENSE)

Keep score at the court on an Android phone. Tap either half of the scoreboard or score from a connected remote. The app works offline, keeps the screen awake during play, and saves match history on the phone.

![Padel Scoreboard during a match](docs/images/scoreboard.png)

## Get the app

1. Download `padel-scoreboard.apk` from the [latest GitHub release](https://github.com/ricardodacp/padel-scoreboard/releases/latest) and, optionally, compare its SHA-256 checksum with `SHA256SUMS` in the same release.
2. Open it on a device running Android 8.0 or later. If Android prompts you, allow the app you used to open the APK to install unknown apps.

Install updates over your existing installation to keep your match history and device mappings. [Update and restore instructions](docs/USER_GUIDE.md#update-or-restore-the-app)

## At the court

- Choose golden point, advantages, or star point at deuce. Play a full third set or a super tie-break.
- Track the serve, switch sides, and undo or redo a point. Choose portrait or landscape and a high-contrast or colour scoreboard.
- Save players and review past matches, set scores, and point-by-point logs.
- Connect up to four devices, including Bluetooth controllers, buttons and keyboards, compatible Gadgetbridge watches, or a browser or shortcut over local Wi-Fi.

The scoreboard defaults to English. Choose **Português** under **Settings → Language** to switch.

[User guide and remote setup](docs/USER_GUIDE.md) · [Privacy](docs/PRIVACY.md) · [Experimental Amazfit Bip A1608 companion](bipos/README.md)

## Build from source

Use JDK 17, Android SDK Platform 35, Android SDK Build-Tools 35.0.0, and Gradle 8.14.3. Open the repository in Android Studio and select **Run**, or set `ANDROID_HOME` to the SDK directory and build from the repository root.

```sh
gradle --no-daemon assembleDebug
```

Find the APK at `app/build/outputs/apk/debug/app-debug.apk`. Gradle signs it with the local Android debug key.

### Run the tests

```sh
node tests/wifi-remotes.test.js
mkdir -p /tmp/remote-tests && javac -d /tmp/remote-tests \
  app/src/main/java/pt/padel/marcador/{WifiRemoteHttp,RemotePairing}.java \
  tests/{WifiRemoteHttpTest,RemotePairingTest}.java
java -cp /tmp/remote-tests pt.padel.marcador.WifiRemoteHttpTest
java -cp /tmp/remote-tests pt.padel.marcador.RemotePairingTest
```

### Project structure

```text
.
├── app/src/main/assets/index.html   # Scoreboard UI, scoring logic and translations
├── app/src/main/java/               # Android integration, Wi-Fi remotes and pairing
├── app/src/main/res/                # Android resources (English and Portuguese)
├── bipos/                           # Experimental Amazfit Bip A1608 companion
├── docs/                            # User guide, privacy, publishing and ADRs
├── scripts/                         # Release build and publishing scripts
└── tests/                           # JavaScript and JVM tests for the remotes
```

## Versioning and releases

The app follows [Semantic Versioning](https://semver.org/). Releases are tagged `vX.Y.Z`, listed in the [changelog](CHANGELOG.md), and published on the [releases page](https://github.com/ricardodacp/padel-scoreboard/releases) with a signed APK and its checksum. See [Publishing a signed release](docs/PUBLISHING.md).

[Contributing](CONTRIBUTING.md) · [Publishing a signed release](docs/PUBLISHING.md) · [Reporting a security issue](SECURITY.md)

## License

The source code uses the [MIT License](LICENSE). The bundled Barlow and Barlow Condensed fonts use the [SIL Open Font License 1.1](app/src/main/assets/fonts/OFL.txt).
