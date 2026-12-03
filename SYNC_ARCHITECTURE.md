# Synchronization & Offline Architecture — I² Universe

## Real-Time Synchronization
- **Server as Source of Truth**: Every mutation flows through REST endpoints (`/api/*`, `/api/i2/*`), validates permissions and game/progression state on the server, persists first, and then broadcasts typed events over SSE (`/api/events/stream`).
- **Idempotency & Ordering**: Messages, widget revisions, and ledger events include client/server IDs and ISO UTC timestamps (`createdAt`, `updatedAt`, `revision`) to prevent duplicates during reconnects.
- **Permission Revocation Sync**: Revoking GPS, mood, or cycle permissions emits `consent:updated` so the partner's UI immediately clears stale shared panels and re-fetches redacted state.

## Offline-First Web/PWA Support
- **Service Worker & Manifest**: Configured via `vite-plugin-pwa` for static asset caching and standalone installation.
- **Offline Outbox (`localStorage`)**:
  - Unsent chat messages compose cleanly offline into a per-partner outbox queue (`i2_chat_outbox_<username>`) with visible pending indicators.
  - When `navigator.onLine` / `online` event fires, queued messages flush sequentially to `POST /api/i2/chat/messages` with `clientMessageId` deduplication.
  - Drafts for journals and live widgets autosave locally so work is never lost if connectivity drops.
- **Offline Revocation Limit**: Once data was viewed while authorized on an offline device, browser memory cannot retroactively shred screenshots; on reconnect, server sync immediately removes revoked records from local app state.
