# Design comparison: iOS and Android

Both prototypes are the same product: the same tasks, rules, states, copy and mascot. They differ only where the two platforms' conventions differ, so each version feels familiar to people who use that platform. This document lists those differences and the reason for each. Screenshots for every row are in `docs/screens/compare/` and are listed in `portfolio-assets.md`.

The prototypes are websites styled after each platform's guidelines: Apple's Human Interface Guidelines (iOS 26 design language) and Google's Material Design 3. They are not native apps and don't use native controls.

The **Reason** column describes the platform convention each choice follows. Before using it in the case study, confirm each reason or replace it with your own.

## What is deliberately the same

| Area | Shared |
| --- | --- |
| Data and rules | One shared core (`src/shared/core.js`): task model, due-date grouping (Overdue, Today, Upcoming, No date, Completed), sorting, validation, the All done rule, storage and the sample tasks |
| Structure | Welcome, then Today (progress, filters, grouped list), task details, new task, edit task |
| Feedback | Every change confirms itself; complete and delete offer Undo; destructive and discard actions ask first |
| Errors | The same messages: "Enter a title for this task", "Choose today or a later date" |
| States | Loading, load error (with retry), save error, empty list, filtered empty, All done for today |
| Identity | Tally the mascot (identical colours on both platforms) and the terracotta brand colour from colour direction 1c |
| Accessibility | The same keyboard model, focus handling, announcements and contrast targets |

## Where they differ, and why

| Element | iOS | Android | Reason |
| --- | --- | --- | --- |
| Typeface | SF Pro on Apple devices; Inter elsewhere (self-hosted) | Roboto (self-hosted) | Each platform's system typeface. SF Pro's licence doesn't allow serving it as a web font, so Inter, which has similar proportions, stands in on non-Apple devices |
| Page title | Large title "Today" that collapses into a centred title on scroll | Material top app bar with a large title | Each platform's standard navigation header |
| Filters | Segmented control (All, Active, Completed) | Filter chips | iOS uses segmented controls to switch between views of one list; Material uses filter chips |
| List | Inset grouped list with rounded groups | Full-width Material list with section headers and count badges | Platform list styles |
| Add a task | Floating "New Task" button, bottom right | Floating action button (+), bottom right | The FAB is Material's primary action. On iOS, the floating button was moved to the bottom right at the designer's request, matching the Android position |
| New task | Large sheet sliding up over the dimmed screen it was opened from, which stays full size (as iOS 26) | Modal bottom sheet | iOS page sheets and Material bottom sheets are each platform's way to create content in context |
| Due date choice | List rows (Today, Tomorrow, Pick a Date..., No Date) with a checkmark | Chips with a check icon | iOS uses checkmark lists for single choice in forms; Material uses chips |
| Date picker | Inline calendar card with Cancel and Done | Material 3 modal date picker with header, Cancel and OK | Each platform's calendar pattern |
| Edit task | Sheet with close (X) and confirm (checkmark) buttons | Full-screen dialog with Save | Material recommends full-screen dialogs for longer edit forms on phones; iOS uses sheets |
| Confirmations | iOS alert with side-by-side buttons, destructive action in red | Material dialog with an icon and text buttons | Platform alert and dialog styles |
| Feedback | Toast floating above the content | Snackbar | Snackbars are Material's feedback component; iOS has no single standard, and a floating toast is the closest common pattern |
| Delete from the list | Swipe left to reveal Delete (plus Delete on the details page) | Delete on the details page only | Swipe actions on list rows are an established iOS pattern. On Android, swipe-to-dismiss is less consistent across apps, so it wasn't added |
| Appearance setting | Inside the More menu (System, Light, Dark) | Theme button in the top app bar, opening a dialog | Each app's existing design. Both offer the same three options |
| More options | Pull-down menu from the "..." button | Overflow menu from the three-dot button | Platform menu styles |
| Text case | Title Case for buttons and titles ("Mark as Complete") | Sentence case ("Mark as complete") | Apple and Google writing guidelines |
| Colours | Apple system colours, using the Increase Contrast values where the defaults fall under 4.5:1; terracotta as the tint | Material 3 colour roles from theme 1c (terracotta) | Each platform's colour system, with the same brand colour |

**Approved platform-specific difference (PO-01, 3 December 2026).** On the Android web prototype the progress row and filter chips stay pinned under the app bar while the list scrolls; in the native Android app the date line, progress and filters scroll away with the list. Rationale: native Android follows the standard Compose large top app bar, in which everything below the bar belongs to the scrolling list, as in other Material 3 apps, and gives the list more of a phone's height; the web prototype keeps progress and filters pinned so they stay in view inside a browser or device frame. Both are Material 3 patterns, and neither changes what a person can do. See [`uat-refinement.md`](uat-refinement.md).

## Not implemented

These are listed so that no screen is mistaken for a capability the prototypes don't have.

- **No due times.** Tasks have dates only, so neither prototype has a time picker.
- **No platform features.** There are no notifications, widgets, haptics, home-screen shortcuts, Siri or Google Assistant, or sync. The app does not install as an app (no web app manifest or offline mode).
- **No Dynamic Type or Android font scale.** These operating-system settings don't reach web pages the way they reach native apps; the prototypes respond to browser zoom instead.
- **Decorative device chrome.** The status bar and home indicator in the desktop device frame are drawings, not live system information.
