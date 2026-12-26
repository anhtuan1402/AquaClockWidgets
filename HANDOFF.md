# Resume Aqua Clock Widgets from another account

Repository: https://github.com/anhtuan1402/AquaClockWidgets
Working branch: production-hardening. Never merge main without owner approval.

## Resume prompt
Read AGENTS.md, this file, ROADMAP.md, PROGRESS.md, TEST_REPORT.md and
docs/design/aqua-studio.md. Inspect the exact remote branch head and git status.
Continue implementation from the latest checkpoint, not from scratch.
Push a separate commit after each phase, preserving existing widget IDs,
DataStore schema and original assets; do not force-push. Verify each actual
test result; leave untested device gates open. Keep Android 11–17, EN/VI,
offline operation, no ticking services, no production signing or Play upload.
If CI fails, inspect logs and fix the actual error.

## Latest checkpoint
Phase 18: Aqua Studio design system and research direction implemented.
Phase 19: editorial home, larger gallery previews, library summary and navigation redesign implemented. No new device QA.
Phase 20: 64 faces (24 new, 12 analog + 12 digital), seven new collections, actual shared artwork/render code.
Phase 21: preview stage, size indicator, palette shortcuts, bottom editing panel.
Phase 22: bounded favorite/page-indicator animations and system-respecting tap haptics.
Phase 23: expanded labeled actual-host contact sheet test, 64-face validation, visual/device checklist.
Phase 24: CI build, unit tests, lint and artifact uploads. Per owner request,
keep all GitHub Actions workflows emulator-free. Run connected tests and
inspect actual launcher screenshots separately on an Android device.
Previous Phase 11–17 build passed (run 51969741704, 19 JVM tests).
That does not certify the redesigned branch. No new design device QA yet.

## Reproducible verification
JDK 25, Gradle wrapper 9.6.0, Android SDK 37.2, min SDK 30, target 37.
Run python tools/check_source_contracts.py; git diff --check;
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
:app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease
:app:lintRelease (on one command line). CI workflow hardening-ci.yml.
Run connectedDebugAndroidTest on Android hosts and inspect real launcher
screenshots; do not confuse compiled test APK with executed instrumentation.
Cloud local environment may lack SDK/network; use GitHub Actions.

Redesign CI first run: https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51971966749
20 JVM tests, one failed due to obsolete catalog-size assertions in
ValidationTest. Corrected to use Catalog.all.size; verify the subsequent run.

Verified redesign build (commit f1aef2f3a7e0d1d260ed10e1bf4d8c106ee85075):
CI run https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51972537606
Build and JVM/lint steps PASS: 20/20 tests, 0 lint errors, 2 warnings each
(Gradle version and unused "recent" string). APK/AAB/mapping/checksums:
https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51972537606/artifacts/17922350656
QA XML and lint reports:
https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51972537606/artifacts/17921538438
Artifacts expire 2027-01-09. The API 30 visual host job was still running
when these results were recorded; check latest run, download visual evidence
if produced, inspect sheets and record findings before claiming visual QA.

## Phase 25 — 8 additional live digital designs
72 total (44 digital, 28 analog). Liquid glass and Soft digits use native
TextClock. Photo refraction uses the selected image only. Clear overlays never
sample wallpaper. Depth has a validated default and is omitted at its default.
See the following checkpoints for discovery and CI.

## Phase 26 — Digital-first discovery and editor
Home and Explore surface the new designs first. The Style tab offers glass
intensity and a warm/cool sample wallpaper in Clear mode. Preview wallpaper
is never included in the widget.

## Phase 27 — Digital release checks
The build job for c81766689d7a90428d2bb9d81729432126162f44 succeeded.
https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51976266787/artifacts/17923343008
The separate visual job failed at AVD startup. CI now has a single job and
Gradle caching. Do not add emulator tests to GitHub Actions. DigitalSheetTest
can be run locally on a disposable Android device. The digital UI still needs
device review. No production signing or merging.
Run 51976266787 build job passed 22/22 JVM tests and both lint tasks.
The Android app sources did not change during subsequent CI-only edits.

Visual checkpoint from the last run before emulator removal:
https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51976909477/artifacts/17923597452
Home and the eight digital designs were inspected on API 30 in English.
DigitalSheetTest passed before cancellation of the full catalog test.
CI now runs a single build job. Keep device checks outside GitHub Actions.

## Phase 28 — change actual numerals
76 faces, 48 digital. Four new typography presets. Five non-default numeral
styles use native TextClock, system fonts, size and format spans. Echo uses
two live thin layers. Config defaults preserve legacy imports. No wallpaper
access or recurring work. Next: visual style chooser, foreground desk display,
and normal CI (no emulator). Keep main untouched.

## Phase 29 — numeral editor and desk
Home → Digit styles or open any digital face → Style. Select a sample, adjust
digit height, opacity, tracking and hour padding. The editor preview is
the live widget. Desk uses original paths for four styles (hours/minutes).
Clear widgets use a demo wallpaper in Desk. Print uses the system serif.
Do not promise exact outline, interlocking strokes or gradients on a
launcher. Check system font fallbacks, TextClock spans through RemoteViews,
the minute rollover, time zones, resizing, and large text on physical devices.
Do not enable GitHub emulator jobs. Check the latest CI before continuing.

## Phase 30 — switch in place
Tap the style name in Desk to cycle the four original numeral designs on
the same background. Return to the editor to apply or undo. Artwork is
cached independently of the digits. Updated spacing around 1 after
checking 17:25, 7:18, 13:23 and 9:10 as a vector proof. HostTest now
checks format spans and time zone after parcel transfer. Run this test
on Android hardware separately. The proof is not an Android screenshot.

## Phase 30 follow-up
Run 51980510256 passed all 24 JVM tests and built the unsigned release and
debug outputs. Lint flagged shader creation in onDraw and the density read.
Cache the glass shader and outline geometry and invalidate for density changes.
Debug build certificates can differ across runners. Back up from Settings
before uninstalling an older debug build. Photos are excluded from JSON.

## Latest verified Android source
cc9e443dec926a370508849bed7445480ab72dd0, CI 51981216947, 24/24 JVM
tests passed, lint clean except the Gradle update advisory. See TEST_REPORT.md.
This documentation checkpoint adds the offline bounds check. Continue on
production-hardening with device checks, in particular HostTest and visual
comparison of the same installed face under all six choices. The four custom
path styles are for Desk. The home screen uses live TextClock approximations.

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

## Continuing the 140-entry beta
Read docs/panels.md and docs/qa/phase45.md. Older instructions about
offline-only behavior apply to the clocks and calendar. Optional weather
uses Open-Meteo development endpoints. Keep networking behind opt-in.
Do not enable emulator jobs. No merging, store publishing or key generation.
Keep source and forecast fixtures separate. No live provider or physical
device test is certified. Check the last Android source run before resuming.

- Phase 45 — Review release gates, daylight arc, weather surfaces and eleven responsive size choices. Phase 44 passed 32 JVM tests. Follow-up build required. Beta pending hardware and live provider verification.
