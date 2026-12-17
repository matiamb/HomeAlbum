## Welcome to HomeAlbum!

HomeAlbum is a self-hosted Android application for browsing and backing up photos and videos from your Android device to your own private server.

Beta: HomeAlbum is currently in early development and may contain bugs or incomplete functionality.

## ✨ Features
- Browse local camera photos and videos grouped by date, with pull-to-refresh and a draggable fast scrollbar with month/year preview
- Full-screen viewer with pinch-to-zoom, double-tap zoom, video playback, capture-location label, and server storage folder badge
- Single and multi-select actions to share, delete, or batch-upload media
- Trash screen with remaining-days expiration badges and restore support
- Configure your HomeAlbum Server connection and monitor server connection status and available storage
- Sync media status with HomeAlbum Server
- Background uploads using Android WorkManager with network and battery constraints
- Cancel active or queued sync and upload jobs from the app or notification
- Periodic automatic uploads with configurable frequency (twice a day, daily, every 3 days, or weekly)

<img width="250" height="505" alt="Screenshot_20261030_101422_HomeAlbum" src="https://github.com/user-attachments/assets/21553800-2629-4e92-b315-2d5f22a5cd81" />
<img width="250" height="505" alt="Screenshot_20261030_101447_HomeAlbum" src="https://github.com/user-attachments/assets/53db3fad-8b21-4cee-8374-4f92b0154bd9" />
<img width="250" height="505" alt="Screenshot_20261217_152847_HomeAlbum" src="https://github.com/user-attachments/assets/2152bde5-0e56-4f85-8701-fcf2ddeed998" />

## 📱 Requirements

- Android device
- A home server running HomeAlbum Server API
- A private LAN connection or Tailscale connection between the Android device and the server

## 🌐 HomeAlbum Server

HomeAlbum requires HomeAlbum Server for backup and server-related functionality.
HomeAlbum is currently designed to communicate with a server available only through:

- Your private local network (LAN)
- Tailscale

**Important**: HomeAlbum and HomeAlbum Server are not currently intended to be exposed directly to the public Internet.

Server repository:

https://github.com/matiamb/homealbumserver.git

## 📦 Installation

GitHub Release
- Go to the latest HomeAlbum release.
- Download the APK from the release assets.
- Install the APK on your Android device.
- Allow installation from unknown sources if Android requests it.
- Open HomeAlbum and configure your server connection from the Settings screen.

## ⚙️ Configuration

From the Settings screen you can configure:

- Enable or disable local server backup
- HomeAlbum Server address and destination folder
- Allow uploads over mobile data
- Periodic automatic uploads and upload frequency (twice a day, every day, every 3 days, or weekly)
- Check server connection status and available server storage

Example server address:

`192.168.1.100:8080`

or when using Tailscale:

`tailscale-ip:8080`

**Do not expose the server directly to the public Internet with the current version of HomeAlbum.**

## ⚠️ Current limitations

HomeAlbum is currently a beta project.
Known limitations include:

- Automatic upload timing is managed by Android WorkManager and may vary based on battery and network conditions.
- If an upload batch is paused and retried by the system, the progress count in the notification restarts for the remaining files.
- The gallery currently displays local device media only; photos stored solely on the server are not yet browsable in-app.

These limitations are expected to change during development.

## 🔐 Security

HomeAlbum is designed as a **self-hosted application for private networks**.

The current version should be used only with a HomeAlbum Server accessible through a trusted LAN or Tailscale network.

**Do not expose HomeAlbum Server directly to the public Internet or use the app with an internet exposed server**

Never publish server credentials, signing keys, or other sensitive configuration when reporting issues.

## 🤝 Contributing

HomeAlbum is currently maintained as a personal project.

Bug reports and feature suggestions are welcome through GitHub Issues.
Pull Requests are not being accepted at this stage.

## 🐛 Reporting bugs

If you encounter a bug, please open a GitHub Issue and include, when possible:

- HomeAlbum version
- Android version
- Device model
- Steps to reproduce
- Expected behavior
- Actual behavior
- Relevant screenshots or logs

Please remove personal or sensitive information before attaching logs or screenshots.

## 🗺️ Project status

HomeAlbum is currently under active development.

Current release: v0.5.0-beta.1

The API and application behavior may change while the project remains in beta.
