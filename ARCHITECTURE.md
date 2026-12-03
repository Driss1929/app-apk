# Architecture — I² Universe

## High-Level Runtime
I² Universe runs as a full-stack TypeScript web & installable PWA application served from a single Express + Vite HTTP server on port `3000`:

- **Client (`src/`)**: React 19, TypeScript, Tailwind CSS v4 (with `@custom-variant dark`), Lucide icons, Recharts, Canvas Confetti, and native Web APIs (`MediaRecorder`, `Geolocation`, `Canvas 2D`, `Web Crypto API` / local offline cache).
- **Navigation Shell**: 6-hub navigation (`Home`, `Chat`, `Play`, `Our Life`, `Planner`, `Profile`) adapting across 3 Experience Modes (`Simple`, `Standard`, `Universe`) and 2 Relationship Modes (`Together`, `Long-Distance`).
- **Server (`server.ts`, `src/db/`)**: Express REST API (`/api/*` and `/api/i2/*`) + Server-Sent Events stream (`/api/events/stream`) for real-time two-partner synchronization.
- **Persistence Dual-Mode**:
  - **PostgreSQL + Drizzle ORM + RLS**: When `DATABASE_URL` or `SQL_*` is configured, uses PostgreSQL with Row-Level Security (`src/db/rls.sql`, `src/db/bootstrap.ts`).
  - **In-Memory Store Fallback**: When no external PostgreSQL database is configured in preview/dev environments, `src/db/memoryStore.ts` + `src/db/i2Store.ts` + `src/db/memoryApiRouter.ts` + `src/db/i2ApiRouter.ts` power all endpoints with identical privacy guards and transition logic.

## Core Modules & Boundaries
1. **Consent & Privacy Guard (`src/lib/privacyGuard.ts`)**: Centralized server-side access-control checks enforced before returning location, cycle, journal, vault, secret gift, or quiz data.
2. **Real-Time Sync Bus (`chapterEventBus` + `/api/events/stream`)**: Emits typed events after persisting mutations. Sensitive payloads are omitted or sanitized; clients re-fetch authorized views on relevant events.
3. **Domain Engines (`src/lib/`)**:
   - `journeyLogic.ts` & `scoring.ts`: Progressive chapter state machine + deterministic compatibility & prediction scoring.
   - `geo.ts`: Haversine straight-line distance, approximate grid snapping, staleness detection.
   - `cycleEngine.ts`: Cycle averages, uncertainty windows, phase estimates, and partner summary filtering.
   - `darijaSearch.ts`: Arabizi / Darija / Arabic / French / English query normalization.
   - `gameEngine.ts`: Server-authoritative multiplayer game validation.
   - `i18n.ts`: EN / FR / AR (RTL) / Darija strings, `Africa/Casablanca` dynamic IANA timezone formatting, Hijri/Gregorian dual date formatting, and MAD currency formatting.
