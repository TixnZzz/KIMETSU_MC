# VFX Performance Budget (PROPOSED)

Caps that exist in code today (`WaterRibbonRenderer`): 2500 cubes/frame, 520 cubes/stroke, 160 active strokes, render 96 blocks, server send radius 80 blocks, 28 points/payload.

| Budget | Value | Why |
|---|---|---|
| Per ability cast: network | ≤ 3 packets, ≤ 200 bytes total to each viewer | 200 players |
| Per ability cast: server `sendParticles` calls | 0 for custom VFX (client spawns) · vanilla hit particles ≤ 2 calls | |
| Per ability: client cubes | ≤ 520 | today's cap |
| Per player active VFX | ≤ 4 strokes | spam guard |
| Client total | 2500 cubes/frame, 160 strokes (keep) | |
| Distance tiers | full ≤ 32 b, reduced (no cubes, glow strip only) 32–64 b, none > 64 b for others' effects | crowded areas |
| Quality setting | low / medium / high client option: high = today, medium = ½ cubes, low = strip only | roadmap §2.5 |
| Screen cover | effect must not cover > 25% of screen for the caster in 3rd person, and never the crosshair target silhouette in 1st person | D-010 |
| Lifetime | ≤ 40 ticks except LINGER zones (≤ 100) | |

Measure with T-4 (`operations/PERFORMANCE_BUDGET.md`).
