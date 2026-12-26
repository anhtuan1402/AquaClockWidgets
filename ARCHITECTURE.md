# Aqua Clock Widgets architecture

Implementation notes · 2026-12-26. Implementation status lives in ROADMAP.md.

## Platform and ownership

Keep one Android app module. Target Android 17 (API 37), which the installed
toolchain supports and which covers the [Google Play target requirement](https://support.google.com/googleplay/android-developer/answer/11926878).
Support Android 11 through 17. Use Kotlin with AGP built-in Kotlin, matching
Compose and Serialization plugins, stable Compose BOM and Material 3. Verify
dependency resolution and R8 together. Keep versions in the catalog.

| Area | Responsibility |
| --- | --- |
| Model | Versioned serializable config, presets, settings, instance records, validation and migrations |
| Catalog | Stable template keys, localized labels, visual specifications, size ranges and supported controls |
| Time and layout | Zone validation, system or forced format, locale patterns and pure dimension calculations |
| Rendering | Common layout plan, Canvas layers, vector hands, clock view selection and RemoteViews construction |
| Storage | Singleton typed DataStore, atomic edits, managed photo files, backup codec and corruption recovery |
| Platform | AppWidgetProvider, configuration, lifecycle events, pending pin requests, tap routing and publication |
| UI | Compose screens, observable state, editor history, preview hosting and system pickers |

Use a small application-owned graph and constructor injection. Small collections
and atomic updates fit DataStore. Reconsider Room if query or write workloads
grow. Direct RemoteViews gives access to the clock views and resource variants
needed here. [Glance also compiles to RemoteViews](https://developer.android.com/develop/ui/compose/glance/create-app-widget)
and would add a second rendering path.

## Clock accuracy contract

[RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews)
allows both framework clocks. The launcher hosts them. Compose runs only in
the app. The provider publishes structure, styles, patterns and static layers.
The host advances time even after the app process exits. Use the same
RemoteViews in a local preview host inside Compose. Rebuild only on meaningful
size, configuration or data changes. Never schedule minute or second work.
Set updatePeriodMillis to zero. The [platform minimum](https://developer.android.com/develop/ui/views/appwidgets/advanced)
for periodic provider updates is 30 minutes.

| Family | Live mechanism | Constraint |
| --- | --- | --- |
| Digital, date, weekday, AM/PM | One or more [TextClock](https://developer.android.com/reference/android/widget/TextClock) views with both format patterns and the same zone | Use system choice or set both patterns to the forced format. Offer seconds only on spacious tested digital layouts. |
| Analog, API 30 | XML AnalogClock with original resource hands and a transparent dial over matching static artwork | Device zone only. Limit hand controls to supplied variants. No frozen custom-zone hands. |
| Analog, API 31+ | [AnalogClock](https://developer.android.com/reference/android/widget/AnalogClock) with remote dial, hour and minute Icon setters and optional zone | Deprecation has an explicit RemoteViews exception. Keep seconds off. Size dial and hands in one coordinate space. |
| Hybrid | Analog plus TextClock for live date or secondary numeric display | Apply a consistent zone. Hide auxiliary details first when space is tight. |
| Battery | Optional timestamped last reading from the system at publication or explicit refresh | Label freshness visibly. Never suggest continuous telemetry. |

The [early TextClock source](https://android.googlesource.com/platform/frameworks/base/+/android-8.0.0_r1/core/java/android/widget/TextClock.java)
confirms the remote setters. The [early AnalogClock source](https://android.googlesource.com/platform/frameworks/base/+/android-8.0.0_r1/core/java/android/widget/AnalogClock.java)
confirms the XML resources. The local API 35 framework source and API 37 public
stubs confirm modern hand and zone methods. See TEST_REPORT.md for the API 30 and 37 host tests.
Use XML font variants or supported text styling only. Keep a legible native
clock fallback when a host rejects a complex layout. Unsupported live effects
must never be approximated with stale images or misleading gauges.

## Design system and collection plan

Use a restrained aqua accent on ink and porcelain surfaces, a separate AMOLED
surface, optional wallpaper colors on Android 12+, generous spacing and
typographic hierarchy. Give previews most of the space. Use a bottom bar on
phones, adaptive navigation on wide screens, and a persistent preview above
or beside grouped editor controls. Respect system font scaling in the app.
Clock art scales to its bounds. Use system families and original numeric
glyphs where needed. Test color contrast and translated labels.

The collection has 24 digital and 16 analog faces. The registry in Models.kt
maps each stable ID to localized resources, a collection and supported options.

| Group | Eight design directions |
| --- | --- |
| Contemporary | Hairline inline, pill stack, oversized split numerals, dot grid, narrow meridian, fluid lobes, offset tiles, balanced calendar |
| Instrument | Faceted indices, railway track, open bridge, concentric register, compass dial, dive bezel, racing sectors, radial stencil |
| Atelier | Geometric quarters, vintage Roman, single baton pair, floating hour islands, orbit track, sector fan, square dial, paired arcs |
| Electronic | LCD strip, rugged console, split flap, filament tubes, neon outline, cut numerals, pixel grid, scan lines |
| Graphic | Frosted pane, gradient ribbon, vertical type, monochrome inverse, unit labels, geometric mosaic, stepped timeline, minute progress ring |

A real API 37 pin showed that a launcher can ignore the app's font files.
The framework creates a restricted context and TextView checks it before
loading font resources. See [RemoteViews in AOSP](https://android.googlesource.com/platform/frameworks/base/+/android-15.0.0_r1/core/java/android/widget/RemoteViews.java)
and [TextView in AOSP](https://android.googlesource.com/platform/frameworks/base/+/android-15.0.0_r1/core/java/android/widget/TextView.java).
Every installable design uses framework fonts. The same configuration drives
both the gallery and launcher, including clipped dot and scan-line overlays
for solid backgrounds, two labeled time rows on Spellbound and a native
minute marker on Minute ring. The latter omits the ring on Android 11 when
a non-device time zone is selected. This prevents incorrect fractional-hour
offsets. No launcher font loading workaround is attempted.

For nine designs the editor offers a separate in-app desk clock with original
font resources. Two-digit OpenType ccmp substitutions support English and
Vietnamese words and a minute progress display. The BCD font uses a glyph
per decimal digit. These displays are explicitly labeled for foreground use.

The editor renders the selected bounds and scales the complete host view for
preview. Other previews use the available dimensions. An AppWidgetHostView
uses a bounded executor for inflation. Each published variant budgets pixels
against display dimensions and the number of variants. Dial artwork sits
under the transparent framework dial. An 8 MiB LRU holds immutable artwork
layers. The same artwork can be reused between zones or time formats.
The 512 dp dial and resource hand dimensions are intentional because the
framework scales the analog drawable down only. The API 31+ hand bitmap
density maps the same pivot and extents to that coordinate system.

## Responsive publication and lifecycle

- Use [launcher-reported sizes](https://developer.android.com/develop/ui/views/appwidgets/layouts)
  in dp on API 31+, with bounded size variants. Fall back to min/max bounds
  and portrait/landscape RemoteViews for incomplete options or earlier devices.
  Exercise 1×1, 2×1, 2×2, 3×2, 4×1, 4×2, 4×4 and arbitrary resize dimensions.
  Constrain long labels, use worst-case clock widths and protect the main time.
- Cache immutable static layers by resolved geometry and visual inputs. Decode
  sampled images off the UI thread. Budget all unique bitmaps and bitmap Icons
  across size variants together. [Android 17 enforces a per-instance limit](https://developer.android.com/about/versions/17/behavior-changes-17)
  based on six bytes per display pixel. Leave headroom, downsample, send full
  updates and retry with a zero-image live clock if publication fails.
- A [configuration activity](https://developer.android.com/develop/ui/views/appwidgets/configuration)
  starts canceled, validates ownership, then persists and publishes before
  returning the widget ID. Support reconfiguration. For [direct pinning](https://developer.android.com/reference/android/appwidget/AppWidgetManager#requestPinAppWidget(android.content.ComponentName,%20android.os.Bundle,%20android.app.PendingIntent)),
  use a unique pending configuration token. The launcher supplies the new ID
  to an explicit one-shot callback. Check the provider and consume the token
  once. Expire abandoned requests. Offer picker instructions on unsupported hosts.
- Use [immutable explicit intents](https://developer.android.com/privacy-and-security/risks/pending-intent)
  per widget for taps. Allow mutability only for the explicit pin callback
  that needs a system-filled ID. Restrict exported components and tap choices.
- Handle updates, options, deletion and [restored IDs](https://developer.android.com/reference/android/appwidget/AppWidgetProvider#onRestored(android.content.Context,%20int%5B%5D,%20int%5B%5D))
  in serialized storage operations. Reconcile after boot and package replacement.
  Framework clocks observe time and format changes. Refresh cached locale,
  palette and zone-dependent decoration on relevant events. Keep broadcasts short.

## Persistence, privacy and recovery

Keep saved presets and installed snapshots independent. Editing a preset never
silently alters installed widgets. Use schema versions and stable IDs, validate
ranges, zones, enums, record counts, byte lengths and image bounds before any
write. Reject unsupported future versions safely. Recover damaged local data
with a documented fallback. Use system document contracts for user-selected
JSON and the [Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker)
with its supported fallback. Copy normalized images into private storage under
generated names. Never trust paths or URIs in imports. Restore portable widget
copies as presets, never bind imported launcher IDs. Keep private media out of
implicit cloud backups. No account, analytics or broad storage access. Network use is limited to optional weather.

## Panel extension
Panel is optional in version 2 JSON. Its ordered modules and presentation preferences belong to one widget. The empty default preserves legacy display and byte layout. Shared provider data, user-entered notes and city details live separately from portable configs. Hosts must never do network IO while rendering. TextClock owns time and only static supporting information may be rasterized.

## Scheduling
Unique AndroidX WorkManager jobs coalesce eligible cities and require a
connected network. Manual mode stops the periodic requests. Fetching is
serialized, skips recent cache entries, and backs off after HTTP 429.
Local day changes use a separate offline, inexact job aligned to UTC+7.
Platform battery policy may delay either job. The app does not hold a
wake lock, request alarm privileges, or continuously track position.
The WorkManager library contributes its own scheduler manifest entries.
