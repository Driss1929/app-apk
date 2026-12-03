# API Surface

## Core & Quiz Endpoints (`/api/*`)
- `GET /api/dashboard` — Dashboard overview, unlocked chapters, stats, achievements.
- `POST /api/auth/switch-profile` — Sets `idriss_imane_viewer` cookie for `idriss` or `imane`.
- `GET /api/chapters/:number`, `POST /api/chapters/:number/answer`, `POST /api/chapters/:number/complete` — Progressive sealed chapter flow.
- `GET /api/events/stream` — Server-Sent Events stream (`couple_event`).
- `GET/POST /api/daily`, `/api/challenges`, `/api/memories`, `/api/bucket`, `/api/letters`, `/api/profile`, `/api/final-report`.

## I² Universe Endpoints (`/api/i2/*`, `src/db/i2ApiRouter.ts`)
All endpoints resolve viewer via `req.authUser` or `x-viewer-username` / `idriss_imane_viewer` cookie (`idriss` | `imane`).
- **Workspace & Consent**: `GET/PATCH /workspace`, `POST/DELETE /countdowns`, `GET/PATCH /consent`, `GET /export`, `DELETE /reset-sensitive`.
- **Live Widgets**: `GET /widgets`, `PUT /widgets`, `POST /widgets/action`, `POST /widgets/react`, `POST /widgets/reply`, `POST /widgets/restore`.
- **Chat & Voice**: `GET/POST /chat`, `POST /chat/typing`, `POST /chat/read`, `PATCH/DELETE /chat/:id`, `POST /chat/:id/react`, `POST /chat/:id/vote`.
- **Presence, Affection & GPS**: `GET/PUT /presence`, `POST /affection`, `GET /location`, `PUT /location`, `POST /location/pause`, `POST /checkins`.
- **Cycle Tracker (Imane RBAC)**: `GET /cycle`, `POST/DELETE /cycle/periods` (Imane `201`/`200`, Idriss `403`), `POST /cycle/wellness` (Imane only), `GET /cycle/export` (Imane only).
- **Journals & PIN Vault**: `GET/POST/DELETE /journals`, `POST /vault/pin`, `GET/POST/DELETE /vault` (`403 VAULT_LOCKED` without matching `x-vault-pin`).
- **Rituals, Games, Court & Pet**: `GET /rituals`, `POST /rituals/jar|coupons|dictionary`, `GET/POST /games`, `POST /games/:id/move`, `POST /court`, `POST /court/:id/vote`, `POST /pet/action`.
- **Planner & Wrapped**: `GET /planner`, `POST/DELETE /planner/calendar`, `POST/PATCH/DELETE /planner/tasks`, `POST/DELETE /planner/notes`, `POST /planner/expenses`, `POST/PATCH/DELETE /planner/wishlist`, `GET /wrapped`.
