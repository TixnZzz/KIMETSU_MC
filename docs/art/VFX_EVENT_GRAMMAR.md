# VFX Event Grammar

Every ability VFX is described with the same phases. Not all phases are required; the VFX template must say which are used.

| Phase | Meaning | Anchor | Water example (today) |
|---|---|---|---|
| `ANTICIPATION` | readable wind-up | caster / weapon | — (none yet) |
| `CAST` | effect leaves user/weapon | weapon tip | ribbon head start, sound |
| `TRAVEL` | path of stroke/projectile | world curve | `STYLE_BODY` ribbon + shards |
| `IMPACT` | hit confirm | target | `WaterVfx.impact` burst + foam + CRIT |
| `LINGER` | residual | ground/world | `STYLE_RING` ripple, falling cubes |
| `CANCEL` | interrupted / missed | caster | — |

## Event ids
`<ns>:vfx/<style>/<ability>_<phase>` e.g. `kimetsu:vfx/water/surface_slash_impact` (namespace `kimetsu` = current VFX namespace, see ASSET_NAMING).

## Server → client
Server sends one semantic event per phase that needs sync (usually CAST and IMPACT): `{vfx_id, caster, origin, dir, seed, start_tick, scale}`. Client builds curves, cubes, particles from the id + seed (deterministic). This replaces per-stroke `water_ribbon` geometry in VS-1 (audit C6).

## Reusable components (from Water, generalize after VP-3)
`StrokeRenderer` (core strip + cube lanes + spike + glow + bloom), `BurstShape`, `RingShape`, `ShardParticle`, `FoamParticle`, `CurlParticle`, `CameraShake`. Element = palette + texture set swap, not new code (VFX guide §6 today says copy the renderer; VS-1 turns copy into parameters).
