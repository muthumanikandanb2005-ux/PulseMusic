# Phase 01 — UI Review (Pixel Material 3 Expressive)

**Audited:** 2026-12-06
**Baseline:** [UI-SPEC.md](./UI-SPEC.md) + GSD 6-Pillar Audit Rubric
**Screenshots:** Rendered via Compose Desktop `ImageComposeScene` (`pixel-m3e-mobile-dark.png`, `pixel-m3e-mobile-light.png`, `pixel-m3e-desktop-dark.png`, `lt-entry-mobile-dark.png`, `lt-room-mobile-light.png`, `lt-room-desktop-dark.png`) in git-ignored `.planning/ui-reviews/` (live Android/iOS hardware screenshots not captured in offline Windows environment)

---

## Pillar Scores

| Pillar | Score | Key Finding |
|---|---|---|
| 1. Copywriting | 3/4 | Core UX copy localized & actionable CTAs fixed (`UpdateAvailableCard`, `PixelSearchStateCard`), but several English section eyebrows remain hardcoded |
| 2. Visuals | 3/4 | Clear hero/card hierarchy & `MoodCategoryCard` orb/padding fix applied; decorative icons use `contentDescription = null` and `PixelTonalIconButton` defaults to `40.dp` |
| 3. Color | 4/4 | Fixed `UpdateAvailableCard` dark-only hex literals, luminance-adaptive `spotifyAccentColor()`, and contrast-clamped `MoodCategoryCard` gradients across Dark & Light themes |
| 4. Typography | 3/4 | Unified multi-weight Poppins `PixelTypography` roles established, though screen-level `.copy(fontSize = ...)` overrides introduce >4 sizes and 3 weights |
| 5. Spacing | 3/4 | Core screen gutters and `PixelSearchStateCard` follow `4.dp`/`8.dp`/`16.dp`/`24.dp`; legacy/intermediate `6.dp`/`10.dp`/`14.dp`/`18.dp` tokens remain in item adapters & shimmers |
| 6. Experience Design | 4/4 | Full loading/empty/error/offline states, zero Main-thread `runBlocking`, `PixelTapScaleNode` draw modifier, Android blur gating, and `33ms` live lyrics sync |

**Overall: 20/24**

---

## Top 3 Remaining Priority Recommendations

1. **Localize remaining hardcoded Pixel eyebrow/status strings (`HomeScreen.kt:1116,1239,1472-1553`, `SearchScreen.kt:601,736,791`, `MoodScreen.kt:79`)** — Non-English locales see `"PIXEL DISCOVERY"`, `"Discover"`, `"RECENT SEARCHES"`, `"EXPLORE CATALOG"`, `"MOODS & GENRES"`, and `"Update Available"` in English — move these strings into `composeResources/values/strings.xml` and read with `stringResource(...)`.
2. **Eliminate inline `.copy(fontSize = ...)` typography overrides (`HomeScreen.kt:1366,1397`, `SearchScreen.kt:624,802,1296`, `AdapterItems.kt:1078`)** — Ad-hoc `11.sp`, `13.sp`, `18.sp`, and `19.sp` overrides dilute vertical rhythm — map them directly to declared `PixelTypography` / `typo()` styles.
3. **Normalize remaining `6.dp`/`10.dp`/`14.dp` item spacings to the `4.dp` scale & expand `PixelTonalIconButton` hit target to `48.dp`** — Standardizing `AdapterItems.kt` / `Shimmer.kt` paddings to `4/8/12/16.dp` and wrapping `40.dp` visual icon pills in `48.dp` minimum tap boxes improves grid alignment and Material accessibility compliance.

---

## Detailed Findings

### Pillar 1: Copywriting (3/4)
- **PASS**: Search error & empty states (`SearchScreen.kt` `PixelSearchStateCard`) now present localized headings (`no_results_found`, `error_occurred`), explanatory subtitles (`search_for_songs_artists_albums_playlists_and_more`), and concrete action buttons (`retry` / reset query).
- **PASS**: `UpdateAvailableCard` (`HomeScreen.kt:1444-1563`) upgraded from `"Update Now"` / `"Later"` to specific verb+noun actions (`"Install Update"`, `"Retry Update"`, `"Dismiss Notice"`).
- **WARNING**: Hardcoded English labels remain at `HomeScreen.kt:1116` (`" • PIXEL DISCOVERY"`), `HomeScreen.kt:1239` (`"$discoveryPercent% Discover"`), `MoodScreen.kt:79` (`"MOODS & GENRES"`), and `SearchScreen.kt:601,736,791`.

### Pillar 2: Visuals (3/4)
- **PASS**: `HomeScreen.kt` establishes a clear focal anchor via `PixelHomeGreetingHero` over a primaryContainer-tinted wash, followed by pill shortcuts and grouped `PixelExpressiveSurfaceCard` shelves.
- **FIXED DURING AUDIT**: `MoodCategoryCard.kt:91-148` reserved `end = 68.dp` unconditionally and allowed desktop decorative circles to scale linearly (`size.height * 0.42f`), clipping 2-word genre labels on mobile (`"Tamil Kollywoo..."`). Clamping orb radii (`64.dp`/`12.dp`) and tightening `end = if (artworkUrl != null) 52.dp else 32.dp` resolved premature text clipping.
- **WARNING**: `PixelTonalIconButton` (`PixelExpressiveComponents.kt:115`) uses `40.dp` for both visual pill and hit bounds (below 48dp accessibility touch envelope).

### Pillar 3: Color (4/4)
- **FIXED DURING AUDIT**: `HomeScreen.kt:1449-1556` (`UpdateAvailableCard`) previously hardcoded dark-only `Color(0xFF1E1A29)`, `Color(0xFFA788FA)`, `Color.White`, and `Color.Black`. Migrated to Material 3 tokens (`secondaryContainer`, `onSecondaryContainer`, `primary`, `onPrimary`, `outlineVariant`).
- **FIXED DURING AUDIT**: `SpotifyAccent` (`Color(0xFF1DB954)`) had low WCAG contrast (~2.4:1) for `11.sp` light-theme eyebrows. Replaced with `spotifyAccentColor()` switching to `Color(0xFF128C3E)` when `surface.luminance() > 0.5f`.
- **FIXED DURING AUDIT**: `MoodCategoryCard.kt:68-78` clamps bright blended gradient stops (`luminance() > 0.36f`) toward `Color(0xFF10131C)` so white labels remain high contrast across all Material You wallpapers.
- **FIXED DURING AUDIT**: `ListenTogetherScreen.kt` `LoungeAvatar` previously drew `MaterialTheme.colorScheme.surface` text over `primaryContainer`/`tertiaryContainer`, causing low dark-on-dark contrast on dark themes (`lt-entry-mobile-dark.png`). Replaced with paired semantic `(container, onContainer)` tokens via `avatarColorsFor()`.
- **PASS**: Dark and Light visual harness renders (`pixel-m3e-*.png`, `lt-*.png`) confirmed clean tonal separation across surfaces.

### Pillar 4: Typography (3/4)
- **PASS**: Multi-weight Poppins family (`poppins_regular`, `poppins_medium`, `poppins_bold`) wired across all Material 3 and `PixelTypography` roles (`Typo.kt:22-135`).
- **WARNING**: Across `Typo.kt` and the redesigned screens, 9 distinct sizes (`11`, `12`, `13`, `14`, `15`, `18`, `19`, `22`, `28.sp`) and 3 weight tokens (`Normal`, `Medium`/`SemiBold`, `Bold`) appear, including inline overrides (`HomeScreen.kt:1366,1397`, `SearchScreen.kt:624,802,1296`, `AdapterItems.kt:1078`). Strict GSD threshold (>4 sizes / >2 weights) caps this pillar at 3/4.

### Pillar 5: Spacing (3/4)
- **FIXED DURING AUDIT**: `PixelSearchStateCard` (`SearchScreen.kt`) and `UpdateAvailableCard` (`HomeScreen.kt`) now align internal gaps to `8.dp` and `16.dp`.
- **WARNING**: Multiple adapter and skeleton components still use non-4dp values such as `6.dp`, `10.dp`, `14.dp`, `18.dp`, and `46.dp`/`54.dp`/`66.dp` (`AdapterItems.kt`, `Shimmer.kt`, `MoodCategoryCard.kt:130,140`, `HomeScreen.kt:1589`).

### Pillar 6: Experience Design (4/4)
- **PASS**: Skeleton loading (`HomeShimmer`, `ShimmerSearchItem`), actionable error & empty state cards (`OfflineErrorState`, `PixelSearchStateCard`), and responsive portrait/wide layouts (2-col mobile vs 4-col landscape/desktop grid).
- **PASS**: Zero `runBlocking` / `getStringBlocking` on Main UI paths (`BaseViewModel`, `SharedViewModel`, `LibraryViewModel`, `HomeScreen`, `SearchScreen`, `ArtistScreen`, `AnalyticsScreen`, `LibraryDynamicPlaylistScreen`, `DiscordLoginScreen`, `OpenEq.android.kt`).
- **PASS**: Scroll & animation performance hardened via `PixelTapScaleNode` (`ModifierNodeElement` + `DrawModifierNode`), `BoxWithConstraints` single-pass grid sizing, Android `Haze` blur gating (`LocalHighPerformanceMode` / Android skip), `appleMusicLyricFocus` blur gating, and `33ms` live playhead + LRC `[offset:]` lyrics sync.

---

## Files Audited
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/theme/Typo.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/PixelExpressiveComponents.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/ChipGroup.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/MoodCategoryCard.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/DropdownButton.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/ListenTogetherIconButton.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/Shimmer.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/AdapterItems.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/PixelMotion.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/LyricsView.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/component/AppleMusicLyricsLines.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/screen/home/HomeScreen.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/screen/home/ListenTogetherScreen.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/screen/home/MoodScreen.kt`
- `composeApp/src/commonMain/kotlin/com/pulse/music/ui/screen/other/SearchScreen.kt`
- `composeApp/src/jvmTest/kotlin/com/pulse/music/ui/component/PixelExpressiveUiTest.kt`
