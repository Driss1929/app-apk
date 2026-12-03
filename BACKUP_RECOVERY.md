# Backup & Recovery

## Self-Service JSON Export (`GET /api/i2/export`)
- Available directly in **Profile & Care -> Export All Data (JSON)**.
- Exports workspace configuration, widgets, chat history, journals, cycle entries (only when requested by `imane`), rituals, planner items, consent settings, and audit logs.
- Cycle export (`GET /api/i2/cycle/export`) is restricted exclusively to `imane` (`403` for `idriss`).

## Database Backups (PostgreSQL Mode)
- When `DATABASE_URL` is configured, enable daily automated snapshots via your PostgreSQL provider.
- The `i2_universe_state` row in `couple_settings` can be restored cleanly alongside relational tables (`user_answers`, `chapter_progress`, `memories`, etc.).

## Sensitive Data Deletion (`DELETE /api/i2/reset-sensitive`)
- Users can immediately pause GPS sharing (`POST /api/i2/location/pause`) or clear stored sensitive GPS/cycle records via the Privacy & Care tab.
