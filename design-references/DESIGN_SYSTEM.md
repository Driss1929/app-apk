# I² Universe — Design System

One identity across the app: Apple-like calm and consistency, with a section-specific reference for each area.
Screenshots in the numbered folders are visual inspiration only. Never copy logos, brand assets or proprietary illustrations.

## Where the code lives

| Token / component | File |
|---|---|
| Colour roles, Apple neutrals | `app/src/main/java/com/aistudio/i2universe/ui/theme/Theme.kt` |
| Type scale | `ui/theme/Type.kt` |
| Shapes, spacing | `ui/theme/Theme.kt` (`AppShapes`, `Spacing`) |
| Cards, section headers, sub-tabs, top bar | `ui/components/CommonComponents.kt` |
| Feed post anatomy | `ui/screens/FeedPostRow.kt` |
| Synced photos | `ui/components/PhotoSync.kt` (`SyncedImage`) |

## Colour

Each theme preset keeps its **accent** (`primary`). Everything else follows the iOS grouped palette.

| Role | Light | Dark | Use |
|---|---|---|---|
| background | `#F2F2F7` | `#000000` | Screen background (grouped) |
| surface | `#FFFFFF` | `#1C1C1E` | Cards, sheets |
| surfaceVariant | `#E9E9EE` | `#2C2C2E` | Fields, placeholders, poll bars |
| surfaceContainer | `#F9F9F9` | `#161618` | Top bar, tab bar |
| onSurfaceVariant | `#6C6C70` | `#98989F` | Secondary text, inactive icons |
| outlineVariant | `#E0E0E5` | `#38383A` | Hairline separators (0.5 dp) |
| primaryContainer / secondaryContainer | accent 10% | accent 18% | Tinted buttons, selected chips, highlight cards |

Rules: no hard-coded hex in screens; no gradients on chrome; accent only for interactive or selected things.

## Type (Apple text styles → Material roles)

| Apple | Material role | Size / line |
|---|---|---|
| Large Title | displayMedium | 34 / 41 bold (display font) |
| Title 1 | headlineLarge | 28 / 34 bold |
| Title 2 | headlineMedium | 22 / 28 bold |
| Title 3 | titleLarge / headlineSmall | 20 / 25 semibold |
| Headline | titleMedium | 17 / 22 semibold |
| Body | bodyLarge | 17 / 22 |
| Subheadline | bodyMedium / labelLarge | 15 / 20 |
| Footnote | bodySmall / labelMedium | 13 / 18 |
| Caption | labelSmall | 12 / 16 |

One sans family (Plus Jakarta Sans; Cairo for Arabic). The chosen display font only appears in the largest hero titles. No monospace in UI text.

## Shape and spacing

Radii: 8 (tiny), 10 (controls), 14 (media), 16 (cards), 22 (sheets). Pills for filter chips and buttons.
Spacing on a 4-pt grid: 4, 8, 12, 16, 24, 32. Screen gutters 16.

## Components

- **Card** (`WarmElevatedCard`): flat surface, 16 radius, no border, no shadow, 16 padding.
- **Section header**: Headline title + Footnote subtitle.
- **Sub-tabs** (`SubTabStrip`): text tabs, accent underline 3 dp, hairline under the row.
- **Top bar**: flat, hairline divider, accent icon buttons.
- **Tab bar**: hairline on top, no pill indicator, accent active, grey inactive, 12 sp labels.
- **Feed post** (`FeedPostRow`): 42 dp avatar column · name + @handle · time · text · media grid (1, 2, 2×2) · grey action bar (comment, like, react, save) · inline threaded comments.
- **Synced image** (`SyncedImage`): fetches a partner's photo on demand, with "Loading photo…" and "Photo not available yet" states.

## Section references (from the design brief)

| Section | Primary | Secondary | Folder |
|---|---|---|---|
| Home | Between | Widgetable | 01-home |
| Messaging | Telegram | iMessage | 02-chat |
| Feed | Instagram | Retro | 03-feed |
| Stories | Instagram | Snapchat | 04-stories |
| Widgets | Locket | Noteit | 05-widgets |
| Period tracker | Flo | Apple Health | 06-period-tracker |
| Journal | Day One | Apple Journal | 07-journal |
| Couple games | Paired | Agapé | 08-couple-games |
| Location | Life360 | Google Maps | 09-location |
| Calendar | TimeTree | Google Calendar | 10-calendar |
| Memories | Google Photos | Pinterest | 11-memories |
| Statistics | Spotify Wrapped | Apple Fitness | 12-statistics |
| Onboarding | Headspace | Duolingo | 13-onboarding |
| Settings | Telegram | Apple Settings | 14-settings |

Health screens get their own calmer sub-identity (softer accent, more white space). Estimated dates are always visually distinct from logged ones, and nothing is shared with the partner without explicit consent.
