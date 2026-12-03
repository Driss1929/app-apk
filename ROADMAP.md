# Roadmap

## Delivered (v2.0 — I² Universe)
- Unified 6-hub PWA architecture (`Home`, `Chat`, `Play`, `Our Life`, `Planner`, `Profile & Care`)
- 4-language i18n (`en`, `fr`, `ar` RTL, `darija`) + Gregorian/Hijri dual dates
- Live Partner Widgets studio with `<canvas>` stroke replay and revision history
- Real-time SSE sync across widgets, chat, games, pet, presence, and quiz transitions
- Consent matrix, Sensitive Access Audit Log, PIN-protected Vault, and strict RBAC on Imane's Cycle Tracker
- Client-side offline chat outbox and browser Geolocation distance (zero fabricated data)

## Next / Future Enhancements (See Also `DEFERRED.md`)
- Full normalized Drizzle PostgreSQL tables for all I² entities (currently persisted via `couple_settings['i2_universe_state']` JSON snapshot when `DATABASE_URL` is configured, alongside full normalized tables for the 20-chapter quiz).
- Web Push VAPID notifications for background mobile alerts when server keys are configured.
- WebAuthn biometric quick-unlock option when optional auth lock is turned on.
- Zero-knowledge client-side E2EE wrapper for Vault & Private Journals.
