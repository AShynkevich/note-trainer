---
name: adaptive-ui-verification
description: Use when adding, changing or reviewing any mobile screen, layout, dialog or bottom sheet in an Android app. Verifies portrait and landscape in both rotation directions, plus insets, clipping and state preservation.
---

# Adaptive UI verification

A screen is **not done** when it looks right in the orientation it was written in. This procedure makes
the check explicit and repeatable; it is the manual counterpart of rule R4 in
`rules/kotlin-conventions.md`.

## When to use

- Adding a screen, dialog, bottom sheet or a large section inside one.
- Changing spacing, weights, aspect ratios, insets handling or window-size logic.
- Reviewing someone else's layout change.
- Any bug report containing "всё поехало", "clipped", "перекрывает", "not visible in landscape".

## 1. Build for adaptivity before testing

- Lay out from constraints: `BoxWithConstraints`, window size classes, `Modifier.weight`,
  `fillMaxWidth(fraction)`. No fixed pixel heights that assume a portrait viewport.
- If the height can be short (landscape phone), the column either reflows into two panes or scrolls.
  The primary action must stay reachable — scrolling is acceptable, clipping is not.
- Respect insets in both orientations: status bar, navigation bar, display cut-out, IME
  (`WindowInsets.safeDrawing`, `imePadding`, `Scaffold` padding). A cut-out that is on the side in
  landscape is the classic miss.
- Preserve state across rotation: `rememberSaveable` for UI state, ViewModel for data, no reload on
  configuration change. Scroll position, text input and playback must survive.

## 2. Test both directions, not one

A layout that survives portrait → landscape often breaks landscape → portrait, because a container
sized for the wide case keeps its width.

1. Start in **portrait** → rotate to **landscape** → check → rotate back to **portrait** → check.
2. Start in **landscape** → rotate to **portrait** → check → rotate back to **landscape** → check.

## 3. How to drive the rotation

Device (real hardware, most honest):

```bash
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1     # 0 = portrait, 1 = landscape
# ... take screenshots, inspect ...
adb shell settings put system accelerometer_rotation 1   # restore auto-rotate when done
```

Instrumented test:

```kotlin
val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
device.setOrientationLeft()      // landscape
device.setOrientationNatural()   // back to portrait
device.unfreezeRotation()
```

JVM/Compose test with qualifiers (fast, no emulator):

```kotlin
@Config(qualifiers = "w411dp-h891dp")   // portrait phone
@Config(qualifiers = "w891dp-h411dp")   // landscape phone
@Config(qualifiers = "w1280dp-h800dp")  // tablet landscape
```

## 4. Checklist for each orientation

- [ ] Nothing is clipped: no cut-off text, no half-visible card, no button under the navigation bar.
- [ ] The primary action is visible or reachable by scrolling.
- [ ] Insets respected: status bar, navigation bar, cut-out, IME.
- [ ] Scroll position, input text and playing media survive the rotation.
- [ ] No blank frame, crash or duplicated content during the switch.
- [ ] Tap targets still meet the minimum size (48 dp) in the compact layout.

## 5. Report

State what was verified, not what was built: "portrait → landscape → portrait checked on a 411×891 dp
phone; landscape → portrait → landscape checked; primary button reachable in both; scroll position
preserved". If a direction was not tested, say so — silence reads as verified.
