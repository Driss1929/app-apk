# Deployment Guide

## Requirements
- Node.js 20+
- Optional: PostgreSQL database URL (`DATABASE_URL`) for durable server persistence across restarts (runs in full interactive memory mode if `DATABASE_URL` is unset).

## Build & Start Commands
```bash
npm install
npm run build
npm start
```
The production server (`server.ts`) serves the built Vite SPA + PWA manifest/service worker and all `/api/*` and `/api/i2/*` endpoints on `PORT` (defaults to `3000`).

## Environment Variables (`.env.example`)
- `PORT=3000`
- `DATABASE_URL=` (optional PostgreSQL connection string)
- `SESSION_SECRET=` (signing secret if auth sessions are used)
- `APP_DEMO_SEED=false`
