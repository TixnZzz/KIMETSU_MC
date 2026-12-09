# Network Protocol and Packet Catalog

Also covers roadmap `security/PACKET_CATALOG.md`. API: Fabric `PayloadTypeRegistry` + `ServerPlayNetworking`/`ClientPlayNetworking` (as used in repo, Fabric API 0.138.4+1.21.10). All ids in namespace `kimetsu-eternal-night`.

## Current packets
| Id | Dir | Fields | Validation now | Rate limit | Issue |
|---|---|---|---|---|---|
| `choose_faction` | C2S | `String faction` | enum parse, duplicate check | none | ok |
| `open_faction_screen` | S2C | — | — | — | ok |
| `use_form` | C2S | `varint formId` | action lock (buffer or drop), not guarding, form exists, sword, faction, cooldown | 8/s (`action_rules.json`), extra dropped, logged once per minute | ok |
| `action_state` | S2C | `varint kind, lockRemaining, lockTotal, skillWait, pendingForm` (≤ 10 B) | — | on cast / buffer / reject / stagger / death, to self only | HUD bar + client input gate (display only) |
| `form_cooldown` | S2C | `int[] remaining` | — | per use | ok |
| `camera_shake` | S2C | intensity, ticks | — | per heavy hit | ok |
| `water_ribbon` | S2C | `float[] points ≤28×3`, width, lifetime, style | — | **many per cast** to all within 80 blocks | Forms 2, 4, 5, 7, 8, 9 still use it; 1, 3, 6, 10, 11 moved to `ability_fx` |
| `ability_fx` | S2C | `int form, int casterId, float x,y,z, float lookX,lookZ, long seed, float power` (~44 B) | — | **1 per cast**, players within 80 (96 for 3/6/10) blocks | Water forms 1, 3, 6, 10, 11. Client draws ribbons, particles and the water dragon head locally (`AbilityFxClient`, `DragonHeadFx`). `power` 0..1 = Dead Calm charge |
| `charge_input` | C2S | `varint formId, varint action` (0 start, 1 cancel) | form holdable, not already holding, sword in main hand, faction, cooldown, action lock free (`ActionServer.beginCharge`); bad = `charge_fx` inactive back to sender | covered by the action lock (one hold at a time) | ok. Release = normal `use_form`; the server times the hold itself (Q-20261202-charge-skills-dragon) |
| `charge_fx` | S2C | `varint casterId, varint formId, varint charged, bool active` (≤ 8 B) | — | on hold start / hit penalty / stop without cast, to self and trackers within 80 | ok. The cast's `ability_fx` / skill clip also ends the hold on clients |
| `allocate_stats` | C2S | `int[] add` | server checks points | none | add rate limit |
| `request_profile` | C2S | — | — | none | add rate limit |
| `profile_sync` | S2C | profile fields | — | on change | ok |
| `guard_input` | C2S | `bool down` (intent only) | alive, not spectating/sleeping/using an item/gliding/riding/swimming | 10 toggles/s (`guard.json`), extra dropped and the real state resent | ok |
| `thread_claw` | C2S | — (empty, intent only) | demon + Thread art + empty main hand, alive, not spectating, guard down; `combo.min_interval_ticks` (9) + shared melee gate (`ActionServer.gateMelee`: lock, dash, interval, charge); server picks the target with its own ray (fist reach + `reach.bonus`, blocks stop it) | gate above (extra packets dropped) | ok. Right click = thread claw, left click = vanilla punch. Swing goes out as `ability_fx` event 200 (power = combo step), hit as 198 |
| `guard_state` | S2C | `varint entityId, varint stance` (0 none, 1 sword, 2 fist) | — | on change + on start tracking, to self and trackers | ok |
| `guard_fx` | S2C | `varint entityId, byte kind, byte stance, float x,y,z, float dirX,dirZ, int seed` (~24 B) | — | 1 per blocked hit, to self and trackers | ok |
| `sheath` | S2C | `varint entityId, bool drawn, bool animate` (≤ 7 B) | — | on change (combat start / 6 s idle / weapon removed) + on start tracking, to self and trackers | ok. Server `sheath/SheathServer` decides; clients show the blade in hand at once on swing/guard/hold (Q-20261202-inventory-rework) |

## Rules for new packets
- One record per packet, `TYPE` + `CODEC` in the record (pattern of `UseFormPayload`).
- C2S = intent ids only. Never damage, rank, lives, XP, resource values.
- S2C gameplay visuals = **semantic event** ≤ 64 bytes: `{event_id, ability_id, caster_entity_id, origin, yaw/pitch, seed, start_tick}`. Client derives curve, particles, sound.
- Every packet listed here before merge: direction, fields, validation, rate limit, max size.
- Default C2S rate limit (PROPOSED): 10/s per player per packet type, drop extra silently, log once per minute.
