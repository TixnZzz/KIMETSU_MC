# Foundation Framework Plan

Status: PROPOSED (2026-12-01). Order = dependency first, then risk. Nothing here is built yet.
Rule: write the smallest standard, prove it with **one** prototype, generalize only after 2-3 real uses (roadmap Phase 4).

## 1. Order

| # | Framework | Depends on | Risk if skipped | Docs | Proof |
|---|---|---|---|---|---|
| 0 | Repo hygiene (commit work, ignore build/run) | — | lose a day of work | AI Setup thread | `git status` clean of build/run |
| 1 | Decisions + glossary + IDs | 0 | redesign loops | `decisions/`, `GLOSSARY.md`, `data/DATA_SCHEMA.md` §IDs | — |
| 2 | Client/server boundary + packets | 1 | cheats, 200-player bandwidth | `architecture/` | VS-1 |
| 3 | Data schema + save migration | 1 | lost characters | `data/` | VS-1 step 8, T-2 |
| 4 | Combat contract (pipeline, hitbox, cooldown, resource) | 2, 3 | every skill own formula | `combat/` | VS-1 |
| 5 | VFX standard (style + event grammar + budget) | 2, 4 | 24 styles look different | `VFX_STYLE_GUIDE.md` + `art/VFX_*` | VP-1..3 |
| 6 | Model + animation standard | 5 | rework every model | `MODEL_ANIMATION_FRAMEWORK_PLAN.md` (other thread) | VP-4 (that plan's P0 spike) |
| 7 | UI design system | 1 | screens drift | `ui/` | VP-5 (existing book = reference) |
| 8 | Audio standard | 5 | noisy fights | `audio/` | inside VS-1 |
| 9 | Asset naming + pipeline | 5, 6, 8 | wrong namespace, purple textures | `art/ASSET_NAMING.md` | lint script later |
| 10 | QA + performance budgets | all | "works on my PC" | `qa/`, `operations/` | T-1..T-4 |

P1 later (after VS-1): status effects code, ability unlock, anti-abuse, DB. P2: quests, NPC, economy, world events.

## 2. Prototypes (acceptance criteria) — NOT built yet

### Technical vertical slice
**VS-1 status 2026-12-01: built** (see Quest Q-20261201-foundation-docs). Done: JSON numbers, damage pipeline, one `ability_fx` per cast, same look (A/B screenshots), save v1 + backup, 11 JUnit tests. Skipped (not needed yet): stamina cost, rate limits, 2-client + dedicated server test.

**VS-1 Human slice** (roadmap Phase 3): join → faction pick → Standard Katana → **one existing water form (Form 1)** moved onto the data path.
Accept when:
- Form 1 numbers (damage coef, cooldown, cost, hitbox) load from one JSON file; Java has no magic numbers for it
- damage goes through `DAMAGE_PIPELINE` order and uses `StatBalance` power, PvP mult and caps
- stamina cost checked and spent on server (needs minimal stamina resource)
- server sends **one** semantic `ability_event` (id, caster, origin, dir, seed, tick) instead of geometry; client draws the same look as today (side by side screenshots match)
- `characters.json` has `schema_version`, migration from today's file passes, backup file made before first migrate
- relog keeps level/stats; cooldown behaviour after relog documented
- dedicated server starts (no client class load); 2-client test: other player sees VFX
- unit tests run in `gradlew test` for pipeline math + migration
- other 10 forms still work unchanged (they move later)

**VS-2 Demon slice** (after VS-1 passes): demon 2 lives, Blood Gauge, one sample Blood Art. Same criteria. Needs Tin's BDA choice first.

### Visual prototypes (owner approval pack)
| ID | Prototype | Accept when |
|---|---|---|
| VP-1 | Standard Katana slash trail (normal attack) | follows VFX guide palette rule, ≤ budget in `art/VFX_PERFORMANCE_BUDGET.md`, readable on snow/grass/night, does not hide target, Tin approves screenshot sheet |
| VP-2 | Water Breathing sample | **already exists** (Form 1-11). Only re-shoot comparison sheet: dark/light bg, low/med/high quality, after size reduction (D-010) |
| VP-3 | Demon Blood Art sample (Akaza-style radial waves or Tin's pick) | own 5-color palette, distinct shape language from Water, same grammar + budget, Tin approves |
| VP-4 | Human + Demon voxel model, Standard Katana in hand, one short attack anim | from model plan P0 spike (other thread owns) |
| VP-5 | UI reference master | current book + faction picker screenshots at GUI scale 2/3/4; Tin confirms as master (O-04) |

Comparison sheet format: `design/approval/<id>/` with `day.png`, `night.png`, `snow.png`, `crowd.png`, `low|med|high.png`, `notes.md`.

### Test prototypes
| ID | What | Accept |
|---|---|---|
| T-1 | `src/test` + JUnit wired in Gradle | `gradlew test` runs ≥1 real test |
| T-2 | Save migration test with a copy of a real v0 `characters.json` | no field lost |
| T-3 | Dedicated server smoke (`runServer`) | boots, no `net.minecraft.client` load error |
| T-4 | Load probe: 1 client spamming forms + 20 dummies | MSPT and packet bytes logged vs budget |

## 3. Impact on existing code (nothing changed yet)

| Change (when approved) | Files touched | Owner today | Impact |
|---|---|---|---|
| Semantic VFX event | `WaterVfx`, `WaterRibbonPayload`, `WaterRibbonRenderer` | water VFX thread (done) | big refactor of server→client split; look must stay identical |
| Data-driven Form 1 | `WaterForms`, `AbilityHandler`, new `data/` json | water VFX thread | other forms untouched |
| Save schema version | `CharacterStorage`, `CharacterProfile` | level/book thread (done) | one-time migration + backup |
| Fix fail-open faction check | `AbilityHandler` | — | small; demons blocked if save unreadable |
| Mod id change (only if O-03 = yes) | everything | — | **breaking**; avoid unless Tin wants |
