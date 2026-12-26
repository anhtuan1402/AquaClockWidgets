# Aqua Clock Widgets delivery plan

## Status

Phase 1 investigation complete on 2026-12-26. Owner specified Android 11–17 (API 30–37) for this
plan. Build verification recorded. Baseline lint showed 0 errors and 3 warnings.

The initial workspace was an Android Studio starter without a Git work tree. Its
`com.aqua.widgetclock` app was an XML Hello World activity with min SDK 36
and target 37. It had no widget provider, persistence or custom UI to migrate.
The wrapper uses Gradle 9.6.0, AGP 9.5.3 and Java 25 daemon criteria. The default
Java 11 launcher also worked with the cached Java 25 daemon. Temurin 25.0.3, build tools 36.0.0,
platforms 30/34/35/36/37.0 and an API 37 Pixel_10 x86_64 AVD are installed.
An API 35 x86_64 image is available too. No physical device was connected.
The first offline build lacked cached compiler artifacts. After normal dependency
resolution, `:app:assembleDebug :app:testDebugUnitTest` passed for the unmodified
starter. Its only unit test checks addition.

## Ordered milestones and exit checks

1. [x] Inspect the workspace, toolchain, official platform contracts and SDK
   source. Establish a passing baseline. Document the accuracy strategy,
   API limits, risks and verification order.
2. [x] Set the package and SDK range, upgrade the stable Kotlin/Compose toolchain
   together, introduce Material 3 themes, English/Vietnamese resources, immutable
   template capabilities, versioned models, time and dimension rules. Verify
   build, schema round trips, invalid values, DST, midnight and size boundaries.
3. [x] Deliver one digital and one analog end to end. Build a shared RemoteViews
   renderer, bounded Canvas decoration, a minimal configuration path, per-ID
   storage, provider lifecycle, tap intents, pin callback and resize hooks.
   Inflate both through a host, test reapplication and measure image sizes.
4. [x] Prove both on an emulator launcher before multiplying templates. Install,
   add two instances, compare to system time across a minute with the app process
   gone, resize, reconfigure and remove one. Capture screenshots and inspect
   logs. Fix errors in the rendering strategy here. Probe the older path where
   possible and record any unavailable launcher/API combinations.
5. [x] Implement Home with live featured, recent, recommended and quick edit
   entry points. Build a responsive Explore grid with search, favorites, type,
   collection and size filters. Separate installed instances from presets in
   My Widgets. Add settings, defaults, languages, privacy, licenses and about.
   Exercise navigation, empty states, CRUD, search and theme changes.
6. [x] Build the live editor with size switching, capability-specific appearance,
   type, hands, markers, background, layout, date, time, zone, battery and tap
   controls. Add undo/redo, reset, randomize, save, duplicate, JSON transfer
   and apply/pin. Test cancellation, state recovery and preview/host parity.
7. [x] Expand to at least 40 original designs following ARCHITECTURE.md. Check
   unique IDs, actual visual differences, host inflation, small-size behavior,
   localized names, date rollover and contrast. Inspect a contact sheet and
   representative full-size launcher captures.
8. [x] Complete preferences, favorites, media ownership and cleanup, migrations,
   bounded JSON backup/restore, recovery, language and accessibility. Test
   corrupt/truncated/newer files, duplicate IDs, process restart, restore ID
   remapping, large text and both locales.
9. [x] Profile startup, scrolling and rendering. Measure bitmap payloads and
   idle behavior. Audit the merged manifest, intent routing, imported files,
   private storage and shrinker configuration. Resolve actionable findings.
10. [x] Run JVM, device, lint, debug and optimized release builds. Verify picker
    art and launcher icon, inspect screenshots across sizes, orientations and
    Android versions. Deliver APK, unsigned release bundle where buildable,
    README, CHANGELOG, notices, privacy draft, architecture and test report with
    reproducible evidence. Signing and Play submission remain with the owner.

## Acceptance

Keep each milestone open until its checks pass or a specific coverage gap is
recorded. No static time substitutions, unimplemented controls, marketing
claims about untested OEMs or blanket claims of release readiness. A passing
build alone does not establish reliable launcher timekeeping.

**Phase 2 evidence**  Seven JVM tests passed and assembleDebug succeeded with compile SDK 37.2, target 37, min 30. Compose BOM 2026.12.00 requires compile SDK 37.1 or newer.

**Phase 3 evidence**  Android 17 instrumentation round-tripped RemoteViews through Parcel, applied and reapplied both faces at seven sizes. Peak parcel metadata 3,424 bytes, excluding shared image memory.

**Phase 4 evidence**  Pinned both designs on Launcher3, API 30 and 37. On API 37 verified minute rollover with no app PID, resize, reconfiguration, and deletion with the sibling intact. API 30 host test passed after gating remote gravity to API 31. See TEST_REPORT.md.

**Phase 5 evidence**  Navigated all four screens on API 30, searched a favorited face, saved a preset, checked the two installed IDs and switched to Vietnamese dark mode. Additional edit and transfer checks follow.

**Phase 6 evidence**  Ten JVM tests passed including history branching, bounded undo, independent presets and private image removal. API 30 manual edit exercised size selection, typeface, bold, undo, redo and group changes. Verified the Vietnamese preview visually.

**Phase 7 evidence**  Catalog contains 24 digital and 16 analog faces. All 280 face/size combinations round-tripped on API 30. Inspected 68×68, 144×144 and 296×105 dp sheets, moved dates outside hands and rechecked Vietnamese words and date order.

**Phase 8 evidence**  Fourteen JVM tests and three API 30 instrumentation tests passed. Checked import and private photo normalization via MediaStore. Inspected 1.45× Vietnamese text and the landscape editor. TalkBack audio and third-party file providers still need manual coverage.

**Phase 9 evidence**  Audited the manifest and bounded JSON, private photos, caches and widget image budgets. Repeated API 30 Explore scroll p95 went from 38 ms to 25 ms with asynchronous AppWidgetHostView inflation. High software-emulator jank remains. Debug lint was clean.

**Phase 10 evidence**  Final builds succeeded, 14 JVM tests passed, both lint reports were clean and three instrumentation tests passed on each of API 30 and 37. Confirmed three simultaneous widgets and a system format change with the optimized build on API 37. TEST_REPORT.md records measurements, screenshots and remaining hardware and distribution checks. Release APK and AAB are unsigned.

## Production hardening (Phases 11–17)

The initial milestones delivered a working beta, not a production-qualified
release. Historical checkmarks represent their original implementation scope;
unverified release requirements remain open.

11. [ ] Audit all 40 clock designs, validate launcher fidelity and size fallbacks.
    **In progress:** source inventory and targeted renderer changes; device tests pending.
12. [ ] Improve visual hierarchy and accessible UI/UX; verify screenshots and motion.
    **In progress:** discovery cards, search/filter feedback and preserved navigation state; visual QA pending.
13. [ ] Align editor availability with effective renderer capabilities and test transfers.
    **In progress:** shared capability gates and state fixes implemented; editor/launcher regression execution pending.
14. [ ] Profile release scroll, memory and battery on comparable hardware; optimize.
    **In progress:** bounded preview work, stale-preview fixes and sampled photo decoding; benchmark execution pending.
15. [ ] Verify Android 11–17 and representative OEM launchers and widget lifecycle.
    **In progress:** hardened size parsing, restore/pin/publish fallbacks and device matrix; no new device execution.
16. [ ] Complete accessibility, privacy, security and regression validation.
    **In progress:** static source guardrails, safer storage/media/intent handling and semantics; manual accessibility/security regression pending.
17. [ ] Verify release artifacts, current Play requirements and internal test readiness.
    **In progress:** policy review, listing draft, release gate checklist and CI passed (19 JVM tests, debug/release lint 0 errors, APK/AAB built); device gates and Play upload pending.

No phase may be called complete until its acceptance criteria have evidence.
See PROGRESS.md for the current checkpoint.

## Aqua Studio redesign (Phases 18–24)

Source checkpoints only; approval requires actual visual/device evidence.

18. [ ] Design system: distinctive type, colors, shapes; implemented.
19. [ ] Editorial Home/Explore/navigation/library/settings: implemented; UX QA pending.
20. [ ] 60–80 original faces: 64 catalog entries with 24 new original artwork and layout definitions.
21. [ ] Editor: larger preview, size readout, color stories and bottom controls; device QA pending.
22. [ ] Motion and haptics: bounded UI animations and system-respecting feedback; device QA pending.
23. [ ] Visual QA: expanded actual-host sheet test plus catalog regression; screenshots pending.
24. [x] CI builds APK/AAB and runs lint and JVM tests. Keep GitHub Actions emulator-free.

25. [x] Add four glass and four soft digital faces for 72 total.
26. [x] Put the digital collections first and add glass intensity in Style.
27. [ ] Run digital sheet and visual checks separately on Android hardware. The new app builds successfully.

## Phases 28–29 | Numeral styles
- Implemented four new presets, independent typography controls and a live foreground desk display.
- Open for device QA on Android 11–17, including launcher spans and accessibility. Keep release blocked.

## Expansion 31–45
31. Independent, version-compatible widget modules.
32. Offline Vietnamese lunar and solar calculations, UTC+7.
33. Day, week, month, date jump and private notes.
34. Opt-in weather, provider interface, city selection and cache.
35. Hour and day detail and chart interactions.
36. Weather surfaces and theme selection.
37. Weather glyphs shared by widgets and screens.
38. Weather widget collection.
39. Calendar collection and month navigation.
40. Combined smart panels, retaining live TextClock.
41. Modular editing and layout constraints.
42. Navigation, discovery and home integration.
43. Scheduling, cache freshness and lifecycle.
44. Regression, design proofs and host checks.
45. Release review, documentation and artifacts.
A checkpoint records implementation progress. Device acceptance and commercial clearance remain separate.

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

- Phase 45 — Review release gates, daylight arc, weather surfaces and eleven responsive size choices. Phase 44 passed 32 JVM tests. Follow-up build required. Beta pending hardware and live provider verification.
