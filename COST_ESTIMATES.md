# Cost Estimates

I² Universe runs strictly on self-hosted or low-cost single-node infrastructure with zero third-party SaaS subscriptions required:
- **Local / Single-User Preview (Memory Mode)**: $0/month (runs directly on Node.js + Vite/Express without paid APIs).
- **Managed PostgreSQL + Node Hosting (e.g., Render / Railway / Fly.io + Neon/Cloud SQL)**: ~$0–$10/month for a two-user private app.
- **Map / Geolocation / Hijri Dates / Search / Voice Notes**: $0/month — uses native browser APIs (`navigator.geolocation`, `MediaRecorder`, `Intl.DateTimeFormat`) and deterministic server algorithms (`geo.ts`, `cycleEngine.ts`, `darijaSearch.ts`, `gameEngine.ts`).
