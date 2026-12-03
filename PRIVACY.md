# Privacy Architecture — I² Universe

## Guiding Principles
1. **Default-Closed Sharing**: Sensitive modules (live GPS coordinates, approximate map location, menstrual cycle predictions/symptoms, private journals, encrypted vault documents, secret gift ideas, AI processing) default to **private / disabled** until explicitly enabled by the data owner.
2. **Instant Revocation**: Disabling a permission in Profile -> Privacy & Consent takes effect immediately on the server and broadcasts a `consent:updated` event to refresh the partner's client state and clear cached shared views.
3. **No Surveillance or Guilt Mechanics**:
   - Disabled GPS or paused mood sharing never triggers "suspicious" or "distant" alerts.
   - No loyalty scores, jealousy scores, or automated sentiment surveillance of private chats.
4. **Medical & Relationship Disclaimers**:
   - Cycle predictions are clearly labeled as statistical estimates, never medical diagnoses or contraception.
   - Quiz compatibility scores explicitly state they measure response alignment, not love or relationship success.
5. **Owner Export & Deletion**:
   - Each partner can export their own permitted data (`JSON`) and permanently delete their own cycle logs, location history, or private journals without affecting the other partner's private records.
