# Design System

## Typography & Palette
- **Display Font**: `Fraunces` (editorial warm serif headings)
- **Body Font**: `Plus Jakarta Sans`
- **Tabular / Mono**: `JetBrains Mono` for timers, coordinates, XP, and completion ratios
- **Primary Brand Palette**: Warm romantic cream (`#FCF8F7`) + deep burgundy (`#7A1C3D`) in Light mode; deep plum (`#140F17`) + dusty rose (`#E06C93`) in Dark mode.
- **7 Selectable Theme Presets** (`data-theme-preset` on `<html>`):
  `romantic_cream`, `burgundy`, `midnight`, `soft_lavender`, `ocean_blue`, `forest_green`, `ramadan`.

## Layout & Accessibility
- 6-hub desktop header + mobile sticky bottom navigation (`min-h-[44px]` touch targets).
- `dir="rtl"` applied automatically when Arabic (`ar`) is selected; `<canvas dir="ltr">` enforced on drawing pads to prevent coordinate mirroring.
- Respects `prefers-reduced-motion` for animated hearts and micro-interactions.
