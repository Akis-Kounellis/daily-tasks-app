# Portfolio assets

Visual assets for the Daily Tasks case study on akiskounellis.com.

**Status key:**
- **Ready**: captured from the working prototypes and saved in `docs/screens/`
- **To make**: needs to be created; the source material exists
- **Needs you**: only you can supply it

All screenshots in `docs/screens/` are captures of the real, built prototypes (Chromium, via `tools/capture.mjs`). None are mock-ups or retouched. To recapture after a change, run `node build.mjs && node tools/capture.mjs` in `web/`.

- **Phone captures:** 390 × 844 CSS px at 2x (780 × 1688 px), without the device frame, so they can be placed in your own device frame in Framer.
- **Desktop captures:** 1440 × 900 at 2x.
- **Dates:** screens show the date they were captured (21 November 2026) and dates relative to it.

## 1. Main project cover

| Asset | Status | Source |
| --- | --- | --- |
| Cover: both prototypes side by side (Today screen) | Ready as a base | `compare/02-today.png`; or place `ios/02-today.png` and `android/02-today.png` in device frames in Framer |
| Cover variant, dark | Ready as a base | `compare/03-today-dark.png` |
| Desktop presentation (what visitors see on a laptop) | Ready | `desktop/ios-light.png`, `desktop/android-light.png`, plus dark versions |

## 2. iOS interface screenshots

| # | Screen | File |
| --- | --- | --- |
| 1 | Welcome | `ios/01-welcome.png` |
| 2 | Today | `ios/02-today.png` |
| 3 | Today, dark | `ios/03-today-dark.png` |
| 4 | New task sheet | `ios/04-new-task.png` |
| 5 | Validation error | `ios/05-validation.png` |
| 6 | Date picker | `ios/06-date-picker.png` |
| 7 | Task details | `ios/07-details.png` |
| 8 | Edit task | `ios/08-edit.png` |
| 9 | Delete confirmation | `ios/09-delete-confirmation.png` |
| 10 | Complete with Undo toast | `ios/10-complete-undo.png` |
| 11 | Completed filter | `ios/11-filter-completed.png` |
| 12 | More options menu (Appearance, Reset Demo, platform switch, About) | `ios/12-menu.png` |
| 13 | Empty state | `ios/13-empty.png` |
| 14 | Load error | `ios/14-load-error.png` |
| 15 | All done for today | `ios/15-all-done.png` |
| 16 | Keyboard focus visible | `ios/16-keyboard-focus.png` |
| 17 | Swipe to delete | `ios/17-swipe-delete.png` |

## 3. Android interface screenshots

The same screens 1 to 16 are in `android/`. Swipe to delete is iOS-only (see the design comparison).

## 4. Side-by-side comparison screens

Each places the iOS and Android captures of the same moment next to each other, with labels. They are in `compare/`:

- `02-today.png`
- `03-today-dark.png`
- `04-new-task.png`
- `05-validation.png`
- `06-date-picker.png`
- `07-details.png`
- `09-delete-confirmation.png`
- `10-complete-undo.png`
- `12-menu.png`
- `13-empty.png`

## 5. Key interaction demonstrations

Short screen recordings work better than stills for these. **To make:** record each in the live prototypes, on a phone or with the browser's device mode, about 5 to 10 seconds each.

| Interaction | What to show |
| --- | --- |
| Create a task | Open the add button, type a title, pick Tomorrow, create; the task lands in Upcoming |
| Validation | Create with no title; the error appears and focus moves to the field |
| Complete and Undo | Tick a task, it moves to Completed, Undo brings it back |
| Date picker | Open Pick a date, move by keyboard, confirm |
| iOS swipe to delete | Swipe a row, Delete, Undo |
| Reset demo | Menu, Reset demo, Welcome returns |
| Responsive | Resize from desktop (device frame) to phone width (full screen) |
| Keyboard only | Tab through the list and open a task without a mouse |

If you'd like these generated automatically from the prototypes as video files, `tools/capture.mjs` can be extended to record them.

## 6. Component comparisons

To make, by cropping the captures above. Each pairs the iOS and Android version of one component:

| Component | iOS source | Android source |
| --- | --- | --- |
| Filters: segmented control vs filter chips | `ios/02-today.png` | `android/02-today.png` |
| Add button: floating "New Task" button vs FAB | `ios/02-today.png` | `android/02-today.png` |
| New task: large sheet over the dimmed screen vs bottom sheet | `ios/04-new-task.png` | `android/04-new-task.png` |
| Text fields and errors | `ios/05-validation.png` | `android/05-validation.png` |
| Date picker: inline calendar card vs Material modal date picker | `ios/06-date-picker.png` | `android/06-date-picker.png` |
| Edit: sheet vs full-screen dialog | `ios/08-edit.png` | `android/08-edit.png` |
| Confirmation: iOS alert vs Material dialog | `ios/09-delete-confirmation.png` | `android/09-delete-confirmation.png` |
| Feedback: toast vs snackbar | `ios/10-complete-undo.png` | `android/10-complete-undo.png` |
| Menu: pull-down menu with Appearance vs overflow menu plus theme button | `ios/12-menu.png` | `android/12-menu.png` |
| List: inset grouped list vs Material list | `ios/02-today.png` | `android/02-today.png` |

## 7. Design process illustrations

These exist as real design files in `prototype/`. Open them on the Claude Design canvas and export, or screenshot them. Present them as process work, not as final screens.

| Asset | Status | Source |
| --- | --- | --- |
| Colour directions, with the chosen one (1c "Warm & Editorial") | To make | `prototype/Daily Tasks - Color Directions.dc.html`, `prototype/color-directions.json` |
| Tally mascot: moods and states | To make | `prototype/Tally *.dc.html`, `prototype/Mascot.dc.html` |
| Tally motion | To make (recording) | `prototype/Tally *.dc.html`, `prototype/tally-motion.js` |
| Welcome screen and mascot exploration | To make | `prototype/Daily Tasks - Welcome & Mascot.dc.html` |
| Architecture diagram (shared core, two interfaces) | To make | `web/README.md` (Architecture) |
| Accessibility evidence (test results, contrast table) | To make | `docs/accessibility-report.md`, `tests/results.json` |
| Your original sketches, references, or brief | Needs you | Anything from before the prototypes existed. Only you know what this includes. |

## 8. Not to use as final screens

- `prototype/` explorations of directions that were not chosen.
- Native SwiftUI and Jetpack Compose screenshots: use only the approved sets on `screenshots-ios` and `screenshots-android` (never `-candidate` or `-review` captures), and label them as native. They are not the web prototypes. Captures in this list that predate 3 December show the earlier iOS sheet presentation; retake them from production before using them as current. Use them only if the case study explicitly covers the native exploration.
