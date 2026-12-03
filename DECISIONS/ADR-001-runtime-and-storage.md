# ADR-001: Dual-Mode Persistence & Web/PWA Runtime

- **Status**: Accepted
- **Context**: The applet runs inside AI Studio Web (Node.js 22 + Express + Vite on port 3000) where PostgreSQL (`DATABASE_URL`) may or may not be provisioned yet, while production deployment targets PostgreSQL + Drizzle + RLS.
- **Decision**: Maintain pure domain logic (`src/lib/*`), PostgreSQL schema (`src/db/schema.ts`, `src/db/bootstrap.ts`), and an identical in-memory fallback store (`src/db/memoryStore.ts`, `src/db/i2Store.ts`) mounted automatically when `!isDatabaseConfigured()`.
- **Consequences**: Every module runs immediately out of the box with real state transitions, server validation, and SSE sync, while seamlessly upgrading to persistent PostgreSQL when `DATABASE_URL` is provided.
