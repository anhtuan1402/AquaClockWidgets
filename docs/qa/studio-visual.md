# Aqua Studio visual/device gate

The redesigned catalog has 64 faces, 28 analog and 36 digital. SheetTest
now renders 8 columns with computed rows and localized per-face names. It
captures actual RemoteViews host-rendered artwork at 144x144, 296x105,
68x68 and 145x145 desk mode. HostTest exercises all 448 face/size cases via
Parcel/apply/reapply. These definitions do not establish successful execution.

On API 30 and 37 run:
- :app:connectedDebugAndroidTest (including SheetTest and HostTest)
- adb shell run-as com.aqua.clockwidgets ls cache
- adb exec-out run-as com.aqua.clockwidgets cat cache/sheet-144.png > sheet-144.png
  (also 68, 296, 145). Inspect every face for clipping, contrast and legibility.
- View Home, Explore, library, Settings and editor on phone and tablet;
  capture EN/VI with light/dark/AMOLED; check font scale 1.45 and rotation.
- Pin examples from all seven collections and existing IDs on real launchers;
  check minute rollover with app killed, resize, dynamic color and restore.
- Repeat comparable release scroll and idle power benchmarks.

Current state: source contracts pass; Android host/device execution and
visual approval pending. Do not substitute generated mockups for screenshots.
