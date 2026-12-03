# ADR-003: Honest Encryption Boundaries

- **Status**: Accepted
- **Context**: Full Signal-protocol E2EE requires audited device key exchange, backup key escrow, and client-side encrypted search indexes.
- **Decision**: Use `scrypt` hashing for passwords/PINs, TLS in transit, EXIF stripping on client uploads, and server-side RLS/privacy guards now, while explicitly documenting E2EE as deferred (`ENCRYPTION.md`, `DEFERRED.md`) rather than advertising unverified crypto.
- **Consequences**: Clear security guarantees without fragile custom cryptography.
