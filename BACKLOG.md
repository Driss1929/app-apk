# I² Universe — Engineering Backlog (Post-Handoff)

- **P0 — Supabase Project Provisioning**: Run `mobile/supabase/migrations/001_i2_universe.sql` on target Supabase Postgres instance and configure RLS JWT `username` claim mapping.
- **P1 — Native Android Widget**: Implement Kotlin Jetpack Glance widget consuming `SecureStore` `i2_latest_widget_snapshot` written by `inAppWidgetFallbackBridge`.
- **P1 — FCM Push & Quiet Hours Worker**: Wire Supabase Edge Function webhook to dispatch push notifications respecting `perUserNotifications.quietHoursEnabled`, `quietStart`, `quietEnd`, and `ramadanMode`.
- **P2 — TURN Server Credentials**: Provision coturn or metered free-tier TURN iceServers for mobile P2P WebRTC calls behind carrier NAT.
- **P2 — PowerSync Sync Rules**: Map `sync_rules.yaml` to the Postgres tables in `001_i2_universe.sql` for multi-device instant bidirectional sync.
