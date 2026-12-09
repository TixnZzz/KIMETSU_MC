# Glossary and ID Conventions

| Term | Meaning | Code name |
|---|---|---|
| Faction | HUMAN or DEMON | `Faction` enum |
| Character | one profile per Minecraft UUID | `CharacterProfile` |
| Rank | e.g. UNRANKED, MIZUNOTO … Hashira; demon UNRANKED … Upper Rank | `profile.rank` (String) |
| Lives | remaining deaths before permanent loss | `profile.lives` |
| Breathing Style | human skill family (Water, Flame …) | `BreathStyle` |
| Form | one breathing technique, id 1..N | `BreathForm` |
| Blood Demon Art (BDA) | demon skill family | not built |
| Ability | generic term for Form or BDA skill | — |
| Stat | STR, AGI, VIT, STA, TEC | `StatType` |
| Stamina / Blood Gauge | human / demon skill resource | not built |
| Hashira / Upper Rank | player-held top positions (9 / 6) | not built |
| Final Selection | human trial that grants MIZUNOTO | not built |
| Sever / Sever Event | limb cut / QTE on crit | model plan §8A-8B |
| Semantic event | small server→client message ("form 1 cast here") | see `architecture/NETWORK_PROTOCOL.md` |
| Tick | 1/20 s. All durations in ticks | — |

## IDs
- Format: `<namespace>:<category>/<path>` lower_snake, e.g. `kimetsu-eternal-night:ability/water/surface_slash`.
- Namespace today: registry/items/lang/payload = `kimetsu-eternal-night`; particles/VFX textures = `kimetsu` (see O-03, `art/ASSET_NAMING.md`). Do not add a third.
- IDs are permanent. Rename = alias + migration entry in `data/SAVE_MIGRATION_POLICY.md`.
- Lang keys: `<type>.kimetsu-eternal-night.<path>` for registry things; `kimetsu.<area>.<key>` for UI/messages (as today). English only (D-001).
