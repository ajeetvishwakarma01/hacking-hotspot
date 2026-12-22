# Hacking Hotspot

A native Android network-monitoring app foundation built with Kotlin, Jetpack Compose, Material 3, and MVVM. Part 1 establishes the app shell, live connection overview, visual identity, and navigation; it does not perform Wi-Fi scans or device discovery.

## Features

- Native Android application using Jetpack Compose and Material 3.
- Dashboard with system-derived Wi-Fi transport and validated internet status.
- Explicitly unavailable hotspot status; no tethering state is guessed.
- Working Home, Scanner, Devices, Security, and Settings navigation.
- Coming Soon screens for scanner, device discovery, hotspot management, internet speed, and security tools.
- Persistent System, Light, and Dark appearance options.
- Custom app mark, adaptive launcher icon, and Android splash screen.
- Network status observation through Android's default-network callback.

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

The only declared permission is `ACCESS_NETWORK_STATE`, which Android grants at install time. Part 1 does not request location, nearby Wi-Fi, or other runtime permissions.

## Development roadmap

- **Part 1 — Foundation:** app shell, dashboard, theme, system connection status, navigation, and feature placeholders.
- **Part 2 — Wi-Fi Scanner:** planned; not implemented.
- **Later parts:** device monitoring, speed testing, hotspot tools, and security features, subject to Android platform and privacy restrictions.

## Current development status

Part 1 source and project configuration are in place. Scanner, device discovery, hotspot controls, speed tests, and security analysis are placeholders only; they do not produce simulated results.
