# Optional app updates (since 1.5.2)

English | [Español](es/updates.md)

Since version 1.5.2, MeshFabric can optionally look for new releases on GitHub and install them. The feature is **off by default**. Nothing is checked or downloaded until you enable it or tap the manual button.

## Where to find it

Settings > **Updates from GitHub**:

- A switch for automatic checks (off by default). Turning it on shows an explanation that you must accept.
- **Check for updates now**, a manual check that does not need the switch.
- If a newer version exists, its version number and release notes are shown with **Download and install**.

## How it works

1. About once a day while the switch is on, when the app starts, MeshFabric asks `api.github.com` for the latest release of `iecxiv/meshfabric`. If a newer version exists, it shows a notification (when notification permission is granted). It never downloads or installs anything by itself.
2. When you tap **Download and install**, the APK is downloaded only from `https://github.com/iecxiv/meshfabric/releases/download/`.
3. The download is checked against the SHA-256 published with the release (`SHA256SUMS-<version>.txt`, or the digest reported by GitHub). If it does not match, the file is deleted and nothing is installed.
4. The APK is handed to Android's package installer. Android always asks you to confirm, and only accepts the update if it is signed with the same key as the installed app.

The first time, Android asks you to allow MeshFabric to **install unknown apps**. This is the system permission `REQUEST_INSTALL_PACKAGES`.

## Privacy

- No account, server or device data from MeshFabric is sent. The requests are plain HTTPS requests to GitHub, which can see your IP address as for any web request.
- There is no tracking or analytics. The date of the last check and the last notified version are stored locally.

## F-Droid and other app stores

This feature bypasses the checks of F-Droid and other stores. If you installed MeshFabric from a store, updating through that store is recommended; the consent dialog says so when it detects an F-Droid installation. Leave the switch off if you prefer store updates.

## Limits

- Only stable releases that publish an APK are considered; drafts and pre-releases are ignored.
- A release without a published SHA-256 cannot be installed from the app.
- Updating needs a network connection to GitHub and enough free storage for the APK.
- Silent installation is not used: you confirm every update in the Android dialog.
- If you installed a build signed with a different key (for example a debug build from Android Studio), Android will refuse the update; uninstall it first or install the release manually.
