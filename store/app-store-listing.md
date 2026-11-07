# App Store listing (iOS)

Paste these into App Store Connect. Character limits are Apple's.

## App information

| Field | Value | Limit |
| --- | --- | --- |
| Name | Daily Tasks | 30 |
| Name, if taken | Daily Tasks: Tally To-Do | 30 |
| Subtitle | A calm to-do list for today | 30 |
| Bundle ID | com.akiskounellis.dailytasks | |
| SKU | dailytasks-ios-001 | |
| Primary category | Productivity | |
| Secondary category | Lifestyle (optional) | |
| Content rights | Does not contain third-party content | |
| Age rating | 4+ (answer "None" to every question) | |
| Price | Free | |

## Version text

**Promotional text** (170):

> Plan today without the noise. Add a task, tick it off, and let Tally celebrate with you when the day's list is done.

**Description** (4000):

> Daily Tasks is a simple, focused to-do list for the day in front of you.
>
> See what is overdue, what is due today and what is coming up, all on one screen. Tick tasks off with a tap, undo if you change your mind, and watch your progress for the day fill up. When everything due today is done, Tally, the app's notecard mascot, celebrates with you.
>
> FEATURES
> • Today view grouped into Overdue, Today, Upcoming, No date and Completed
> • Filter by All, Active or Completed
> • Due dates: Today, Tomorrow, any future date, or no date
> • Notes on every task
> • Undo for completing, reopening and deleting
> • Light, Dark or match your device
> • Works offline. No account needed
>
> PRIVATE BY DESIGN
> Your tasks never leave your phone. No sign-in, no tracking, no ads, no analytics.
>
> ACCESSIBLE
> Built for VoiceOver, Dynamic Type, Reduce Motion and full contrast in light and dark.

**Keywords** (100, comma separated, no spaces):

```
todo,to-do,tasks,checklist,planner,reminders,productivity,daily,organizer,list,simple,focus,routine
```

**What's New** (version 1.0.0): First release.

## URLs

| Field | Value |
| --- | --- |
| Support URL | A page with your contact details (for example on akiskounellis.com) |
| Privacy Policy URL | Public URL where `store/privacy-policy.md` is published |
| Marketing URL | Optional |

## App Privacy ("nutrition label")

- Data collection: **"No, we do not collect data from this app."**
- Result shown on the store: **Data Not Collected**.
- The privacy manifest (`ios/DailyTasks/PrivacyInfo.xcprivacy`) matches: no tracking, no collected data. It declares UserDefaults use (reason CA92.1, the app's own settings).

## Export compliance

The app uses no encryption. `ITSAppUsesNonExemptEncryption = NO` is already set, so App Store Connect won't ask on each upload.

## App Review notes

> No account or sign-in is needed. All data is stored locally on the device. To see the main features: tap Get Started, add a task with New Task, then tick it off to see progress and the Undo option.

## Screenshots needed

- iPhone 6.9" display (1320 × 2868 or 1290 × 2796): at least 3, up to 10.
- Take them from the Simulator in Xcode (iPhone 17 Pro Max): File > Save Screen.
- Suggested set: Welcome, Today with tasks, New Task sheet, Task Details, All done card, Dark mode.

## Graphics in this repo

- `store/graphics/app-store-icon-1024.png` (also inside the app's asset catalog)
