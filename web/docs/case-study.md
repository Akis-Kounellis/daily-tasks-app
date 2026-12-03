# Daily Tasks: Cross-Platform Interactive Prototypes

*Case study draft, first written 21 November 2026; facts updated on 3 December 2026 to match the final implementation on `main` (sheet presentation, Undo, native status, test counts, links). The working draft is kept as a Claude Doc; the italic prompts below are still for the author.*

**Draft for review.** Every statement below comes from the project's code, commit history, test results and documentation. Nothing about research, users or outcomes has been added. Where the case study needs facts only you have, such as your reasoning, timeline or feedback from others, it says so in *italics*, and the full list is in the last section.

## 1. Project Overview

Daily Tasks is a small to-do app designed twice: once for iOS, following Apple's Human Interface Guidelines, and once for Android, following Material Design 3. Both versions are live, interactive web prototypes that share one data model and one set of rules, and differ only where the platforms differ.

Visitors can create, edit, date, complete, filter and delete tasks. Their changes are saved in the browser, and a Reset demo option restores the starting state. The prototypes run as a static website with no server, accounts or third-party requests.

The project was built with AI-assisted development: I set the direction, made the design and accessibility decisions and reviewed the results, and Claude (Anthropic's AI model) wrote and debugged most of the code.

| | |
| --- | --- |
| Platforms | iOS and Android, as web prototypes for phone and desktop browsers |
| Design systems | Apple HIG (iOS 26 design language), Material Design 3 |
| Built with | HTML, CSS and JavaScript; React 18 (self-hosted); browser storage |
| Testing | Web: Playwright and axe-core (110 tests). Native: XCTest and XCUITest on an iOS Simulator, JUnit and Compose UI tests on an Android emulator. All run automatically on GitHub Actions |
| Timeline | *November 2026, from the first commit (8 Nov) to the current version (21 Nov). Add any earlier design work.* |

## 2. Problem & Design Objectives

The goal was to show how one product should adapt to two platforms, as working software rather than static mock-ups, without releasing native apps to the App Store or Google Play.

A to-do app was chosen because its flows are familiar, which keeps attention on the platform adaptation, feedback and accessibility rather than on learning a new domain. *Confirm or replace this reason with your own.*

The objectives were:

1. **Two platform-appropriate interfaces.** Each version should feel familiar on its platform, without differences added only to make the two look different.
2. **One product underneath.** The same data, rules, states and copy, so a change to the rules applies to both.
3. **Fully working, not a click-through.** Real creation, editing, dates, validation, persistence and undo.
4. **Accessible by design.** WCAG 2.2 AA as the target, with testing rather than assumptions.
5. **Free to host and simple to maintain.** Static files, minimal dependencies.
6. **Transparent AI collaboration.** A clear record of what the designer decided and what the AI implemented.

*This project has no user research or usability testing behind it. If you have any, such as informal feedback on the prototypes, add it here; otherwise keep the case study framed as a design and implementation exercise.*

## 3. My Role & Responsibilities

I was the sole designer and product owner. Claude was the implementation partner. The split followed one rule: decisions about the product and its users were mine; turning those decisions into working, tested code was largely Claude's.

| Area | Me (designer) | Claude (AI-assisted) |
| --- | --- | --- |
| Product | Vision, scope, features, what to keep and cut | Pointed out gaps and inconsistencies for me to decide on |
| Visual design | Colour direction (chose 1c "Warm & Editorial"), Tally the mascot, layout and art direction | Built the screens from the approved designs |
| Platform adaptation | Decided to follow HIG and Material 3, and reviewed each adaptation | Proposed platform patterns and implemented them |
| Accessibility | Set WCAG 2.2 AA as the target and required testing | Implemented fixes, wrote and ran the automated tests, measured contrast |
| Engineering | Approved the architecture and its constraints (static, free hosting, no new framework) | Wrote the shared core, both interfaces, the build, tests and documentation |
| Quality | Reviewed the prototypes and requested changes | Debugged and fixed issues, and reported what it could not test |
| Final approval | Yes | No |

*Check this table against what you actually did, and add anything missing, for example sketches, reviews, or changes you asked for.*

## 4. UX/UI Design Approach

The design started with the Android version in Material 3, then the same app was adapted to iOS. Both were designed as interactive prototypes on the Claude Design canvas before any web build existed.

**Visual identity.** Several colour directions were explored and direction 1c, "Warm & Editorial", was chosen: a terracotta brand colour (#994A2F in light mode, #FFB59B in dark). Tally, a small note-shaped mascot, gives the app a personality. Tally has seven moods (welcome, idle, empty, done, loading, error and offline), looks the same on both platforms, and its animations stop when the visitor prefers reduced motion.

**Structure.** One main screen, Today, answers "what needs my attention now?". Tasks are grouped into Overdue, Today, Upcoming, No date and Completed, with a progress bar and three filters (All, Active, Completed). Details, new task and edit task sit one step away.

**Feedback and error prevention.** Every action confirms itself. Completing a task from the Today list, and deleting a task, offer Undo. Completing or reopening from Task Details is confirmed in place, by the button's label, the status and an announcement, without a redundant Undo message. Deleting or discarding unsaved text asks first. The title is required and past dates are refused, with messages that say how to fix the problem. Edits to an already overdue task keep its existing date.

**Every state is designed.** First-run welcome, loading, load error with retry, save error, empty list, an empty filter, and "All done for today" each have their own screen or message, so the app never shows a blank or broken view.

*Add the reasoning behind these choices in your own words, for example why Today is the only main screen, or why Tally exists. That reasoning is what the case study needs most, and only you can provide it.*

## 5. Cross-Platform Design Decisions

The two versions share everything a user would recognise as "the product" and differ only where each platform has its own convention. The rule was: no difference just for the sake of looking different.

**Shared:** the task model and rules, screen structure, states, error messages, Undo and confirmations, the mascot, the brand colour and the accessibility behaviour.

**Adapted to each platform:**

| Element | iOS | Android |
| --- | --- | --- |
| Filters | Segmented control | Filter chips |
| Task list | Inset grouped list | Material list with section headers and count badges |
| New task | Large sheet over the dimmed screen it came from, which stays full size (as on iOS 26) | Modal bottom sheet |
| Edit task | Sheet | Full-screen dialog |
| Date picker | Inline calendar card | Material 3 modal date picker |
| Feedback | Floating toast | Snackbar |
| Confirmations | iOS alert, destructive action in red | Material dialog with an icon |
| Delete from list | Swipe left, plus Delete in details | Delete in details only |
| Typeface | SF Pro on Apple devices, Inter elsewhere | Roboto |
| Text case | Title Case ("Mark as Complete") | Sentence case ("Mark as complete") |

**Architecture:** the iOS interface (`ios/index.html`) and the Android interface (`android/index.html`) both call one shared core (`shared/core.js`) for the task model, due-date groups, sorting, validation, the All done rule, saving, sample tasks and Reset demo. The core saves to browser storage, with a separate store per platform. A change to a rule, such as how tasks are grouped, is made once in the core and applies to both versions. (The Claude Doc version of this draft shows this as a diagram.)

One decision came from review rather than from the guidelines: the floating "New Task" button on iOS was moved to the bottom right at my request, matching the Android position.

*Explain the reasoning behind the two or three differences you find most interesting. The design comparison document (`design-comparison.md`) gives the platform convention behind each row as a starting point.*

## 6. AI-Assisted Development Workflow

Claude did most of the building; I steered, checked and decided. The work moved through short loops: I gave a direction or asked a question, Claude implemented and tested it, and I reviewed the result and set the next step.

**How the project moved:**

1. **Design prototypes (canvas).** Material 3 version first, then "the same exact app but with Apple's design system". I asked for a bug review and a WCAG review, asked for the iOS add button to move to the right, and asked Claude to check that Tally's colours matched the Android version (it compared 122 colour values per theme and found no differences).
2. **Native implementations.** Claude built native SwiftUI and Jetpack Compose versions, later synchronised with the approved web prototypes, with automated builds, unit tests, UI tests and screenshot capture. I decided not to publish them to the app stores: they are functional implementations, not released apps.
3. **Web prototypes, in six phases I defined:** audit, core functionality, platform adaptations, accessibility and QA, deployment preparation, and documentation. Each phase was verified before the next began.

**What Claude did:**

- **Implementation:** moved duplicated logic into one shared core; added saving, Reset demo, routes and a responsive layout; self-hosted React and the fonts so the site makes no third-party requests.
- **Debugging:** for example, tasks weren't saving because the design runtime's update method doesn't pass the previous state, so the save logic had to compare against the last saved copy instead.
- **Testing:** wrote the automated tests and ran them on every change (44 at the first web release; 110 web tests, plus the native unit and UI tests, in the final version).
- **Repetitive work:** screenshot capture, documentation drafts and the release workflows.

**Where human judgement mattered:**

- **Scope:** dropping the store release in favour of portfolio prototypes was my decision.
- **Constraints:** keeping the existing design and avoiding a framework rewrite. Claude kept the original page format for that reason, and the README explains why.
- **Honesty:** when I asked whether the app was "100% WCAG passed", the answer separated what had been tested from what hadn't. I set the same standard for this case study: no claims without evidence.

*Add your own view: where the AI saved time, where you had to correct or redirect it, and what you would do differently. A specific example of a correction would strengthen this section.*

## 7. Accessibility & Quality Assurance

The target was WCAG 2.2 AA, and the rule was to test rather than assume. In the final version all 110 web tests pass, including 36 axe-core runs with 0 violations, in Chromium. Screen-reader, Safari and real-device testing haven't been done yet, so the prototypes are not claimed to be WCAG compliant.

**What was tested:**

- **Automated rule checks** (axe-core 4.10.2) on every key screen and state, light and dark, at desktop size, 390 px and 320 px, in phone landscape, and at 200% zoom.
- **Scripted keyboard flows:** creating a task, the date picker, menus, dialogs, focus moving to errors and headings, and focus returning to where it came from.
- **WCAG 2.2 additions:** focus never fully hidden behind floating controls (2.4.11) and targets at least 24 px (2.5.8).
- **Text spacing, reflow and reduced motion.**
- **Manual checks:** reading the accessibility tree, and measuring contrast by hand wherever axe couldn't decide (lowest result 4.69:1).

**What the testing found and fixed (examples):**

- The Material design-system date picker exposed an incomplete grid. It became a listbox with full date names, one tab stop and announced month changes.
- Checkbox names and progress text were read twice by screen readers.
- Several controls sat outside page landmarks.
- On Android at phone width, a focused section header could be completely hidden behind the snackbar and add button. The list now keeps focused items clear of floating controls.

**Remaining limitations:** no VoiceOver, TalkBack or NVDA testing; Chromium only (no Safari or Firefox); no real devices; no testing with disabled users.

The full report, with every measurement, is in [`accessibility-report.md`](accessibility-report.md).

## 8. Final Interactive Prototypes

Both prototypes are published as a free static site on Cloudflare Pages. They are public demonstrations, not released native apps.

| | iOS | Android |
| --- | --- | --- |
| Link | [daily-tasks-app-489.pages.dev/ios/](https://daily-tasks-app-489.pages.dev/ios/) | [daily-tasks-app-489.pages.dev/android/](https://daily-tasks-app-489.pages.dev/android/) |
| Design language | Apple HIG, iOS 26 | Material Design 3 |

**What visitors can do:** create, edit, date, complete (with Undo from the list), filter and delete (with Undo) tasks; switch between light, dark and system appearance; switch to the other platform's version; and choose Reset demo to start over. Changes are saved in their browser only.

**How it appears:** on a laptop, each prototype sits in a device frame with links to the other version. On a phone, or inside a Framer embed, it fills the screen.

**Screens to include here:** the side-by-side comparisons of Today, the date picker and the delete confirmation, plus the desktop view. All of them are real captures, listed in [`portfolio-assets.md`](portfolio-assets.md).

## 9. Challenges, Limitations & Key Learnings

**Challenges**

- **Two design systems, one product.** Keeping the rules identical while letting each interface follow its own conventions meant separating logic from presentation. Moving the logic into a shared core made that possible.
- **Accessible components aren't automatically accessible.** The Material design-system components needed extra names, roles and states, and the date picker needed a different structure. Using a design system didn't remove the need to test.
- **Automated checks have blind spots.** axe-core reported no violations, but the hidden-focus issue was only found by a scripted check written for WCAG 2.4.11. The duplicate screen-reader announcements were only found by reading the accessibility tree.

**Limitations**

- The web prototypes are not native apps: no notifications, widgets, haptics, sync or system font-size support. The native apps exist but are not released to the app stores and have not been tested on physical devices.
- Tasks have dates but no times.
- Data lives in one browser only.
- No user research, usability testing or screen-reader testing has been done.

**Key learnings**

*This part should be yours. Some questions to answer: What did designing the same flow twice teach you about each platform? Where did AI-assisted development change how you worked, and where did it need your judgement most? What would you test with real users first?*

## Evidence still needed from you

These gaps can't be filled from the project files. Each one would make the case study stronger, and none should be invented.

- [ ] Your reasoning for the main design choices: Today as the only main screen, Tally, colour direction 1c (section 4)
- [ ] Why you chose a to-do app for this project (section 2)
- [ ] Any feedback from other people, even informal, or a clear statement that there was none (section 2)
- [ ] Earlier design work, sketches or references from before the first commit on 8 November (section 1)
- [ ] A specific moment where you corrected or redirected the AI (section 6)
- [x] The two public links, after publishing on Cloudflare Pages (section 8)
- [ ] Key learnings, in your own words (section 9)
- [ ] Optional: a VoiceOver or TalkBack pass on your own phone, which would let section 7 report real screen-reader results
