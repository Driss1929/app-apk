# Consent Matrix — I² Universe

Every category below is independently owned and toggled by each partner (`idriss` or `imane`). All sensitive toggles default to `false` (`revoked`) on workspace initialization.

| Consent Key | Owner | Default | Effect When Enabled | Effect When Revoked |
|---|---|---|---|---|
| `gps_distance` | Each partner | `false` | Partner can see straight-line Haversine distance & staleness timestamp | Distance displays as "Sharing paused"; coordinates hidden |
| `gps_map` | Each partner | `false` | Partner can see authorized pin (precise or approximate ~1.5 km grid) | Map hides partner pin completely |
| `gps_precision` | Each partner | `'approximate'` | `'precise'` sends exact coords; `'approximate'` snaps to ~1.5 km grid | Reverts to no coordinates shared |
| `mood_visibility` | Each partner | `true` | Partner sees current mood, intensity & support request | Partner sees "Mood kept private" |
| `availability_visibility` | Each partner | `true` | Partner sees availability status & local time window | Partner sees availability hidden |
| `cycle_next_period` | `imane` | `false` | Idriss sees estimated next period date range + uncertainty | Hidden from Idriss (`403`/redacted) |
| `cycle_phase` | `imane` | `false` | Idriss sees estimated phase label (e.g., Follicular) + supportive tips | Hidden from Idriss |
| `cycle_wellness` | `imane` | `false` | Idriss sees daily energy/pain check-in summary | Hidden from Idriss |
| `cycle_symptoms` | `imane` | `false` | Idriss sees explicitly shared symptom tags | Hidden from Idriss |
| `cycle_support` | `imane` | `false` | Idriss sees "What support would help today" note | Hidden from Idriss |
| `read_receipts` | Each partner | `true` | Partner sees message read timestamps | Read timestamps withheld |
| `ai_assistant` | Each partner | `false` | Allows user-triggered suggestions with zero private health/journal context | Local non-AI curated prompts used |
| `notifications_sensitive_preview` | Each partner | `false` | Disabled by default: lock-screen/toast text never shows medical or location details | Generic notification titles only |

## Audit Trail
Sensitive consent changes and partner views of authorized cycle summaries or vault accesses are recorded in `sensitiveAccessLogs` (visible in Profile -> Privacy Dashboard).
