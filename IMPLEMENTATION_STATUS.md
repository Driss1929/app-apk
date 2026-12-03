# Implementation Status — Android app

Branch: `integration/complete-features`. Native Android (Kotlin, Jetpack Compose, Material 3), Firebase Auth + Firestore.
This file replaces an earlier version that described a web build which is not in this repository.

**Verified** means: built, unit-tested where logic exists, and seen working on a phone.
**Built** means: compiles and unit tests pass, but not yet checked on a device.

## Done this round

| Area | What | Status |
|---|---|---|
| Sign-in | Username + password, fingerprint unlock, sign out, account sets the profile | Verified |
| Profile switch | Removed; each account sees only its own profile | Verified |
| Period tracker | Median of last 6 cycles, late status (never shared), fertile window, 3-cycle forecast, calendar, history edit/delete, symptoms, yearly summary, symptom-sharing consent | Verified (screen), 12 tests |
| Feed & stories | Private feed, drafts, scheduling, polls, comments, reactions, stories with highlights | Verified (empty state) |
| Feed (Bluesky style) | Flat timeline, tabbed filters, floating compose button, full-screen composer | Built |
| Reels | Media3 on-phone editor: trim, reorder, speed, filters, mute, merge, export | Built (no real export tried yet) |
| Photos | Private copies for every picker; free Firestore photo sync between phones | Verified locally; cross-phone sync not tested |
| Chat | Telegram/iMessage redesign: grouped bubbles, date headers, swipe to reply, hold-for-actions sheet | Verified (layout) |
| Home | Between-style header: avatars, days together, milestone, partner status, love buttons | Verified (partly) |
| Design system | Apple grouped colours, iOS type scale, flat cards, hairline bars, underline tabs, concise labels | Verified on main tabs |
| AI | Removed entirely (Gemini dependency, companion sheet, translation, consent switch) | Built |
| Languages | English only (picker, Darija stickers and phrasebook removed; RTL off) | Built |
| In-app updates | Reads `update.json` from GitHub `main` and offers a newer APK | Built (needs merge to `main` + a release APK) |

Unit tests: 37 passing (cycle 12, feed 10, video 6, chat layout 5, milestones 4).

## Needs action outside the code

1. **Publish Firestore rules** (`firestore.rules`) in the Firebase console, or photo sync stays blocked.
2. **Pair both accounts in one workspace** (Care → Privacy & Data → Sync & Pairing) for sync.
3. **Change the starter passwords** in Firebase Authentication before relying on the app.
4. **Merge** `integration/complete-features` into `main` and publish a release APK for in-app updates.

## Known limitations

- The whole app state syncs as one Firestore document. Items hidden in the UI (drafts, private journal and cycle data) are still stored on the partner's phone. Splitting sync into per-person documents with rules is the recommended next infrastructure step.
- Videos stay on the phone that made them (too large for free Firestore storage).
- Voice and video calls have no peer media: they need a hosted TURN relay.
- Native home-screen widget refresh is not wired; the in-app widget works.
- iOS is out of scope.

## Not yet redesigned

Play, Planner and most of Care still use the old layouts (with the new colours, type and labels). Widget studio, map and games keep some intentional custom colours (widget backgrounds, game pieces).

## References studied (patterns only, no code copied)

| Repo | Licence | Used for |
|---|---|---|
| bluesky-social/social-app | MIT | Feed layout and composer |
| THET1ME-1/Togetherly | GPL-3.0 | Home: days together, moods, nudges, milestones |
| MOsoble/drip, mapgie/GoFlo | — | Cycle prediction approach |
| Telegram, Signal, FluffyChat, Immich, AppFlowy | GPL/AGPL | Chat and gallery patterns only |
