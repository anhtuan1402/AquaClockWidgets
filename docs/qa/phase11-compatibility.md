# Phase 11 — clock compatibility inventory

Source inspection of the main snapshot at f0a664acb5aa8345cb0572ea4d691bf6b266bf2e. This is not a device test. All 40 designs keep host-driven time; no custom ticking worker or static rendered time is introduced. The previous API 30/37 host checks predate this checkpoint.

| Stable ID | Collection | Launcher time | Special limitation |
| --- | --- | --- | --- |
| tidal | Modern | TextClock | Native typography and static artwork. |
| capsule | Modern | TextClock (split) | Native typography and static artwork. |
| poster | Modern | TextClock (split) | Native typography and static artwork. |
| drift | Modern | TextClock (split) | Live system digits with optional dot overlay; dot matrix font is desk-only. |
| column | Modern | TextClock (split) | Native typography and static artwork. |
| lagoon | Modern | TextClock (split) | Native typography and static artwork. |
| mosaic | Modern | TextClock (split) | Native typography and static artwork. |
| folio | Modern | TextClock | Native typography and static artwork. |
| meridian | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| rail | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| bridge | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| register | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| compass | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| reef | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| rally | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| sector | Instrument | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| studio | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| heirloom | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| quiet | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| isles | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| orbit | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| fan | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| square | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| aperture | Classic | AnalogClock | API 30 fixed hand resources and device zone; API 31+ configurable hands and zone. |
| lcd | Electronic | TextClock (split) | Live system monospace; original LCD font is desk-only. |
| console | Electronic | TextClock (split) | Native typography and static artwork. |
| flap | Electronic | TextClock (split) | Native typography and static artwork. |
| filament | Electronic | TextClock (split) | Live thin system digits; original filament font is desk-only. |
| halo | Electronic | TextClock (split) | Live glow style; original outlined font is desk-only. |
| segments | Electronic | TextClock | Live system monospace with optional static segmented texture; actual segments are desk-only. |
| arcade | Electronic | TextClock (split) | Live system digits with optional pixel overlay; pixel font is desk-only. |
| bits | Electronic | TextClock (split) | Live digits with scan lines; binary font is desk-only. |
| glass | Graphic | TextClock | Native typography and static artwork. |
| ribbon | Graphic | TextClock (split) | Native typography and static artwork. |
| spine | Graphic | TextClock (split) | Native typography and static artwork. |
| inverse | Graphic | TextClock (split) | Native typography and static artwork. |
| words | Graphic | TextClock (split) | Live numeric fields with localized hour/minute labels; compact layout uses live HH:mm. Full words are desk-only. |
| facet | Graphic | TextClock (split) | Native typography and static artwork. |
| steps | Graphic | TextClock (split) | Native typography and static artwork. |
| pulse | Graphic | TextClock (split) | Live digits plus rotating native minute marker (device zone only on API 30); desk-only minute progress glyph. |

## Pending acceptance

- Run the full 40 × 7 host inflation/reapplication matrix for every available API.
- Inspect screenshots at representative launcher sizes, both locales and all themes. Compare actual launcher with editor preview.
- Verify special-design fallbacks, portrait date row, compact word clock, seconds thresholds and analog hands on real hosts.
- RemoteViews supports framework clock views, not arbitrary custom views. Preserve accurate time and explicitly label desk-only effects instead of introducing background ticking (Android documentation: https://developer.android.com/reference/android/widget/RemoteViews and https://developer.android.com/develop/ui/views/appwidgets/advanced).
