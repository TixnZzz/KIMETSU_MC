# Damage Pipeline

One order for every ability and weapon hit. Code home (VS-1): `combat/damage/DamagePipeline` using `StatBalance` math that already exists.

| # | Step | Exists today? |
|---|---|---|
| 1 | Receive intent (`use_form` / melee) | ✅ |
| 2 | Validate: alive, faction, weapon, unlock | partial (no unlock; faction check fails open) |
| 3 | Validate cooldown / resource / cast state | cooldown ✅, resource ❌ |
| 4 | Server builds hitbox, finds targets | ✅ `HitShape` |
| 5 | Power from stats + weapon (`physicalPower` / `breathingPower` / `bloodArtPower`) | formula ✅, **not used by forms** |
| 6 | × ability coefficient, per-hit falloff | hardcoded per form |
| 7 | Armor (max 30%) | ❌ |
| 7b | Active guard: block / perfect block (`guard/`, numbers in `ability/common/guard.json`) | ✅ every hit on a player, see below |
| 8 | PvP/PvE mult, level adjust, per-hit cap (`finalDamage`) | formula ✅, not used |
| 9 | Statuses, knockback, interrupt, sever roll | knockback ✅ |
| 10 | Apply damage (`hurtServer`), record result, emit domain event | ✅ apply only |
| 11 | Sync result (cooldown, profile) | ✅ |
| 12 | Client plays VFX/SFX/animation from event | ✅ (but geometry from server) |

Notes:
- `BreathDamage` sets `invulnerableTime = 0` for multi-hit. Keep, but cap hits per target per cast via data (`hit_count`).
- Sheet scale → MC scale via `MC_DAMAGE_SCALE` in one place only.

## Step 7b: guard (block / perfect block)

Runs on **every** hit a player takes (vanilla melee, mobs, arrows, breathing forms), inside `LivingEntity.hurtServer` at the vanilla shield point (`guard/mixin/LivingEntityGuardMixin`), after the invulnerable/dead checks. Rules are pure Java in `guard/GuardRules` + `GuardState` (unit tested in `GuardRulesTest`).

- Blockable = has an attacker or projectile, has a source position, not `bypasses_shield`. Only from the front half (`arc_degrees` 180).
- Perfect = first `perfect_window_ticks` ticks after the guard goes up (sword 6 = 0.3 s, fist 4 = 0.2 s). The window only opens if the guard was down for `perfect.rearm_ticks` (12) first, so mashing never keeps it open. Hits within `perfect.chain_ticks` (8) after a perfect are perfect too (multi-hit forms).
- Perfect: the whole hit is cancelled (no damage, knockback, flash or i-frames). The attacker (melee, within 5 blocks) is staggered: Slowness IV + Weakness II for 20 ticks, knocked back 0.6, attack timer reset, `guard.staggered` animation.
- Block: sword takes 70% away, fist 40%; the rest goes through vanilla (armor, i-frames, knockback) as "blocked by item".
- A guarding player deals no damage. Guarding slows movement by 35% and stops sprinting.
- Stamina cost: `stamina.block_cost` is in the JSON but 0 until stamina is live.
- Checked in game 2026-12-01 (`tools/anim/make_guard_damage_check.py`, hit 6): none 6, sword block 1.8, sword perfect 0, from behind 6, fist block 3.6, fist perfect 0.
