# UAT refinements, 2 and 3 December 2026 (merged into `main`)

The approved refinements from the final senior design review (findings A to H), the Screenshot Quality Gate, and the
restoration of the Android review screenshots, plus MUAT-01 and OBS-04 from manual UAT on 3 December. The branch was
merged into `main` by fast-forward on 3 December 2026 and deployed to the production web prototypes. Nothing here
claims production readiness, WCAG conformance, complete manual UAT or a commercial release. Automated results are not manual UAT results; the manual tests are in
`Daily-Tasks-Final-UAT.xlsx` (delivered separately), and every one of them starts as Not Run.

## Findings and changes

| ID | Finding | Implementations changed | Cause | Change |
| --- | --- | --- | --- | --- |
| A | iOS web, New Task sheet: the page behind it was pushed up under the status bar, so its rounded corners were hidden and fragments of its toolbar showed above the sheet | iOS web | The presenting layer was scaled and moved up 6 px (`scale(.92) translateY(-6px)`) | The presenting card is moved down instead (`translateY(5px) scale(.92)`), so it sits below the status bar with its corners visible; its toolbar fades out while it is presenting; the sheet starts about 10 px below the card's top |
| B | Android Today header changed colour when scrolled (surface container) | Android web, Android native | Material's default scrolled colour | The header keeps the surface colour at every scroll position; a 1 dp divider appears only when scrolled. Native: `scrolledContainerColor = surface`, and the divider is always laid out (transparent at rest) so the list never shifts |
| C | Completing or reopening from Task Details showed an Undo toast or snackbar, and a list Undo could reverse a later change | All four | The details button reused the list's Undo flow | From Task Details, the change is confirmed in place (button label, Status row, an announcement) with no toast or snackbar, and any pending list Undo is closed. List Undo only reverses the change it was offered for. List completion, progress, grouping, persistence, "All done for today", delete confirmation, swipe-to-delete and delete Undo are unchanged |
| D | iOS web dialogs (Delete, About) did not dim the status bar | iOS web | The dim layer started below the status bar | A dim layer over the status bar background fades in with the dialog; the clock and icons stay above it |
| E | iOS web, Edit Task sheet: as A | iOS web | As A | As A |
| MUAT-01 | Manual UAT, 3 December: the card stack from A and E (black status bar, a grey strip of the scaled page, the Dynamic Island merged into the bar) differed from native iOS 26.2 | iOS web | The web modelled the older card-stack convention | Supersedes the A and E change: the presenting screen (Today or Task Details) stays full size and in place, dimmed; the sheet starts directly below the status bar with 37 pt corners; the status bar dims with the screen and its icons follow the appearance; the date picker and Discard over a sheet add a second dim step. Sheet styling, inertness, focus, scroll and reduced motion are kept (commit `3ebd638`) |
| OBS-04 | Android capture `android-29` measured 2.35:1 at first, 4.18:1 three seconds later | Android test tooling only | System UI readiness after the font-scale and theme changes, not the app | The New Task sheet captures wait up to 5 s, recorded in `status-bar-timing.txt`, for the icons the app requests; the 3:1 threshold and every capture are unchanged (commit `1757f84`) |
| F | iOS web home indicator turned white over light sheets | iOS web | It was set to white whenever a sheet was open | It follows the appearance only: black in light, white in dark |
| G | Android web scrim stopped below the status bar for the New Task sheet, the date picker and dialogs | Android web | The status bar sat above the scrim | A scrim-coloured layer over the status bar background fades with the scrim |
| H | Android web large app bar could rest half collapsed, with the date line cut | Android web | No snapping after scrolling stopped | The large title fades as it collapses, and the bar settles fully open or fully collapsed 150 ms after scrolling stops (instantly with reduced motion), as native Compose does. It doesn't snap while a finger is on the screen |

Native iOS sheets, alerts and the home indicator are rendered by the system and were not changed for A, D, E or F.

## Parity

| Finding | iOS web | Android web | iOS native | Android native |
| --- | --- | --- | --- | --- |
| A, E, MUAT-01 sheet presentation | Changed (native composition) | n/a | System sheet (unchanged) | n/a |
| B header colour | n/a | Changed | n/a | Changed |
| C details completion | Changed | Changed | Changed | Changed |
| D dialog dimming | Changed | n/a (see G) | System alert (unchanged) | n/a |
| F home indicator | Changed | n/a | System (unchanged) | n/a |
| G scrim coverage | n/a | Changed | n/a | System scrim (unchanged) |
| H no half-collapsed bar | n/a | Changed | n/a | Compose snapping (unchanged) |

**Platform-specific difference, approved (PO-01, product-owner decision of 3 December 2026).** On the Android web
prototype, the progress row and filter chips stay pinned under the app bar while the list scrolls. In the native Android
app, the date line, progress and filters are the first item of the list and scroll away with it. Rationale: native Android follows the standard Compose large top app bar, in which everything below the bar belongs to the scrolling list, as in other Material 3 apps, and gives the list more of a phone's height; the web prototype keeps progress and filters pinned so they stay in view inside a browser or device frame. Both are Material 3 patterns, and neither changes what a person can do. No
implementation change.

**Announcement wording (C).** Web and native iOS announce "Task completed" or "Task reopened". Native Android has no
direct announcement call; its Status row is a polite live region, so TalkBack is expected to read the new status
("Completed today" or "To do"). None of this has been heard with VoiceOver or TalkBack. Duplicate announcements
(for example, the button's new label read as well) can only be checked by hand.

## Automated verification

| Suite | Where | Result |
| --- | --- | --- |
| Web: 93 existing tests plus 17 new (Chromium, axe-core) | Locally, 2 December 2026 | 110 of 110 passed. The 17 new tests were also run against `main` (830313c): all 17 failed there, so each one detects its finding |
| Web after MUAT-01 (the five sheet tests rewritten, none removed) | Locally and run 47137860097, 3 December 2026 | 110 of 110 passed. The rewritten tests fail against the card stack |
| Android UI tests and the gate after OBS-04 | Screenshots run 47137867425, 3 December 2026 | 17 of 17; gate passed on 46 captures |
| Screenshot Quality Gate tests (valid and invalid inputs, publishing, promotion) | Locally | 26 of 26 passed |
| The gate on real captures | Locally | The approved Android (16 tests) and iOS (14 tests) sets passed; the black run published as `77ab8f4` was rejected |
| Native builds, unit and UI tests, screenshots | GitHub Actions on this branch | Recorded in the delivery report with run ids; not repeated here |

The new web tests are named by finding in `web/tests/run.mjs` (section "UAT 2 DECEMBER"). New native UI tests:
`testCompleteFromDetailsOffersNoUndo` (iOS) and `completeFromDetailsOffersNoUndo` (Android).

Only Chromium is installed in this environment; WebKit and Firefox were not run here. Playwright WebKit is not
Safari: Safari on macOS and Mobile Safari are manual UAT environments in the workbook.

## Screenshots

- Android review screenshots (`screenshots-android`) were restored on 2 December 2026 from `a6a8f26` (app commit
  `feccdc2`, run 46674837984, "OK (16 tests)") by a fast-forward commit, with `PROVENANCE.md`. They are earlier
  captures, restored. They were not newly verified.
- The Screenshot Quality Gate is described in [`ci/screenshot-gate/README.md`](../../ci/screenshot-gate/README.md),
  including what it cannot detect. Runs on this branch publish to the `-review` branches; runs on `main` publish to
  `-candidate` branches; the approved branches change only by manual promotion after visual review.
- Observation (OBS-02, closed 3 December 2026): `screenshots-ios` (published from `main` for app commit `42a82dc`) held the
  8 launch captures but none of the 25 UI-test captures. The old export step hid this; the gate now rejects such a run.
- Approved sets, 3 December 2026: after the product owner's visual review, the gated captures of Screenshots run
  47145332327 (attempt 2, app commit `0fdc300`) were promoted by the Promote screenshots workflow: `screenshots-ios` @
  `6090359` (33 captures, from candidate `de5df18`, 15 of 15 UI tests) and `screenshots-android` @ `fea35ce` (46 captures,
  from candidate `d4ae99c`, 17 of 17 UI tests). Each approved tree is identical to its candidate, so the SHA-256 values in
  `PROVENANCE.md` still hold. Both promotions appended a commit; nothing was force-pushed. This closes OBS-02.

## Open items

- PO-01: approved on 3 December 2026 as an intentional platform-specific difference (above). Closed; no change.
- OBS-01: mixed status bar icon colours in Android capture 14 (light app on a dark system). Still open until there is
  evidence of its resolution; it needs a physical device. Emulator captures without it are not proof of correct
  behaviour on devices.
- OBS-02: closed by the complete iOS promotion above.
- OBS-04: the New Task sheet captures now wait, bounded and recorded, for the requested status bar icons; that automated
  capture check passed on `main` (run 47145332327). How quickly the icons settle on a physical device is unverified.
- OBS-03: the Android empty state is slightly tighter than the web prototype. Accepted for the portfolio delivery on
  3 December 2026 as a low-priority visual refinement, kept in the backlog; the app is not changed in this phase.

## Statements that were out of date

On 3 December the README, `case-study.md`, `design-comparison.md` and `portfolio-assets.md` were corrected. The presentation and the published Claude Doc case study are updated separately. These were the statements:

- `web/docs/case-study.md`, "Feedback and error prevention": "Completing or deleting a task offers Undo". Completing
  from the list still does; completing from Task Details now confirms in place without Undo.
- Presentation slides 15, 16 and 20, the Framer transcript and the slide manifest, wherever they show or describe an
  Undo after completing from Task Details, the tinted Android header, the iOS sheet presentation, or the undimmed
  status bar behind dialogs.
