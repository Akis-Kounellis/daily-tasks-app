# Accessibility testing report

**Product:** Daily Tasks web prototypes (`/ios/` and `/android/`) and the landing page
**Target:** WCAG 2.2 Level AA
**Report date:** 21 November 2026
**Build tested:** `web/dist` built from this repository (`node build.mjs`)

## Summary

The prototypes were tested on 21 November 2026 with automated checks, scripted keyboard and layout tests, and targeted manual measurements in Chromium. All automated and scripted checks pass, and every issue they found has been fixed.

They have **not** been tested with a screen reader on a real device, on real phones, or in Safari and Firefox. **This report does not claim WCAG 2.2 AA conformance.** It records what was checked and what is still needed before such a claim could be made (see [Remaining limitations](#remaining-limitations)).

## 1. What was tested

### Tools and environment

| Item | Version or setting |
| --- | --- |
| Browser engine | Chromium (Playwright 1.63.0, headless) on Linux |
| Rules engine | axe-core 4.10.2, rule tags `wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa`, `wcag22aa` and `best-practice` |
| Test runner | `web/tests/run.mjs` (run with `npm test`; also runs on GitHub Actions on every push) |
| Raw results | `web/tests/results.json` (every test, every axe run, and every item axe could not decide) |

### Automated rule checks (axe-core)

32 axe runs cover each meaningful screen and state, on both platforms and the landing page:

- Welcome; Today (light and dark); new task with a validation error; date picker; task details
- Discard confirmation; delete confirmation; Undo toast; More options menu
- Empty state; load error
- Today at 320 × 568, 390 × 844, 844 × 390 (phone landscape) and 640 × 400 (a 1280 × 800 window at 200% zoom)
- The landing page in light and dark

**Result: 0 violations** (final run, 22 November: 65 tests passed, 0 failed). axe also reported 15 items it could not decide on its own ("needs review": 13 contrast, 2 bypass). All of them were checked by hand; see section 2. An earlier run reported 40, mostly the hidden iOS swipe Delete buttons; those buttons are now hidden until a row is swiped, and their contrast was measured by hand anyway.

While a modal dialog or menu is open, three best-practice rules are switched off for that run: `landmark-one-main`, `page-has-heading-one` and `region`. In that state the page behind is intentionally inert, so those rules can't apply. All WCAG rules still run.

### Scripted keyboard, focus and behaviour tests

These run in the same suite and pass on both platforms:

| Check | WCAG |
| --- | --- |
| Validation errors: the message appears, focus moves to the field, the field is marked invalid and described by the message | 3.3.1, 3.3.3, 4.1.2 |
| Date picker by keyboard: arrows move the day, Enter selects, OK or Done confirms; past dates are refused with a message | 2.1.1, 3.3.1 |
| Opening a task moves focus to its heading; closing dialogs returns focus to the control that opened them | 2.4.3 |
| Discard and delete use confirmation dialogs (`alertdialog`); Escape keeps editing | 3.3.4 (applied as good practice) |
| The More options menu opens with Enter, moves with arrow keys and closes with Escape, returning focus | 2.1.1, 2.1.2, 4.1.2 |
| Tabbing through the whole Today view, with an Undo toast showing, at 390 px and 1440 px: no focused control is ever completely hidden | 2.4.11 |
| Every button, link, checkbox and focusable control is at least 24 × 24 CSS px | 2.5.8 |
| No horizontal scrolling at 320 px, at 390 px, in phone landscape, or at 200% zoom on a laptop window | 1.4.4, 1.4.10 |
| WCAG text-spacing override (line height 1.5, letter spacing 0.12em, word spacing 0.16em, paragraph spacing 2em): no overflow | 1.4.12 |
| `prefers-reduced-motion: reduce`: Tally's animations don't run | 2.3.3 (applied as good practice) |
| Dark theme is saved and passes the same checks | 1.4.3, 1.4.11 |
| Swipe-to-delete (iOS) has a non-gesture alternative (Delete on the details page) | 2.5.1, 2.5.7 |
| With browser storage blocked, the app still works and says changes won't be saved | 4.1.3 (status message) |

### Manual review

- **Accessibility tree:** the Chromium accessibility tree of each main screen was read to check names, roles, states, heading levels and landmarks. This found three issues that axe did not flag (see section 3).
- **Contrast for items axe could not compute:** measured from the computed colours, and from rendered pixels where backgrounds are translucent (section 2).
- **Visual review** of every portfolio screenshot (`docs/screens/`) at 2x.

## 2. Items axe could not decide, checked by hand

| Item | Why axe could not decide | Measured | Result |
| --- | --- | --- | --- |
| iOS swipe Delete button (white on red), light and dark | Hidden behind the row until swiped | 5.38:1 | Pass |
| iOS Discard alert: message, Keep Editing, Discard | Alert sits on a translucent material | Message 19.47:1 light, 14.52:1 dark. Keep Editing 16.25 / 10.00. Discard 5.74 / 4.98 | Pass |
| iOS section count (e.g. "2") | Overlapped by another element | 4.69:1 light, 9.50:1 dark | Pass |
| Android section header and count badge | Pseudo-element state layer | Header 16.31:1 light, 14.37:1 dark. Badge 7.16 / 7.22 | Pass |
| Android Create button | Pseudo-element state layer | 6.22:1 light, 10.04:1 dark | Pass |
| Android title error text | Pseudo-element state layer | 5.81:1 light, 10.07:1 dark | Pass |
| Android task notes on details | Partly overlapped by the bottom action bar | 8.86:1 light, 10.85:1 dark | Pass |
| Android "bypass" (skip link) in date picker and menu | Only while a modal is open; the page behind is inert, so there is nothing to bypass | n/a | Not applicable in that state; passes otherwise |

The iOS secondary colours use Apple's Increase Contrast values where the default system values fall under 4.5:1. That decision was made during the earlier design review and is unchanged.

## 3. Issues found and fixed

### During this phase (web prototypes)

| # | Issue | Found by | Fix |
| --- | --- | --- | --- |
| 1 | The page header and the app header both formed `banner` landmarks, and the header text sat outside any landmark | axe (`landmark-no-duplicate-banner`, `region`) | The page header is now a `nav` labelled "Prototype" |
| 2 | Android progress bar and filter chips sat outside any landmark | axe (`region`) | Wrapped in a section labelled "Progress and filters" |
| 3 | The Undo toast sat outside any landmark | axe (`region`) | The toast becomes a labelled region only while it is shown |
| 4 | The Android discard confirmation was a plain `dialog` | Manual tree review | Now an `alertdialog`, consistent with delete and reset |
| 5 | Android checkbox names were read twice (input label plus visible text) | Manual tree review | The input carries the name; the duplicate visible text is hidden from assistive technology |
| 6 | The "2 of 8 done" text was read twice next to the progress bar, which already announces it | Manual tree review | The visible text is hidden from assistive technology |
| 7 | The details page's Mark as Complete button sat outside any landmark | Manual tree review | Wrapped in a section labelled "Task actions" |
| 8 | Android at phone width: with the Undo snackbar showing, tabbing to the last section header could leave it completely hidden behind the snackbar and the add button | New WCAG 2.4.11 test | The list now reserves scroll space at the bottom (as the iOS list already did), so focused items scroll clear of floating controls |
| 9 | Android stylesheets returned 404 errors after self-hosting (a duplicate stylesheet link) | Test suite (network errors) | Removed the duplicate link |

A visual defect was also found during the screenshot review and fixed: a thin red edge showed at the rounded corners of iOS list groups, from the hidden swipe Delete button. The button now stays hidden until a row is swiped.

### Visual and interaction QA pass (22 November)

A review of rendered screens at 320, 360, 390 and 430 px, tablet, desktop, phone landscape and a short keyboard-height viewport, in light and dark, found these issues. Each fix has a regression test.

| # | Issue | Cause | Fix |
| --- | --- | --- | --- |
| 10 | iOS: top controls 4 px from the screen edge outside the device frame | The nav bar relied on the status bar for its top space; in a browser tab the safe-area inset is 0 | Top inset of at least 8 px (or the device's safe area, if larger) |
| 11 | iOS: swiping an already-open row drew it closed while its Delete button stayed focusable | On release the row's position was cleared, and React didn't redraw it because the state hadn't changed | Release now sets the resting position explicitly |
| 12 | iOS: dragging past the action left an empty gap between the row and Delete | The Delete action stayed 88 px wide | The red action grows with the drag from 0 px; its label appears only once the whole word fits, fading in (instantly with reduced motion) |
| 13 | iOS: grey pressed highlight on a row while dragging it | The `:active` style still applied | Highlight suppressed during a drag |
| 14 | iOS: faint ghosting of list text through the New Task button's label, depending on what scrolls behind it | Translucent glass (72%) behind a text label | The labelled button uses the stronger glass material (94%) |
| 15 | Both: page header left-aligned above a centred device on tablet | The header justified its parts to the edges | Header lines centred |
| 16 | Both: titles could end with a one-word line ("stand- / up") | No line balancing | `text-wrap: pretty` on task titles |

Before-and-after evidence is in `docs/screens/qa/`: both builds (commit 959baad and the fixed build) rendered with the same fixed date (21 November 2026, Europe/Athens), sample tasks, viewport, theme and state, so each pair differs only by its fix.

A regression found during this pass was also fixed before release: after a full-swipe delete, Undo brought the row back shifted 300 px, because the reused row element kept its drag position.

Checked and not changed: the iOS new-task sheet uses the full-height (large) detent; the empty area below the form is where the keyboard sits on a phone. The Android bottom sheet scrolls when the keyboard leaves too little room, so its actions stay reachable. The details screen content scrolls clear of the bottom button at every size tested.

### iOS swipe fidelity refinements (22 November)

A comparison with Apple's documentation for list swipe actions led to two targeted changes. Both have regression tests, and both were checked in light, dark and reduced motion at 390 px.

| # | Change | Before | Now |
| --- | --- | --- | --- |
| 17 | Full-swipe feedback | Past the delete point, nothing showed that releasing would delete | Past 60% of the row width, the red action expands across the whole row and "Delete" moves to the leading edge. Moving back below 60% returns the row to the finger and cancels the full swipe; releasing there opens or closes the row as usual. Releasing while full deletes, with Undo |
| 18 | Automatic dismissal | An open row stayed open until it was swiped back or the row was tapped | An open row also closes when the list scrolls, or on a tap anywhere outside it. A tap on another row only closes the open one (it doesn't also open details or tick a box). A tap on any other control closes the row and the control still works. Swiping right still closes it |

Accessibility checks for these changes:

- **2.5.2 Pointer cancellation:** a full swipe deletes only on release, and moving back before release cancels it.
- **2.5.1 / 2.5.7:** unchanged. Swiping stays optional; Delete on the details page is the single-pointer and keyboard alternative.
- **Contrast:** the expanded action uses the same white on red (5.38:1) in light and dark.
- **Reduced motion:** the 200 ms expansion and the label fade are instant; the states are the same.
- axe reports 0 violations with a row open, in light and dark.

Evidence: `docs/screens/qa/8-ios-swipe-fidelity.png`, rendered with the fixed date (21 November 2026). It shows each state (held below the threshold, full swipe, cancelled back, open, dismissed) in light, dark and reduced motion.

#### Which swipe behaviours follow iOS, and which are web choices

The values marked "Implementation decision" were chosen for this web prototype. They are not Apple HIG specifications: Apple does not publish thresholds, distances or timings for swipe actions.

| Behaviour | Basis |
| --- | --- |
| Delete sits on the trailing edge, revealed by swiping left | Documented by Apple: trailing edge is the SwiftUI `swipeActions` default |
| Delete is red | Documented: the destructive button role is shown in red |
| A full swipe performs the action | Documented: `allowsFullSwipe` is on by default and runs the first action |
| The row is removed at once (no confirmation dialog) | Documented: `onDelete` removes the row immediately |
| A text label "Delete" | Documented: Apple's own example uses a Delete label |
| The action expands across the row when a full swipe will happen | Common iOS behaviour (Mail, Messages); not specified in Apple's documentation |
| An open row closes on scroll or on a tap elsewhere | Common iOS behaviour in system lists; not specified in Apple's documentation |
| A tap on another row only closes the open one | Common iOS behaviour; not specified |
| Swipe starts after 8 px of horizontal movement | Implementation decision, not an Apple specification |
| Releasing past 44 px opens the row; 88 px open width | Implementation decision (half and full width of the action), not an Apple specification |
| Full swipe at 60% of the row width | Implementation decision, not an Apple specification |
| The label appears only once "Delete" fits (76 px), fading over 150 ms | Implementation decision, from the earlier label refinement |
| The 200 ms expansion into and out of the full state | Implementation decision. It is visual confirmation that releasing will delete. It is not an equivalent of the haptic feedback native iOS gives at that point, which a web page can't reliably produce |
| Undo after deleting | Implementation decision. Native `onDelete` has no Undo; the prototype keeps one because a swipe can delete by accident |
| Delete on the details page as the accessible alternative | Implementation decision. Native iOS exposes swipe actions to VoiceOver through the actions rotor, which a web page can't replicate |
| Circular, separated action buttons (reported for iOS 26) | Not adopted. Only an unconfirmed forum report describes it, and Apple's documentation doesn't show it |

### Android Material 3 refinements (22 November)

A comparison with Material 3 and Android guidance led to four targeted changes. Each has regression tests, and each was checked at 320, 360, 390 and 430 px and in phone landscape, in light, dark and reduced motion. The new tests fail on the previous build and pass on this one.

| # | Change | Before | Now |
| --- | --- | --- | --- |
| 19 | Keyboard and the New task sheet | Chrome on Android, by default, doesn't resize the page when the keyboard opens, so the keyboard could cover the lower part of the sheet, including Create | The page opts in to resizing with the keyboard (`interactive-widget=resizes-content`). The sheet then fits above it and scrolls inside; the field being typed in is kept in view |
| 20 | Android Back | Back left the prototype from any screen | Back closes the top layer first (dialog, menu, date picker, edit, New task sheet), then returns from a task's details to Today. Unsaved text still asks before discarding. On Today, Back works as usual |
| 21 | Bottom sheet drag handle | The handle could not be dragged, and was drawn at 40% (2.0:1 light, 2.7:1 dark) | Dragging the handle down moves the sheet; a long drag or a quick flick closes it, a short drag settles back. Only the handle strip starts a drag, so scrolling the form never closes the sheet. Drawn at full strength (8.4:1 light, 10.0:1 dark) |
| 22 | Large top app bar | The large title never collapsed; in phone landscape the list had 162 of 390 px | As the list scrolls, the large title slides under the top bar and a small "Today" fades in; progress and filters stay pinned. In landscape the list gets 246 px. Scrolling back to the top restores it |

How Back is implemented: with the CloseWatcher web API, which browsers use for Android Back and, on desktop, Esc. It adds no browser history entries, so it can't trap a visitor or disturb normal forward and back navigation. CloseWatcher is supported in current Chrome, Chrome for Android, Samsung Internet and Firefox. In older browsers Back behaves as before. A custom History API approach was considered and not used, because it adds history entries and is fragile inside an embed.

Accessibility checks for these changes:

- **2.4.11 Focus not obscured:** the list reserves space under the pinned bar and filters, so keyboard focus scrolls clear of them. Tested by tabbing through the list at 320 × 568, 390 × 844 and 844 × 390.
- **2.5.1 / 2.5.7:** dragging is optional. Cancel, a tap on the scrim, Esc and Back all close the sheet without a drag.
- **1.4.11 Non-text contrast:** the handle now passes in light and dark.
- **Focus:** dragging the handle doesn't take focus from the field being typed in; after the sheet closes, focus returns to the New task button.
- **Reduced motion:** the sheet follows the pointer as before, but settling and closing happen without animation.
- axe reports 0 violations with the bar collapsed and with the sheet open, in light and dark, at every width tested.

Evidence: `docs/screens/qa/9-android-app-bar.png` and `docs/screens/qa/10-android-sheet.png`, rendered with the fixed date (21 November 2026). The keyboard image shows a window shrunk to keyboard height, which is what the setting produces; it is not a real keyboard.

#### Which Android behaviours follow Material 3, and which are implementation decisions

| Behaviour | Basis |
| --- | --- |
| The sheet moves above the keyboard | Documented: Compose's modal bottom sheet applies keyboard (IME) padding by default |
| Back closes a sheet, then a dialog, then returns to the previous screen | Documented: Android Back navigates back through recent screens, and Compose modal sheets close on Back by default |
| A modal sheet can be dragged down to close; the handle marks where to drag | Documented in Material Components and Compose |
| Handle colour: on-surface-variant, 32 × 4 | Documented M3 token values |
| The large top app bar collapses into the small bar as content scrolls | Documented scroll behaviour of Compose's large app bars |
| Close the sheet after 30% of its height, or a quick downward flick | Implementation decision, not an M3 specification |
| Only the 48 px handle strip starts a drag | Implementation decision, to avoid closing the form while scrolling it. Native sheets also respond to drags on their content |
| Back uses CloseWatcher; no history entries | Implementation decision for the web |
| Back on Today leaves the prototype | Browser behaviour, kept deliberately so a visitor is never trapped |
| The collapsed bar keeps its 56 px row (Compose collapses to 64 dp) and does not snap to fully open or closed | Implementation decision, to keep the approved layout unchanged at rest |
| The drag handle is not focusable | Implementation decision. Native Android makes it actionable only when an accessibility service is on, which a web page can't detect; Cancel, Esc and Back cover the same need |

### UAT corrective cycle (23 November)

The pre-release user acceptance test found twelve defects (D-01 to D-12, no P0 or P1). Each was reproduced on the previous build with a targeted test before it was fixed, and each test now passes on both platforms where the defect applies.

| ID | Defect | Fix |
| --- | --- | --- |
| D-01 | The delete confirmation said "permanently", but Undo follows | The dialog now says the task "will be deleted" |
| D-02 | The About dialog's attribution differed from the approved credits | The About text uses the approved attribution |
| D-03 | With every task done, the Active filter showed two messages and two add buttons | The "All done for today" card is hidden while a filter's empty state shows, and that state no longer has its own add button (the floating button remains) |
| D-04 | iOS date picker: rapid arrow presses were lost, and Enter straight after could pick the wrong date | Each move starts from the picker's focused day, and focus moves as soon as the new day renders |
| D-05 | iOS filter: the selected segment was 1.28:1 against its track (light), 2.84:1 (dark), and unmarked in forced colours (WCAG 1.4.11) | A 1 px edge in Apple's system grey: 4.09:1 against the track in light, 5.21:1 in dark. In forced colours the selected segment uses Highlight |
| D-06 | Text field outlines disappeared in forced colours | Fields get a 1 px CanvasText border and a Highlight focus outline in forced colours |
| D-07 | An open page kept the previous day's date and groups after midnight | The page re-renders at local midnight and when it's shown again |
| D-08 | One damaged saved task discarded all saved tasks | Damaged tasks are skipped and counted; the rest are kept and the original is backed up |
| D-09 | iOS title: the 80-character limit was silent | A counter (for example "65/80") appears from 60 characters |
| D-10 | The platform switch had three different names | The Android menu now says "View iOS version", as the page header does |
| D-11 | Unknown addresses returned the landing page with status 200 | A 404 page with links to both prototypes (`noindex`) |
| D-12 | The load error said only "Something went wrong" | It now says the saved tasks weren't changed and to try again |
| Review | In forced colours, the Android sheet, dialog, menu and date picker, and the iOS date picker card, had no visible edge | A 1 px CanvasText border on those surfaces, in forced colours only |

Forced colours were checked with Chromium's emulation only, not in Windows High Contrast itself.

### UAT refinements (2 and 3 December, merged into `main`)

Findings A to H from the final senior design review; details and traceability in [`uat-refinement.md`](uat-refinement.md). The accessibility-relevant ones:

| ID | Change | Automated check | Still needs a person |
| --- | --- | --- | --- |
| C | Completing or reopening from Task Details confirms in place: the button's label changes, focus stays on it, and the live region announces "Task completed" or "Task reopened" once. No toast, so there is no timed Undo to reach | Focus stays on the button; the live region text changes once; no Undo appears; the change is saved | VoiceOver and TalkBack: that the announcement is heard once, with no duplicate from the button's new label |
| MUAT-01 | iOS sheets keep the screen behind full size, dimmed and inert, and outside the accessibility tree; focus starts in Title, stays in the sheet and returns to the opener; the date picker and Discard over a sheet add a second dim step | Inertness, Tab containment, focus in and back, scroll kept, dim levels, home-indicator colour (light and dark, framed and phone width) | Safari, Mobile Safari and VoiceOver |
| D, G | Dialogs and sheets dim the status bar with the rest of the screen, so the content behind is consistently de-emphasised | The dim layer's opacity with each dialog and sheet; focus moves to Cancel and back to the opener | Visual check in Safari and on phones |
| H | The Android large title fades as it collapses, and the bar never rests half collapsed with cut text; with reduced motion it settles instantly | Settling after a 30% and a 70% scroll, also with reduced motion | Touch scrolling on a phone |

These are Chromium results only, and they don't change the summary: no WCAG conformance is claimed.

### Earlier, during the design prototype work (recorded in the repository history)

- Accessible names, roles and states added where the Material 3 design-system components didn't expose them: text-field labels, descriptions and invalid state; dialog labels; the top app bar heading; list semantics.
- The Material date picker grid exposed `role="grid"` without rows or cells, and `aria-selected` on plain buttons. It now uses a listbox with options, full date names, one roving tab stop, today marked with `aria-current`, and month changes announced.
- A non-functional month/year button in the design-system date picker was removed from the tab order.
- Everything behind the top layer is made `inert`, so focus can't leave an open dialog, sheet or menu.
- iOS colours use the Increase Contrast values where defaults fail 4.5:1.

## 4. WCAG 2.2 AA criteria: coverage

"Tested" means checked by the automated suite or by hand as described above. "Not tested" means no evidence yet.

| Criterion | Status |
| --- | --- |
| 1.1.1 Non-text content | Tested (axe and tree review: Tally is hidden where it's decorative, icon-only buttons have names) |
| 1.3.1 Info and relationships | Tested (axe, manual tree review) |
| 1.3.2 Meaningful sequence, 1.3.3 Sensory characteristics | Tested by manual review |
| 1.3.4 Orientation | Tested (portrait and landscape) |
| 1.3.5 Identify input purpose | Not applicable (no personal-data fields) |
| 1.4.1 Use of colour | Tested by manual review (overdue tasks also say "Overdue" or "Due 2 days ago") |
| 1.4.3 Contrast (minimum), 1.4.11 Non-text contrast | Tested (axe plus the manual measurements above), light and dark; forced colours emulated in Chromium |
| 1.4.4 Resize text, 1.4.10 Reflow | Tested at 200% zoom, 320 px and landscape, Chromium only |
| 1.4.12 Text spacing | Tested |
| 1.4.13 Content on hover or focus | Not applicable (no tooltips or hover content) |
| 2.1.1 Keyboard, 2.1.2 No keyboard trap | Tested (scripted flows) |
| 2.1.4 Character key shortcuts | Not applicable (none) |
| 2.2.1 Timing adjustable | Tested by review. A toast with Undo stays 10 seconds (4 seconds without an action) and pauses while it has keyboard focus or the pointer is over it. Undo is a shortcut: every action can also be reversed by hand |
| 2.3.1 Three flashes | Tested by review (no flashing content) |
| 2.4.1 Bypass blocks | Tested (landmarks) |
| 2.4.2 Page titled | Tested |
| 2.4.3 Focus order | Tested |
| 2.4.6 Headings and labels | Tested |
| 2.4.7 Focus visible | Tested in screenshots and by hand |
| 2.4.11 Focus not obscured (minimum) | Tested (new scripted test) |
| 2.5.1 Pointer gestures, 2.5.7 Dragging movements | Tested (swipe has a single-pointer alternative) |
| 2.5.2 Pointer cancellation, 2.5.3 Label in name | Tested by review |
| 2.5.8 Target size (minimum) | Tested (new scripted test) |
| 3.1.1 Language of page | Tested (axe) |
| 3.2.1 On focus, 3.2.2 On input | Tested by review |
| 3.2.6 Consistent help | Not applicable (no help mechanism) |
| 3.3.1 Error identification, 3.3.2 Labels, 3.3.3 Error suggestion | Tested |
| 3.3.7 Redundant entry, 3.3.8 Accessible authentication | Not applicable |
| 4.1.2 Name, role, value | Tested (axe, manual tree review) |
| 4.1.3 Status messages | Tested in the tree (polite live region for confirmations, filter results and storage notices); not yet heard through a screen reader |

## Remaining limitations

These are known gaps. Each needs a person, a real device, or both.

1. **No screen-reader testing.** VoiceOver (iOS Safari, macOS Safari), TalkBack (Android Chrome) and NVDA or JAWS (Windows) have not been used. Announcements were checked in the accessibility tree, not heard.
2. **Chromium only.** Safari and Firefox were not tested. Safari matters most for the iOS prototype.
3. **No real devices.** Touch behaviour, safe areas, the on-screen keyboard, the iOS swipe, the Android sheet drag and the Android Back gesture were tested only in emulation. On a real Android phone, confirm that the sheet sits above the keyboard and that the Back gesture closes layers, both standalone and inside the Framer embed (an embedding page controls its own keyboard behaviour, so inside an iframe the keyboard may still cover the sheet).
4. **Operating-system text size.** iOS Dynamic Type and Android font scale don't apply to web pages the way they do to native apps. Browser zoom and text spacing were tested; large system font settings in mobile browsers were not.
5. **Windows High Contrast** was not tested on Windows. Forced colours were checked only with Chromium's emulation (fields, the iOS filter, focus outlines, overlay edges).
6. **Dates only.** Tasks have a due date but no due time, so there is no time picker to test.
7. **The device frame on desktop** includes a decorative status bar and home indicator. They are hidden from assistive technology and are not part of the app.
8. **No testing with disabled users.** No usability sessions were run.
9. **Small desktop overflow (known, not changed).** At many desktop window sizes both prototype pages are 2 to 4 px taller than the window, because the frame-fit allowance in the shared layout is slightly smaller than the real header and padding. Browsers with classic scrollbars then show a vertical scrollbar, which moves both phones 7.5 px left of the window centre (they stay centred in the usable width). It affects iOS and Android equally and was left for a separate change to the shared layout.

## How to reproduce

```bash
cd web
npm ci
npx playwright install chromium
npm test
```

Results are written to `tests/results.json`. The suite also runs on GitHub Actions on every push that changes `web/`.
