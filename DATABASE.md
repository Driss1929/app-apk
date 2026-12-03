# Database Architecture

## Dual-Mode Persistence
1. **No-Database / Local Mode** (`!DATABASE_URL`):
   - `src/db/memoryStore.ts` stores quiz answers, chapters, daily prompts, letters, memories, bucket list, and achievements in memory.
   - `src/db/i2Store.ts` stores all I² Universe workspace, widgets, chat, games, planner, cycle, journals, vault, consent, and audit log state in memory.
2. **PostgreSQL Mode** (`DATABASE_URL` configured via `src/db/index.ts`):
   - Core quiz/relationship tables are defined in `src/db/schema.ts` (Drizzle ORM): `users`, `chapters`, `questions`, `chapter_progress`, `user_answers`, `partner_predictions`, `couple_events`, `daily_questions`, `daily_answers`, `surprise_challenges`, `challenge_submissions`, `memories`, `bucket_items`, `secret_letters`, `achievements`, `user_achievements`, `sessions`, and `couple_settings`.
   - I² Universe state is hydrated from and persisted transactionally to `couple_settings` (`key = 'i2_universe_state'`) after mutating requests in `src/db/i2ApiRouter.ts`.

## Data Rules
- No fake GPS locations, no fabricated relationship start dates, and no default adopted pet are seeded on boot.
- Vault PINs are stored hashed via scrypt (`src/lib/crypto.ts`) in `perUserVaultPinHash` and stripped before sending workspace responses to the client.
