# Padel Scoreboard user guide

## Start and score a match

1. Open **Settings** to choose golden point, advantages, or star point at deuce. Choose a full third set or a super tie-break to 10. You can also set the screen orientation, contrast, language, and side-switch reminders.
2. Tap **Start match**. Add players or pair names if you want to use them, then tap **Start match** again.
3. Use **Swap sides** if needed, then select which pair serves first. After the countdown, tap either half of the scoreboard to award a point to that pair.
4. Tap the undo arrow to fix a point. From **Pause**, you can resume, redo a point, swap sides, view the match log, change the orientation, or end the match. If you end it early, choose whether to save the partial score.

The home screen's **History** shows matches from the first point onward. Tap a match for the set scores and its game-by-game log. Use **Players** to manage saved names and see each player's results.

## Set up a device

From the home screen, open **Devices → Add device**. You can set up to four devices. Each device is assigned to **My team** or **Opponents** and can score for its team, score for the other team, or undo the last point. You can change the assigned team on the device card and check which action lights up when you press a button.

### Bluetooth controller, button, or keyboard

1. Pair the device in Android's Bluetooth settings. If you're using a USB controller, connect it with a compatible USB OTG adapter.
2. In **Add device**, choose **Game controller** or **Button or keyboard**. Press a button or key to identify the device.
3. Follow the prompts to assign scoring and undo actions. Skip any action you don't need, then select a team and finish setup.

### Gadgetbridge watch or band

1. Pair your watch or band in Gadgetbridge. It needs to support configurable **Button actions**.
2. In Padel Scoreboard, choose **Devices → Add device → Watch or band**. Copy the private broadcast action shown on the pairing screen.
3. In Gadgetbridge, open the settings for that watch or band, go to **Button actions**, and enable **Send broadcast**. Paste the action exactly as shown in Padel Scoreboard.
4. Return to Padel Scoreboard, press the watch button, and follow the prompts to assign button presses to actions and finish setup.

To find a watch's action again, open **Devices → Show pairing code** on its card. If you choose **Renew access**, copy the new broadcast action to Gadgetbridge.

To send scores to the watch as notifications, enable **Show the score on the watch** under **Devices**, grant notification permission if Android asks, and allow Gadgetbridge to forward the app's notifications.

### Wi-Fi remote in a browser

1. Put the scoreboard phone and the remote on the same trusted Wi-Fi network or connect the remote to the scoreboard phone's hotspot. The remote connection uses unencrypted local HTTP.
2. On the scoreboard phone, choose **Devices → Add device → Over Wi-Fi**.
3. Open the private pairing link in the other device's browser. Wait for the check mark on the scoreboard phone, then choose the device's team and finish setup.
4. Open the match screen on the scoreboard phone. Use the remote page to see the score, award points, or undo the latest point.

On an existing device card, **Show addresses** displays the current pairing link and automation details. Keep both private. **Renew access** revokes the previous link and code immediately. Copy the new details to the remote after renewing.

If the phone changes networks or receives a different local address, reopen **Show addresses** and update the link or action URLs on the remote.

### Apple Shortcuts and other automations

Open **Show addresses** on the Wi-Fi device card and use the exact action URLs displayed by the scoreboard. Include the displayed `Authorization: Bearer …` header with every request.

| Action | HTTP method |
| --- | --- |
| Score for the device's team | `POST` |
| Score for the opposing team | `POST` |
| Undo the last point | `POST` |
| Read the score | `GET` |

In Apple Shortcuts, create a shortcut for each action using **Get Contents of URL**. Set the method and the authorization header, then enable **Show on Apple Watch** if you want to run the shortcut from your watch. Use the trusted network or hotspot from the browser setup above.

## Update or restore the app

Install the new APK over your existing installation. An in-place update preserves match history, preferences, and device mappings. Android requires the same signing key for the update. Uninstalling the app can erase its local data.

When Android restores the app from backup, set up your connected devices with the new pairing credentials.

- **Wi-Fi** — open **Devices → Show addresses**, then replace remote bookmarks and update the URLs and authorization headers in shortcuts and other automations.
- **Gadgetbridge** — open **Devices → Show pairing code**, then update the **Send broadcast** action for the matching watch or band.

Pairing credentials are kept outside Android backup. If Android restores eligible settings, the app generates new credentials for the restored device mappings. [Privacy](PRIVACY.md)
