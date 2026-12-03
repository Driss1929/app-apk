# I² Universe — Data & Endpoint Map

## Server Persistence & APIs (`/api/i2/*`)
- `/workspace`: Couple config, per-user mode/theme/timezone/language/notifications, countdowns, coins & XP.
- `/consent`: Granular boolean toggles + GPS precision + access audit log (`gps_view`, `cycle_view`, `emergency_card_view`, `vault_unlock`, `data_export`).
- `/widgets`, `/widgets/plant/water`, `/widgets/heart-jar/tap`: Interactive live partner widgets with revisions, replies, reactions, scheduling, and rotation.
- `/chat`, `/chat/typing`, `/chat/read`, `/chat/:id`: Private encrypted-at-rest style chat, polls, stickers, drawings, voice notes, shared links, multilingual search.
- `/presence`, `/affection`, `/location`, `/location/pause`, `/checkins`: Presence, affection bursts, consent-filtered coordinates/distance, safe check-ins.
- `/cycle/*`: Imane-exclusive CRUD + export/delete + consent-filtered partner summary.
- `/journals/*`, `/vault/*`, `/capsules/*`, `/rituals/*`: Journals (19 formats), PIN-protected vault, time capsules/Open-When, Daily 1-Photo ritual, Appreciation Jar, Coupons, Inside-Joke dictionary.
- `/games`, `/games/:id/move`, `/court`, `/pet/action`, `/swipe/:deckKey`: 17 server-validated multiplayer games with secret redaction, Love Court, Virtual Pet, mutual-only Swipe decks.
- `/world/*`, `/lovemap`, `/connection/*`, `/encyclopedia`, `/lifestyle/*`, `/wellness/*`, `/calls/*`, `/notifications/prefs`: Virtual Home & Garden, Love Map, Long-distance connection tools, Morocco passport, Encyclopedia, Watch/Radio/Recipes/Travel/Subscriptions/Decisions/Support, Emergency Card, Habits, WebRTC call signaling, and notification prefs.
