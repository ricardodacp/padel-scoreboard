# Privacy

## Data on your phone

Padel Scoreboard stores the player and team names you enter, match scores and history, preferences, and connected-device mappings on the Android phone. The app works offline and has no account, analytics, or remote backend.

Android backup is enabled for eligible app data, which can include match history and settings. Whether Android backs up or restores those records depends on your device and backup settings. The private credentials used by Wi-Fi remotes and Gadgetbridge are stored outside Android backup. If a backup restores device mappings, Padel Scoreboard generates new credentials for them.

## Data shared with connected devices

When you configure a Wi-Fi remote or have a paired Wi-Fi remote configured, the app runs a local HTTP listener while the app is running. A remote's private code lets it read the score, including team names, and submit scoring actions. Traffic between the phone and the remote is unencrypted. Use a trusted Wi-Fi network or your phone's hotspot, and keep pairing links and access codes private.

For Gadgetbridge button input, the app assigns a private broadcast action to each paired watch or band. If you enable **Show the score on the watch**, the app posts score notifications that can contain team names. Android and Gadgetbridge settings control where those notifications are shown and whether Gadgetbridge forwards them.

## Manage your data

- To delete a saved match, open **History**, tap the trash icon on the match, and confirm.
- To remove another player from the list, open **Players**, choose the player, and select **Remove from list**. To clear your own name, empty the **Your name** field on the home screen. Saved matches can still contain those names.
- To revoke a remote, remove its card from **Devices**. For a Wi-Fi remote or Gadgetbridge device, **Renew access** replaces the credential while keeping the device settings.
- To erase the app's local data, use Android's app storage settings. Manage existing backups separately in Android's backup settings.
