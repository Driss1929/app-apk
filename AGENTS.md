# AGENTS.md — Engineering Rules for I² Universe

**Project**: I² Universe (`Idriss & Imane`)
**Tagline**: *Two personalities. One story. Infinite discoveries.*

## Core Invariants
1. **Strictly Two Private Accounts**: `idriss` and `imane`. No public registration, no public social feed, no advertisements.
2. **Non-Explicit Content**: Zero +18 / sexually explicit questions or prompts across chapters, daily questions, games, and stickers.
3. **Privacy-First Enforcement**:
   - Private journals, unrevealed chapter/daily answers, unshared cycle/health records, secret gifts, and encrypted vault items must NEVER be returned to the non-owner account in API responses, SSE broadcasts, Wrapped reports, or search results.
   - All sensitive permissions (GPS distance, map precision, cycle sharing, AI processing) default to `false` (opt-in).
4. **No Fake Data**:
   - Never fabricate GPS coordinates, relationship dates, medical diagnoses, or compatibility metrics.
   - Scoring is deterministic (`src/lib/scoring.ts`). Distance uses real Haversine math (`src/lib/geo.ts`). Cycle windows are explicitly labeled non-medical estimates (`src/lib/cycleEngine.ts`).
5. **Truthful Status Reporting**:
   - Never mark a feature `Tested` or `Implemented` in `FEATURES.md` or `IMPLEMENTATION_STATUS.md` until backend persistence, UI controls, privacy enforcement, and automated tests pass.
   - Unsupported native OS surfaces (iOS WidgetKit, Android home-screen widgets, Live Activities, Watch apps, TURN relay hosting) are documented in `DEFERRED.md` and `LIMITATIONS.md`.
6. **Build & Verification Commands**:
   - `npm run build` (`vite build`)
   - `npm run lint` (`tsc --noEmit`)
   - `npx tsx --test src/lib/*.test.ts`
