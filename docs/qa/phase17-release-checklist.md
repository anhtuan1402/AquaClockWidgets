# Phase 17 — release readiness (draft)

Review date: 2026-12-26. Status: **NOT READY FOR PRODUCTION OR PLAY INTERNAL
TESTING** until the remaining device and signed-release gates pass. The CI build gate passed.

## Policy and technical gates

As of the review date, [Google Play's target API schedule](https://support.google.com/googleplay/android-developer/answer/11926878)
requires new ordinary phone apps and updates to target API 36 or higher.
Source targetSdk 37 exceeds that threshold; this does not establish acceptance
by Play or prove the final bundle's metadata. Android 17 QPR2 compile SDK 37.2
is documented at https://developer.android.com/blog/posts/android-17-qpr-2-is-live-in-aosp.
Do not change minSdk 30 or the target/compile SDK just to make a CI pass.

| Requirement | Status | Evidence / owner action |
| --- | --- | --- |
| Package and min SDK | PASS (source) | com.aqua.clockwidgets; min 30 in app/build.gradle.kts |
| Current target API floor | PASS (source) | target 37, above 36 at review date; confirm before submission |
| Source permissions/localization | PASS (static) | tools/check_source_contracts.py |
| Debug and R8 release builds | PASS (CI) | run 51969741704 |
| Automated JVM/lint/instrumentation | PARTIAL | 19 JVM tests passed; both lint reports 0 errors, 1 version warning; instrumentation compiled only |
| Debug APK / unsigned release APK / AAB / mapping / SHA-256 | PASS (CI generation) | [build outputs](https://github.com/anhtuan1402/AquaClockWidgets/actions/runs/51969741704/artifacts/17921215369) |
| Widget catalog/editor/lifecycle | PARTIAL | source fixes in phases 11–15; real launcher verification required |
| Release performance/power | NOT VERIFIED | use phase14-performance.md on hardware |
| Accessibility/security | PARTIAL | static review; TalkBack, dependency and merged manifest verification required |
| Licenses | PARTIAL | existing notices preserved; confirm actual resolved dependencies and fonts |
| Backup/restore upgrades | NOT VERIFIED | exercise signed upgrade and system restore on disposable devices |
| Privacy policy | PARTIAL | owner identity/contact/effective date + public URL missing |
| Data Safety form | NOT VERIFIED | owner must confirm actual signed app/dependencies and complete console disclosure |
| Store listing assets | PARTIAL | draft below; create screenshots from tested real device |
| Production signing | OWNER REQUIRED | owner upload key; never include a production key or secrets in repository |
| Play internal installation | NOT VERIFIED | owner uploads signed AAB to internal track and verifies installation |
| Production publication | BLOCKED | complete mandatory verification and owner approval first |

Google Play requires the privacy policy to be public and accessible and to
match the actual data handling. See
https://support.google.com/googleplay/android-developer/answer/9859455 and
https://support.google.com/googleplay/android-developer/answer/10787469.
For public/closed/open tracks the Data Safety form is required even if the
app collects no user data; an internal-only track is exempt from the form.
Source currently has no INTERNET permission. Do not pre-submit a definitive
"no data collected/shared" declaration until the final signed build, dependencies,
backup behavior and user-directed transfers are reviewed.

## Draft store listing (English)

**Title:** Aqua Clock Widgets

**Short description:** Customize your home screen with elegant, live clock widgets.

**Full description:** Make your home screen your own with Aqua Clock Widgets.
Explore 40 original analog and digital clock designs, save favorite faces,
and personalize colors, type, layouts and backgrounds. Add independent
widgets, preview your design, and save presets for later. The app offers
English and Vietnamese, light/dark/AMOLED appearance and portable JSON
configuration backups. Selected Android versions, launchers and widget sizes
may limit certain controls or visual effects. Specialized lettering in Desk
Clock mode is shown in the app. Battery readings are snapshots, not continuous
telemetry. The app is designed for offline use without an account.

## Bản nháp nội dung Google Play (Tiếng Việt)

**Tên:** Aqua Clock Widgets

**Mô tả ngắn:** Tùy chỉnh màn hình chính với các tiện ích đồng hồ đẹp mắt.

**Mô tả đầy đủ:** Cá nhân hóa màn hình chính với Aqua Clock Widgets. Khám phá
40 thiết kế đồng hồ kim và đồng hồ số nguyên bản, lưu mẫu yêu thích và tùy
chỉnh màu sắc, kiểu chữ, bố cục, hình nền. Tạo các tiện ích độc lập, xem trước
thiết kế và lưu mẫu để sử dụng lại. Ứng dụng có giao diện tiếng Việt và tiếng
Anh, chế độ sáng/tối/AMOLED và sao lưu cấu hình JSON. Một số hiệu ứng và tùy
chọn phụ thuộc phiên bản Android, trình khởi chạy và kích thước tiện ích.
Các kiểu chữ đặc biệt của Đồng hồ để bàn chỉ hiển thị trong ứng dụng. Mức pin
là giá trị tại lần cập nhật gần nhất. Ứng dụng được thiết kế hoạt động ngoại
tuyến và không yêu cầu tài khoản.

Draft claims must be checked against the signed build before publication.

## Asset checklist

- App icon and original brand art (existing assets; inspect resolution).
- Screenshots: Home, Explore, editor (digital and analog), My widgets,
  actual launcher with multiple clocks, and dark/light presentations.
- Capture separate EN/VI screenshots from verified release-like builds.
- Feature graphic: original Aqua artwork and representative clock faces;
  never reuse OEM/brand clock art. Confirm current Play asset dimensions.
- Don't present desk-only glyph effects as installed widgets; don't claim
  untested launcher support or battery percentages.
- Fill developer/publisher identity, contact, privacy policy URL and date.
- Complete Play Console app content, ads, target audience, content rating,
  app access and Data Safety declarations based on real behavior.

## Build and release

GitHub Actions workflow `.github/workflows/hardening-ci.yml` successfully
built the hardening branch using JDK 25 and SDK 37.2 and publish transient QA
artifacts. It does not run instrumented launcher tests, and its execution
status is verified in TEST_REPORT.md. If the runner lacks the SDK, do not
downgrade the project; install the required SDK on a capable machine.

The owner signs using their own upload key via Android Studio or a secure
local signing pipeline. Review https://developer.android.com/studio/publish/app-signing.
Archive the exact mapping/checksums, verify Play internal installation, and
increment versionCode as appropriate for a subsequent upload. Do not merge
untested code to main, create a production key, or submit to Play automatically.
