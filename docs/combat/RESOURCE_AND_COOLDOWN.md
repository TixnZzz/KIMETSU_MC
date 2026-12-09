# Resource and Cooldown

| Item | Today | Standard |
|---|---|---|
| Cooldown | per form, `FormCooldowns` (server, in memory, cleared on disconnect) | ticks, from data; clear on disconnect is OK unless Tin wants persist (OPEN) |
| Stamina (Human) | formula only (`maxStamina`), not live | server value, regen per tick, cost per ability, synced in `profile_sync` |
| Blood Gauge (Demon) | none | how it fills = OPEN (O-09) |
| Global cooldown | **built** (Q-20261201-pvp-action-lock): `skill.global_cooldown_ticks` = 4 after the lock ends | PROPOSED value |
| Cast lock | **built**: `skill.lock.N` per form (= length of clip `skill.water_N`, cast + active + recovery in one number). No other skill, no melee, no guard while locked | split into `cast/active/recovery_ticks` when the ability schema grows |
| Input buffer | **built**: skill pressed in the last `skill.buffer_ticks` (6) of the wait fires on the first free tick (server queue, latest press wins); sword click held ≤ `melee.buffer_ticks` (5) on the client | PROPOSED values |
| Melee rhythm | **built**: server drops a hit on a living target if locked, < `melee.min_interval_ticks` (6) since the last hit, or charge < `melee.min_charge` (0.9, +2 tick ping tolerance). Hit holds skills `melee.recovery_ticks` (4) | PROPOSED values |
| Hold and release | **built** (Q-20261202-charge-skills-dragon): every form is hold-and-release. Key down = `charge_input` start: allowed only when a skill could start now (same checks as a cast); the player holds the form's ready pose, locked like in a skill (kind `CHARGE`: no melee, guard or other form), slowed `hold.move_slow` (0.4). Key up = `use_form`, the form fires. Held `hold.limit_ticks` (60) = fires by itself. Holding does **not** make a form stronger, except Dead Calm (`charge.*` in `dead_calm.json`: radius 2.6→6.4, coefficient 1.1→2.6, linear from tick 4 to 40, then capped; slow 0.7, limit 80, a hit takes 12 ticks of charge back). Stagger breaks a hold; a screen or losing the sword cancels it | PROPOSED values, tune in game |
| Interrupt | **built**: perfect-block stagger cuts the running skill (later steps dropped) and locks `stagger.lock_ticks` (12); death/respawn clears all | hit-stun / CC from STATUS_EFFECTS later |

All action numbers: `src/main/resources/kimetsu-eternal-night/ability/common/action_rules.json` (code: `pvp/ActionConfig`, rules: `pvp/ActionState`, tests: `ActionStateTest`).

Order of checks: alive → **action lock / buffer / rate limit** → faction → weapon → unlock → cooldown → resource. Spend resource, set cooldown and start the lock only after all checks pass.
