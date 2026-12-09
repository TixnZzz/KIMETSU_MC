# Client / Server Boundary

Also covers roadmap `security/CLIENT_SERVER_TRUST.md` (one owner doc).

## Rules (PROPOSED → lock on Tin review)
1. **Server decides:** character creation, faction, rank, lives, stats, XP, damage, hit result, cooldown, resource, status, severing, persistence, rewards.
2. **Client shows:** screens, camera, particles, ribbons, models, animation, sound playback, input preview.
3. Client sends **intent only** (`use_form(id)`, `allocate_stats(add[])`, `choose_faction(name)`). Server validates every field.
4. Server sends **state** (profile, cooldowns) and **semantic events** (who, what id, where, direction, seed). Client builds visuals itself.
5. `src/main` never imports `net.minecraft.client.*` or `com.kimetsu.eternalnight.client.*`. Dedicated server must boot (test T-3).
6. Any value from client is clamped and checked: range, ownership, cooldown, distance, state. Reject quietly + rate limit.
7. Fail **closed**: if save cannot be read, deny the action (not allow).

## Current gaps (from audit)
| ID | Gap | Fix when |
|---|---|---|
| B1 | `AbilityHandler.isAllowedFaction` allowed on IOException | ✅ fixed VS-1: IOException = deny (fail closed) |
| B2 | No rate limit on `use_form`, `allocate_stats`, `request_profile` | open (skipped in VS-1, cooldown already guards `use_form`) |
| B3 | `WaterVfx` builds ribbon geometry on server (C6) | ◐ VS-1: Form 1 now client-drawn via `ability_fx`; Forms 2-11 later |
| B4 | Dev tools (`DevAutoShot`, `VfxCapture`) ship in release jar (guarded by system props) | before public |
