# Phase 15 — compatibility matrix and device checklist

No new device execution has occurred on the production-hardening branch.
Historical API 30/37 Launcher3 evidence is in TEST_REPORT.md and does not
establish this checkpoint's behavior.

| OS | API | Historical baseline | Current branch |
| --- | ---: | --- | --- |
| Android 11 | 30 | Launcher3 emulator | NOT TESTED |
| Android 12 | 31 | None | NOT TESTED |
| Android 12L | 32 | None | NOT TESTED |
| Android 13 | 33 | None | NOT TESTED |
| Android 14 | 34 | None | NOT TESTED |
| Android 15 | 35 | None | NOT TESTED |
| Android 16 | 36 | None | NOT TESTED |
| Android 17 | 37 | Launcher3 emulator | NOT TESTED |

| Launcher | Required coverage |
| --- | --- |
| AOSP Launcher3 | API-specific pin, picker, resize, and lifecycle |
| Pixel Launcher | Physical/compatible device |
| Samsung One UI Home | Physical Samsung test |
| Xiaomi HyperOS | Physical Xiaomi test |
| OPPO ColorOS | Physical OPPO test |
| Third-party launcher | At least one identified version |

All OEM rows remain NOT TESTED. Record device model, exact OS build, launcher
version, widget sizes, build commit and signing type.

## Checklist for each available combination

- [ ] Place via picker and direct pin when supported; cancel a pin and retry.
- [ ] Add two analog and digital instances; edit only one and check the other.
- [ ] Resize minimum, wide, square and maximum supported sizes. Inspect clipping.
- [ ] Confirm seconds/AM-PM visibility and exact time zone at available sizes.
- [ ] Check 12/24-hour format, midnight/date change, locale and DST transitions.
- [ ] Kill the app process using `adb shell am kill com.aqua.clockwidgets` while
      launcher is visible. Confirm no app PID and observe multiple minute changes.
      Test force-stop separately and record Android-imposed limitations.
- [ ] Recreate launcher, reboot, rotate; observe time and per-instance configs.
- [ ] Install a test-signed upgrade over the same signing key without uninstall.
- [ ] Remove one widget and confirm siblings remain. Inspect stale IDs/cleanup.
- [ ] Restore portable backup as presets; test system backup/restore ID remapping
      on disposable devices. Do not wipe a user's actual device.
- [ ] Idle overnight and compare displayed time with the device clock.
- [ ] Save screenshots and relevant dumpsys appwidget output; redact private data.

Run JVM, lint, host and storage tests first. Use disposable emulators with
instrumentation to avoid destroying live launcher configurations. Host inflation
is not a physical launcher test.
