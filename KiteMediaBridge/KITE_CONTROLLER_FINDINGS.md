# Kite Bluetooth Media Controller — Findings & Initial Control Specification

**Status:** Findings recorded; implementation not yet started  
**Branch:** `prototype/kite-media-bridge`  
**Purpose:** Preserve the controller testing results and the agreed screenless Kite interaction model.

## 1. Hardware tested

Reference device: **Satechi Media Button Keyboard**

Observed Android input identifiers:

| Control | Android key code | Scan code |
|---|---:|---:|
| Volume up | 24 (`KEYCODE_VOLUME_UP`) | 115 |
| Volume down | 25 (`KEYCODE_VOLUME_DOWN`) | 114 |
| Previous / REV | 88 (`KEYCODE_MEDIA_PREVIOUS`) | 165 |
| Next / FF | 87 (`KEYCODE_MEDIA_NEXT`) | 163 |
| Play / Pause | 85 (`KEYCODE_MEDIA_PLAY_PAUSE`) | 164 |

The Satechi events in the supplied test identify the device as `Satechi Media Button Keyboard`, device ID 7, descriptor `9c9b941e81f790fc3253ce2f650580a7ab653c1e`.

## 2. Latest locked-phone test — what the JSON actually shows

The user reports that this test was performed with the phone locked. The JSON's `captureLayer: foreground` field is the logger's capture-route label; it is **not** a phone lock-state field and cannot independently prove whether the screen was locked.

The latest export contains:

- **Volume up:** one down/up press followed by repeat events (repeatCount 1–16), consistent with a held press. Repeats begin about 400 ms after the initial down event.
- **Volume down:** multiple separate down/up pairs, with press-start intervals mostly around 130–200 ms. This is a rapid series of taps.
- **Previous / REV:** one down/up pair only.
- **Next / FF:** one down/up pair only.
- **Play / Pause:** one short down/up pair, followed about 1.04 seconds later by a new down event with repeat events and an up event. The second press is a hold, not a demonstrated double-click.

**Important test conclusion:** This export does not conclusively demonstrate a double-click on Play, Previous or Next. The Play sequence is a short single press followed by a long press. A future test should capture two distinct down/up pairs of the same key within the intended double-click interval.

## 3. Initial Kite control specification

### Normal playing mode

| Input | Intended action |
|---|---|
| Play — single press | Repeat green yardages (front / middle / back) |
| Play — double press | Enter score-entry mode |
| Play — long press | Enter hole-selection mode |
| REV / Previous | Cycle through bunkers to the **left of the player's current intended line of play** |
| FF / Next | Cycle through bunkers to the **right of the player's current intended line of play** |

Bunker left/right is not a fixed geographical left/right of the hole. It must be calculated relative to the player's current intended line/aim point towards the green. Changing the aim angle can therefore change whether a particular bunker is classified as left or right.

Bunker audio should include both distances:
- Near edge / reach distance
- Far edge / carry distance

Example: “Left bunker: reach 145, carry 165.”

REV and FF should cycle through the bunkers on their respective side, ordered by distance along the line of play. Behaviour when there are no more bunkers should be a clear spoken response or a predictable wrap-around.

### Score-entry mode

- Enter with a Play double-click.
- Initialise the score to the hole's par.
- REV decreases the selected score by one.
- FF increases the selected score by one.
- Announce the selected score after each change.
- Double-click Play again to save and return to normal playing mode.
- Do not save until explicitly confirmed; provide a safe cancel/timeout behaviour.

Example on a par 4: default 4; REV once selects 3; FF once selects 5.

### Hole-selection mode

- Enter with a long Play press.
- Announce the currently selected hole.
- FF selects the next hole; REV selects the previous hole.
- Long Play confirms the selection and returns to normal playing mode.
- Consider a short inactivity timeout and wrap-around between holes 1 and 18.

## 4. Gesture recognition requirements

The Android event stream provides down/up actions, event timestamps and repeatCount. Recognition should:

- Distinguish a short press, double-click and long press.
- Ignore Android key-repeat events when counting clicks.
- Delay firing a single-click action until the double-click window expires, so the first click of a double-click does not also trigger the single action.
- Use per-key gesture state.
- Avoid treating a held key's repeat events as additional clicks.
- Keep score-entry and hole-selection modes distinct from normal playing mode.
- Work with the phone locked; validate actual action execution with the screen off, not just event logging.

Initial tuning values to test (not yet validated):
- Double-click interval: approximately 700 ms between completed presses.
- Long press: approximately 600 ms.
- The test log's repeat events begin at about 400 ms for the held Satechi buttons, so use down/up duration as well as repeatCount where possible.

## 5. Compatibility direction

The goal is to interpret standard media-key events rather than bind Kite to one physical controller. Potential devices include Bluetooth media remotes and headphones, provided Android exposes their buttons as compatible key events.

Compatibility is not guaranteed: some devices use proprietary controls, and Android may handle volume keys at the system level. Use the Satechi as the reference device, then test other remotes and headphones individually.

## 6. Next implementation steps

1. Implement a reusable gesture recogniser for the observed media keys.
2. Add a small state machine for normal play, score entry and hole selection.
3. Route recognised actions to Kite's yardage, bunker, hole and scoring functions.
4. Connect bunker selection to the player's current aim line and report reach/carry.
5. Test with screen locked, then repeat on other Bluetooth media devices.
6. Keep this prototype isolated from the main UiDo/Kite app until the behaviour is reliable.

**Scope note:** This document records the agreed interaction design and test findings. It does not claim that these actions have been implemented in the APK.
