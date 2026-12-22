# Hacking Hotspot

A native Android network-monitoring app built with Kotlin, Jetpack Compose, Material 3, and MVVM. Part 1 established the app shell and live connection overview. Part 2 adds an on-demand Wi-Fi scanner using Android's Wi-Fi scan APIs.

## Features

- Native Android application using Jetpack Compose and Material 3.
- Dashboard with system-derived Wi-Fi transport and validated internet status.
- Explicitly unavailable hotspot status; no tethering state is guessed.
- Working Home, Scanner, Devices, Security, and Settings navigation.
- Coming Soon screens for device discovery, hotspot management, internet speed, and security tools.
- Persistent System, Light, and Dark appearance options.
- Custom app mark, adaptive launcher icon, and Android splash screen.
- Network status observation through Android's default-network callback.
- On-demand nearby Wi-Fi scans using `WifiManager` and Android scan-result broadcasts.
- SSID, available BSSID, RSSI, signal quality, band, frequency, security label, and derived channel.
- Scan refresh, last successful scan time, stale-result and throttling messages.
- A network details screen; the app never connects to access points or reads passwords.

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
│   ├── data/network/NetworkStatusRepository.kt
│   ├── domain/network/
│   ├── ui/HackingHotspotApp.kt
│   ├── ui/components/
│   ├── ui/navigation/AppNavigation.kt
│   ├── ui/screens/
│   ├── ui/theme/AppTheme.kt
│   └── viewmodel/NetworkStatusViewModel.kt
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
- **Later parts:** device monitoring, speed testing, hotspot tools, and security features, subject to Android platform and privacy restrictions.

## Current development status

Parts 1 and 2 are implemented. The scanner displays only scan results returned by Android. Connected-device monitoring, hotspot management/discovery, speed tests, and security analysis remain placeholders; they do not produce simulated results.

## Wi-Fi scanner permissions and limitations

- `ACCESS_WIFI_STATE` and `CHANGE_WIFI_STATE` allow the app to inspect Wi-Fi state and request a scan.
- `ACCESS_FINE_LOCATION` is requested at runtime when the user starts a scan. Android treats nearby Wi-Fi scan results as location-sensitive. The app does not collect or store the user's location.
- On Android versions that require it, Location services must also be enabled for scan results to be available. The scanner explains this and links to system settings.
- `NEARBY_WIFI_DEVICES` is not requested: reading Wi-Fi scan results requires location access, which is not replaced by that permission.
- Android controls scan frequency and may throttle requests. Scans are user-triggered, never looped; when Android declines or does not update a scan, existing results are marked stale rather than presented as fresh.
- SSID/BSSID fields may be hidden or redacted by Android or the device manufacturer. Signal/band/channel/security details are limited to what the OS exposes; unknown values are labelled rather than inferred.
- The scanner requires Wi-Fi hardware and a compatible Android device (minimum API 26). Real-device behavior depends on Android version, system settings, permissions, and vendor firmware.
