# Daily Tasks

**Daily Tasks** is a small to-do app with a mascot called Tally, designed for both iOS and Android. The main deliverable is a pair of interactive web prototypes (`web/`), one per platform, built for a portfolio case study. The repository also holds the original design prototypes and a functional native implementation of each app (SwiftUI and Jetpack Compose).

**Status: functional implementations, not released to the app stores.** The web prototypes are public demonstrations: [landing page](https://daily-tasks-app-489.pages.dev/), [iOS](https://daily-tasks-app-489.pages.dev/ios/), [Android](https://daily-tasks-app-489.pages.dev/android/). `main` is the canonical source; `native-sync` and `uat-refinement` are earlier working branches, kept for their history.

| Folder | What it is |
| --- | --- |
| `web/` | **Interactive web prototypes** for iOS and Android: one static site with a shared core, routes `/ios/` and `/android/`. This is the portfolio version. See [`web/README.md`](web/README.md). |
| `ios/` | Native iPhone app: SwiftUI, iOS 17+, Liquid Glass on iOS 26. Open `ios/DailyTasks.xcodeproj` in Xcode 26. |
| `android/` | Native Android app: Kotlin, Jetpack Compose, Material 3, Android 8.0+, targets API 36. Open `android/` in Android Studio. |
| `store/` | Privacy policy, App Store and Google Play listing text, store graphics and the release checklist. |
| `prototype/` | The design prototypes (Material 3 and iOS) the apps are built from. |

Every push to `main` that changes an app builds and checks it on GitHub Actions (iOS build and unit tests; Android unit tests, lint and build), runs the UI tests on an iOS Simulator and an Android emulator, and passes the captures through the Screenshot Quality Gate ([`ci/screenshot-gate/`](ci/screenshot-gate/README.md)). Captures that pass are published to `screenshots-ios-candidate` and `screenshots-android-candidate`; a run that fails publishes nothing. The approved branches, `screenshots-ios` and `screenshots-android`, change only when a person runs **Promote screenshots** after reviewing a candidate set. Run on any other branch, the Screenshots workflow publishes to the `-review` branches instead. A manual run can be limited to one app. Store release isn't planned; if that changes, follow [`store/release-checklist.md`](store/release-checklist.md). The web prototypes have their own checks (`.github/workflows/web.yml`).

## The prototypes

The same app is designed twice, once per platform:

| Page | Platform | Design language |
| --- | --- | --- |
| `prototype/Daily Tasks.dc.html` | Android | Material 3, theme 1c "Warm & Editorial" |
| `prototype/Daily Tasks iOS.dc.html` | iOS | Apple iOS 26 (Liquid Glass, inset grouped lists, sheets) |

Both prototypes share the same behaviour, sample data, states and mascot. They are the design spec for the native builds, not production code.

## Run the prototypes locally

The pages need to be served over HTTP (opening the file directly will not load the helper scripts).

```bash
cd prototype
python3 -m http.server 8000
```

Then open:

- Android: http://localhost:8000/Daily%20Tasks.dc.html
- iOS: http://localhost:8000/Daily%20Tasks%20iOS.dc.html

`support.js` is the Claude Design runtime. It loads React 18.3.1 and Babel 7.29.0 from unpkg, so the first load needs an internet connection.

## What is in the project

| Path | What it is |
| --- | --- |
| `prototype/Daily Tasks.dc.html` | Android app prototype (Material 3) |
| `prototype/Daily Tasks iOS.dc.html` | iOS app prototype (iOS 26) |
| `prototype/Mascot.dc.html` | Tally, the mascot component used by both apps (moods: welcome, idle, empty, done, loading, error, offline) |
| `prototype/tally-motion.js` | Tally's animations (Web Animations API), respects reduced motion |
| `prototype/Daily Tasks - Welcome & Mascot.dc.html` | Welcome screen and mascot exploration |
| `prototype/Daily Tasks - Color Directions.dc.html` | Colour directions; 1c was approved |
| `prototype/color-directions.json` | Colour tokens for every direction |
| `prototype/Tally *.dc.html` | Tally states, motion and dark mode explorations |
| `prototype/_ds/` | Copy of the Material 3 design system used by the Android page |
| `prototype/assets/` | Shapes (12-sided cookie, soft burst) |
| `prototype/uploads/` | Reference images |
| `prototype/compat.json` | Page list used by the design canvas |

## Features (both platforms)

- Welcome screen on first launch, saved after "Get Started"
- Today view with progress, filters (All, Active, Completed) and collapsible sections: Overdue, Today, Upcoming, No Date, Completed
- Complete and reopen tasks: from the Today list with Undo; from Task Details the change is confirmed in place (button label, status and an announcement), without Undo
- Task details, edit, delete (with confirmation and Undo)
- New task with title, notes and due date (Today, Tomorrow, Pick a date, No date) and a calendar picker
- Validation: required title, due date cannot be in the past
- "All done for today" celebration with Tally
- Light, Dark and System appearance, saved per device
- Simulated states for review: Loading, Load error, Load error with failed retry, Save error, Empty list

Prototype controls (theme, screen size, zoom, reduced motion, simulated state, replay first visit) are in the canvas Tweaks panel.

## Design tokens

**Brand tint:** terracotta `#994A2F` (light) and `#FFB59B` (dark), from approved direction 1c.

**iOS page:** Apple system colours, using the Increase Contrast values where the defaults fall under 4.5:1:

| Token | Light | Dark |
| --- | --- | --- |
| Background (grouped) | `#F2F2F7` | `#000000` |
| Cell | `#FFFFFF` | `#1C1C1E` |
| Label | `#000000` | `#FFFFFF` |
| Secondary label | `#6C6C70` | `#AEAEB2` |
| Tint | `#994A2F` | `#FFB59B` |
| Destructive | `#D70015` | `#FF6961` |

Tally uses the same Material colour roles on both platforms, so the mascot is identical (verified: 122 colour values per theme, 0 differences).

## Accessibility

Target: WCAG 2.2 AA.

- **Automated (axe-core 4.10):** 0 violations and 0 items needing review across 10 screens and states, light and dark (iOS page).
- **Checked by hand:** keyboard-only use, focus order and focus trapping, visible focus, focus not obscured by floating controls, 200% zoom, live announcements, target size, error identification, delete confirmation, reduced motion.
- **Still to test:** VoiceOver and TalkBack on real devices, landscape, the largest Dynamic Type and font sizes, text spacing.

WCAG conformance applies to the shipped product, so the native iOS and Android builds need their own audit.

The notes above cover the design prototypes in `prototype/`. For the web prototypes in `web/`, including landscape and text spacing, see [`web/docs/accessibility-report.md`](web/docs/accessibility-report.md).

## Native apps

| | iOS | Android |
| --- | --- | --- |
| App ID | `com.akiskounellis.dailytasks` | `com.akiskounellis.dailytasks` |
| Version | 1.0.0 (build 1) | 1.0.0 (versionCode 1) |
| Minimum OS | iOS 17 | Android 8.0 (API 26) |
| Storage | JSON file in Application Support | JSON file in the app's private files |
| Network, accounts, tracking | None | None |
| Design source | The approved web prototype, `web/src/ios/` (first built from `prototype/Daily Tasks iOS.dc.html`) | The approved web prototype, `web/src/android/` (first built from `prototype/Daily Tasks.dc.html`) |
| Unit tests | `ios/DailyTasksTests/` (XCTest) | `android/app/src/test/` (JUnit) |
| UI tests | `ios/DailyTasksUITests/` (XCUITest, Simulator) | `android/app/src/androidTest/` (Compose UI tests, emulator) |

### Parity with the web prototypes

Each native app follows its approved web prototype in behaviour and design, in native components: SwiftUI and the HIG on iOS, Jetpack Compose and Material 3 on Android. The 25 November 2026 sync brought in the web refinements made after 8 November:

- Delete confirmation says the task "will be deleted", not "permanently", because Undo follows (UAT D-01).
- iOS: swipe a task left to delete it, or swipe all the way; the Undo message follows. This uses the system swipe actions, so VoiceOver offers Delete as an action.
- Android: the Welcome screen has the approved hierarchy: Tally on the cookie stage, then the "Daily Tasks" label, headline and body, centred, in the emphasised M3 type.
- One damaged saved task is skipped instead of discarding the list. The original file is backed up and a message says how many tasks were skipped (UAT D-08).
- If the saved file can't be read at all, the app shows the "Couldn’t load your tasks" state with Try again, and never saves over that file (UAT D-12). A failed save shows "Couldn’t save changes".
- The date and task groups move to the new day at midnight while the app is open (UAT D-07).
- With a filter's empty state on screen, the "All done for today" card is hidden and that state has no add button (UAT D-03).
- iOS: a character count appears from 60 of the 80 title characters (UAT D-09), and the toast's Dismiss button has a 44 pt target.
- Android: saves run one at a time with the latest list, so rapid changes can't overlap. Loading shows "Loading tasks…", with Tally after a second. Content stays at most 640 dp wide on tablets and foldables.
- Android: the title and notes show their character counts, as in the prototype; chips are the standard 32 dp high (touch targets stay 48 dp); the bottom sheet's drag handle is full-strength on-surface-variant (8.4:1 light, 10.0:1 dark, up from 2.0:1 and 2.7:1); after Try again, TalkBack hears how many tasks loaded; the dark Welcome stage has the approved glow.
- iOS: the Welcome stage is two translucent tint circles; New Task floats as an opaque material capsule with tinted text; iOS 26 sheets use the system close and confirm glyphs (text buttons on iOS 17 to 25).
- Both: the progress row shows whenever tasks have loaded, "0 of 0 done" included, as in the approved designs. At the largest text sizes the end of the list scrolls clear of the floating add button (checked by the UI tests).
- Android: status and navigation bar icons follow the app's theme from the first frame, also when it differs from the system's, including in the full-screen Edit task dialog and the New task sheet.
- Android: the New task sheet stops below the status bar with the keyboard open; the form scrolls inside it instead (1 December 2026).

**Testing.** Unit tests cover storage (damaged and unreadable files), the save queue, day changes and the task rules. UI tests drive the real apps through create and edit, complete and Undo, delete and Undo (iOS also swipe and full swipe), recovery from an unreadable file and persistence across launches, and capture the screens reviewed against the web prototypes. On Android they also check the New task sheet with the keyboard (below the status bar, validation, keyboard dismissed) and the status bar icon contrast. **Not yet tested:** VoiceOver and TalkBack on a device, physical devices in general, landscape, and leaving an app open across a real midnight (the day change is covered by unit tests and the system notification, not by a UI test).

### Current status (3 December 2026)

The UAT refinements below were merged into `main` by fast-forward on 3 December 2026. Test counts: web 110 (Playwright and axe-core, Chromium, including 36 axe runs); Android 15 unit tests, lint and 17 instrumented UI tests; iOS 11 unit tests and 15 UI tests. On `main` at 0fdc300 they all passed on GitHub Actions on 3 December 2026: web 110 of 110 (run 47145332242); Android unit tests and lint, 0 errors (run 47145332565); iOS unit tests 11 of 11 (run 47145332492); UI tests Android 17 of 17 and iOS 15 of 15, with the Screenshot Quality Gate passing on 46 and 33 captures (run 47145332327). The first attempt of the iOS and screenshot jobs failed on GitHub runner infrastructure before any test ran, and one authorised rerun passed. The captures of that run were reviewed and promoted to the approved branches: `screenshots-ios` (33) and `screenshots-android` (46). Automated results are not manual results: manual UAT, VoiceOver and TalkBack, Safari and Mobile Safari, and physical devices are still outstanding, and no WCAG conformance, user validation or production readiness is claimed.

### Verification status (1 December 2026, historical)

This records what had been checked on `native-sync` at that date, and how. Passing tests and builds are not accessibility results: WCAG 2.2 AA was the design and evaluation target for the web prototypes, and conformance has not been established for them or for the native apps. Nothing here was tested with TalkBack, VoiceOver, on a physical device or by disabled users.

| Area | Implemented | Verified automatically | Reviewed from captures | Not yet verified |
| --- | --- | --- | --- | --- |
| A. New task sheet and status bar (Android) | Sheet height capped below the status bar and any cutout, the form scrolling inside it; the sheet's status bar icons follow the app's theme | UI tests with the sheet settled (before the keyboard, with it, after a validation error, after Back closes it): sheet top below the status bar, status bar icons at 3:1 or more; also a dark app on a light system, a light app on a dark system, and font scale 2.0 | Emulator captures (Pixel 6 profile, API 35): light, dark, both theme mismatches, large text; one wide (2560 × 1600) landscape capture with the keyboard | Physical devices, other screen sizes, other keyboards; reaching Cancel and Create by scrolling when the keyboard covers them (seen in the wide landscape capture) is not covered by a test |
| B. Raised sheet after validation (Android) | Captures wait for the sheet to settle | UI test: after the error and Back, the sheet reaches the bottom of the screen, dims the screen above it, keeps focus on the title, and editing continues | Settled captures with and without the keyboard | As above |
| C. Loading state (Android) | Debug-only `loading` demo launch holds the real loading screen | UI test: "Loading tasks…" in a polite live region (the semantics are checked; nothing was heard with TalkBack), no Add task button while loading | In-app captures, light, dark and large text; the layout matches the web prototype | The announcement with TalkBack |
| System bar icons at launch (Android) | The app's theme is applied before the window is shown | UI test: the Today and Edit task status bars reach 3:1 or more within 5 s of the first capture; any wait is written to `status-bar-timing.txt` beside the captures (final run: two of four at the first capture, two about 0.4 s later) | Today and Edit task, including the app's theme differing from the system's | Timing on a physical device; see the open item below |
| iOS | No changes in this phase | Last run on 25 November 2026; `ios/` unchanged since | Approved captures unchanged | As listed under Testing |

**Issue status.** A: confirmed and fixed. B: screenshot artefact, with the capture corrected (the earlier capture was taken while the sheet was still moving; the settled states are correct). C: screenshot artefact, with the capture corrected (the component had been captured on its own; in the app it sits below the header and filters, as on the web). Also found and fixed during this check: the sheet's own window gave its status bar icons the system's theme (dark icons over a dark app on a light system), and the activity first set the bars for the system's theme.

**Open item (OBS-01, still open on 3 December 2026).** In the final capture of Today with a light app on a dark system, the clock, signal and battery icons are dark as the app asks, but the Wi-Fi and notification icons stayed white. The same combination was fully dark on 25 November and in the New task sheet capture, so it looks like the emulator's system UI not recolouring icons it redrew after the theme switch, but that is not established. It needs a check on a physical device. The contrast check measures the clearest icon, so it does not catch a single icon left in the wrong colour.

**Observation, not changed.** The Android empty state is slightly tighter than the web prototype (48 dp vertical padding and a 120 dp stage, against 56 px and 136 px on the web). It was accepted on 3 December 2026 for the portfolio delivery as a low-priority visual refinement (OBS-03) and stays in the backlog.

**Platform-specific difference (PO-01, approved 3 December 2026).** The native Android app scrolls the date line, progress and filters away with the list, as the standard Compose large top app bar does; the Android web prototype keeps them pinned. Both are intentional.

**Test counts at `feccdc2`.** Android: 15 unit tests (the Gradle unit test task passed; per-test reports are in the build's `android-outputs` artifact) and 16 instrumented tests ("OK (16 tests)" on the emulator), lint 0 errors and 10 warnings (dependency versions and one existing API note, unchanged). iOS: 25 (11 unit, 14 UI), last run on 25 November 2026 and not rerun, as nothing in `ios/` changed. Web: 93, not rerun, as nothing in `web/` changed. `SaveQueueTest.writesNeverOverlapAndTheLatestValueWins` submits 200 values and checks that no two writes overlap, that writes keep their order, that the last value is written and that waiting values are merged.

### UAT refinements (2 and 3 December 2026, merged into `main` on 3 December)

Findings A to H from the final senior design review, a Screenshot Quality Gate for the Screenshots workflow, and the restoration of the Android review screenshots. From manual UAT on 3 December: MUAT-01, the iOS web New Task and Edit Task sheets now follow the native iOS 26.2 large sheet (the screen behind stays full size and is dimmed; the sheet starts directly below the status bar), and OBS-04, the Android sheet captures now wait, bounded and recorded, for the status bar icons the app requests. See [`web/docs/uat-refinement.md`](web/docs/uat-refinement.md) and [`ci/screenshot-gate/README.md`](ci/screenshot-gate/README.md). The UI test counts become Android 17 and iOS 15 (one new test each, for completing from Task Details). The web suite has 110 tests. Manual UAT has not been run.

Kept native on purpose: the iOS toast and the Android snackbar each use their platform's timing; on Android, deleting is done from the task details; the date pickers are the system ones. Web-only features (Reset demo, the platform switch, device frames, the 404 page and the browser-specific accessibility fixes D-04 to D-06) are not part of the apps.

Debug builds have a demo mode with the prototype's sample tasks, used for screenshots (`ios/DailyTasks/DemoData.swift`, `android/.../ui/DemoLaunch.kt`). Release builds don't include it.

Releases are built, signed and uploaded by the "iOS release" and "Android release" workflows (Actions tab). Setup steps: [`store/release-checklist.md`](store/release-checklist.md). Signing keys live only in GitHub secrets; nothing secret is committed.
