# Integration Backlog — I² Universe

Decisions (2026-12-03):
- Backend stays on **Firebase** (Auth, Firestore, App Check). No Supabase migration.
- iOS is out of scope.
- Work happens on branch `integration/complete-features`; `main` is untouched.
- Android APK builds need a local Android SDK (not installed on the build machine yet).

## Gaps found in the audit (spec vs. repo)

| # | Area | Status | Next step |
|---|------|--------|-----------|
| 1 | Voice/video calls | Local audio/camera preview only; no peer media | Add WebRTC signaling via Firestore; TURN needs a hosted relay (free option: self-hosted coturn) |
| 2 | Native home-screen widgets | Widget class exists; in-app fallback is the working path | Wire widget refresh to Firestore snapshot listener |
| 3 | Digital mailbox (§51) | Not implemented | Model + Firestore collection + mailbox screen |
| 4 | Shared link inbox (§22) | Partial | Store links, categories, favorites, watch-later |
| 5 | Virtual gifts | Partial | Gift catalogue + send/receive via Firestore |
| 6 | View-once / disappearing media (§18) | Not found | Expiry field on media docs + client enforcement, with the disclaimer from the spec |
| 7 | Automated tests | Not verified | Run `gradlew test` once SDK is available; add tests for consent, quiz unlock, scoring |
| 8 | Repo docs | IMPLEMENTATION_STATUS.md and FEATURE_REGISTRY.md describe a web app that is not in this repo | Rewrite to match the Android code |

## Verified so far
- Content counts match the spec: 50 chapters, 1,540 questions, 370 daily questions, 370 challenges, 508 date ideas.
- Haversine distance, cycle tracker, journals, games, Wrapped and pets have code in place. Not yet verified by running.

## Not verified
- No build, test or run has been executed on this code.
