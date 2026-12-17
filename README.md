# Petal Launcher

[![Build Android APK](https://github.com/uzuki-P/petal-launcher/actions/workflows/build-apk.yml/badge.svg)](https://github.com/uzuki-P/petal-launcher/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/uzuki-P/petal-launcher?label=release)](https://github.com/uzuki-P/petal-launcher/releases/latest)

A clean, modern Android home screen launcher inspired by Smart Launcher 6, built with Jetpack Compose and Material 3 Expressive for one-handed ergonomics.

## Download

- **Direct APK Download (Latest)**: [Download petal-launcher.apk](https://github.com/uzuki-P/petal-launcher/releases/latest/download/petal-launcher.apk)
- **GitHub Releases**: Browse all versions and release notes on [Releases](https://github.com/uzuki-P/petal-launcher/releases/latest).
- **CI Builds (main branch)**: View automated workflow runs and build artifacts on [GitHub Actions (Build Android APK)](https://github.com/uzuki-P/petal-launcher/actions/workflows/build-apk.yml).

## Screenshots

| Home Screen | Auto-Categorized App Drawer | App Shortcuts & Actions |
| :---: | :---: | :---: |
| ![Home Screen](docs/screenshots/home-screen.jpg) | ![App Drawer](docs/screenshots/app-drawer.jpg) | ![App Actions](docs/screenshots/app-actions.jpg) |

| Settings | Icon Appearance Studio | Home & Dock Customization |
| :---: | :---: | :---: |
| ![Settings](docs/screenshots/settings.jpg) | ![Icon Appearance Studio](docs/screenshots/icon-studio.jpg) | ![Home & Dock Customization](docs/screenshots/home-settings.jpg) |

> *Framed screenshots captured from Petal Launcher running on Android 15, showing the Home Screen, bottom-aligned categorized App Drawer, long-press App Actions dialog, Material 3 Expressive Settings, live Icon Appearance Studio, and Home & Dock Customization.*

## Features

- **Clean Home Screen with Widgets & Shortcuts**:
  - Unobstructed live system wallpaper canvas with a bottom-aligned 2-page swipeable dock (5 slots per page) and customizable dock background, opacity, corner radius, color, labels, and page indicator.
  - **Custom-sized AppWidgets**: Host Android widgets on a fine-grained 24x36 Home canvas with freeform repositioning, 4-edge custom resize handles, and configuration support.
  - **Home Screen Shortcuts**: Pin either full apps or individual Android app shortcuts (with mini app badges) directly onto the Home canvas via **Home long-press -> Add Shortcut** or one-tap pinning from any app popup.
  - Smooth launcher gestures: swipe up for App Drawer, configurable swipe down and double tap, and a long-press home menu.
- **Auto-Categorized App Drawer**:
  - Automatically organizes installed apps into 6 categories (*Communication*, *Internet*, *Games*, *Media*, *Utilities*, *Settings*) using Android `ApplicationInfo.category` and package heuristics, with persistent per-app overrides.
  - **Bottom-Aligned One-Handed Ergonomics**: Icons stack from the bottom up directly above a live-tracked sliding category pill bar, with optional **Flow icons from bottom-right first** mode, configurable 4 to 6 columns, and pull-down-to-close gesture.
  - **Folders & Custom Icon Order**: Group apps into 2x2 preview folders and switch any category to manual icon reordering (with a confirmation prompt before ignoring automatic A-Z sorting).
- **Unified App Actions & Android App Shortcuts**:
  - Long-pressing any app icon (in the Drawer, Dock, Home Screen, or Hidden Apps) opens a compact floating dialog with Android App Shortcuts (up to 3 shown with a *Show more* toggle), category picker, folder actions, dock pinning, app info, and uninstall.
- **Hidden Apps Vault (Key + Fingerprint)**:
  - Discreetly accessible via long-pressing the drawer search icon or category title, or through Settings.
  - Protects hidden apps behind a salted SHA-256 key/PIN and `BiometricPrompt` fingerprint/biometric authentication (with optional dual-factor mode requiring both).
  - Hiding an app from the drawer or dock requires PIN/fingerprint confirmation first.
- **Material 3 Expressive Settings & Custom Adaptive Icons**:
  - Switch between **Flat**, **Glass**, and **Expressive** launcher aesthetics, System/Light/Dark modes, and Default/Wallpaper/Custom dynamic color themes.
  - Cohesive adaptive icon rendering with 6 shapes (*Flower*, *Squircle*, *Circle*, *Rounded*, *Teardrop*, *Hexagon*), 5 background styles (*Original*, *Glass Dark*, *Glass Light*, *Solid Color*, *Aurora Glass*), foreground scaling, and optional glass rim borders.

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3 Expressive, `MaterialKolor`)
- **AndroidX DataStore Preferences** & **Kotlinx Serialization**
- **AndroidX Biometric** (`BiometricPrompt`)
- **Android `LauncherApps` & `AppWidgetHost`**

## Build & Commands

Requires JDK 17 and Android SDK (API 35).

```bash
just --list
just test           # Run JVM unit tests
just build-debug    # Build debug APK
just install-debug  # Build and install debug APK via ADB
just stage-apk      # Build release APK and stage into _apk/
just build-apk      # Build, stage, and share the release APK
```

## Documentation

- [Benchmark & Test Methodology](docs/BENCHMARK.md) (Petal Launcher vs Smart Launcher 6.6 on Android 15)
- [Smart Launcher Feature Parity Tracker](docs/FEATURE_PARITY.md)

## License

This project is licensed under the GNU General Public License v3.0 (GPL-3.0). See [LICENSE](LICENSE) for details.
