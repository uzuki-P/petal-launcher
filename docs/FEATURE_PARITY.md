# Smart Launcher Feature Parity Tracker

Tracking Smart Launcher 6.6 reference features selected for Petal Launcher (reference captures live in the gitignored `captures/smart-launcher-settings/` folder).

## Home Screen & Dock
- [x] **Dock sizing & layout controls**: Configurable dock columns (4-7) and dock icon size (skipping edge-to-edge dock background).
- [x] **Screen / status bar controls**: Status bar visibility (Auto / Hidden / Visible), dark status bar icons override (Auto / Light / Dark), and portrait orientation lock.

## App Page (Drawer) & Folders
- [x] **App page grid & label tuning**: Icon size slider, label size slider, and 2-line app labels toggle.
- [x] **Drawer UX toggles**: Close drawer automatically on app launch, toggle Play Store icon in header, and highlight newly installed apps.
- [x] **Folder visual customization**: Immersive vs. centered folder dialog style (**Immersive** as default), folder icon preview style (Contained / Clipped / Unclipped), and folder background color mode (Auto / Light / Dark).
- [x] **Hidden apps list follows app drawer**: Hidden Apps vault grid respects App Drawer columns, icon size, label visibility, label size, 2-line labels, bottom stacking, and bottom-right flow.

## Gestures
- [x] **Full single-finger swipe directions**: Swipe Left, Swipe Right, Swipe Up, Swipe Down, and Double Tap on Home, all supporting Actions or Open App.

## Global Appearance & Notifications
- [x] **Active notification badges & previews**: Optional `NotificationListenerService` to show subtle notification dots/counts on dock, home shortcuts, and drawer icons, plus notification previews in the long-press action dialog.
- [x] **AMOLED pure black dark mode**: True `#000000` surface option in Dark mode for OLED screens.
- [x] **Home transition animations**: Subtle Blur, Fade, or Zoom transitions when opening/closing the drawer.

## Privacy & Settings
- [x] **Dedicated "Manage hidden apps" checklist**: Searchable list with per-app toggles inside Security and privacy.

## Previously Implemented
- [x] Smart Launcher-aligned Settings grouping (Wallpaper, Global appearance, Gestures, Backup, Pages, Other)
- [x] Hide category bar / hide individual categories
- [x] Sorting and manual reordering inside folders
- [x] Home double tap -> Open App
- [x] Backup export/import (`.slbk` / `.json`)
