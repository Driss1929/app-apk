# Threat Model (STRIDE) — I² Universe

| Threat Category | Attack / Failure Vector | Mitigation Implemented | Residual Risk / Caveat |
|---|---|---|---|
| **Spoofing** | Unauthorized account login or third-party signup | Only `idriss` & `imane` exist; no signup route; `scrypt` hashes in DB mode | Preview mode enables instant partner switching (`X-Viewer-Username`) per user request; enable strict cookie-only login before public internet exposure |
| **Tampering** | Direct URL/API bypass to locked chapters, unrevealed daily answers, or game state | Server checks `canAccessChapter`, `resultsUnlocked`, `gameEngine.validateMove` | Client-side local cache could be edited locally, so server remains sole source of truth |
| **Repudiation** | Silent access to shared cycle or vault data | `sensitiveAccessLogs` records consent changes, vault unlocks, exports, and authorized partner cycle views | Client viewing time vs server fetch is distinguished in log descriptions |
| **Information Disclosure** | Partner reads private journal, unshared cycle data, secret gifts, EXIF GPS in photos | `privacyGuard.ts` redacts all private records; canvas image upload strips EXIF metadata; Wrapped excludes private journals/cycle/vault | Recipient could screenshot viewed messages/photos on their physical device (browser/OS limitation) |
| **Denial of Service** | Oversized image/audio uploads or XP spam | Upload byte-size caps, MIME validation, daily affection XP cap (30 XP/day) | Add IP rate-limiting middleware (e.g., `express-rate-limit`) at reverse proxy in production |
| **Elevation of Privilege** | Idriss modifying Imane's cycle logs or consent toggles | Ownership checks enforce `actor.username === owner` on all mutations | Requires strict authentication enabled when deployed publicly |
