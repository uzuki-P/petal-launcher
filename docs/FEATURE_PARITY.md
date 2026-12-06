# Smart Launcher Feature Parity Tracker

Full Smart Launcher 6.6 parity matrix for Petal Launcher, sorted by **Priority** (`P0` -> `P3`) and **Status** (`Done`, `Planned`, `Skipped`), with short **Code** labels for easy reference.

Reference captures (gitignored under `captures/`):
- Settings screens (81 captures): `captures/smart-launcher-settings/INDEX.md`
- Interactive menus, dialogs & long-press flows (46 captures): `captures/smart-launcher-interactions/INDEX.md`

## Parity Matrix (Sorted by Priority & Status)

| Code | Priority | Status | Area | Feature | Notes |
| --- | --- | --- | --- | --- | --- |
| `SET-01` | P0 | [x] Done | Settings | Smart Launcher-aligned Settings grouping | Wallpaper, Global appearance, Gestures, Backup; Pages (Home screen, App page); Other (Security and privacy, Troubleshooting, Version info) |
| `APP-01` | P0 | [x] Done | App Page | Hide category bar & hide individual categories | Toggle full category bar off for unified All Apps grid, or hide individual category tabs |
| `APP-02` | P0 | [x] Done | App Page | Wrap-around category swipe | Optional infinite loop swiping between last and first category |
| `APP-03` | P0 | [x] Done | App Page | Sorting & manual reordering inside folders | Tap-to-move manual reorder + Sort A-Z / Z-A |
| `APP-04` | P0 | [x] Done | App Page | Bottom sheet for App Drawer overflow menu | Icon-led Material 3 bottom sheet (Create folder, Reorder icons, Auto-sort, Hidden apps, Launcher settings) |
| `GES-01` | P0 | [x] Done | Gestures | Full single-finger Home swipes & Double tap | Swipe Up/Down/Left/Right + Double Tap, all supporting Actions or Open App |
| `BCK-01` | P0 | [x] Done | Backup | Backup export & import (`.slbk` / `.json`) | Native Petal `.slbk` backup + Smart Launcher archive import |
| `HOM-01` | P1 | [x] Done | Home & Dock | Dock columns (4-7) & dock icon size | Includes live Home & Dock preview in Settings |
| `HOM-02` | P1 | [x] Done | Home & Dock | Screen & status bar controls | Status bar visibility (Visible / Hidden), status bar icon override (Auto / Dark / Light), portrait lock |
| `APP-05` | P1 | [x] Done | App Page | App page grid & label tuning | Columns (4-6), icon size, label size, 2-line labels, live App Drawer preview with category icons |
| `APP-06` | P1 | [x] Done | App Page | Drawer UX toggles | Close drawer on app/shortcut launch, toggle Play Store icon, highlight newly installed apps |
| `APP-07` | P1 | [x] Done | App Page | Category bar position & label toggle | Position Bottom / Left / Right + toggle category labels on/off |
| `FLD-01` | P1 | [x] Done | Folders | Folder visual customization | Immersive (default) vs. Centered dialog, Contained / Clipped / Unclipped icon preview, Auto / Light / Dark background |
| `ICN-01` | P1 | [x] Done | Icons & Menus | Per-app Rename & custom icon override | Long-press app -> Rename (with Restore default) and Edit icon glyph & color |
| `PRV-01` | P1 | [x] Done | Privacy | Hidden apps vault follows App Drawer layout | Respects drawer columns, icon size, labels, bottom stacking, and bottom-right flow |
| `PRV-02` | P1 | [x] Done | Privacy | Dedicated "Manage hidden apps" checklist | Searchable per-app toggles in Security and privacy, gated by vault unlock |
| `NTF-01` | P1 | [x] Done | Notifications | Active notification badges & long-press previews | Optional `NotificationListenerService` with low-overhead incremental tracking and `canShowBadge()` |
| `THM-01` | P1 | [x] Done | Appearance | AMOLED pure black dark mode | True `#000000` surfaces in Dark mode, drawer, and immersive folders |
| `THM-02` | P1 | [x] Done | Appearance | Home transition animations | Fade, Zoom, Blur (API 31+, drawer-scoped), and None |
| `APP-08` | P1 | [ ] Planned | App Page | App page sorting modes | Sort by Name, Usage, Install time, or Icon color (`31-app-page-sorting.png`) |
| `HOM-03` | P2 | [x] Done | Home & Dock | Home screen folders & per-folder color | Add folders directly on Home with custom folder color picker (also available on drawer folders) |
| `APP-09` | P2 | [x] Done | App Page | Custom categories (Add / Rename / Edit icon / Remove) | Long-press any category tab to add, rename, edit icon, hide, or remove custom categories |
| `WDG-01` | P2 | [x] Done | Widgets | Widget fine positioning & elevation | 2dp fine nudge controls, z-order layer elevation, and snap-to-grid toggle |
| `BCK-02` | P2 | [x] Done | Backup | Smart Launcher SQLite folder import | Parse Smart Launcher `.slbk` SQLite dedicated & unified folder tables directly |
| `HOM-04` | P2 | [ ] Planned | Home & Dock | Double-tap & swipe gestures on individual icons | Secondary action/app on double-tapping a home/dock/folder icon (`20-icon-gestures.png`, `21-double-tap-actions.png`) |
| `ICN-02` | P2 | [ ] Planned | Appearance | External icon pack support | Load installed ADW/Nova `appfilter.xml` icon packs in Icon appearance |
| `GES-02` | P2 | [ ] Planned | Gestures | Double-tap to lock screen | Optional Accessibility Service action for screen-off gesture |
| `APP-10` | P2 | [ ] Planned | App Page | Launch view & A-Z quick-index bar | Choose drawer landing view (Apps / Search / Index) and side A-Z scrubber |
| `HOM-05` | P3 | [x] Done | Home & Dock | Quick-shortcuts in Home long-press menu | Direct links to Add Folder, Wallpaper, Global appearance, and Home screen |
| `THM-03` | P3 | [x] Done | Appearance | Custom theme color editor | Fine-grained accent, panel surface, border stroke, and text color overrides |
| `SRC-01` | P3 | [ ] Planned | Search | Richer Quick Search | Grouped results for Apps, Launcher Settings, Contacts, Storage, and Web/Play Store (`27-search-results.png`) |
| `ICN-03` | P3 | [ ] Planned | Icons & Menus | Share app & Rate on Play Store actions | Extra utilities in app long-press menu (`33-app-page-icon-management.png`) |
| `THM-04` | P3 | [ ] Planned | Appearance | Custom typography / font selector | Bundled fonts for headings and app labels |
| `HOM-06` | P3 | [ ] Planned | Home & Dock | Multiple home pages & Page Manager | Configurable side pages and page order |
| `SKP-01` | P3 | [ ] Skipped | Home & Dock | Edge-to-edge dock background | Explicitly skipped by user preference |
| `SKP-02` | P3 | [ ] Skipped | Feed | Your Feed (RSS / news page) | Out of scope for lightweight launcher |
| `SKP-03` | P3 | [ ] Skipped | Multi-display | Independent foldable/multi-display layouts | Out of scope for now |
