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
Phase 24: CI build and optional API 30 KVM host rendering configured.
Next: inspect latest GitHub Actions run, fix errors, download actual visual
artifacts and inspect. If no KVM, run on a real Android host. Record results
in TEST_REPORT.md; keep all visual/device gates open until verified. See git log for exact
commits. This document is updated after checkpoints.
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
Next: showcase digital faces first, expose depth, run fresh CI and inspect artifacts.

## Phase 26 — Digital-first discovery and editor
Home and Explore surface the new designs first. The Style tab offers glass
intensity and a warm/cool sample wallpaper in Clear mode. Preview wallpaper
is never included in the widget. Next: verify the 72-face catalog and CI.

## Phase 27 — CI
The visual job runs separately from release checks. Download digital.png
and home.png from aqua-visual, inspect actual Android 11 host results.
No production signing or merging. See git log for latest commits.
