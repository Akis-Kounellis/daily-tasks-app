# Material 3 Design System

A reusable, token-driven implementation of **Google Material Design 3 (M3, incl. M3 Expressive)** built strictly from the attached Figma file **"Material 3 Design Kit (Community).fig"**. Intended as the foundation for future Android / mobile-first app projects: semantic colour roles, the M3 type scale, the shape scale, elevation, state layers, ~45 React components and an interactive mobile UI kit.

## Sources
- Figma: `Material 3 Design Kit (Community).fig` (mounted read-only; 34 pages — Getting started, Table of contents, Avatars, Icons, Examples, Shape, Styles, Utilities and 26 component pages from App bars to Tooltips). No public URL was provided.
- No codebase, GitHub repo or slide deck was attached.
- The file is the source of truth; public M3 docs were only used to sanity-check values read from the file.

## Index
- `styles.css` — global entry (imports only).
- `tokens/fig-tokens.css` — all 309 Figma Variables (M3 197 colour, Typescale 90, Shape 10, Font theme 7, Ungrouped 5) with every mode: Light / Dark / Medium & High contrast, Monochrome, 13 hue themes (Pink…Purple, LT/DT), Wireframe.
- `tokens/m3.css` — semantic aliases `--md-sys-color-*`, `--md-sys-shape-corner-*` (px), `--md-sys-elevation-0…5`, state-layer opacities, focus ring, motion, spacing.
- `tokens/typography.css` — `--md-sys-typescale-<role>-*` + `.md-typescale-<role>[-emphasized]` classes (15 roles × 2).
- `tokens/fonts.css` — Roboto / Roboto Flex / Roboto Mono (Google Fonts). `tokens/base.css` — body + link defaults.
- `components/<group>/` — React components (`.jsx` + `.d.ts` + `.prompt.md`), one CSS file and one card per group.
- `guidelines/` — 24 foundation specimen cards (colour, type, shape, elevation, spacing, motion, brand).
- `ui_kits/examples-app/` — interactive mobile recreation of the kit's Examples page.
- `assets/avatars/` (30 "3D Avatars" + placeholder), `assets/images/` (kit image/media placeholders), `assets/shapes/` (35 Material shapes).
- `SKILL.md` — Agent Skill entry point. `thumbnail.html` — project tile.

## Components
Window namespace: `window.Material3DesignSystem_000db0`.

- **actions/** — Button, IconButton, FAB, ExtendedFAB, FABMenu, SplitButton, ButtonGroup, SegmentedButton
- **communication/** — Badge, LinearProgress, CircularProgress, LoadingIndicator, Snackbar, Tooltip, RichTooltip
- **containment/** — Avatar, Card, Carousel, Dialog (+ Scrim), FullScreenDialog, Divider, List, ListItem, BottomSheet, SideSheet
- **navigation/** — TopAppBar, BottomAppBar, NavigationBar, NavigationRail, NavigationDrawer, Tabs, SearchBar, SearchView, Toolbar, Menu (+ MenuItem)
- **selection/** — Checkbox, Radio, Switch, Slider, Chip, DatePicker, TimePicker
- **inputs/** — TextField
- **icons/** — Icon (121 glyphs)

### How the Figma inventory maps to components
METADATA lists **548 component sets + 525 standalone symbols** (the compiler counts 813 families). The overwhelming majority are Figma-only plumbing, not public components: per-state/per-size variants (`Size=Large, State=Hovered`), `.Building Blocks/*` sub-parts (state layers, handles, tracks, calendar cells, hour lines, nav items, menu list items, label/icon button cells), keyboard and device-frame utilities, documentation headers, 30 avatar images and ~140 icon symbols. Each public family is implemented once with its Figma variant axes exposed as props:

| Figma page / family | Component · props covering the variant axes |
|---|---|
| Buttons › Button, Toggle button, Label Buttons (togglable) building blocks | `Button` variant · size xs–xl · shape · selected · disabled |
| Buttons › Icon button (+ togglable building blocks) | `IconButton` variant · size · width · shape · selected |
| Buttons › FAB / Extended FAB / FAB menu | `FAB`, `ExtendedFAB`, `FABMenu` size · color |
| Buttons › Split button / Button groups / Segmented (Baseline) | `SplitButton`, `ButtonGroup` (standard/connected), `SegmentedButton` (density) |
| Badges / Loading & progress / Snackbar / Tooltips | `Badge`, `LinearProgress`, `CircularProgress`, `LoadingIndicator`, `Snackbar`, `Tooltip`, `RichTooltip` |
| Avatars / Cards / Carousel / Dialogs / Dividers / Lists / Sheets | `Avatar`, `Card`, `Carousel`, `Dialog`, `FullScreenDialog`, `Divider`, `List`, `ListItem`, `BottomSheet`, `SideSheet` |
| App bars / Navigation / Tabs / Search / Toolbars / Menu | `TopAppBar`, `BottomAppBar`, `NavigationBar`, `NavigationRail`, `NavigationDrawer`, `Tabs`, `SearchBar`, `SearchView`, `Toolbar`, `Menu` |
| Checkboxes / Radio button / Switch / Sliders / Chips / Date-time pickers / Text fields | `Checkbox`, `Radio`, `Switch`, `Slider`, `Chip`, `DatePicker`, `TimePicker`, `TextField` |
| Icons | `Icon` |
| Shape › 35 shapes | SVG assets in `assets/shapes/` |
| Utilities (Focus indicator, Scrim, Status bar, Device frame) | focus ring tokens · `Scrim` · UI kit `DeviceFrame` |

### Not imported / approximated (please review)
- **Deprecated sets** (`?Deprecated? Button / FAB / Icon button`, Navigation › Deprecated) — skipped.
- **Keyboards** (Utilities › Configuration Alphanumeric/Keypad/Numeric…) — not built (OS chrome, not app UI).
- **Window-size-class frames** and all `*-Web` example frames — not recreated; only mobile examples.
- **LoadingIndicator** shape morph approximated with CSS border-radius keyframes (real kit morphs between the 7 Material shapes).
- **Wavy progress indicators**, **range / vertical / centered sliders**, **date range / input-mode date picker**, **24-hour / input time picker**, **expressive "segmented" & swipe list items**, **accordion list items**, **carousel keyline morphing** — not reproduced or approximated.
- **Elevation 2 & 5** shadows are M3 spec values (the kit's Styles page shows only level 1; levels 2/3/4 were confirmed in Menu/FAB frames).
- **Icons**: 121 of the kit's glyphs extracted as SVG; `List` and `VolumeUp` had no decodable geometry and are missing.
- **Material shape `circle.svg`** was re-drawn from the frame geometry (no vector in the file).
- Figma `Font theme` weight variables are strings ("Regular", "Medium", "SemiBold"); they are mapped to 400 / 500 / 600 in `typography.css`.

### Checker warnings that are intentionally left open
- **"SemiBold" / "Medium" / "Regular" have no @font-face** — these are the kit's *Font theme* weight-name variables (`--static-weight-*`), not font families. They are kept verbatim; `tokens/typography.css` maps them to 400 / 500 / 600 on Roboto. Nothing to upload.
- **"Flow Circular" has no @font-face** — used only by the kit's `Wireframe` mode (`:root[data-mode="wireframe"]`). Upload the font if you need that mode to render as designed; otherwise it falls back to the system sans.
- **"813 families vs 47 components"** — the 813 count includes every variant/state set and `.Building Blocks/*` sub-part (see the mapping table above). Building blocks (state layers, handles, tracks, calendar cells, hour lines, nav/menu/list-item cells, app-bar content slots, button-group elements, label/icon-button state cells) are internal parts of the 47 public components, not separately usable components; deprecated sets, keyboards, device frames, doc headers, avatar images (→ `assets/avatars`), icon symbols (→ `Icon`) and shapes (→ `assets/shapes`) are covered as assets or skipped as listed.

### Intentional additions
- `Scrim` (exported from Dialog) — modal backdrop; the kit has it under Utilities.
- `Icon` — wrapper that renders the kit's extracted glyph set.

---

## CONTENT FUNDAMENTALS
M3 is a system, not a brand voice — the kit's own copy is placeholder-first and instructional:
- **Placeholders are literal role names**: "Label", "Headline", "Title", "Supporting text", "Section title", "Artist / Song", "Published date". Keep them as-is in specs; replace with real copy in products.
- **Sentence case everywhere** — buttons ("Download", "Save", "Cancel"), titles ("Section title", "Select date"), menu items ("Cut", "Share"). No Title Case, no ALL CAPS (M2's uppercase buttons are gone).
- **Short, verb-led actions**: "Undo", "Save", "Learn more", "Delete". Dialog actions are text buttons on the right: dismissive first, confirming last.
- **Second person, plain, calm**: snackbars state the result ("Photo archived", "Message sent"); dialogs ask a direct question ("Delete item?") with one supporting sentence.
- **Supporting text** is one or two lines (Body Medium, on-surface-variant); long body copy uses Body Large.
- Metadata uses bullets: "Today • 23 min".
- **No emoji** in UI; the kit never uses them. Numbers in badges cap at "999+".

## VISUAL FOUNDATIONS
- **Colour**: tonal scheme generated from a seed (baseline purple `#6750A4`). Use *roles*, never raw hex: primary for key actions, secondary-container for selection indicators (nav, chips, menus), tertiary for contrasting accents, error for errors/badges. Surfaces are a 5-step container ladder (lowest → highest) instead of tinted elevation overlays. Every component also works in Dark and in the 13 hue modes + contrast modes from `fig-tokens.css` (`data-theme="dark"` / `.dark`, `data-mode="blue-lt"` on `:root`).
- **Type**: Roboto for both brand and plain faces (Font theme defaults). 15-role scale: Display 57/45/36, Headline 32/28/24, Title 22/16/14, Body 16/14/12, Label 14/12/11. Expressive "emphasized" variants step weight up (400→500, 500→600).
- **Shape**: 10 corner tokens 0/4/8/12/16/20/28/32/48/full. Buttons are pills by default; square variants use 12–28px; **pressed state morphs corners tighter** (e.g. 20→8). Toggle selection swaps round↔square. Cards 12, dialogs/sheets 28, chips 8, menus 4, text fields 4 (top only for filled). 35 expressive Material shapes are provided for avatars/media masks and decoration.
- **Elevation**: two-shadow pairs (key 30% + ambient 15%). Level 1 cards/elevated buttons, 2 menus/rich tooltips, 3 FABs/dialogs/floating toolbars, 4 FAB hover. Most surfaces are flat and separated by container tone, not shadow.
- **State layers**: an overlay of the content colour at 8% hover, 10% focus, 10% pressed, 16% dragged. Disabled = 10% on-surface container + 38% on-surface content. Focus = 3px secondary ring offset 2px (kit "Focus indicator").
- **Borders**: 1px `outline-variant` for outlined buttons/cards/chips; 1px `outline` for text fields, segmented buttons, switch track; dividers 1px outline-variant.
- **Backgrounds & imagery**: plain surface colour; no gradients, textures or patterns. Imagery is full-bleed inside rounded containers (16–28px). The kit only ships neutral grey shape placeholders and playful 3D avatars — products supply real photography.
- **Transparency & blur**: only for scrims (32% scrim) and state layers. No glass/blur effects.
- **Motion**: expressive springs (fast spatial for shape morphs, standard easing `cubic-bezier(.2,0,0,1)` for colour/opacity). Indicators expand from centre, FAB menu fans upward, switch handle grows 16→24 (28 pressed).
- **Layout**: compact window 412dp examples; 16px side margins; app bar 64 (small) / 112 (medium) / 120 (large); nav bar 64; touch targets ≥48px. App bars become `surface-container` on scroll; nav bar/toolbar are fixed to edges.
- **Cards**: elevated (container-low + level 1), filled (container-highest, no shadow), outlined (surface + 1px outline-variant); 12px radius; hover adds a state layer.

## ICONOGRAPHY
- The kit uses **Material Symbols** (Rounded/Outlined style, 24px, weight 400, optical size 24) as vector symbols on its Icons page; a few frames reference the *Google Symbols* font.
- 121 glyphs were extracted programmatically to `components/icons/icons-glyphs.js` and render via `<Icon name="…" />` with `currentColor`. Filled/outlined pairs exist (`Star`/`StarFilled`, `Bookmark`/`BookmarkFilled`, `Folder`/`FolderFilled`, `PlayArrow`/`PlayArrowFilled`) — use filled for selected/active states (nav bar active icon).
- Sizes: 24 default; 18 in chips & segmented buttons; 20 in XS/S buttons; 28/32/36/40 in larger FABs/buttons.
- Icon colour follows the container's on-colour (on-surface-variant by default, primary/on-secondary-container when selected).
- No emoji, no unicode-character icons, no PNG icons. For glyphs outside the 121 set, use the Material Symbols webfont from Google Fonts (`Material Symbols Rounded`) — same family, so no visual substitution.
- No logo or brand mark exists in the source file; wordmarks render as plain type (`guidelines/brand-wordmark.html`).

## Fonts
Roboto, Roboto Flex and Roboto Mono load from Google Fonts. **Google Sans / Google Sans Text / Google Symbols** appear in some kit frames (nav labels, doc headers) but are proprietary and not shipped; components use Roboto per the kit's Font theme defaults. Upload the files if you need exact parity.
