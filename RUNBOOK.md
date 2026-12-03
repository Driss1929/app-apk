# Operations Runbook

## Common Tasks
- **Start Dev Server**: `npm run dev` (Express + Vite middleware on port 3000)
- **Typecheck**: `npm run lint` (`tsc --noEmit`)
- **Run Automated Tests**: `npx tsx --test src/lib/journeyLogic.test.ts src/lib/i2Universe.test.ts`
- **Production Build**: `npm run build`
- **Start Production**: `npm start`

## Incident Troubleshooting
- **SSE Events Not Updating**: Check `/api/events/stream` response in DevTools Network tab; ensure reverse proxies do not buffer `text/event-stream` responses (`X-Accel-Buffering: no`).
- **Vault Returns `403 VAULT_LOCKED`**: Confirm the user supplies the matching `x-vault-pin` header via the UI unlock modal.
- **PWA Asset Caching Stale**: Increment build or clear site data / unregister service worker in browser DevTools -> Application -> Service Workers.
