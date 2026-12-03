# Daily Tasks: web prototypes

Two interactive prototypes of the same to-do app, one following Apple's Human Interface Guidelines and one following Material Design 3. They share one data model and one set of business rules, and they run as a static website: no server, no accounts, no third-party requests.

| Route | What it is |
| --- | --- |
| `/` | Landing page with links to both prototypes |
| `/ios/` | Daily Tasks for iOS |
| `/android/` | Daily Tasks for Android |

These are web prototypes, not native apps. They are live at [https://daily-tasks-app-489.pages.dev/](https://daily-tasks-app-489.pages.dev/) ([iOS](https://daily-tasks-app-489.pages.dev/ios/), [Android](https://daily-tasks-app-489.pages.dev/android/)). The native SwiftUI and Jetpack Compose apps in `../ios` and `../android` are functional implementations of the same product, not released to the app stores; they aren't needed for these pages.

## Architecture

**One application, shared core, two platform interfaces.**

```
web/
├── src/
│   ├── shared/              used by both platforms
│   │   ├── core.js          data model, date rules, grouping, validation, storage, sample tasks, reset
│   │   ├── support.js       Claude Design runtime: renders the .dc page templates with React
│   │   ├── Mascot.dc.html   Tally, the mascot component (shared colour roles)
│   │   ├── tally-motion.js  Tally's animations (respects reduced motion)
│   │   └── icon.svg
│   ├── ios/                 iOS interface layer
│   │   ├── index.html       markup, styles and interaction logic for iOS
│   │   └── fonts/           Inter (fallback for SF Pro on non-Apple devices)
│   ├── android/             Android interface layer
│   │   ├── index.html       markup and interaction logic using Material 3 components
│   │   ├── _ds/             the Material 3 design system (components, tokens, self-hosted Roboto)
│   │   └── assets/          shapes
│   ├── vendor/              React 18.3.1 (self-hosted, same files the runtime would load from a CDN)
│   └── site/                landing page
├── build.mjs                assembles dist/ (no dependencies)
├── serve.mjs                local preview server (no dependencies)
├── tests/run.mjs            functional, responsive and accessibility tests (Playwright + axe-core)
├── tools/capture.mjs        portfolio screenshots from the real prototypes
└── docs/                    testing checklist, accessibility report, design comparison, portfolio assets, case study
```

**What is shared (`core.js`)**: the task model; date logic (due-date buckets, relative labels); the sorting and grouping into Overdue, Today, Upcoming, No date and Completed; row subtitles; the All done rule; form validation (title required, no past dates except a task's existing date); `localStorage` persistence with schema versioning, recovery from unreadable data and an in-memory fallback when storage is blocked; the sample tasks; and Reset demo.

**What is platform-specific (`ios/index.html`, `android/index.html`)**: layout, components, navigation, menus, dialogs, date pickers, typography, colour tokens and gestures. Each page calls the core for every rule, so a change to the rules applies to both versions.

**Why the pages keep the Claude Design format**: both prototypes were designed as Claude Design pages (`.dc.html`: an HTML template plus a small logic class). Keeping that format preserves the reviewed designs and their accessibility work exactly. The runtime (`support.js`) renders them with React in the browser; there is no build step for the pages themselves. React is self-hosted, so the runtime never contacts a CDN.

**Storage**: each prototype keeps its own data in `localStorage` (`dailyTasks.ios.tasks`, `dailyTasks.android.tasks`, plus each platform's theme and welcome-screen flags). Nothing is sent anywhere. Visitors can restore the starting state with **Reset demo** in the app's menu.

**Layout**: on desktop the app is shown in a device frame with a small page header (scaled down to fit shorter windows). On phones, narrow windows and iframes the app fills the screen and respects safe areas. This is decided in `core.shellLayout`.

## Run it locally

Requires Node.js 18 or later.

```bash
cd web
node build.mjs          # builds dist/
node serve.mjs          # http://localhost:4173/
```

## Tests

```bash
cd web
npm ci
npx playwright install chromium   # first time only
npm test                          # builds, then runs tests/run.mjs
```

The suite covers creating, editing, completing (with Undo), filtering, dating, deleting (with Undo) and resetting on both platforms; saving across reloads; keyboard use of menus, dialogs and date pickers; focus management; responsive layouts at 320, 390 and 1440 px, phone landscape and 200% zoom; focus never hidden behind floating controls (WCAG 2.4.11); target size (WCAG 2.5.8); text spacing; reduced motion; blocked storage; and axe-core accessibility checks in light and dark. Results are written to `tests/results.json` and screenshots to `tests/screens/`. GitHub Actions runs it on every push (`.github/workflows/web.yml`).

### Documentation

| File | What it is |
| --- | --- |
| [`docs/testing-checklist.md`](docs/testing-checklist.md) | Functional testing checklist, marking which checks are automated |
| [`docs/accessibility-report.md`](docs/accessibility-report.md) | What was tested, issues found and fixed, remaining limitations |
| [`docs/design-comparison.md`](docs/design-comparison.md) | iOS and Android differences and the reasons for them |
| [`docs/portfolio-assets.md`](docs/portfolio-assets.md) | Screenshots and assets for the case study |
| [`docs/case-study.md`](docs/case-study.md) | Case study draft |
| [`docs/screens/`](docs/screens/) | Screenshots captured from the prototypes (`node tools/capture.mjs`) |

### Review states

For screenshots and design review, these URL parameters show states that are hard to reach otherwise. They use throwaway data and never change what is saved:

| Parameter | Shows |
| --- | --- |
| `?state=empty` | The empty list |
| `?state=loading` | The loading state (Tally appears after one second) |
| `?state=error` | The load error, with a Try again that succeeds |
| `?state=error-retry-fails` | The load error where Try again fails again |
| `?state=save-error` | Creating a task fails once, then succeeds |

## Deploy (free static hosting)

The site is the `web/dist` folder. Any static host works. Recommended: **Cloudflare Pages** (free, works with a private GitHub repo).

1. Sign in at dash.cloudflare.com (a free account is enough) > Workers & Pages > Create > Pages > Connect to Git.
2. Authorise GitHub and pick the `daily-tasks-app` repository.
3. Build settings:
   - Framework preset: **None**
   - Build command: `cd web && node build.mjs`
   - Build output directory: `web/dist`
4. Save and Deploy. You get a URL such as `https://daily-tasks.pages.dev`, with the prototypes at `/ios/` and `/android/`. Every push to `main` redeploys.
5. Optional: Custom domains > add a subdomain of your site (for example `tasks.akiskounellis.com`).

`dist/_headers` sets security headers and caching for Cloudflare Pages. Other hosts ignore it.

**GitHub Pages** also works, but on a private repository it needs a paid GitHub plan. **Netlify** works with the same build command and output directory.

### Embedding in Framer

Use an Embed (iframe) component with the URL of `/ios/` or `/android/`. Inside an iframe narrower than 640 px, the app fills the frame without the device mockup, so you can place it inside your own device frame in Framer. A phone-shaped embed of about 390 × 844 works well.
