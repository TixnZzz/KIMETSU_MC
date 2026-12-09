# Combat Rules

Status: PROPOSED contract. Numbers = PROPOSED (decision log P-001..P-005).

- Server decides every hit (see `architecture/CLIENT_SERVER_BOUNDARY.md`).
- Every damaging action goes through [DAMAGE_PIPELINE.md](DAMAGE_PIPELINE.md). No skill computes its own final damage.
- Every hit area uses a named shape from [HITBOX_STANDARD.md](HITBOX_STANDARD.md). Hit area = what is drawn (VFX guide §5).
- Cooldowns and costs follow [RESOURCE_AND_COOLDOWN.md](RESOURCE_AND_COOLDOWN.md).
- Status effects come from the catalog in [STATUS_EFFECTS.md](STATUS_EFFECTS.md).
- Sword base damage equal for all standard swords (D-006). Stats carry damage.
- Human uses Breathing, Demon uses Blood Art (D-002). Breathing requires holding a sword (`kimetsu:swords` tag, today: main hand or any hotbar slot — check if hotbar is intended, OPEN).
- Severing rules: D-016, D-016a (human off-hand only), D-016b (demon both arms + neck) (model plan §8A owns the details).

## PvP / PvE (was `PVP_PVE_RULES.md`)
| Rule | PvP | PvE |
|---|---|---|
| Damage multiplier | 0.85 | 1.00 |
| Per-hit cap | 30% target max HP (ultimate 38%) | same (bosses may override) |
| Level adjust | ±1%/level, 0.85–1.15 | same |
| CC duration | diminishing returns (STATUS_EFFECTS) | full |
| Player severing | off by default (D-017) | on for NPC demons |
All values PROPOSED (P-002).
