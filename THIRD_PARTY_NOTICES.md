# Third-party notices

## Design provenance

The launcher mark, picker art, dial drawings, hands, markers, digital layouts
and display glyphs were drawn programmatically for Aqua Clock Widgets. The
font sources are in [tools/make_fonts.py](tools/make_fonts.py). No extracted
device resources, brand logos, watch-face images or proprietary font binaries
are used. Android provides the standard sans, serif and monospace families at
runtime. User-selected photos are not included in the distribution.

## Software

The [Apache License 2.0 text](app/src/main/res/raw/apache_license.txt) is
bundled and accessible in Settings. The following upstream projects include
Apache-2.0 licensed code. Their respective authors retain copyright.

| Project | Purpose and origin |
| --- | --- |
| AndroidX and Jetpack Compose | [Android Open Source Project](https://android.googlesource.com/platform/frameworks/support/), including Activity, AppCompat, Core, Compose UI and Foundation, Material 3, Lifecycle, DataStore and supporting libraries |
| Kotlin | [JetBrains Kotlin](https://github.com/JetBrains/kotlin), standard library and compiler support |
| Kotlin coroutines and serialization | [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) and [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization), JetBrains and contributors |
| JVM annotations | [JetBrains annotations](https://github.com/JetBrains/java-annotations) and [JSpecify](https://github.com/jspecify/jspecify) |
| Okio | [Square and contributors](https://github.com/square/okio), transitive storage support |
| ListenableFuture | [Google Guava](https://github.com/google/guava), transitive concurrency interface |

For resolved versions run `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath`.
Direct versions are in [the catalog](gradle/libs.versions.toml).

Build and test tools are separate from the runtime. Gradle and Android Gradle
Plugin use Apache-2.0 licensing. AndroidX Test is from AndroidX. JUnit 4.13.2
uses [EPL-1.0](https://github.com/junit-team/junit4/blob/main/LICENSE-junit.txt).
[fontTools](https://github.com/fonttools/fonttools) is MIT licensed and used
only to build the original typefaces. [ktfmt](https://github.com/facebook/ktfmt)
is an Apache-2.0 development formatter. Emulator screenshots in docs/qa are
verification evidence and are not packaged as product artwork.

Phase 25 artwork and digital layouts are original Aqua geometry and system type. No OEM images or fonts were imported.

The 0–9 centerlines in StandClock.kt are original project artwork. The launcher
uses Android system typefaces. No OEM font files or wallpaper assets were added.

Vietnamese calendar tables are generated locally from original Python calculations using Meeus, Astronomical Algorithms (solar longitude and lunar phases), and NASA polynomial estimates of Delta T. No third-party calendar table, code or artwork is bundled. The UTC+7 convention is extended proleptically. Official historical calendars and predictions near civil midnight can differ. Solar terms are approximate civil dates.

Optional weather development service: [Open-Meteo](https://open-meteo.com/), adapted under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Air forecasts via CAMS ENSEMBLE and CAMS Global. City search via GeoNames. This build uses the non-commercial endpoints. Read [provider terms](https://open-meteo.com/en/terms) before deployment. Commercial distribution is blocked until an appropriate service agreement and deployment configuration are in place. MET Norway was evaluated as an alternative, requiring identification, attribution, conditional refresh and separate air quality coverage. No production credentials are bundled.
