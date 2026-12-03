# Encryption & Protection Boundaries — I² Universe

## Current Protection (Implemented & Verified)
- **Password & PIN Hashing**: Server-side `crypto.scryptSync` with per-record 16-byte random salt and `crypto.timingSafeEqual` verification (`src/lib/crypto.ts`).
- **Transport Security**: Production deployments use HTTPS/TLS terminating at reverse proxy; session cookies use `HttpOnly; Secure; SameSite=None; Partitioned` over HTTPS.
- **Image Metadata Stripping**: Client-side Canvas re-encoding (`src/lib/imageUpload.ts`) strips EXIF GPS and camera device metadata before photo upload.
- **Access Isolation**: Server-side `privacyGuard.ts` + PostgreSQL RLS (`src/db/rls.sql`) isolate private journals, cycle logs, unrevealed quiz/daily answers, secret gifts, and vault documents.
- **Client-Side PIN Lock**: Optional Vault PIN protects sensitive documents from casual shoulder-surfing.

## Honest Limitation on End-to-End Encryption (E2EE)
- **Important**: Full cryptographic Signal-protocol / Double-Ratchet End-to-End Encryption (where even the database server cannot read chat or widget payloads) is **NOT yet implemented** in the current release and is documented in `DEFERRED.md`.
- Accordingly, server-side Darija search and message history persistence operate on server-stored records protected by authentication, RLS, and TLS in transit.
- We do **not** advertise E2EE until audited key-exchange, device-enrollment, and encrypted attachment flows are implemented.
