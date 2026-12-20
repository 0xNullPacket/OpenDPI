# OpenDPI

An open-source, rootless DPI bypass tool for Android. It is not a VPN; it does not route your traffic through external servers. Instead, it fragments TLS Client Hello packets (SNI fragmentation) locally to help bypass packet-level restrictions.

[Türkçe](README.md)

## Features
- Rootless operation (uses Android `VpnService`)
- No external proxy or VPN server bottleneck
- Runs completely locally with zero data collection

## Installation
1. Download the latest APK from **Releases** or **Actions**.
2. Install the app and tap **Start**.
3. Approve the local connection permission requested by Android.

## License
MIT
