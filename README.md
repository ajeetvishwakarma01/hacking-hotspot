# Hacking Hotspot

A native Android network-monitoring app built with Kotlin, Jetpack Compose, Material 3, and MVVM. Parts 1–3 provide the app foundation, Wi-Fi/hotspot scanning, and consent-oriented device-linking screens. Part 4 adds a connected-device manager based on information Android actually exposes to this app.

## Features

- Native Android application using Jetpack Compose and Material 3.
- Dashboard with system-derived Wi-Fi transport and validated internet status.
- Explicitly unavailable hotspot status; no tethering state is guessed.
- Working Home, Scanner, Devices, Security, and Settings navigation.
- Planned-feature screens remain for internet speed, security tools, and hotspot controls.
- Persistent System, Light, and Dark appearance options.
- Custom app mark, adaptive launcher icon, and Android splash screen.
- Network status observation through Android's default-network callback.
- On-demand nearby Wi-Fi scans using `WifiManager` and Android scan-result broadcasts.
- SSID, available BSSID, RSSI, signal quality, band, frequency, security label, and derived channel.
- Scan refresh, last successful scan time, stale-result and throttling messages.
- A network details screen; the app never connects to access points or reads passwords.
- Hotspot Scanner reuses the real, permission-aware Android Wi-Fi scan flow and displays scan time and access-point details.
- Device Discovery, Connect by Mobile Number, Linked Devices, Remote Dashboard, and Remote Settings screens.
- Mobile-number invitations open a user-reviewed SMS draft; numbers are not saved and a draft does not pair or authorize a device.
- Device and remote screens explicitly show when no companion, consent, shared data, or backend is available.
- Connected Devices Manager reports this phone's active network, validation state, local IP addresses, and interface through `ConnectivityManager`.
- Locally saved device labels support rename, trusted-note marking, removal, search, and trusted-only filtering; these notes are not discovered or monitored devices.
- Device details clearly show unknown category and unavailable IP/MAC/capabilities when Android has not supplied those values.
- Device Information Center shows this phone's reported device name, manufacturer, model, Android release/API, battery percentage when available, and current network information.
- Category/status filters distinguish the current phone from unknown local labels; linked-device counts remain unavailable unless an authenticated service supplies them.
- Local network history is opt-in per observation, stored privately on this phone, sorted newest-first, bounded to 50 entries, and deletable by the user.
- Saved local labels now support user notes without treating a label as a verified device identity.

## Technology stack

- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- Jetpack Compose with Material 3
- Navigation Compose
- AndroidX Lifecycle / ViewModel
- Android SDK 35; minimum SDK 26

## Project structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/ajeetvishwakarma/hackinghotspot/
│   ├── MainActivity.kt
│   ├── data/devices/AndroidDeviceManagerRepository.kt
│   ├── data/network/NetworkStatusRepository.kt
│   ├── domain/devices/ and domain/network/
│   ├── ui/HackingHotspotApp.kt
│   ├── ui/components/
│   ├── ui/navigation/AppNavigation.kt
│   ├── ui/screens/ (scanner, ConnectedDevicesScreen, MyDeviceDetailsScreen and pairing screens)
│   ├── ui/theme/AppTheme.kt
│   └── viewmodel/ (device manager, scanner, and network status)
└── res/
```

## Setup

1. Install Android Studio and an Android SDK (API 35).
2. Open this repository in Android Studio and allow Gradle sync to finish.
3. Run the `app` configuration on an emulator or Android device (API 26 or newer).

`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `CHANGE_WIFI_STATE` support connection status and explicit scan requests. `ACCESS_FINE_LOCATION` is requested at runtime only when the user starts a scan; see the permission notes below.

## Development roadmap

- **Part 1 — Foundation:** app shell, dashboard, theme, system connection status, navigation, and feature placeholders.
- **Part 2 — Wi-Fi Scanner:** implemented; real scans run only when the user requests them.
- **Part 3 — Hotspot Scanner & Device Discovery:** hotspot scanning reuses Part 2; device-linking and remote screens are present, while service-backed pairing and remote data are not integrated.
- **Part 4 — Connected Devices Manager:** local network status and private label management are implemented. Connected hotspot-client discovery and companion-backed device status are unavailable through the current public Android APIs/project integrations.
- **Part 5 — Advanced Device Information:** own-device details, Android-reported network/device properties, searchable local notes, and user-confirmed local observation history are implemented. Companion-backed linked-device data remains unavailable until its service exists.
- **Later parts:** device monitoring, speed testing, hotspot tools, and security features, subject to Android platform and privacy restrictions.

## Current development status

Parts 1–5 are implemented to the extent supported by the existing app and public Android APIs. Wi-Fi and hotspot scans show only access points returned by Android. The device center reports only this phone's local network information; it does not probe peers or claim to know hotspot-client counts. User-created labels and notes are stored locally and are always marked as unmonitored. Network history is saved only after an explicit user confirmation. Device linking, companion approval, remote status sharing, and remote settings remain UI-only until a companion app and authenticated backend exist. No fake connected or linked devices are shown. Part 6 has not been started.

## Wi-Fi scanner permissions and limitations

- `ACCESS_WIFI_STATE` and `CHANGE_WIFI_STATE` allow the app to inspect Wi-Fi state and request a scan.
- `ACCESS_FINE_LOCATION` is requested at runtime when the user starts a scan. Android treats nearby Wi-Fi scan results as location-sensitive. The app does not collect or store the user's location.
- On Android versions that require it, Location services must also be enabled for scan results to be available. The scanner explains this and links to system settings.
- `NEARBY_WIFI_DEVICES` is not requested: reading Wi-Fi scan results requires location access, which is not replaced by that permission.
- Android controls scan frequency and may throttle requests. Scans are user-triggered, never looped; when Android declines or does not update a scan, existing results are marked stale rather than presented as fresh.
- SSID/BSSID fields may be hidden or redacted by Android or the device manufacturer. Signal/band/channel/security details are limited to what the OS exposes; unknown values are labelled rather than inferred.
- The scanner requires Wi-Fi hardware and a compatible Android device (minimum API 26). Real-device behavior depends on Android version, system settings, permissions, and vendor firmware.
- Public Android SDK APIs do not provide ordinary third-party apps a general list of clients connected to the phone's Wi-Fi hotspot or to arbitrary Wi-Fi routers. Tethering client APIs/permissions may be restricted to system or privileged apps and OEM implementations.
- `ConnectivityManager` and `LinkProperties` expose the current app device's network and local addresses, not the identities or addresses of other network clients. No ARP-table parsing, subnet probing, or peer enumeration is used.
- The connected network SSID is shown only when Android returns it and location permission/services allow access. No new runtime permission is requested by the device manager; without permission the name remains unavailable, and disabled Location services are identified separately.
- Android does not expose a reliable device category, MAC address, first/last-seen history, or connected-client online/offline state to this app. Unknown/unavailable values are shown honestly.
- The My Device screen reads manufacturer/model/release from Android `Build`, the optional user-visible device name from `Settings.Global`, battery capacity from `BatteryManager`, and current network status from `ConnectivityManager`. Device form factor is not inferred.
- A device name, model, battery reading, or network property can be absent or redacted by the Android release or manufacturer. MAC addresses are not collected.
- Observation history captures this phone's current connection type, network name when available, local IP addresses, and timestamp only after confirmation. It is app-private local storage, is not uploaded, and each record can be deleted.

## Device linking, companion and privacy limitations

- There is no Hacking Hotspot Companion app, phone-number verification provider, pairing API, account system, or secure remote service in this repository.
- Connect by Mobile Number validates input and opens the user's SMS app with a consent invitation draft. The user must send it; the number is not persisted. Sending an invitation is not ownership verification, pairing, or authorization.
- A device must never be treated as linked until the recipient installs the companion, verifies ownership, and explicitly approves a secure pairing request. Those server-backed steps are not implemented here.
- No local-network peer probing, arbitrary device enumeration, peer MAC/IP collection, hidden tracking, remote commands, or fabricated device records are implemented. The app reads this phone's own local addresses and records them only after the user confirms an observation.
- Linked Devices and Remote Dashboard report no connection/shared state. Remote Settings controls are unavailable and send no commands. Any future settings action must execute on the companion device with its owner's approval; this app does not silently toggle Wi-Fi, mobile data, or hotspot.
- Owners must be able to disconnect/revoke a future paired device. Revocation cannot operate until authenticated pairing and a service-backed device registry are implemented.
- Saved device labels are local notes only. Marking one trusted does not authenticate, authorize, connect, block, or disconnect hardware. Removing a label only deletes that local note.
- The linked online/offline counters remain unavailable because there are no authenticated companion records. Device-specific sharing permissions, remote synchronization, linked-device history, and revoke-access actions require the future Companion App and backend; the app does not show fabricated records.
