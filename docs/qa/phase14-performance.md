# Phase 14 performance verification plan

Status: NOT VERIFIED on hardware. The historical 72.76% jank sample was a
debug/API 30 software emulator sample, not a release-device baseline.

## Scroll and memory

Use the same physical test device, OS, launcher, screen density, refresh
rate, thermal state and build configuration. Install test-signed R8 release
copies (do not create or use production signing credentials). Open Explore
with all filters cleared and the same locale/theme/font scale. Run:

```sh
python tools/benchmark_scroll.py --serial SERIAL --label baseline-release --out qa-baseline
python tools/benchmark_scroll.py --serial SERIAL --label candidate-release --out qa-candidate
```

The script resets gfxinfo before each of five runs, records raw gfxinfo and
meminfo and writes metadata with device and frame metrics. Verify visually that
the swipe sequence exercises the same content. Compare per-run distributions,
median jank and frame percentiles; missing metrics are null, not zero. Record
build commit, signing type, startup conditions and any differences separately.
Keep raw data locally unless explicitly approved for publication.

Use Android Studio profiler / Perfetto for attributable main-thread or renderer
work. Measure cold/warm/hot startup with consistent conditions and compare peak
PSS after a fixed scroll path and memory after repeatedly opening/closing the
editor. Test rapidly changing editor options and recycled gallery cells for
stale previews, cancellation, and failures. Do not infer improvement from the
source changes alone.

## Idle clock and power verification

Use physical hardware and the same device/charge state/network/screen settings.
Compare equivalent 8-hour idle periods with no installed clock, one analog and
one digital widget, then multiple widgets. Record battery percent and energy
estimates if the device exposes them; note ambient conditions and background
apps. Inspect `adb shell dumpsys batterystats com.aqua.clockwidgets`, relevant
job/alarm state and a Perfetto/Power Profiler trace where practical. Do not
reset system-wide statistics or change power settings without the device owner's
explicit consent. Observe home-screen accuracy immediately before and after idle.
Inspect minute rollover with app PID absent (not force-stop). Repeat with
seconds disabled and enabled where supported. Capture actual device evidence.

No numerical pass threshold is claimed before establishing a physical baseline.
