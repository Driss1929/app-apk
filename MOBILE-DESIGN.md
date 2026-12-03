# MOBILE-DESIGN.md: I² Universe design commitments

Every new screen follows these rules. They come from the mobile skills
we used as references: Mobile Taste, Mobile App UI Design, Mobile App Design,
Platform Design Skills, HIG Doctor and wshobson's mobile-ios-design. We read
them as references only; none of them is installed or run here.
`tools/design_audit.py` checks the rules that can be checked by machine.

## Look
- **Flowly look** (from the Flowly period-tracker Figma file).
  - The page background is a white-to-blush (#FFEFF2) gradient.
  - Cards are white and rounded (20 to 28dp corners), with no shadows.
  - Dark mode uses a warm near-black.
  - The accent is coral #C93353, deepened from Flowly's #F0506E so white text on it
    passes 4.5:1. Dark mode uses #FF7A93.
  - The tab bar is a floating dark pill of round icon buttons, with the active one in coral.
  - The header is a two-tone "I² Universe" wordmark.
- **60/30/10 colour.**
  - 60% is the background.
  - 30% is the grouped cards.
  - 10% is the theme accent, and only for the main action, selection, links and
    the active tab.
  - Use one accent per screen.
- **Colour comes from `MaterialTheme.colorScheme` only.** Hard-coded colours are allowed
  in just two places:
  - the dark call screen and widgets;
  - colours that carry meaning in health (period, fertile window).
- **Type follows Apple's scale through `MaterialTheme.typography`.** There is one sans
  family, and text scales with the system font size.
- **No emoji used as icons.** Use Material icons with a label. Emoji are fine only
  when you or Imane chose them (milestones, reactions, moods).
- **Copy is short and in sentence case.** No exclamation marks, and no em-dashes inside
  sentences. "—" on its own means "no value".

## Layout
- **8-point grid.** All padding and gaps are multiples of 4dp, and 8dp is preferred.
  Screen edges are 16dp, and the gap between sections is 20 to 24dp.
- **Settings and forms use iOS grouped lists:**
  - `GroupedCard`, with `RowDivider` between rows;
  - an UPPERCASE header above each card and a footer note below it;
  - destructive actions go last, in red.
- **Chevrons only on rows that open another screen.** A row with a switch never
  has a chevron.
- **Avoid card-stacks.** Use more than three cards on a screen only for the
  feed, the gallery and the timeline.

## Touch & accessibility
- **Tap targets are at least 48dp.** Draw a small icon inside a 48dp box.
- **Every tappable element has a role** (`Role.Button` or `Role.Tab`) and a label.
  Decorative images use `contentDescription = null`.
- **Text contrast is at least 4.5:1** in every theme, in both light and dark mode.

## Navigation
- **Bottom tab bar** with Home, Chat, Our Life, Planner, Play and Care.
- **Sub-sections use an underlined `SubTabStrip`.**
- **Detail views slide in from the side, and creating something opens a sheet.**
- **Removed on purpose:**
  - Games, Love Court and Pet & Home;
  - Money & Gifts, Dates and Watch & Cook;
  - all AI features;
  - every language except English.
