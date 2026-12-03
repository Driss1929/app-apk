# Technical & Platform Limitations — I² Universe

1. **Browser Geolocation vs Background GPS**: Web browsers and PWAs only provide GPS coordinates while the app is open and the user explicitly grants browser Geolocation permission. Continuous silent background GPS tracking is neither possible in standard web browsers nor permitted under our anti-surveillance policy.
2. **Storage Runtime in Preview**: When no `DATABASE_URL` environment variable is supplied, I² Universe runs on an in-memory store (`memoryStore` + `i2Store`) that resets when the Node server restarts. Configuring `DATABASE_URL` enables persistent PostgreSQL storage with Row-Level Security (`src/db/rls.sql`).
3. **Screenshots & View-Once Copies**: Web browsers cannot prevent a recipient from taking a physical photo or OS screenshot of displayed messages, photos, or widgets.
4. **Medical Disclaimer (Cycle Tracker)**: Average cycle length, ovulation windows, and next-period dates are purely mathematical estimates derived from logged history. They are NOT medical diagnoses and must NEVER be used as contraception.
5. **Hijri Calendar Variance**: Calculated Umm al-Qura dates via `Intl.DateTimeFormat` may differ by 1–2 days from officially observed lunar sightings in Morocco.
6. **Screenshot / Media Size Caps**: Uploaded photos are resized client-side via Canvas (`max 1280px`) and voice recordings are capped at 10 MB per message to protect server memory and bandwidth.
