# I² Universe — Claude Code Technical Handoff Guide

## 1. Architecture Overview
- **Web Runtime (Port 3000)**: React 19 + Vite 8 + Tailwind CSS v4 + Express 4 + SSE (`/api/events/stream`). Dev/Preview uses `hmr: false` in `server.ts` and `vite.config.ts` so iFrame proxy does not emit WebSocket errors.
- **Mobile Workspace (`/mobile/`)**: Expo SDK 53 + Expo Router + React Native TypeScript + NativeWind + Zustand + `expo-sqlite` durable outbox + `@supabase/supabase-js` + `expo-secure-store` + `@maplibre/maplibre-react-native` + `expo-local-authentication`. Excluded from root `tsconfig.json` (`"exclude": ["dist", "mobile"]`) so the web preview compiles independently.
- **Zero `@google/genai` Runtime Dependencies**: Verified 0 imports in `src/`, `server.ts`, and `mobile/`.

## 2. Explicit Infrastructure Interfaces
- Web repository & offline sync contracts: `src/contracts/repositories.ts`, `src/contracts/validation.ts`, `src/lib/offlineSync.ts`
- Mobile repository & native bridge contracts: `mobile/src/repositories/contracts.ts`, `mobile/src/repositories/sqliteOutbox.ts`, `mobile/src/repositories/supabaseAdapters.ts`
- Database schema & Supabase Row-Level Security migration: `mobile/supabase/migrations/001_i2_universe.sql`

## 3. Claude Code Next Integration Checklist
1. Supply `EXPO_PUBLIC_SUPABASE_URL` and `EXPO_PUBLIC_SUPABASE_ANON_KEY` in `mobile/.env` to activate live Supabase Auth, Realtime, and Private Storage signed URLs.
2. Add custom TURN relay credentials in `CallOverlay` (`RTC_CONFIG.iceServers`) for symmetric NAT mobile calls outside local Wi-Fi/STUN.
3. Connect `expo-notifications` + FCM push registration to backend notification delivery honoring `perUserNotifications.quietHoursEnabled` and `ramadanMode`.
4. Bind `NativeWidgetBridge.syncHomeWidgetSnapshot` to Android Jetpack Glance AppWidgetProvider for OS home-screen pinning.

## 4. Verification Commands
```bash
npx tsx --test src/lib/journeyLogic.test.ts src/lib/i2Universe.test.ts
npm run lint
npm run build
```
