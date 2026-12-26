# Aqua Clock Widgets engineering guide

Read ROADMAP.md for status and ARCHITECTURE.md for decisions. The agreed Android range is 11–17. Record verification and unresolved
risks as work proceeds. Keep existing user changes. Push only with explicit owner approval. Do not publish,
generate production signing keys or store secrets.

## Project conventions

- Native Android, namespace and application ID `com.aqua.clockwidgets`, min SDK 30,
  target SDK 37 and compile SDK 37.2. Use the included Gradle wrapper, Kotlin DSL, version catalog
  and stable compatible dependencies. Keep clock and lunar features offline. Weather is optional with minimal permissions. Keep GitHub Actions emulator-free.
- Organize the app module by responsibility. Keep time, layout and schema logic
  testable on the JVM. Pass dependencies explicitly. Keep Android-specific I/O
  outside the renderer. Use structured coroutines, Flow and lifecycle-aware collection.
- Localize UI, accessibility strings and validation messages together in English
  and Vietnamese. Check narrow screens, landscape, large text, day, night and
  AMOLED. Use 48 dp touch targets and meaningful TalkBack semantics.
- Keep template IDs stable and independent from localized names. Add original
  geometry and assets only. Record provenance in THIRD_PARTY_NOTICES.md. A palette
  change does not count as a new face. Share layout and capabilities with previews.
- The launcher advances time. No ticking services, recurring clock jobs, exact
  alarms, wake locks, clock polling or background exemption requests. Never bake
  the current time into a static widget image. Guard API-specific remote methods.
- Keep preset IDs separate from launcher IDs. Validate external data before
  atomic changes. Bound input bytes, image dimensions, caches and total widget
  image memory. Use app-private media and explicit PendingIntents.

## Verification

Use a current JDK to launch Gradle. On the inspected Windows host, JAVA_HOME
defaults to Java 11 and the wrapper can select a cached Java 25 daemon. Set
JAVA_HOME to JDK 25 for a consistent command line environment.

    .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    .\gradlew.bat :app:connectedDebugAndroidTest
    .\gradlew.bat :app:bundleRelease :app:lintRelease

Run focused checks each phase. Validate real home screen placement, advancing
time, resize, process loss and two independent instances on an available
launcher. Inspect screenshots. Report device/API, exact commands, results and
gaps in TEST_REPORT.md. Never label a simulated host test as a launcher test.
