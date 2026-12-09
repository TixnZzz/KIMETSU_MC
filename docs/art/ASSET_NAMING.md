# Asset Naming and Folders

## Namespaces (current reality, see O-03)
| What | Namespace | Path |
|---|---|---|
| Items, item models, item textures, entity textures, lang, payload ids, blockbench sources | `kimetsu-eternal-night` | `assets/kimetsu-eternal-night/...` |
| Particles JSON, particle textures, VFX textures | `kimetsu` | `assets/kimetsu/particles/`, `assets/kimetsu/textures/particle/` |
| Item tags | `kimetsu` (`kimetsu:swords`) and `kimetsu-eternal-night/tags/item` both exist | `data/...` |
Do not mix (wrong namespace = purple texture, VFX guide pitfalls). Old `assets/kimetsu/lang/en_us.json` is stale; real lang = `assets/kimetsu-eternal-night/lang/en_us.json`.

## File names
- lower_snake, ASCII, English only.
- Pattern: `<style|weapon|faction>_<thing>[_<variant>][_<frame>]`, e.g. `water_shard_0.png`, `flame_band_glow.png`, `standard_katana.json`.
- Animated frames `_0.._n`. No version numbers in game asset names; versions live in Git.
- Characters/demons: `<faction>_<role>` (e.g. `demon_brute`), never canon names in asset ids (IP, O-08).

## Folders
| Kind | Source (editable) | Export (game) |
|---|---|---|
| Models | `design/models/<id>/<id>.bbmodel` (model plan §6.6) | `assets/kimetsu-eternal-night/models/...` |
| VFX textures | `design/vfx-textures/` generator | `assets/kimetsu/textures/particle/` |
| UI art | `design/ui/` | `assets/kimetsu-eternal-night/textures/gui/` |
| Sounds | `design/audio/<id>.wav` + `SOURCES.md` | `assets/kimetsu-eternal-night/sounds/` + `sounds.json` |
| Approval sheets | `design/approval/<id>/` | — |
| Old/backup | outside repo (AGENTS.md rule) — `backup/` and `design/vfx-backup-*` need Tin decision | — |

## Metadata
Every new asset batch adds a row to `design/ASSETS.md` (create on first use): file, author/tool, license, source link, date. Required before public release.
