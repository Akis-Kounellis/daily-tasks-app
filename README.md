# Daily Tasks

**Daily Tasks** is a small to-do app with a mascot called Tally, designed for both iOS and Android. The main deliverable is a pair of interactive web prototypes (`web/`), one per platform, built for a portfolio case study. The repository also holds the original design prototypes and an exploratory native build of each app.

| Folder | What it is |
| --- | --- |
| `web/` | **Interactive web prototypes** for iOS and Android: one static site with a shared core, routes `/ios/` and `/android/`. This is the portfolio version. See [`web/README.md`](web/README.md). |
| `ios/` | Native iPhone app: SwiftUI, iOS 17+, Liquid Glass on iOS 26. Open `ios/DailyTasks.xcodeproj` in Xcode 26. |
| `android/` | Native Android app: Kotlin, Jetpack Compose, Material 3, Android 8.0+, targets API 36. Open `android/` in Android Studio. |
| `store/` | Privacy policy, App Store and Google Play listing text, store graphics and the release checklist. |
| `prototype/` | The design prototypes (Material 3 and iOS) the apps are built from. |

Every push to `main` builds and checks both apps on GitHub Actions (iOS build, Android tests, lint and build) and refreshes the screenshots on the `screenshots-ios` and `screenshots-android` branches. Store release isn't planned; if that changes, follow [`store/release-checklist.md`](store/release-checklist.md). The web prototypes have their own checks (`.github/workflows/web.yml`).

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
- Complete and reopen tasks, with Undo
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
| Design source | `prototype/Daily Tasks iOS.dc.html` | `prototype/Daily Tasks.dc.html` |

Debug builds have a demo mode with the prototype's sample tasks, used for screenshots (`ios/DailyTasks/DemoData.swift`, `android/.../ui/DemoLaunch.kt`). Release builds don't include it.

Releases are built, signed and uploaded by the "iOS release" and "Android release" workflows (Actions tab). Setup steps: [`store/release-checklist.md`](store/release-checklist.md). Signing keys live only in GitHub secrets; nothing secret is committed.
