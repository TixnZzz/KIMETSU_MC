# Data Schema

## 1. Persistent player data (exists)
File: `<world>/data/kimetsu/characters.json` — map `playerUuid → CharacterProfile` (Gson).

| Field | Type | Notes |
|---|---|---|
| characterId | UUID string | separate from player UUID ✅ |
| playerUuid, playerName | string | name is a snapshot |
| displayName | string? | character name from the creation screen (3-16 `[A-Za-z0-9_]`, unique among live characters); null in older saves = account name. Admin only: `/kimetsu core <player> rename <name>` |
| appearance | object? | `body, skin, hair, hairColour, eyes, eyeColour, outfit, outfitColour, height, hairColour2` (indexes into `Appearance` tables; `hair` = one of 25 styles per body in `HairStyles`; `hairColour2` 0 = no tip colour; height -8..8 %); null in older saves = own skin. Optional field, no schema bump |
| faction, rank | string | enum names |
| level, experience, unspentPoints | int | |
| strength, agility, vitality, stamina, technique | int | |
| lives | int | |
| createdAt | epoch ms | |

**Done in VS-1:** root object `{ "schema_version": 1, "characters": {…} }` instead of bare map, backup before migrate (`CharacterSaveFormat`, `CharacterStorage`). Unknown/future version = refuse to load (no overwrite). See [SAVE_MIGRATION_POLICY.md](SAVE_MIGRATION_POLICY.md).

## 2. Content definitions (PROPOSED, not built)
Location: `src/main/resources/data/kimetsu-eternal-night/<category>/<path>.json` (datapack-style, reloadable). Loaded server side; client gets only display data it needs.

Categories: `ability/`, `weapon/`, `status/`, `vfx/` (client asset side: `assets/<ns>/vfx/`), `balance/`.

Common header for every definition:
```json
{ "schema_version": 1, "id": "kimetsu-eternal-night:ability/water/surface_slash", "tags": [] }
```

Ability fields (full list in [templates/ABILITY_TEMPLATE.md](../../templates/ABILITY_TEMPLATE.md)): `faction, style, slot, unlock, cost{resource,amount}, timing{cooldown_ticks,cast_ticks,active_ticks,recovery_ticks}, targeting{range,angle,max_targets,filters}, hitbox{shape,…}, damage{type,coefficient,hit_count,falloff}, statuses[], presentation{animation,vfx[],sfx[]}`.

Rules: no code/script in JSON · invalid file = log error with path + field, skip that entry, never crash · defaults written in this doc, not in Java · ids immutable.

**VS-1 reality:** first file is `src/main/resources/kimetsu-eternal-night/ability/water/surface_slash.json`, read from the mod jar classpath with Gson (`AbilityDefinition`) so client and server read the same numbers. Shape is flat: `schema_version, id, faction, style, form, cooldown_ticks, values{…}`. Missing required key = log + form not registered, never crash. Datapack-style reload + full field list above stay PROPOSED until more forms move (Codec vs Gson re-decide then).

## 3. Balance (PROPOSED)
`StatBalance` stays the single balance home until VS-1, then moves to `data/.../balance/stats.json` loaded into the same field names. Numbers are PROPOSED (P-001..P-004).
