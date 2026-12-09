# Animation: <category.name>
Owner standard: `docs/MODEL_ANIMATION_FRAMEWORK_PLAN.md` §6.

| Field | Value |
|---|---|
| Rig | player pose layer / GeckoLib NPC / vanilla prop |
| Length | seconds (20 fps, snap 0.05) |
| Loop | loop / one-shot / hold last |
| Priority | death > skill > attack > draw > hurt > run > walk > idle |
| Phases | windup / hit frame (tick) / recovery |
| Events | `hit`, `step`, `vfx:<id>`, `sound:<id>` at ticks |
| Cancel windows | ticks where input/hurt can cancel |
| Blend in/out | 0.1 s default |
| Hands | authored right, mirrored left |
| First person asset | `fp_<id>` yes/no |
| Bones touched | |
| Server delay match | hit frame tick = ability data delay |
