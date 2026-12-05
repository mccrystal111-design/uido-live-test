# Kite Controller Module

## Purpose

The controller is a reusable input module. It must not contain course data,
GPS calculations, bunker geometry, scoring persistence, or UI rendering.
Those belong to the host golf application.

## Module boundaries

1. Platform input adapter translates Android key events (or another platform's
   input events) into Button + DOWN/UP events.
2. Gesture engine: com.kite.controller.KiteGestureEngine recognises single,
   double and long presses. It ignores OS key-repeat events and resolves
   single presses only after the double-click window expires.
3. Command mapper maps button + gesture into a KiteCommand.
4. Golf adapter implements the command contract using the host app's current
   hole, yardages, bunker model and scorecard.
5. Speech adapter speaks returned messages using the host platform's speech
   service.

## Current command vocabulary

- REPEAT_YARDAGES
- ENTER_SCORE_MODE
- ENTER_HOLE_SELECTION
- PREVIOUS_HOLE
- NEXT_HOLE
- DECREASE_SCORE
- INCREASE_SCORE
- CONFIRM_MODE
- CANCEL_MODE

## Default control mapping to implement

| Button gesture | Command |
|---|---|
| Play single | Repeat green yardages |
| Play double | Enter score mode |
| Play long | Enter hole selection |
| Previous single | Previous bunker on the left of aim line |
| Next single | Previous bunker on the right of aim line |
| Previous / Next in score mode | Decrease / increase selected score |
| Previous / Next in hole mode | Previous / next hole |
| Play double in score mode | Save score and exit |
| Play long in hole mode | Confirm selected hole |

The golf adapter owns the mode state and decides what Previous/Next mean
in that mode. No controller code should know what a bunker or a hole is.

## Porting to another APK

Copy the com.kite.controller package and implement the small host adapter.
The controller package is deliberately independent of com.uido.live,
the WebView, the course package, and the GPS engine. The Android key adapter
can also be reused unchanged when the target APK uses Android media keys.

## Timing and validation

Initial defaults are 700 ms for double-click and 600 ms for long-press.
These are provisional and must be tuned against the Satechi and D18 devices.
A key held with Android repeat events must produce one long press, never
multiple clicks. Locked-screen input is a separate Android lifecycle/media
session concern; this gesture engine alone does not guarantee key delivery
when the screen is off.
