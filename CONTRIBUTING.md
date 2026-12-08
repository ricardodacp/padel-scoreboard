# Contributing

Use [GitHub Issues](https://github.com/ricardodacp/padel-scoreboard/issues) for bugs and feature requests. If you think you've found a vulnerability, follow the [security reporting instructions](SECURITY.md).

## Report a bug

Include the app version shown in **Settings**, the Android version, the steps to reproduce the bug, and what you expected to happen. For remote issues, include the type of remote and whether the app was on the match screen. Use fictional player and team names in examples. Redact match history, network addresses, pairing URLs and codes, broadcast actions, and any identifying information from screenshots or logs.

## Make a change

1. Set up the tools listed in the [README](README.md) and build a debug APK.
2. Keep the change focused. The scoreboard, scoring logic, and language strings live in [the bundled HTML](app/src/main/assets/index.html). Android integration lives in [MainActivity.java](app/src/main/java/pt/padel/marcador/MainActivity.java), and the Wi-Fi request handling lives in [WifiRemoteHttp.java](app/src/main/java/pt/padel/marcador/WifiRemoteHttp.java).
3. Run the relevant checks from the [GitHub Actions workflow](.github/workflows/build.yml) and verify the affected flow on an Android device or emulator. Keep user-facing changes usable in English and Portuguese.
4. Open a pull request into `main` using the pull request template, describing the behaviour you changed and how you checked it.

## Branches, commits and pull requests

The project uses GitHub Flow: `main` is always releasable and only changes through pull requests.

- Branch from an up-to-date `main` as `<type>/<short-description>`, for example `feat/remote-pairing` or `fix/42-undo-after-tiebreak`.
- Write commit messages and the pull request title with [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<optional scope>): <summary>`. Types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`. Mark breaking changes with `!` or a `BREAKING CHANGE:` footer.
- Pull requests are squash-merged once CI passes, so the title becomes the commit on `main`.
- Write code, comments, documentation and commit messages in English. User-facing text must be available in English and Portuguese.
- Never commit signing keys, passwords, APKs, local configuration or personal data. CI rejects them.

## Releases

Releases are automated from the commit history on `main` with [release-please](https://github.com/googleapis/release-please) and follow [Semantic Versioning](https://semver.org/): `fix` produces a patch release, `feat` a minor release and a breaking change a major release. Maintainers publish the signed APK as described in [docs/PUBLISHING.md](docs/PUBLISHING.md).
