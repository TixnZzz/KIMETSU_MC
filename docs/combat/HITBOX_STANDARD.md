# Hitbox Standard

Existing helpers in `combat/HitShape`: `arc`, `sector`, `sphere`, `sphereAt`, plus `horizontalLook`. New shapes map to this vocabulary:

| Shape | Use | Params | Today |
|---|---|---|---|
| `MELEE_ARC` | slash | radius, angle, height | `arc` / `sector` |
| `THRUST_RAY` | stab, Stinger katana | length, width | — |
| `SPHERE_AOE` | burst | radius, center offset | `sphere`, `sphereAt` |
| `CONE` | breath, wave | length, angle | `sector` |
| `LINE_SWEEP` | dash slash | from, to, width | — |
| `PROJECTILE` | thrown/flying wave | speed, size, lifetime | flying wave = repeated `sphereAt` |
| `CHAIN_LINE` | cleaver chain | length, width | — |
| `TRAP_VOLUME`, `PERSISTENT_ZONE` | lingering areas | box/radius, lifetime, tick interval | — |

Every hitbox definition states: origin (caster/weapon/point), direction (re-read each step, VFX guide §5), size, lifetime ticks, hit interval, max targets, `hit_once_per_target`, block collision (default: ignore blocks, PROPOSED), filters (no self, no same-party later).
Rule: drawn VFX size must match hit size within 10% (PROPOSED tolerance).
