# Petal Launcher vs Smart Launcher Benchmark & Methodology

Repeatable on-device benchmark comparing **Petal Launcher** (`dev.uzukip.launcher`) against **Smart Launcher 6.6** (`ginlemon.flowerfree`), along with the optimization progression from `v0.8.12` to `v0.8.15`.

## Test Environment

- **Device**: Redroid Android 15 (`redroid15_x86_64_only`), `720x1600` @ `280 dpi`, 30 Hz virtual display (`33.3 ms` frame deadline), 120 installed packages.
- **Compilation state**: Both launchers compiled identically with ART `speed-profile` (`cmd package compile -m speed-profile -f <pkg>` after first-launch `ProfileInstaller` run), verified via `dumpsys package dexopt`.
- **Drawer mode**: Both launchers configured in **Categorized App Drawer** mode so horizontal swipes animate real category transitions on both apps.

## Latest Apples-to-Apples Results (`v0.8.15` vs Smart Launcher `6.6 build 030`)

| Metric | Petal Launcher `0.8.15` | Smart Launcher `6.6 build 030` | Delta (Petal vs Smart) |
| --- | ---: | ---: | ---: |
| Cold start, 5 trials (ms) | `179, 134, 177, 198, 176` | `310, 359, 380, 380, 315` | - |
| Cold start median / mean (ms) | **177 / 172.8** | 359 / 348.8 | **2.03x faster (-50.7%)** |
| Cold start min / max (ms) | **134 / 198** | 310 / 380 | - |
| Idle Home PSS / RSS (KiB) | **65,826 / 177,620** | 124,312 / 248,832 | **-47.0% PSS** |
| Active categorized drawer PSS / RSS (KiB) | **60,563 / 181,584** | 130,149 / 257,204 | **-53.5% PSS (2.15x lighter)** |
| 5-cycle drawer frames rendered | 365 | 485 | - |
| Janky frames | **0 (0.00%)** | **0 (0.00%)** | **Tie (0% jank)** |
| Frame time p50 / p90 / p95 / p99 (ms) | `5 / 7 / 9 / 11` | **`5 / 5 / 5 / 5`** | Both well under 60 Hz (`16.7 ms`) |
| Slow UI thread | **0** | **0** | Tie |
| High input latency | **0** | **0** | Tie |
| Slow bitmap uploads / draw commands | **0 / 0** | **0 / 0** | Tie |
| Frame deadlines missed | **0** | **0** | Tie |
| Total installed APKs (bytes) | **2,750,570 (2.62 MB)** | 25,063,887 (23.90 MB) | **9.1x smaller (-89.0%)** |
| Requested permissions | **6** (no `INTERNET`) | 33 (`INTERNET`, location, contacts, etc.) | **-81.8%** |
| Active background services | **0** | 1 (`AppMeasurementService`) | Zero telemetry |

### Architecture Tradeoff Note

Inspecting `dumpsys gfxinfo` shows both launchers use Android's standard HWUI `RenderNode` pipeline (neither uses a custom OpenGL/Vulkan/Skia renderer):

- **Smart Launcher** keeps `132` attached classic Android `View`s (`192 kB` of RenderNodes, `RecyclerView` `drawerItemsRv`) pre-inflated for Home and Drawer, which keeps frame tails at `5 ms` at the cost of 2x slower cold start and 2.15x higher active drawer RAM.
- **Petal Launcher** runs on `16` attached `View`s (`25.3 kB` of RenderNodes) with 100% Jetpack Compose (`HorizontalPager` + `LazyVerticalGrid`). With deferred `graphicsLayer` reads, a keep-warm off-screen drawer, and an app-owned Baseline Profile, Petal reaches 0% jank and `11 ms` p99 while cutting cold start and RAM roughly in half.

## Optimization Progression (`v0.8.12` -> `v0.8.15`)

| Version | Key Changes | Cold Start (median) | Jank % | p50 / p90 / p95 / p99 (ms) | High Input Latency |
| --- | --- | ---: | ---: | --- | ---: |
| `0.8.12` | Baseline before optimization | 201 ms | 2.35% (5 / 213) | `5 / 15 / 24 / 40` | 54 |
| `0.8.13` | `graphicsLayer` gesture reads, off-main ViewModel/DataStore, narrowed R8 rules, bucketed icons, async `CrashLogStore` | 183 ms | 1.37% (3 / 219) | `5 / 15 / 18 / 40` | 44 |
| `0.8.14` | Post-first-frame keep-warm `AppDrawerSheet` (`Modifier.layout` unplaced when hidden) | 172 ms | 0.27% (1 / 365) | `5 / 13 / 17 / 30` | 10 |
| `0.8.15` | App-owned Baseline Profile (`app/src/main/baseline-prof.txt`) + `speed-profile` dexopt | 177 ms | **0.00% (0 / 365)** | **`5 / 7 / 9 / 11`** | **0** |

## Repeatable Benchmark Methodology

Run the steps below identically for both `dev.uzukip.launcher` and `ginlemon.flowerfree` (replace `<serial>` with your ADB device serial, e.g. `localhost:5557`).

### 1. Pre-flight Setup (Fair Conditions)

1. Ensure both apps are release builds and verify versions:
   ```bash
   adb -s <serial> shell dumpsys package dev.uzukip.launcher | grep -E 'versionName|versionCode'
   adb -s <serial> shell dumpsys package ginlemon.flowerfree | grep -E 'versionName|versionCode'
   ```
2. Enable **Category Bar** in Smart Launcher (Drawer -> Settings -> App page -> Category bar ON) so both launchers animate category transitions on horizontal swipes.
3. Launch each launcher once for 3 seconds (so `ProfileInstaller` writes embedded `baseline.prof`), then compile both identically:
   ```bash
   adb -s <serial> shell cmd package compile -m speed-profile -f dev.uzukip.launcher
   adb -s <serial> shell cmd package compile -m speed-profile -f ginlemon.flowerfree
   adb -s <serial> shell dumpsys package dexopt | grep -A 3 -E '\[dev\.uzukip\.launcher\]|\[ginlemon\.flowerfree\]'
   ```

### 2. Cold Start Latency (5 Trials Each)

For each trial `1..5`:
1. Force-stop the launcher and clear logcat:
   ```bash
   adb -s <serial> shell am force-stop <pkg>
   sleep 1
   adb -s <serial> logcat -c
   ```
2. Launch the launcher cleanly (via `agent-device open <pkg> --relaunch` or launcher intent), wait `1.8s`, and record Android's `ActivityTaskManager` time-to-initial-display:
   ```bash
   adb -s <serial> logcat -d -s ActivityTaskManager | grep "Displayed <pkg>" | tail -n 1
   ```
3. Report all 5 trials plus median, mean, min, and max.

### 3. Idle Home Memory

After trial 5 settles on Home (dismiss Smart Launcher's "Set as default" prompt via Back if shown), wait 2 seconds and capture:

```bash
adb -s <serial> shell dumpsys meminfo <pkg> | grep -E 'Code:|Stack:|Graphics:|Private Other:|System:|TOTAL PSS:|TOTAL RSS:|TOTAL SWAP'
```

### 4. 5-Cycle Interactive Categorized Drawer & Swipe Frame Stats

1. With `<pkg>` settled on Home, reset frame stats:
   ```bash
   adb -s <serial> shell dumpsys gfxinfo <pkg> reset
   ```
2. Repeat **5 cycles** of identical gestures (on a `720x1600` display; scale coordinates proportionally for other resolutions):
   - Swipe up from bottom-center (`360, 1250` -> `360, 400`, `250 ms`) to open App Drawer, wait `350 ms`.
   - Swipe left twice across categories (wait `250 ms` between swipes).
   - Swipe right twice back to the starting category (wait `250 ms` between swipes).
   - Press Back to close App Drawer, wait `350 ms`.
3. Capture `gfxinfo`:
   ```bash
   adb -s <serial> shell dumpsys gfxinfo <pkg> | grep -E 'Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile|Number Missed Vsync|Number High input latency|Number Slow UI thread|Number Slow bitmap uploads|Number Slow issue draw commands|Number Frame deadline missed'
   ```

### 5. Phase-Isolated Profiling (For Debugging Regressions)

If jank appears in the 5-cycle run, isolate the exact phase by resetting `dumpsys gfxinfo <pkg> reset` before each individual action:
- **Phase A (Drawer Open only)**: Reset -> 1x swipe up -> read `gfxinfo`.
- **Phase B (Category Swipes only)**: With drawer open, reset -> 4x horizontal swipes -> read `gfxinfo`.
- **Phase C (Drawer Close only)**: With drawer open, reset -> press Back -> read `gfxinfo`.

### 6. Active Drawer Memory, Footprint, Permissions & Services

1. Open the drawer, wait `800 ms`, and capture `dumpsys meminfo <pkg>`.
2. Capture APK size, requested permissions, and active background services:
   ```bash
   adb -s <serial> shell pm path <pkg>
   adb -s <serial> shell dumpsys package <pkg> | awk '/requested permissions:/,/^    install permissions:|^    runtime permissions:/'
   adb -s <serial> shell dumpsys activity services <pkg> | grep -E 'ServiceRecord|app=ProcessRecord'
   ```
