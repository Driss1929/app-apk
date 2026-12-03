# I² Universe — Feature Registry

| Domain | Feature | Web Status | Mobile / Native Status |
| :--- | :--- | :--- | :--- |
| Entry & Auth | Direct 1-tap `Idriss <-> Imane` switcher (no login gate) | Implemented | Implemented (`useUniverseStore`) |
| Home & Widgets | Live Partner Widgets (Secret scratch, Shared sky, Heart jar, Interactive plant, Voice, Sticky note, Schedule & Rotation) | Implemented | In-app fallback + `NativeWidgetBridge` pending Android Glance |
| Long-Distance | Thinking of You counter, Simultaneous Touch, Love Radar, Virtual Sunset (`sunCalc.ts`), Silent Companionship, Together Counter | Implemented | Implemented (home store + contracts) |
| Interactive Maps | Leaflet OSM Love Map pins + Morocco 12-City & 12-Dish Passport | Implemented (`InteractiveMapPanel`) | MapLibre dependency configured (`pending_integration` tiles) |
| Journey | 50 Chapters, 1,540 trilingual PG-safe questions, 370 Daily Questions, 370 Surprise Challenges, 508 Date Ideas, Blind Reveal | Implemented | Route & contracts ready |
| Games | 17 server-validated multiplayer games + 10 Co-Op/Trivia suites + Swipe-to-Match | Implemented (`gameEngine.ts` + `PlayHubView`) | Route & contracts ready |
| Virtual World | Virtual Home (8 rooms, lighting, furniture shop, coins), Olive Garden watering, Blind Dream Home | Implemented (`VirtualHomeAndGarden`) | Contracts ready |
| Our Life | 19 Journal formats, Daily 1-Photo Ritual, Time Capsules & Open-When Letters, Partner Encyclopedia (9 sections + quiz), Private PIN Vault, Wrapped | Implemented (`OurLifeHubView`) | `BiometricLockAdapter` configured |
| Media & Lifestyle | Watch Sync, Our Radio, Recipes->Grocery, Travel+MAD calculator, Subscriptions, Decisions, Spots/Contacts/Reminders | Implemented (`MediaAndLifestylePanel` & `PlannerHubView`) | Contracts ready |
| Care & Privacy | Granular Consent Matrix (OFF by default), Imane's Private Cycle Care, Consent-Gated Emergency Card, Personal Habits, Relationship Support Center | Implemented (`CycleAndPrivacyView` & `SupportAndCareExtras`) | RLS SQL policies (`001_i2_universe.sql`) |
| Offline & Calls | Durable Outbox + Backoff + Version Conflict Resolution, AES-256-GCM Encrypted Portable Backup, WebRTC Audio/Video Signaling | Implemented (`offlineSync.ts`, `CallOverlay`) | SQLite Outbox (`sqliteOutbox.ts`), TURN/FCM pending |
