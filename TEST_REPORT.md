# Aqua Clock Widgets verification

## Environment

Windows 11, Temurin 25.0.3, Gradle 9.6.0, AGP 9.5.3, SDK build tools 36.0.0.
Disposable x86_64 Android Emulator 37.3.10 devices with WHPX and software graphics.
The original starter passed a sample addition test and had three lint warnings.
Those results do not describe Aqua.

## Early integration checks

On Android 17 (API 37, AOSP Launcher3, 720 × 1440 px at 320 dpi), verified
the initial two designs before expanding the catalog.

- Host instrumentation serialized, inflated and reapplied 14 combinations.
  A separate app launch caught an AppCompat inflater substitution. The fix
  uses the application context to inflate the native preview. Retested visually.
- Pinned digital Tidal and analog Meridian via two launcher confirmation
  dialogs. Verified launcher IDs 3 and 4 and independent DataStore snapshots.
  Android reported 1,397,120 and 2,486,200 bytes of widget bitmap memory,
  respectively. Both are below this display's 6,220,800 byte limit.
- Ran `adb shell am kill com.aqua.clockwidgets` with the launcher visible.
  Verified no PID at 21:45:39 and 21:46:02. Inspected both captures. The digits
  changed from 09:45 PM to 09:46 PM and the minute hand advanced one marker.
- Resized ID 3 from 2×2 to 2×1, tapped to configure, and switched it to
  Meridian. Removed ID 3 via Launcher3. Verified ID 4 remained in dumpsys
  and in storage after the launcher undo period.

These observations apply to the early integration build. Final checks are
recorded separately below.

See the [first capture](docs/qa/death-start.png), [next minute](docs/qa/death-end.png)
and [resized widget](docs/qa/resized.png). On Android 11, both clocks pinned
after restricting remote gravity to API 31+. [Two instances](docs/qa/launcher30.png)
retained their designs and IDs [after reboot](docs/qa/reboot30.png).

## Final verification · 2026-12-26

The build uses compile SDK 37.2. Package inspection confirmed
`com.aqua.clockwidgets` version 1.0.0 (1), min SDK 30 and target 37.
Both disposable AOSP devices used Launcher3 at 720 × 1440 px and 320 dpi.

    .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:lintDebug :app:assembleRelease :app:bundleRelease :app:lintRelease --console=plain --max-workers=2

Gradle succeeded in 2 min 1 s with 140 tasks, including 92 up to date.
Debug and release lint reported no issues. JVM test results had no failures,
errors or skipped tests.

| Suite | Passed | Coverage |
| --- | ---: | --- |
| EngineTest | 7 | Midnight, formats, DST, persistence, migration, invalid input, dimensions, catalog and themes |
| EditorTest | 3 | Bounded undo and branching, independent installed copies and presets, private photo removal |
| ValidationTest | 4 | Collection coverage, untrusted input, multiple zones, invalid restoration |
| Android 11 instrumentation | 3 | 7.344 s, peak parcel data 3,332 bytes |
| Android 17 instrumentation | 3 | 24.567 s, peak parcel data 4,392 bytes |

To repeat the device runs with a single test emulator connected, install
both APKs in place to preserve the existing launcher configuration.

    adb install -r app/build/outputs/apk/debug/app-debug.apk
    adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    adb shell am instrument -w com.aqua.clockwidgets.test/androidx.test.runner.AndroidJUnitRunner

- **HostTest** serialized and reconstructed RemoteViews, then applied and
  reapplied 40 designs at seven sizes on each OS. This covers 280 combinations
  per OS in a test host. Parcel data size excludes shared bitmap memory.
- **SheetTest** attached the rendered views to an activity and recorded
  68 × 68, 144 × 144 and 296 × 105 dp gallery sheets plus a 145 × 145 dp
  foreground sheet. Image generation is automated. Visual review is manual.
  See the [English](docs/qa/sheet-en.png) and [Vietnamese](docs/qa/sheet-144.png)
  installable layouts and the [English](docs/qa/desk-en.png) and
  [Vietnamese](docs/qa/desk-vi.png) foreground variants.
- **StorageTest** used temporary MediaStore documents. It checked portable
  JSON export, rejecting installed IDs and malformed configurations, stripping
  private image references, retaining the time zone and normalizing a
  1,800 × 900 image to a 1,024 × 512 private copy.

### UI and launcher checks

During development, exercised the four destinations, search, favorites,
preset saving, installed instance selection, editor size, type settings,
undo and redo. Checked Vietnamese dark mode and [landscape with 1.45×
system text](docs/qa/wide.png). Review found date overlap on dials, a preview
that consumed taps and a launcher that ignored bundled fonts. Adjusted date
placement, preview input handling and launcher typography. See [Desk clock](docs/qa/desk.png)
for a foreground-only word display. An interrupted package update during
instrumentation left a generic live view. Added reconciliation when opening
the app and checked [installed views after update](docs/qa/after-update.png).

For the final smoke test, signed a separate copy of the R8 release APK with
the local debug key for installation on API 37. The release outputs remain
unsigned. Verified the [English home screen](docs/qa/release-home.png),
opened a preview and confirmed a third widget through the launcher.
The [Vietnamese home screen](docs/qa/home-vi.png) was captured on API 30
with the debug build.

| API 37 launcher ID | Design | Bitmap bytes reported by dumpsys appwidget |
| ---: | --- | ---: |
| 4 | Meridian | 1,777,656 |
| 6 | Spellbound | 1,397,120 |
| 7 | Tidal | 1,397,120 |

All three were below the per-widget limit of 6,220,800 bytes on this display.
Changed the device time format with `adb shell settings put system time_12_24 24`.
Both digital hours changed from 10 to 22 and PM disappeared. Restored the
previous setting. Compare [12-hour mode](docs/qa/release3.png) with
[24-hour mode](docs/qa/release24.png).

### Performance measurements

On the API 30 software emulator, reset `adb shell dumpsys gfxinfo com.aqua.clockwidgets reset`
on Explore, repeated `adb shell input swipe 416 1050 416 426 420` five times
with 300 ms pauses and read `adb shell dumpsys gfxinfo com.aqua.clockwidgets`.
The two development debug builds differed in preview inflation strategy.
Gradle was idle for both samples. These measurements predate final font changes.

| Preview inflation | Frames | Janky frames | p50 | p95 | Slow UI thread |
| --- | ---: | ---: | ---: | ---: | ---: |
| Synchronous | 204 | 176 (86.27%) | 24 ms | 38 ms | 52 |
| Asynchronous | 246 | 179 (72.76%) | 20 ms | 25 ms | 9 |

Process PSS after the second run was 132,152 KiB. Jank remained high.
Single `am start -W` observations were 818 ms for a cold API 30 debug
launch and 446 ms for a warm API 37 optimized launch. Different launch
conditions prevent a direct comparison. Profile a signed release on hardware
before setting performance or battery targets.

### Build outputs and permissions

`apksigner` verified the debug APK. `jarsigner` reported an unsigned AAB.
These hashes identify the local artifacts from this run. See [README](README.md)
for paths and release signing instructions.

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| app-debug.apk | 37,672,155 | `EDA015151B79C30F33B1135A96400EA4458119BE399BC5FFF0800059786BB5E3` |
| app-release-unsigned.apk | 3,394,161 | `A060E16981FE8DD9A173F854A2E6AF6BBF9164AAB79A10954F7E17DFFC3CCFD3` |
| app-release.aab | 4,759,312 | `502FB90CC51FAB76946F83CA5E78033FED125CA27DE8948D4E3A7B09A7034E9F` |

The merged APK declares RECEIVE_BOOT_COMPLETED and an app-scoped AndroidX
signature permission for internal receivers. No internet, broad storage or
exact alarm permission was present.

## Coverage still needed before distribution

- Test Android 12–16 and physical devices. Check Pixel, Samsung, Xiaomi,
  OPPO and third-party launchers for picker sizing, pinning, resize limits,
  process eviction, rotation and long idle periods.
- Measure release scrolling, memory, power use and overnight timekeeping on
  representative hardware. Repeat reboot, zone changes and package replacement
  with a signed upgrade and exercise system backup and restore end to end.
- Verify TalkBack speech and traversal, contrast after user customization,
  additional document providers, all tap targets and external app availability.
  The test suite does not exhaust combinations of every editor control.
- Complete publisher details and policy review, sign with the owner's upload
  key and validate a Play internal test installation. No store submission
  or production signing was performed.

## Phase 11 hardening checkpoint (source only)

The 40-design source inventory is in [phase11-compatibility.md](docs/qa/phase11-compatibility.md).
Added JVM capability tests (40 designs × 10 sizes × API 30–37) and an
instrumentation regression test for seconds and narrow Word Clock fallback.
These tests have **not been executed** on this checkpoint.

Cloud verification attempted:

    bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline --console=plain

The wrapper failed before task execution: Gradle 9.6.0 distribution unavailable
(`java.net.SocketException: Network is unreachable`). Host uses JDK 21, lacks
Android SDK / adb and emulator support. Existing historical results above are
not results of this checkpoint. Phase 11 remains open pending build and real
launcher verification.

## Phase 12 UX checkpoint (source only)

Updated discovery cards, result/filter feedback, destination state retention,
library row surfaces, section semantics and theme tokens. A Python XML parse
of every resource XML file passed; EN/VI string and plural resource keys match.
This is neither a Compose compilation nor a visual/usability test. Before
closing Phase 12, capture screenshots at narrow/wide/landscape sizes, all four
themes and both locales with large text; verify navigation restoration and
favorite/edit tap separation; measure scrolling with Phase 14.

## Phase 13 Advanced Editor checkpoint (source only)

Editor control visibility now uses the same effective size/API rules as
Renderer. Imported Dynamic Color on API 30 leaves manual colors accessible.
Unsupported detail preferences are retained; changing the selected size does
not mutate the configuration or history. An obsolete saved "actual size"
choice falls back safely. Duplicate concurrent submit requests are guarded.

Added JVM and instrumentation regression definitions for these changes. They
have not run. Verify manual controls with an Android 12+ preset imported on
API 30, all supported size transitions, undo/redo, actual launcher alignment
and both locales on device before marking Phase 13 complete.

## Phase 14 performance checkpoint (source only)

Bounded preview rendering concurrency, removed stale results across preview
inputs/reused items, added safe preview failure handling and sampled background
photo decoding. Added `tools/benchmark_scroll.py` and
[the hardware verification plan](docs/qa/phase14-performance.md).
`python -m py_compile tools/benchmark_scroll.py` and
`python tools/benchmark_scroll.py --help` passed. No ADB session, benchmark,
physical power measurement or comparison against a release baseline ran.

## Phase 15 lifecycle checkpoint (source only)

Hardened launcher-supplied sizing, restored ID validation, rejected pin cleanup,
per-widget publication isolation, fallback time format and retry behavior.
Added LifecycleOptionsTest and restoration cases. Tests are not executed.
The [device matrix and checklist](docs/qa/phase15-device-matrix.md) retains
every unverified API and OEM launcher as NOT TESTED.

## Phase 16 accessibility and security checkpoint (source only)

Source fixes include cancellation-safe storage, atomic photo publication,
explicit action allowlisting, improved contrast warnings and selection semantics.
Added invalid-image regression (not run). `python tools/check_source_contracts.py`
passed: resource XML/EN-VI parity, source permission allowlist, private components,
and updatePeriodMillis=0. See [the review and risk register](docs/qa/phase16-review.md).
No TalkBack, merged release manifest, dependency vulnerability scan, R8 or
device security regression was executed.

## Phase 17 release checkpoint (source only)

Reviewed current Play target API requirements and drafted review gates/listing
material: [release checklist](docs/qa/phase17-release-checklist.md). Source
target 37 exceeds the reviewed API 36 submission floor. Added a CI workflow
for build, JVM tests, lint and release artifact checksums. No new APK/AAB,
mapping, checksum or CI success is claimed until a workflow actually runs.
No signing, Play Console action or publication occurred.

### CI run 1

[Run 51969592884](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969592884)
on commit a6ffa78ea811c647560bcbbb46f46bcee05c758f: static source checks
passed; SDK setup failed with `sdkmanager: command not found` (exit 127).
Gradle steps were skipped, no outputs. The next checkpoint adds SDK-bin
discovery and a SHA-256 verified official command-line tools bootstrap,
retaining the required stable platform. Recheck the next run.


### CI run 2 — verified PASS (2026-12-26)

[Run 51969741704](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704) on commit
8b46b3e1be967db041c9ebf8412474a62369c7ef: GitHub Actions ran JDK 25, Android SDK 37.2,
and Gradle 9.6.0. BUILD SUCCESSFUL in 6m 42s.

| Gate | Actual result |
| --- | --- |
| Static source contracts | PASS |
| JVM test XML reports | 19 passed, 0 failed, 0 skipped (Capabilities 4, Editor 4, Engine 7, Validation 4) |
| Debug lint | 0 errors, 1 warning (newer Gradle version available) |
| Release lint | 0 errors, 1 warning (same version warning) |
| assembleDebug and assembleDebugAndroidTest | PASS (compiled; instrumentation not run) |
| assembleRelease and bundleRelease | PASS (R8, unsigned release) |
| Checksums and artifact uploads | PASS |

The unit test and lint counts above were independently read from the downloaded
CI QA ZIP. [Build outputs](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704/artifacts/17921215369)
and [QA reports](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704/artifacts/17921145930)
are retained until 2027-01-09. These results supersede earlier statements that
the current branch had no new build/JVM/lint evidence. Local workspace still
lacks Android tooling; GitHub CI provided the build environment. No new actual
launcher, physical device, instrumentation, accessibility, power, or Play
installation results exist. Earlier device evidence pertains to main, not this
hardening branch. Keep release blockers open.

## Aqua Studio redesign (Phases 18–24)

Source checks and diff checks pass at the redesign checkpoints. Added
StudioFacesTest and expanded SheetTest to 64 labeled faces. Optional API 30
emulator workflow captures actual host sheets and a Home screenshot when KVM
is available; otherwise it records NOT TESTED. Await CI run on the latest
source commit. Never present compiled or generated mockups as real device
evidence. See docs/qa/studio-visual.md.

Redesign CI run 51971966749: Android compilation reached JVM test execution,
20 tests ran, 19 passed and ValidationTest.dataPreservesMultipleZones failed
at line 50 because the assertion still assumed 40 catalog entries. The
round-trip equality assertion immediately before it passed. Corrected
counts to track Catalog.all.size; rerun required. No new device screenshots
or verified release artifacts from this failed run.

Redesign CI run 51972537606 on f1aef2f3a7e0d1d260ed10e1bf4d8c106ee85075:
Gradle debug APK, instrumentation APK, release APK, R8, AAB, lint and
unit test steps PASS. Downloaded QA XML reports confirm 20 tests passed,
zero failed/skipped; lint debug and release each report zero errors and two
warnings (Gradle version and unused recent string). Build outputs and
checksums uploaded. API 30 visual host step still running at audit time.
See HANDOFF.md for exact artifact links. No production signing.

## Digital clock update
Source checks passed for 72 faces. New tests cover glass depth, old backups
and the digital contact sheet. CI now runs build and visual checks separately.
Previous 64-face QA is historical. Await CI for actual Android evidence.

### Digital build evidence — c81766689d7a90428d2bb9d81729432126162f44

Build job 160702219501 passed. XML reports confirm 22/22 JVM tests passed.
Both lint reports show 0 errors, 1 Gradle version warning. Verified SHA-256
for debug APK, unsigned APK, AAB and R8 mapping from artifact 17923343008.
The separate visual job failed to locate the Android virtual device. Per owner
request, CI now runs only source checks, build, lint, JVM tests and uploads.
Run device tests outside GitHub Actions. No new device validation claimed.

### Digital visual evidence recovered before CI emulator removal

In run 51976909477 the build job succeeded and the visual job was cancelled
during the full gallery test. The earlier DigitalSheetTest completed successfully
(1 test, 7.604 s). Artifact 17923597452 contains home.png and digital.png.
Inspected both Android 11 captures. All eight faces showed legible, unclipped
time at the shown sizes in English (144 x 144 or 296 x 136 dp). Home showed
Undertow, Liquid glass and navigation. These are app and Android host renders.
Full catalog coverage, other sizes, photos, OEM launchers and power remain
unverified. App code is identical to c8176668. The subsequent single-job
workflow has no emulator steps.

### Numeral controls and foreground paths, phases 28–30

Source cc9e443dec926a370508849bed7445480ab72dd0 on production-hardening.
[Build 51981216947](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51981216947)
passed in job 160717903064. XML reports in 17924947298 show 24/24 JVM
tests passed and no skips. Debug and release lint each report 0 errors
and one Gradle update warning. Instrumentation APK compiled only.
Verified all four checksums from build artifact 17924858957.
Debug APK SHA-256 is 0c364b6e823f101c7630c069aa276fe8bb23628aaacb5201d2f9cea0d80656ac.

Reviewed vector proofs using the original desk paths for 17:25 on a shared
dark background, plus 7:18, 13:23 and 9:10. Tightened spacing around 1 and
increased the horizontal margin to accommodate a round cap on 4.
Run python tools/check_desk_bounds.py with fontTools for 34,560 geometry
checks (four styles, each minute of a day, both zero settings and three
tracking values). All passed. These checks cover outer bounds, not readability,
Android rendering, accessibility, thermal behavior or real power consumption.
No emulator job was run. Check the installed widget on Android 11–17 before
merging, especially the two color spans, system thin fonts, compression, time
zone, midnight, 12/24 hour changes and launcher-specific sizing.

- Phase 31 — Add independently configurable panel modules and legacy defaults. Source checks passed. JVM verification follows in CI.

- Phase 32 — Generate offline Vietnamese calendar and bidirectional date engine. Python coverage and ten Tet anchors passed. JVM round trips added. Approximate solar terms and historical exceptions remain subject to review.

- Phase 33 — Add a swipeable dual calendar, jump and private dated notes. Source checks passed. Verify month swipes and TalkBack on hardware.

- Phase 34 — Add opt-in weather provider, bounded response parser and private multi-city cache. Source contracts updated for internet and optional approximate location. Live API and commercial use unverified.

- Phase 35 — Build selectable hourly charts, local timestamps and daily detail ranges. Source checks passed. Weather screen integration follows.

- Phase 36 — Integrate bilingual weather dashboard, ten sky palettes and optional city lookup. Source checks passed. Weather is opt-in and device testing is pending.

- Phase 37 — Draw four original icon treatments for WMO conditions and night variants. Calendar CI 51983474152 passed. Day and night artwork requires visual review.

- Phase 38 — Render 24 forecast layouts with responsive cache-only panels. Source checks passed. Forecast visual and launcher transfer checks remain open.

- Phase 39 — Add 16 calendar faces with date grid, moon and per-widget month actions. Source checks passed. Android controls need on-device navigation tests.

- Phase 40 — Combine live system time with 24 smart layouts across 140 catalog entries. Source checks passed. Compact layouts use a subset of modules. Verify time and lunar day transitions separately.

- Phase 41 — Add reorderable panel sections, custom colors, row sizing and independent locations. Source checks passed. Rendering remains constrained by launcher size. Confirm editor usability on devices.

- Phase 42 — Surface the daily summary, reorganize navigation and add discovery filters. Source contract checks passed. Check small-screen navigation and category ordering on Android.

- Phase 43 — Schedule shared weather refresh and independent offline day transitions. Source checks passed. Scheduling is inexact and real power and Doze tests are pending.

- Phase 44 — Exercise panel bounds, forecast parsing, DST and city isolation and add device capture tests. Run 51984744745 passed 26 JVM tests but failed Compose resource lint. Use localized state in the location callback. CI rerun pending.

### Calendar and forecast integration

Phase 44 source 3a2d13c4e23f376fed32dd43aa82cdcef011ba53 passed
run 51985400801 with 32/32 JVM tests and zero lint errors. Debug and
release reported version advisories for Gradle and AndroidX WorkManager.
Both APKs, unsigned bundle and mapping matched the CI SHA-256 manifest.
The calendar generator and vector proof scripts were run independently.
See [device and commercial gates](docs/qa/phase45.md).

- Phase 45 — Review release gates, daylight arc, weather surfaces and eleven responsive size choices. Phase 44 passed 32 JVM tests. Follow-up build required. Beta pending hardware and live provider verification.
