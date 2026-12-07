---
phase: "01"
slug: "pixel-m3e-redesign"
status: draft
shadcn_initialized: false
preset: "Material 3 Expressive (Compose Multiplatform Pixel Tokens)"
created: "2026-12-06"
---

# Phase 01 — UI Design Contract (Pixel Material 3 Expressive)

> Visual and interaction contract covering PulseMusic's redesigned **Home Screen**, **Search Screen**, **Moods & Genres**, **Listen Together Lounge**, **Typography**, and **Touch/Scroll Motion** across Android, Desktop JVM, and iOS KMP targets (excluding Settings screens and full-screen Players per user scope).

---

## Design System

| Property | Value |
|---|---|
| Tool | Compose Multiplatform + Material 3 (`none` for shadcn/BoardUI CLI — Kotlin/Compose stack) |
| Preset | Pixel Material 3 Expressive (dynamic wallpaper tinting + tonal surface elevation) |
| Component library | `androidx.compose.material3` (`TopAppBar`, `SearchBar`, `Surface`, `PullToRefreshBox`) + in-repo Pixel M3E components |
| Icon library | `com.pulse.music.ui.icon.PulseIcons` (custom Material Rounded / Expressive vectors) |
| Font | `Poppins` multi-weight (`poppins_regular` 400, `poppins_medium` 500, `poppins_medium` 600, `poppins_bold` 700) via `Typo.kt` |

---

## Component Inventory

Enumerated by codebase inspection of `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/` and `ui/theme/Typo.kt` — 10 core Pixel M3E primitives — composeApp KMP — 2026-12-06.

| Component | Import path | Notes |
|---|---|---|
| `PixelTypography` | `com.pulse.music.ui.theme.PixelTypography` | Expressive display/eyebrow/section/card/chip/genre typography tokens |
| `PixelSectionHeader` | `com.pulse.music.ui.component.PixelSectionHeader` | Tracked uppercase eyebrow + bold title + optional subtitle + trailing action slot |
| `PixelTonalIconButton` | `com.pulse.music.ui.component.PixelTonalIconButton` | Circular tonal pill (`CircleShape`, `40.dp` container) with `PixelTapScaleNode` press feedback |
| `PixelQuickPillButton` | `com.pulse.music.ui.component.PixelQuickPillButton` | Pill shortcut (`CircleShape`) with icon + label for Home shortcuts and Search scope pills |
| `PixelExpressiveSurfaceCard` | `com.pulse.music.ui.component.PixelExpressiveSurfaceCard` | `28.dp` squircle `surfaceContainerLow` card grouping shelves without drop shadows |
| `PixelRankPill` | `com.pulse.music.ui.component.PixelRankPill` | Chart rank badge (`#1`–`#3` highlighted in `primaryContainer`) |
| `Chip` | `com.pulse.music.ui.component.Chip` | Morphing corner pill filter (`24.dp` → `12.dp` selected → `10.dp` pressed) with optional `leadingIcon` |
| `MoodCategoryCard` | `com.pulse.music.ui.component.MoodCategoryCard` | `24.dp` → `14.dp` morphing genre tile with contrast-clamped gradient & tilted artwork |
| `PixelTapScaleNode` | `com.pulse.music.ui.component.PixelTapScaleNode` | Allocation-free `ModifierNodeElement` + `DrawModifierNode` press/hover feedback |
| `PixelSearchStateCard` | `com.pulse.music.ui.screen.other.PixelSearchStateCard` | Shared Expressive state card for Search empty/no-results/error with recovery CTA |
| `ListenTogetherContent` | `com.pulse.music.ui.screen.home.ListenTogetherContent` | Spatial Audio Lounge & Broadcast Deck across entry, pending lobby, and active room |

---

## Spacing Scale

Declared values (multiples of 4dp):

| Token | Value | Usage |
|---|---|---|
| xs | `4.dp` | Eyebrow spacing, subtitle micro-gap, pill indicator thickness |
| sm | `8.dp` | Chip/pill row gaps, vertical list item spacing, divider padding |
| md | `16.dp` | Screen horizontal gutter, card padding, state card internal spacing |
| lg | `24.dp` | Modal padding, `MoodCategoryCard` resting radius, state screen margins |
| xl | `32.dp` | Section breaks, full-screen header spacing |
| 2xl | `48.dp` | Touch-target comfort envelopes, Hero breathing room |
| 3xl | `64.dp` | Bottom player clearance & end-of-page scroll inset |

**Exceptions (justified Pixel M3E geometry):**
- `12.dp`: Grid column/row gutters (`LazyVerticalGrid`), selected `Chip` morph corner radius, thumbnail squircle clips
- `20.dp`: Playlist/track artwork card corner radius inside horizontal shelves
- `28.dp`: Expressive outer `PixelExpressiveSurfaceCard` shelf radius (Material 3 Expressive `ExtraLarge` container shape)

---

## Typography

| Role | Size | Weight | Line Height | Token / Symbol |
|---|---|---|---|---|
| Label (`eyebrow`, `chipLabel`) | `11.sp` / `13.sp` | `700` (Bold) / `500` (Medium) | `1.27` / `1.23` (`14.sp` / `16.sp`) | `PixelTypography.eyebrow()`, `PixelTypography.chipLabel()` |
| Body (`sectionSubtitle`, `cardSubtitle`, `bodyMedium`) | `12.sp`–`13.sp` | `400` (Regular) | `1.33`–`1.38` (`16.sp`–`18.sp`) | `PixelTypography.sectionSubtitle()`, `PixelTypography.cardSubtitle()` |
| Heading (`sectionTitle`, `cardTitle`, `genreTitle`) | `14.sp`–`22.sp` | `600` (SemiBold) – `700` (Bold) | `1.20`–`1.29` (`18.sp`–`26.sp`) | `PixelTypography.sectionTitle()`, `PixelTypography.cardTitle()`, `PixelTypography.genreTitle()` |
| Display (`heroTitle`, `displayLarge`) | `25.sp`–`28.sp` | `700` (Bold) | `1.14` (`32.sp`) | `PixelTypography.heroTitle()`, `typo().displayLarge` |

---

## Color

| Role | Value / Token | Usage |
|---|---|---|
| Dominant (60%) | `MaterialTheme.colorScheme.surface` / `background` / `surfaceContainerLow` | Screen canvas, hero wash base, shelf card containers |
| Secondary (30%) | `MaterialTheme.colorScheme.surfaceContainerHigh` / `secondaryContainer` | Top bar action pills, unselected chips, history rows, update banner container |
| Accent (10%) | `MaterialTheme.colorScheme.primary` / `primaryContainer` / adaptive `spotifyAccentColor()` | Reserved strictly for elements below |
| Destructive / Error | `MaterialTheme.colorScheme.error` / `errorContainer` / `onErrorContainer` | Error state badge (`SearchScreen`), destructive confirmations, disconnect indicators |

**Accent reserved for:**
1. Eyebrow dot indicators inside `PixelSectionHeader` and `PixelHomeGreetingHero`
2. Primary Home Quick Picks jump pill (`PixelQuickPillButton`)
3. Active Search scope pills and selected `Chip` filter border/badge
4. Chart `#1`–`#3` rank badges (`PixelRankPill`)
5. Update install CTA button and active progress indicator (`UpdateAvailableCard`)

---

## Copywriting Contract

| Element | Copy / Resource Key |
|---|---|
| Primary CTA (Home Quick Action) | Localized `Res.string.quick_picks` (`Quick Picks`) + verb pill `"Install Update"` / `"Retry Update"` on `UpdateAvailableCard` |
| Empty / No Results state heading | Localized `Res.string.no_results_found` |
| Empty state recovery CTA | Localized `Res.string.what_do_you_want_to_listen_to` (clears query, returns to Search catalog explorer) |
| Error state + recovery CTA | Localized `Res.string.error_occurred` + `"Retry"` (`Res.string.retry`) button triggering `runSearch(...)` |
| Destructive / Clear action | Localized `Res.string.clear_search_history` (Search history sticky pill) & `"Dismiss Notice"` (`UpdateAvailableCard`) |

---

## UI Considerations

Applicable state considerations resolved: **7 covered, 0 backstop, 0 unresolved**.

| Category | Element(s) | Status | Resolution / Reason |
|---|---|---|---|
| `loading` | `list-collection` (`HomeScreen`, `SearchScreen`) | ✅ covered | `HomeShimmer()` and `ShimmerSearchItem()` render Pixel skeleton placeholders while `loading == true` with zero blocking dialogs on UI thread |
| `empty` | `list-collection` (`SearchScreen`) | ✅ covered | `PixelSearchStateCard` displays localized `no_results_found`, descriptive catalog hint subtitle, and one-tap recovery CTA to reset query |
| `error` | `list-collection` (`HomeScreen`, `SearchScreen`) | ✅ covered | `OfflineErrorState` (Home) and `PixelSearchStateCard` (`error_occurred` + `retry` CTA in Search) provide recoverable retry paths |
| `populated` | `list-collection` (`QuickPicks`, `ChartData`, Spotify shelves, `MoodGrid`) | ✅ covered | Grouped inside `PixelExpressiveSurfaceCard` (`28.dp`) with snap fling behavior and single-pass `BoxWithConstraints` sizing |
| `overflow` | `nav`, `list-collection` (`PixelHomeGreetingHero`, `ChipGroup`, `MoodGrid`) | ✅ covered | Horizontal pill rows scroll smoothly (`horizontalScroll`); mobile portrait uses 2-column mood grid and landscape/desktop expands to 4 columns (`widthIn(max = 1100.dp)`) |
| `long-text` | `static-content`, `nav` (`HomeTopAppBar`, `PixelSectionHeader`, `MoodCategoryCard`, `AdapterItems`) | ✅ covered | Titles enforce `maxLines = 1` or `2` with `TextOverflow.Ellipsis` and weight distribution (`Modifier.weight(1f)`) |
| `zero-one-many` | `list-collection` (`SearchScreen` section count pill, `QuickPicks` artist cleanup) | ✅ covered | `QuickPicks` memoized cleanup via `remember(item)` trims numeric view-count artifacts cleanly; section header badges show exact item counts |

---

## Registry Safety

| Registry | Blocks Used | Safety Gate |
|---|---|---|
| None (Compose Multiplatform Gradle Dependencies) | `androidx.compose.material3`, `coil3`, `haze`, `liquid-glass` | Not applicable — no shadcn or web registry code is installed in Kotlin sources |

---

## Checker Sign-Off

- [x] Dimension 1 Copywriting: PASS (specific CTAs + actionable error/empty states verified in code)
- [x] Dimension 2 Visuals: PASS (hero focal hierarchy, contrast-safe `MoodCategoryCard` and `spotifyAccentColor()`)
- [x] Dimension 3 Color: PASS (`UpdateAvailableCard` migrated to Material 3 tokens; 60/30/10 split enforced)
- [ ] Dimension 4 Typography: FLAG (Pixel M3E uses >4 sizes / >2 weights across Poppins scale; intentional Material 3 Expressive hierarchy documented in `UI-REVIEW.md`)
- [ ] Dimension 5 Spacing: FLAG (`28.dp` expressive card radius and `12.dp`/`20.dp` shape tokens sit outside strict `{4,8,16,24,32,48,64}` grid constants by design)
- [x] Dimension 6 Registry Safety: PASS (N/A for KMP Gradle project)
- [x] Dimension 7 Inventory Provenance: PASS (enumerated from repo files on 2026-12-06)

**Approval:** approved with noted Pixel M3E typography & shape exceptions — 2026-12-06
