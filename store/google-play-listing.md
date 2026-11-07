# Google Play listing (Android)

Paste these into Play Console. Character limits are Google's.

## Store listing

| Field | Value | Limit |
| --- | --- | --- |
| App name | Daily Tasks | 30 |
| App name, if taken | Daily Tasks: Tally To-Do | 30 |
| Short description | A calm to-do list for today. Private, offline, no account. | 80 |
| Package name | com.akiskounellis.dailytasks | |
| Category | Productivity | |
| Tags | To-do list, Productivity, Planner | |
| Price | Free | |
| Contains ads | No | |

**Full description** (4000):

> Daily Tasks is a simple, focused to-do list for the day in front of you.
>
> See what is overdue, what is due today and what is coming up, all on one screen. Tick tasks off with a tap, undo if you change your mind, and watch your progress for the day fill up. When everything due today is done, Tally, the app's notecard mascot, celebrates with you.
>
> Features
> • Today view grouped into Overdue, Today, Upcoming, No date and Completed
> • Filter by All, Active or Completed
> • Due dates: Today, Tomorrow, any future date, or no date
> • Notes on every task
> • Undo for completing, reopening and deleting
> • Light, Dark or system theme, with a themed icon on Android 13+
> • Works offline. No account needed
>
> Private by design
> Your tasks never leave your phone. No sign-in, no tracking, no ads, no analytics.
>
> Accessible
> Built for TalkBack, large fonts and full contrast in light and dark.

## Graphics

| Asset | File | Size |
| --- | --- | --- |
| App icon | `store/graphics/play-store-icon-512.png` | 512 × 512 |
| Feature graphic | `store/graphics/play-feature-graphic-1024x500.png` | 1024 × 500 |
| Phone screenshots | Take from the emulator or a phone | 2 to 8, 16:9 or 9:16, at least 1080 px on the short side recommended |

## App content (Policy section)

| Question | Answer |
| --- | --- |
| Privacy policy | Public URL where `store/privacy-policy.md` is published |
| App access | All functionality is available without special access |
| Ads | No, the app does not contain ads |
| Content rating (IARC questionnaire) | Category "Utility, Productivity, Communication or other"; answer No to every question. Expected rating: Everyone / PEGI 3 |
| Target audience | 13 and over (keeps the app outside the Families program) |
| News app | No |
| Government app | No |
| Financial features | None |
| Health | No |
| Data safety: collects data? | **No** |
| Data safety: shares data? | **No** |
| Data safety: encrypted in transit | Not applicable (no data is transmitted) |
| Data safety: deletion request | Not applicable (no data collected); users delete tasks in the app or uninstall |

## Technical facts (already set in the code)

- Targets Android 16 (API 36), the level Google Play requires for new apps since August 31, 2026. Minimum Android 8.0 (API 26).
- Upload format: Android App Bundle (`.aab`).
- No permissions requested.
- Backup rules include only `tasks.json` and the settings file.
