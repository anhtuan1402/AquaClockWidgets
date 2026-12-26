# Production hardening handoff

Baseline: upstream main at `f0a664acb5aa8345cb0572ea4d691bf6b266bf2e`.
Working branch: `production-hardening`; main remains untouched.

## Phase 11 — source checkpoint (NOT COMPLETE)

- Inventory of all 40 installed designs: docs/qa/phase11-compatibility.md.
- Introduced shared effective capabilities; digital seconds require sufficient
  inner width and height after reserved caption rows. Preferences remain portable.
- Compact Word Clock uses native live digits rather than crowded unit rows.
  Fixed date placement inside its reserved row, guarded label bounds, and
  reduced small-size texture interference. Main text scales through the full
  stored range without exceeding its allocated rectangle.
- Added capability JVM tests and host tests for large/small seconds and Word Clock.
- Word/Binary/Segment/Pixel full-fidelity desk-mode effects remain a platform
  constraint; no alarm, foreground service, or static time image was added.
- No historical screenshots were changed.

## Phase 12 — UX checkpoint (NOT COMPLETE)

- Adaptive framed clock cards with distinct edit and favorite actions; labeled
  digital/analog types, accessible section headings and favorite toggle state.
- Explore reports localized result counts and provides a clear-filter action.
- Saved navigation state retains destination filters/scroll through tab changes;
  library rows use consistent card surfaces for light/dark/AMOLED.
- Resource XML was parsed locally and EN/VI key parity checked. No Compose build,
  screenshot comparison, motion test, device usability test or profiling ran.

## Phase 13 — Advanced Editor checkpoint (NOT COMPLETE)

- Editor shares capability gates with the Renderer for seconds, period, date,
  battery, zone and alignment; unsupported details are hidden with a localized
  explanation. Preferences are retained for compatible sizes and devices.
- Android 11 imported Dynamic Color preferences no longer hide manual colors.
- Exposed the complete valid text-size range (60–140), fixed stale actual-size
  selection after launcher changes, and guarded concurrent submit requests.
- Added tests for portable preferences, resize/no mutation and dynamic color
  resolution. No JVM, instrumentation or UI tests were executed here.

## Phase 14 — performance checkpoint (NOT COMPLETE)

- Separate bounded rendering and inflation dispatchers; canceled/outdated
  preview results cannot be reused by a new configuration. Recycled hosts are
  detached/reset, and render errors get a localized fallback message.
- Background photos decode at an appropriate sampled resolution when possible.
- Added reproducible ADB scroll collector and a physical-device performance/
  idle-power test plan. Python script syntax and --help passed.
- No release/physical performance measurements: source-level optimizations
  require measurement before any speed or battery claim.

## Phase 15 — lifecycle checkpoint (NOT COMPLETE)

- Validated responsive size options, bounded legacy size fallback, and
  duplicate/invalid restored IDs. Preserve unsupported analog zone preferences
  in storage; API 30 rendering still uses the device zone.
- Preserve forced time format in the live fallback; report fallback to users,
  invalidate the publication stamp and retry on reconciliation.
- Continue updating siblings after an individual publication failure. Clean up
  rejected direct pin requests and expire abandoned accepted dialogs as before.
- Added size/restore regression definitions and an Android/OEM device matrix.
  No new device or instrumentation tests ran.

## Phase 16 — security/accessibility checkpoint (NOT COMPLETE)

- Avoid resetting DataStore on cancellation, handle pending media and startup
  maintenance failures, and publish normalized photos via a temporary file.
- Restrict external actions to supported explicit choices; avoid nullable
  document stream assertions and preserve coroutine cancellation.
- Added contrast guidance, accessible selected palette and zone states, and
  reduced redundant gallery preview focus.
- Static source contracts PASS (all resource XML, EN/VI parity, manifest
  permission allowlist, private components and periodic update interval).
- Risk register and unexecuted invalid-image regression added. Manual TalkBack,
  dependency review, merged manifest, R8 and adversarial device tests remain.

## Phase 17 — release checkpoint (NOT COMPLETE)

- Checked current official Play target SDK policy: API 36 or later for ordinary
  new apps/updates; existing source targets 37. Retained SDK settings.
- Prepared release-gate matrix, EN/VI store copy, artifact and publisher checklist.
- Added a build workflow intended to compile/test/lint the branch and upload
  unsigned release outputs with checksums. First CI run (51969592884) passed static source checks but failed because sdkmanager was not on PATH; added SDK discovery and checksum-verified bootstrap. The next run passed (see below).
- Production readiness is blocked by physical/device, accessibility,
  power, privacy publisher information, secure owner signing and Play testing.

## Current verification environment

Cloud Linux, JDK 21.0.13.1; no Android SDK, adb, emulator/KVM, or cached Gradle
9.6.0. The Gradle wrapper attempted its distribution download and failed with
`java.net.SocketException: Network is unreachable`. Local Android builds remain unavailable; CI has now supplied actual build,
JVM test and lint evidence. No new launcher run, screenshot or power measurements.
Source retrieval used the GitHub connector with Git blob hash verification.

## Next

1. Review the verified CI outputs; do not merge to main until device gates pass.
2. On a JDK 25 + Android SDK 37.2 workstation with Gradle dependencies, run
   `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest`.
3. Run existing and new host and launcher checks on API 30–37 and physical
   devices. Compare against the historical baseline only under comparable conditions.
4. Keep all phases open until the evidence is available. Do not generate a
   production key or publish the app.


## Verified build checkpoint (2026-12-26)

- [CI run 51969741704](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704) passed on commit
  8b46b3e1be967db041c9ebf8412474a62369c7ef; 19/19 JVM tests, debug and release lint
  (0 errors, 1 Gradle version warning each), debug/test APK, unsigned release APK
  and AAB, R8 mapping and checksums.
- [Build artifacts](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704/artifacts/17921215369) and
  [QA artifacts](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704/artifacts/17921145930) expire 2027-01-09.
- Instrumentation was compiled but not executed; physical device, launcher,
  power, accessibility and Play release criteria remain open.
- See [final hardening audit](docs/qa/final-hardening-audit.md) for evidence
  and remaining risks. All changes remain on production-hardening, not main.

## Aqua Studio redesign checkpoint

Phases 18–24 have source checkpoints on production-hardening. New design
system, editorial gallery and seven new collection shelves, 64 faces,
redesigned live preview/editor, UI animation and haptics. See HANDOFF.md
and docs/design/aqua-studio.md. The old 40-design screenshots and previous
19-test CI run are historical. New build and visual verification pending.

Verified CI build: run 51972537606, commit f1aef2f3a7e0d1d260ed10e1bf4d8c106ee85075.
20/20 JVM tests, zero lint errors (two warnings); debug and release APK/AAB
built. Screening API 30 emulator in progress at audit time. Physical device,
launcher, visual approval and power measurements remain open. See HANDOFF.md.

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

Run 51985400801 verified Phase 44. Phase 45 adds a daylight arc, weather
artwork, lifecycle-aware time labels, 11 size choices, bilingual privacy
updates and the 64-entry panel index. See docs/qa/phase45.md for gaps.

- Phase 45 — Review release gates, daylight arc, weather surfaces and eleven responsive size choices. Phase 44 passed 32 JVM tests. Follow-up build required. Beta pending hardware and live provider verification.
