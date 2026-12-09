# Module Boundaries

Keep today's packages. Add new packages **only when a vertical slice needs them** (roadmap §2.2). Target map:

| Package (today) | Owns | May depend on | Later split |
|---|---|---|---|
| `character` | profile, faction, rank, lives, storage | `progression` (stats only) | `character/storage` when DB |
| `progression` | level, XP, stats, `StatBalance` | `character` | balance → data file (VS-1) |
| `ability` | registry, handler, scheduler, forms | `character`, `combat`, `network` | `ability/definition` (data), `ability/execution` |
| `combat` | hit shapes, damage | `progression` (power) | `combat/damage`, `combat/hitbox`, `combat/resource`, `combat/status` |
| `combat/WaterVfx` | **misplaced**: presentation | — | move geometry to `client/render/vfx` (VS-1) |
| `network` | payload types, receivers | all server modules | payload catalog stays here |
| `particle` | particle **types** (common registry) | — | `vfx` registry ids |
| `client.*` | all rendering/UI/input | common packages | `client/vfx`, `client/ui`, `client/entity`, `client/animation`, `client/audio` |

Dependency direction: `client → network → ability → combat → progression → character`. Never backwards. No module talks to the client package.
