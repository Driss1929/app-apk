# ADR-002: Centralized Consent & Privacy Guard

- **Status**: Accepted
- **Context**: Privacy mistakes (e.g., leaking private journals, unshared cycle records, secret gifts, or paused GPS coordinates in API payloads or Wrapped analytics) violate core project invariants.
- **Decision**: Centralize all cross-partner visibility rules in `src/lib/privacyGuard.ts` and test them directly against unauthorized viewer requests. Sensitive permissions default to `false`.
- **Consequences**: Every route handler filters responses through explicit guard functions before serialization, guaranteeing privacy boundaries even in memory fallback mode.
