# Testing & Verification

## Automated Test Suites (`node:test` via `tsx`)
Run all tests with:
```bash
npx tsx --test src/lib/journeyLogic.test.ts src/lib/i2Universe.test.ts
```

### Coverage Summary
- **`src/lib/journeyLogic.test.ts`** (6 tests):
  - `scrypt` password hashing & SHA-256 token hashing
  - 20-chapter state machine (`in_progress -> waiting -> ready_for_results`)
  - Chapter lock guard (`canAccessChapter`)
  - Unrevealed partner answer redaction (`redactUnrevealedPartnerData`)
  - Deterministic chapter & final similarity/prediction scoring
  - 520+ question bank completeness, PG-safety, and 13 formats
- **`src/lib/i2Universe.test.ts`** (6 tests):
  - `geo.ts`: Haversine calculation, ~1.5 km approximate snapping, mutual consent enforcement
  - `cycleEngine.ts`: Cycle average/phase estimation and strict partner filtering
  - `darijaSearch.ts`: Arabizi/Arabic/French/English normalization
  - `gameEngine.ts`: Server turn validation, Connect Four gravity, hidden RPS picks, Two Truths custom statement workflow + `lieIndex` redaction
  - `privacyGuard.ts`: Private/scheduled journals, secret surprise gift redaction, Vault ownership, SSRF URL validation
  - HTTP integration tests against `createI2ApiRouter()` verifying `403` cycle RBAC + access log creation, `403 VAULT_LOCKED` PIN lock, hidden gift filtering, and `busy_only`/`private` calendar masking

## Static & Build Checks
- `npm run lint` (`tsc --noEmit`) — passes with 0 errors
- `npm run build` (`vite build`) — builds PWA bundle + Workbox service worker
