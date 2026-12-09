# Ability: <Display Name>
`id`: `kimetsu-eternal-night:ability/<style>/<name>` · status: draft | approved · decision refs:

| Field | Value |
|---|---|
| Faction / style | HUMAN + Water / DEMON + <art> |
| Slot / form no. | |
| Gameplay purpose | (one line: poke, gap close, AoE clear, counter, ultimate…) |
| Target | self / single / multi / area |
| Unlock | level / mastery / rank / quest |
| Cost | resource + amount |
| Timing (ticks) | cast / active / recovery / cooldown |
| Hitbox | shape (HITBOX_STANDARD) + params, max targets, hit once per target? |
| Damage | type, coefficient, hit count, falloff (pipeline does the rest) |
| Statuses | id, duration, stacks, chance |
| Knockback / sever | |
| Counterplay | how the enemy avoids or punishes it |
| PvP vs PvE | differences |
| Animation | `skill.<style>_<n>` + hit frame tick |
| VFX | ids per phase (VFX_TEMPLATE) |
| SFX | ids per layer |
| Data file | `data/kimetsu-eternal-night/ability/<style>/<name>.json` |
| Tests | unit (numbers), dummy DPS, 2-client visual |
| Budget check | packets/cubes within limits |
