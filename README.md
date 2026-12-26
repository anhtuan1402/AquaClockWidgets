# Aqua Clock Widgets

> Beta on production-hardening. [New widget catalog](docs/panels.md) · [Test evidence](TEST_REPORT.md) · [Resume development](HANDOFF.md).
> Weather uses a non-commercial endpoint. Do not publish this build.

An offline-first clock, calendar and optional weather studio for Android 11 through 17. The app uses
Kotlin, Compose, Material 3 and framework AppWidgets. Package
`com.aqua.clockwidgets`, version 1.0.0 (1).

[Original 40-face QA sheet (historical)](docs/qa/sheet-en.png) · [See installed widgets](docs/qa/release3.png) · [Technical decisions](ARCHITECTURE.md) · [Verification](TEST_REPORT.md)

<p>
  <img src="docs/qa/release-home.png" width="235" alt="English home screen in light mode">
  <img src="docs/qa/home-vi.png" width="235" alt="Vietnamese home screen in dark mode">
  <img src="docs/qa/release3.png" width="235" alt="Three independent clocks on Android 17">
</p>

## Weather and lunar calendar

- Open **Weather**, read the optional service disclosure and enable it. Search
  for a city or use one-time approximate location. Pick a result. Tap an hour
  or day for details. Swipe through 24/48/72 hours or choose 7/10/14 days.
  Coverage depends on available data. Near DST, hourly instants follow the
  named zone. Daily aggregates retain the provider time boundaries.
- Open **Calendar** for Vietnamese UTC+7 dates, Can Chi, solar terms and
  reminders. **Go to date** accepts Gregorian or lunar YYYY-MM-DD. Traditional
  festivals are informational. This is not an official day-off calendar.
- Open **Explore → Smart panels**. Choose Vietnam today for time, dual dates,
  weather and upcoming hours. Use a tall size. Pick **Widget sections** for
  ordering and local overrides. On legacy digital clocks use **Details →
  Combine with other information**. Remove the combination to restore old
  placement. A wide month panel supports previous, today and next controls.
- The clock time can use a custom zone. The calendar follows Vietnam and
  weather follows the selected place. Network timing is subject to Android
  scheduling. Use the timestamp to judge freshness. See [privacy](PRIVACY_POLICY.md).

## Use the app

1. Choose a featured clock or open Explore. Search by design or collection,
   filter by recommended size, or tap the heart to favorite a design.
2. Open a design. Pick a preview size and swipe the tabs to reach Style,
   Background, Layout, Details and On tap. The overflow menu has reset,
   shuffle, change design and JSON transfer. Time and date use the same native
   views as the installed clock.
3. Save a preset for reuse or tap **Add widget** and confirm in the launcher.
   If direct pinning is unavailable, long press the home screen, choose
   Widgets, then Aqua Clock Widgets. The picker flow lets you select a design
   or a saved preset. Launcher sizes vary.
4. My widgets separates installed clocks and saved designs. Tap an installed
   clock to edit just that instance. Remove it from the launcher. Deleting a
   preset leaves installed copies intact.
5. Settings contains language, appearance, defaults and JSON backup. Restore
   asks before replacing settings, favorites and presets. Installed copies
   in an export become presets. Imports never bind external launcher IDs.

## Clock behavior

- The host keeps time. No minute alarm, background service, internet or
  ongoing notification is needed. A launcher that suspends invisible views
  can defer redraws until the widget is visible again.
- On Android 11, analog designs use the device zone and fixed-color resource
  hands. Android 12+ adds independent analog zones, hand colors, thickness,
  remote text alignment and wallpaper colors. Digital zones work on both paths.
- Seconds are limited to sufficiently wide, supported digital layouts.
  Extra text hides first on small widgets. Size filters indicate recommended
  sizes for reading the intended design. Cell counts are approximate.
- Android restricts app fonts in launcher processes. The gallery shows the
  installable versions. Spellbound uses numeric hours and minutes with
  localized unit labels at suitable sizes and live numeric time in compact
  cells. Bitstream uses live digits and a scan-line texture.
  On Minute ring a native rotating dot tracks the minute. Its ring is omitted
  for non-device zones on Android 11. Some textures need solid backgrounds
  and sufficient space.
- Open **Style → Desk clock** on supported designs for the original display
  typefaces, including English and Vietnamese words, seven segments and
  binary-coded decimal. These variants run in the foreground. Read each
  binary column from top to bottom with weights 8, 4, 2, 1 and add the
  filled dots. The foreground version of Minute ring emphasizes one dot per
  elapsed minute.
- Battery is a timestamped snapshot. Select Refresh as the tap action to
  update it on demand. The timestamp uses the device time zone.
- Time labels and weekday names are formatted by the host. Its locale and
  installed fonts can differ from the in-app preview. Photos stay private
  and are excluded from exported JSON. Reselect a background after transfer.
  A photo that is missing falls back to the configured solid color.

## Build and test

Use JDK 25 for the included Gradle 9.6.0 wrapper. Install Android platform
37.2, Build Tools 36.0.0 and platform-tools. Point local.properties at the SDK
or set ANDROID_HOME. No machine paths are needed in tracked build files.
The app targets API 37, with API 30 as its minimum. Java bytecode targets 17.
The first build needs access to the Gradle, Google and Maven Central repositories.
Run `python tools/check_source_contracts.py` for source-only checks.
See the hardening CI workflow in `.github/workflows/hardening-ci.yml` for builds,
JVM tests, lint and unsigned artifact checksums; check actual GitHub Actions
run results rather than assuming the workflow succeeded.

    .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    .\gradlew.bat :app:connectedDebugAndroidTest
    .\gradlew.bat :app:assembleRelease :app:bundleRelease :app:lintRelease

Use a disposable emulator for instrumentation. Android's connected test task
may uninstall the app and its local state. Tests create temporary media entries
and remove them. The original display fonts are committed. Regeneration is
optional and uses `python tools/make_fonts.py` with fontTools 4.69.1 installed.

| Build | Output |
| --- | --- |
| Debug APK for local testing | `app/build/outputs/apk/debug/app-debug.apk` |
| Unsigned Android App Bundle | `app/build/outputs/bundle/release/app-release.aab` |
| R8 mapping for the exact release build | `app/build/outputs/mapping/release/mapping.txt` |

## Before distribution

Review [known test gaps](TEST_REPORT.md) and [third-party notices](THIRD_PARTY_NOTICES.md).
Complete the publisher identity, contact and effective date in the
[privacy draft](PRIVACY_POLICY.md). Publish it at a public URL, align in-app
disclosures, and review the [Play user data requirements](https://support.google.com/googleplay/android-developer/answer/10144311).
Use Android Studio's **Generate Signed Bundle / APK** workflow with the
owner's upload key. Keep credentials out of the project. See
[Android app signing](https://developer.android.com/studio/publish/app-signing).
Archive the mapping from the signed build. Verify the bundle in an internal
Play track before production rollout. Increment versionCode for subsequent uploads.


## Aqua Studio redesign (production-hardening)

140 source catalog entries across 18 collections. Seven new original collections and an editorial app interface are under verification. See [design direction](docs/design/aqua-studio.md), [redesign QA](docs/qa/studio-visual.md) and [account handoff](HANDOFF.md). Historical screenshots above do not represent the redesigned build.
