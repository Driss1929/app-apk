# I² Universe — Feature Catalog

Implemented features in this repository:

## 1. Core Experience & Shell
- **No-Login Open Access + 1-Tap Switcher**: Launches directly into Idriss & Imane's workspace with an instant 1-tap switcher (`idriss` <-> `imane`) via `x-viewer-username` / cookie.
- **6 Unified Navigation Hubs**: Home, Chat, Play, Our Life, Planner, and Profile & Care.
- **Experience Modes**: `Simple`, `Standard`, and `Universe` modes (per user), plus 7 theme presets (`romantic_cream`, `burgundy`, `midnight`, `soft_lavender`, `ocean_blue`, `forest_green`, `ramadan`) and light/dark themes.
- **Installable PWA**: Service worker caching, offline indicator, and install prompt (`vite-plugin-pwa`).

## 2. Home & Connection
- **Live Partner Widgets Studio**: Send freehand `<canvas dir="ltr">` drawings (animated stroke replay), text cards, stickers, EXIF-stripped photos, and gradients; revision history restore, reactions, replies, mute/accept toggles.
- **Together / Long-Distance Modes**: Live Gregorian + Hijri dates, dual timezone clocks, editable relationship/anniversary/meeting dates, and custom countdowns.
- **Mood, Weather, Availability & Support Check-In**: 17 mood options, intensity (1-5), emotional weather, availability status, and support tags.
- **Affection Gestures**: 1-tap hug, kiss, tea, dua, and wave gestures (daily XP capped at 30/day).
- **Opt-In Browser Geolocation Distance & Safe Check-Ins**: Real `navigator.geolocation` Haversine straight-line distance, approximate grid snapping, pause/disable button, and status check-ins (`Arrived safely`, `On my way`, etc.).

## 3. Chat & Voice Notes
- **Live SSE Chat**: Text, photos, Darija/Arabizi stickers, polls, replies, edits, pins, bookmarks, reactions, unsend, and scheduled send.
- **Voice Notes**: Browser `MediaRecorder` capture, pause/resume/cancel, playback speed (`1x`/`1.5x`/`2x`), and download.
- **Multilingual Search & Offline Outbox**: Normalized search across English, French, Arabic, and Moroccan Darija/Arabizi; offline queue in `localStorage` with `clientMessageId` deduplication.

## 4. Play Hub
- **20-Chapter Quiz Adventure (520 Questions)**: Progressive sealed-until-both-finish chapters, similarity/prediction reports, and final relationship report.
- **Daily Questions & Challenges**: Daily prompts and gratitude/memory challenges.
- **Multiplayer Couple Games**: Server-validated Tic-Tac-Toe, Connect Four, Rock-Paper-Scissors (hidden picks until both lock in), Memory Match, and Two Truths & a Lie (author writes custom 3 statements, `lieIndex` redacted until partner guesses).
- **Love Court**: Playful docket filing and partner voting.
- **Shared Virtual Pet**: Gentle-floor companion (`happiness/energy/fullness >= 35`) with feed, play, nap, accessories, and care diary.

## 5. Our Life, Planner & Care
- **Our Life**: Memory Wall, Private/Shared/Scheduled Journals, Secret Letters, PIN-locked Document Vault, Appreciation Jar, Love Coupons, Inside-Joke Dictionary, and Privacy-Safe Relationship Wrapped.
- **Planner**: Dual Gregorian+Hijri Calendar (`shared`, `busy_only`, `private` redaction), Tasks/Grocery/Packing lists, Shared Notes, Multi-currency Expenses (`MAD`/`EUR`/`USD`), Wishlist & Secret Gift Surprises (hidden from recipient), and Bucket List & Date Ideas.
- **Imane's Private Cycle & Care Space**: Strictly Imane-owned period/wellness tracker; Idriss sees only consented non-sensitive phase/support summaries, and reads are recorded in the Sensitive Access Audit Log.
