# Security Architecture — I² Universe

## Authentication & Access Model
- **Closed Two-User Workspace**: Only `idriss` and `imane` exist. Public registration is disabled.
- **Preview Usability vs Production Security**:
  - In preview mode (preserving the user's explicit request to open the app immediately to show Imane without a login gate), `resolveSessionUser` resolves `X-Viewer-Username` (`idriss` / `imane`) or active session cookie.
  - Password hashing uses Node.js `crypto.scryptSync` with 16-byte random salt and `crypto.timingSafeEqual` (`src/lib/crypto.ts`).
  - Optional Vault PIN protection hashes user PINs server-side with `scrypt` + timing-safe comparison before unlocking sensitive vault documents.
- **Production Hardening Checklist**: Enable PostgreSQL `DATABASE_URL`, require password login on initial device enrollment, set strong `SESSION_SECRET`, rotate initial passwords (`idriss` / `imane`), and deploy behind HTTPS.

## Vulnerability Mitigations
- **IDOR & Broken Access Control**: Every `/api/*` and `/api/i2/*` endpoint resolves the viewer server-side (`idriss` or `imane`) and passes records through `src/lib/privacyGuard.ts` or PostgreSQL RLS (`withUserRls`).
- **XSS**: React safe text bindings everywhere; zero `dangerouslySetInnerHTML` on user content.
- **SSRF / Untrusted URLs**: Link inbox validates `http:` / `https:` schemes and blocks loopback/private metadata IP ranges before saving or rendering links.
- **Image & Audio Upload Validation**: Data URIs are strictly validated against allowlisted MIME headers (`image/jpeg`, `image/png`, `image/webp`, `audio/webm`, `audio/ogg`, `audio/mp4`, `audio/mpeg`, `audio/wav`) and size caps. Client-side canvas re-encoding strips EXIF GPS metadata from uploaded photos.
- **Secret Handling**: Zero secrets hardcoded in frontend files; all API keys belong strictly in server `process.env`.
