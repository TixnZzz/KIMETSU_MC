# Performance Budget (200-player target)

200 concurrent is a **target**, not a promise; must be proven by load test (roadmap §2.12). All numbers PROPOSED.

| Area | Budget |
|---|---|
| Server tick | avg MSPT ≤ 35 ms, p99 ≤ 50 ms at target load |
| KIMETSU share of tick | ≤ 5 ms avg (abilities, scheduler, progression) |
| `AbilityScheduler` | ≤ 2000 pending tasks; O(n) scan per tick today — replace with tick-bucket map before load test |
| Hit queries | ≤ 8 entity box queries per cast step |
| Network per player | ≤ 8 KB/s KIMETSU S2C average in combat |
| VFX | see `art/VFX_PERFORMANCE_BUDGET.md` |
| Saves | no full-file JSON write per XP gain at scale → batch/dirty-flag save every N s (today: write per change) |
| Memory | profile map ≤ 1 KB per player |
| Entities | dummies/NPC per chunk cap (later) |

## How to measure (T-4)
`/tick query` / spark-like profiler (needs Tin OK before adding any mod), packet byte counter in a debug build, cube counter already in renderer.
