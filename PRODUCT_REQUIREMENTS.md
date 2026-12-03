# I² Universe — Product Requirements Summary

1. **Two-Partner Sanctuary**: Strictly scoped to Idriss & Imane, trilingual (`EN`, `FR`, `AR`, `Darija`) with full RTL support, light/dark themes, 7 surface presets, and `Simple / Standard / Universe` experience modes.
2. **Non-Coercive Design**: Zero streaks that punish, zero relationship scores/grades, zero guilt notifications, zero +18/explicit content, zero mock/fake personal metrics.
3. **Consent & Privacy First**:
   - All sensitive categories (`gps_distance`, `gps_map`, `cycle_*`, `emergency_card_visible`) default **OFF** on both server and client.
   - Consent enforcement occurs server-side before returning partner data, with transparent access audit logging.
   - Blind-reveal mechanics apply to quiz answers, Rock-Paper-Scissors, Two Truths, Mind Reading, Cooking Battle, Swipe-to-Match, and Dream Home proposals.
4. **Offline-First & Portable**: Every local mutation enqueues cleanly into the durable outbox with idempotency keys, exponential retry, and AES-256-GCM passphrase-encrypted backup/verification.
