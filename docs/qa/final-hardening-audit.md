# Hardening branch audit — 2026-12-26

Baseline: main commit f0a664acb5aa8345cb0572ea4d691bf6b266bf2e.
Scope: source checkpoints 11–17 plus CI setup. This is a final audit of the
current work, not an independent physical-device certification.

| Area | Status | Evidence |
| --- | --- | --- |
| Native Android, Kotlin/Compose/M3/DataStore | PASS (source) | app/build.gradle.kts, gradle/libs.versions.toml, Store.kt |
| 40 original faces, 16 analog and 24 digital | PASS (source inventory), launcher fidelity PARTIAL | Models.kt, Renderer.kt, Artwork.kt, Dial.kt, phase11-compatibility.md |
| Exact word/binary/segment/pixel glyphs on launcher | PARTIAL | Native live digit fallbacks; full custom glyphs remain desk-only due to RemoteViews restrictions |
| Home/Explore/My Widgets/Settings | PARTIAL | Gallery.kt, LibraryScreen.kt, MainActivity.kt, Theme.kt; no new visual inspection |
| Advanced Editor | PARTIAL | Capabilities.kt, Editor.kt, CapabilitiesTest, EditorTest; actual controls/launcher parity require device verification |
| Clock advancement with app process absent | HISTORICAL PASS on main; new branch NOT TESTED | TEST_REPORT.md historical captures, native TextClock/AnalogClock retained |
| Independent widget configurations and restore | PARTIAL | Models.kt, Widgets.kt, LifecycleOptionsTest; new launcher proof pending |
| English/Vietnamese resource parity | PASS (static) | tools/check_source_contracts.py |
| Offline/minimal permissions/update interval | PASS (source manifest) | tools/check_source_contracts.py; merged release manifest still pending |
| Smooth scrolling, startup, memory and battery | NOT VERIFIED | phase14-performance.md; no comparable release-hardware samples |
| Android API 30–37 and OEM launchers | NOT VERIFIED on hardening branch | phase15-device-matrix.md |
| Accessibility and security | PARTIAL | phase16-review.md; TalkBack/runtime checks still required |
| Build, JVM tests and lint | PASS (CI) | 19 JVM tests passed; debug/release lint: 0 errors, 1 Gradle version warning each |
| Release artifacts and signing | PASS (CI build artifacts); production signing NOT DONE | APKs, AAB, mapping, checksums uploaded |
| Play policy, publisher disclosure, internal install | PARTIAL | phase17-release-checklist.md; owner actions needed |

## Reproducible evidence

- Git pushed after each source checkpoint to production-hardening, not main.
- Every source/build file retrieved from the original repository was checked
  against its Git blob hash; historical screenshots were left untouched.
- Local `git diff --check`, `python tools/check_source_contracts.py`, Python
  compilation of both QA scripts, benchmark `--help` and workflow YAML parse
  passed. No Android SDK or Gradle distribution is present in the local cloud
  workspace; the wrapper failed to download with Network is unreachable.
- CI run 1 static checks passed but SDK setup failed. A follow-up workflow
  locates or installs pinned official Android command-line tools and verifies
  archive SHA-256 before use.
- [CI run 51969741704](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704) passed in 6m 42s on commit 8b46b3e1be967db041c9ebf8412474a62369c7ef.
  JDK 25, compile SDK 37.2; 19 JVM tests passed (4 capabilities, 4 editor,
  7 engine, 4 validation), zero failed or skipped. Debug and release lint
  each reported 0 errors and 1 newer-Gradle-version warning. Debug and release
  APK, debug instrumentation APK, unsigned AAB and R8 output built.
  Build and QA artifacts uploaded; retained until 2027-01-09. The test APK
  was compiled, not executed.
- No fabricated screenshots, test results, performance measurements, production
  signing keys or Play publication.

## Required next actions

1. Review the CI artifacts and test reports; the build gate passed. Keep
   the branch separate from main until required device validation passes.
2. Run the new instrumentation suite on disposable API 30–37 hosts and real
   launcher builds. Confirm behavior, not just successful host inflation.
3. Verify Explore visuals (all themes, locales, large text, responsive UI and
   motion), manual TalkBack and custom editor behavior.
4. Perform measured physical release power/memory/frame/startup tests and
   signed upgrade/restore. Record exact device conditions.
5. Review privacy publisher details, dependencies/license obligations, merged
   permissions, final signed bundle, and Play internal install.
6. Reassess every phase against actual evidence. No production-ready claim now.
