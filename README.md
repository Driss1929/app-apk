# I² Universe — Native Android (Kotlin + Jetpack Compose)

**Two personalities. One story. Infinite discoveries.**

A private relationship adventure, interactive quiz journey, and cozy sanctuary built exclusively for **Idriss & Imane**, rewritten natively for Android with Kotlin, Jetpack Compose, Material 3, and Room persistence.

## Core Architecture
- **UI**: Jetpack Compose + Material 3 (`enableEdgeToEdge`, adaptive `NavigationBar` / `NavigationRail`, RTL support for Arabic, 7 theme presets + light/dark mode, bundled `Fraunces`, `Plus Jakarta Sans`, and `JetBrains Mono` typography).
- **Data & Persistence**: On-device Room SQLite (`AppDatabase`, `UniverseRepository`) + bundled JSON asset pools (`50 chapters`, `1,540 prompts`, `370 daily questions`, `370 challenges`, `508 date ideas`, `36 closeness questions`, `5 swipe decks`, `12 Moroccan cities`, `12 dishes`).
- **Privacy & Consent**: Strictly two accounts (`idriss` and `imane`) with instant 1-tap profile switching. Sensitive permissions (`gpsDistance`, `gpsMap`, `cycle_*`, `emergencyCardVisible`) default to `false` (opt-in) and enforce viewer filtering, secret redaction, PIN-protected Vault access, and audit logging.
- **Hardware Integrations**: Real Android `LocationManager` GPS fixes (with runtime permission flow), `MediaRecorder` / `MediaPlayer` voice notes with `1x/1.5x/2x` playback (`RECORD_AUDIO`), and zero-permission Android Photo Picker (`PickVisualMedia`).

## Known Limitations / Deferred Server Features
- **Local Single-Device Sync**: Data persists locally via Room; real-time remote SSE/WebRTC calling, TURN relay, and FCM push notifications require a dedicated hosted backend.
- **Home-Screen Glance Widgets**: The Live Partner Widget Studio operates in-app rather than via Android AppWidget/Glance home-screen providers.
