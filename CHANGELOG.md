# Changelog

## 1.0.0 · Unreleased

- Introduces Aqua Clock Widgets for Android 11–17, with 16 analog and 24 digital designs.
- Adds live gallery and editor previews, favorites, per-instance configuration,
  reusable presets, launcher pinning, reconfiguration, resizing and restore handling.
- Adds an English and Vietnamese interface, system, light, dark and black themes,
  optional wallpaper colors and custom image backgrounds.
- Adds versioned DataStore records and document-based JSON transfer.
- Uses host clocks for timekeeping and timestamped readings for optional battery information.
- No production signing or publication has taken place.

## Hardening candidate · source checkpoints, not release-verified

- Share renderer and editor capability gates; improve compact Word Clock,
  caption bounds, text scaling and manual color availability on Android 11.
- Refine gallery cards, search/filter feedback and navigation state.
- Bound preview rendering, avoid stale preview reuse and sample background images.
- Validate launcher sizing/restored IDs, preserve fallback time formats and
  retry publication, isolate widget failure and clean rejected pins.
- Harden media/storage cancellation, selected control semantics and contrast
  guidance. Add static source checks, regression definitions and QA checklists.
- Add build/test workflow and release preparation documentation; no production
  key, signed release or device performance claims.
