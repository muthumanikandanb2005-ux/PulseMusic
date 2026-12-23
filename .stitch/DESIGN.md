# Pulse Music Design System (`DESIGN.md`)

Documented design tokens, component surfaces, and motion contracts extracted directly from Pulse Music's shipped Compose Multiplatform UI theme (`Color.kt`, `Theme.kt`, `PixelExpressiveComponents.kt`, `PixelMotion.kt`, and `boardui`).

## 1. Color System — Chocolate Truffle Palette

| Role | Token | Value | Usage |
| --- | --- | --- | --- |
| Primary Seed / Caramel | `chocolateCaramel`, `favoriteColor` | `#C05800` | Primary accents, focus borders, active indicators, like state |
| Cocoa Brown | `chocolateCocoa` | `#713600` | Secondary ambient depth & warm surface containers |
| Cream Highlight | `chocolateCream`, `lyricActiveColor` | `#FDFBD4` | Active lyric glow, seekbar track, cream highlights |
| Espresso Dark | `chocolateEspresso` | `#38240D` | Deep warm brown surface tint |
| AMOLED Dark Ground | `desktopWindowDark`, AMOLED Dark | `#000000` | Primary Android & Desktop dark background (`android:forceDarkAllowed=false`) |
| Light Ground | `desktopWindowLight` | `#FFFFFF` | 100% pure white light background |
| Hairline Border | `outlineVariant` (`0.22f..0.38f`) | `1.dp` | Bento cards, search pills, filter strips, section dividers |

**Guardrails:** Never introduce pink or green status dots anywhere in the theme. Dark/Light contrast rides Material 3 semantic color roles (`surfaceContainer`, `surfaceContainerHigh`, `primaryContainer`, `onPrimaryContainer`) with `forceDarkAllowed=false` on Android so HyperOS/OEM Force-Dark never alters colors.

## 2. Surfaces, Shape & Structural Layout

- **Bento Expressive Cards (`PixelExpressiveSurfaceCard`)**: `RoundedCornerShape(28.dp)`, `1.dp` hairline border, `18.dp` vertical / `14.dp` horizontal internal padding.
- **Inputs & Search Bars**: `CircleShape` outer pill (`minHeight = 50.dp`), `BasicTextField` with `TextFieldValue` cursor-range preservation inside a pinned top `Surface` header + `1.dp` `HorizontalDivider` separator (structural `Column`, never floating `Box` overlays over scrollable results).
- **Compact Rows & Suggestion Tiles**: `RoundedCornerShape(16.dp..18.dp)`, `surfaceContainerLow`, `1.dp` outline hairline.
- **Pills & Language Chips**: `CircleShape`, `1.dp` hairline, toggling cleanly between `primaryContainer`/`onPrimaryContainer` and `surfaceContainerHigh`/`onSurfaceVariant`.

## 3. Typography & Hierarchy

- **Section Headers (`PixelSectionHeader`)**: Tracked uppercase `eyebrow` (`accentColor`), expressive `sectionTitle`, and muted `sectionSubtitle`.
- **Input & Placeholder Parity**: Matched `15.sp` / `20.sp` line-height on both `BasicTextField` and placeholder text so the caret stays centered and aligned across all Android IMEs and Desktop.

## 4. Motion Language (`PixelMotion` + `boardui` Rules)

- **State & Hover Transitions**: `150ms–200ms` ease-out (`FastOutSlowInEasing`), fast exits (`100ms–140ms`).
- **Placeholder & Label Swaps**: `fadeIn(180ms) togetherWith fadeOut(120ms)`.
- **Filter Strip Expansion**: `expandVertically(200ms, FastOutSlowInEasing) + fadeIn(150ms)` and `shrinkVertically(140ms) + fadeOut(100ms)`.
- **Progress & Loaders**: Material 3 Expressive (`ExpressiveWavyProgressBar`, `ExpressiveIndeterminateWavyBar`, `ExpressiveLoadingSpinner`).
