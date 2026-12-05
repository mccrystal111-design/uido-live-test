# Kite APK Build & Test Log

This is the source of truth for Kite prototype APKs. Every build should receive a unique Build ID and record its source commit, APK checksum, changes, test device/controller, test conditions, results, and known issues. Never overwrite an earlier build record.

## Current working baseline

- **Build ID:** KITE-001
- **Build name:** GPS Yardage + BT1818 baseline
- **APK filename supplied:** `app-debug-2.apk`
- **App ID:** `com.uido.kiteremotetest`
- **App label:** Kite Remote Test
- **App version:** `0.3-course-engine`
- **Source repository:** `mccrystal111-design/uido-live-test`
- **Source commit:** `1ea273617008cb8ec6aa03686ecaf043599a38a4`
- **Development branch:** `prototype/kite-controller-from-yardage-base`
- **APK SHA-256:** `dce7302f0fd9828428f6efb95e55e3c12c30c14d270ca7100e71f831a6a259d6`
- **APK size:** 67,891 bytes
- **Build date recorded:** 2026-12-05
- **Status:** Baseline selected; preserve unchanged as the recovery point.

### Previously observed behaviour

- GPS yardages displayed and spoken through Android text-to-speech.
- Volume-down button triggered the yardage announcement while the app was open.
- Earlier outdoor test reported GPS accuracy settling around 3 metres and spoken yardages matching the display.
- The exact uploaded APK has been identified as the likely matching build. The source commit contains the yardage/TTS and remote-input implementation.

### Scope of next development

Create controller functionality from this baseline while preserving GPS, course/yardage calculations, hole detection and speech. Keep the diagnostic media-bridge branch separate. Do not describe new functionality as working until it has been built and tested on-device.

### Build record format

For every subsequent APK, add a new section with:
- Build ID and version
- APK filename and SHA-256
- Source branch and exact commit
- Build date and workflow/run link (if applicable)
- Changes since previous build
- Device and controller tested
- Test conditions (including screen locked/unlocked)
- Results: GPS, spoken yardages, button gestures, hole selection, bunkers and scoring as applicable
- Known issues and next test

---

## Build history

### KITE-001 — GPS Yardage + BT1818 baseline

Selected on 2026-12-05. This is the recovery baseline for controller development. No new controller features are claimed in this record.
