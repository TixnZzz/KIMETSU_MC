# KIMETSU Decision Log

Status: `CONFIRMED` = Tin said it in this project (date + where) · `PROPOSED` = suggestion/number in use, not locked · `OPEN` = must ask Tin.
Rule: never change a CONFIRMED row without a new dated row that says why. New decisions use [templates/DECISION_RECORD_TEMPLATE.md](../../templates/DECISION_RECORD_TEMPLATE.md) when they need more than one line.

## CONFIRMED

| ID | Decision | Date (UTC) | Source |
|---|---|---|---|
| D-001 | Mod text is **English only** (no Thai in game) | 2026-12-01 08:03 | project chat |
| D-002 | HUMAN uses **Breathing**; DEMON uses **Blood Demon Art**. Human never shows Blood Art power | 2026-12-01 09:40 | project chat |
| D-003 | UI style = **anime Taisho-era setting**; character UI is a **custom-drawn book/scroll**, not the Minecraft book | 2026-12-01 07:41, 09:22, 09:40 | project chat |
| D-004 | **I** opens the character book; vanilla **E** inventory removed in survival; Creative keeps vanilla inventory | 2026-12-01 09:29 | project chat |
| D-005 | Skills fire on **number key press** directly (no skill mode, no V wheel); keys rebindable in the book | 2026-12-01 07:57, 09:22 | project chat |
| D-006 | Swords have **low, equal base damage**; stats carry damage; special swords stronger later (not now) | 2026-12-01 09:29 | project chat |
| D-007 | XP from killing mobs and players (+ test command) | 2026-12-01 09:29 | project chat |
| D-008 | Weapon slots: left red = offhand, right red = main hand; costume slot locked "Coming soon" | 2026-12-01 09:29 | project chat |
| D-009 | Water Breathing pixel VFX look **approved** ("ผ่านหมด") and is the reference style for all skills | 2026-12-01 07:33 | project chat |
| D-010 | Skill VFX must **not fill/clutter the screen** (keep look, reduce size) | 2026-12-01 10:19 | project chat |
| D-011 | NPC/demon animation = **GeckoLib 5 + Blockbench** (pending version spike); props = vanilla `EntityModel` | 2026-12-01 | model plan §11 |
| D-012 | Player animation = own **Kimetsu Pose Layer**, no extra lib | 2026-12-01 | model plan §6.7, §11 |
| D-013 | Proportions = vanilla (~4 heads, 1.8 block, player rig 64×64 wide arm) | 2026-12-01 | model plan §11 |
| D-014 | **Blockbench** is the main tool; `.bbmodel` sources live in repo | 2026-12-01 | model plan §11 |
| D-015 | Dual weapons = **one item that shows two blades** | 2026-12-01 | model plan §11 |
| D-016 | Limb severing: Human = arm only, no neck, arm regrows only on respawn · Demon = arm + neck, neck cut = death, every demon death is decapitation · legs/torso never | 2026-12-01 10:48 | model plan §8A |
| D-016a | **Human**: only the **off-hand arm** can be severed, never the main-hand arm (main = right → left arm cut; main = left → right arm cut), so the player keeps the weapon. Severed arm **drops on the ground** as an entity, with **blood VFX** | 2026-12-01 11:13 | model/animation thread (Tin) |
| D-016b | **Demon**: **both arms** can be severed (plus neck = death). Arm drop + blood VFX same as D-016a | 2026-12-01 11:15 | model/animation thread (Tin) |
| D-016c | **Supersedes D-016b and D-017 for players (Tin 2026-12-03, Character Core thread):** cut = 1% critical on any character-vs-character hit, no Sever Event. Human loses the off-hand arm only (sword arm stays). Demon: 1st critical = off-hand arm, 2nd critical = sword arm (demons regenerate). Arm flies off as `SeveredLimb` (ported from KIMETSU-spike) + blood; off-hand item moves to inventory; arms return on respawn | 2026-12-03 15:55 | Character Core thread (Tin) |
| D-017 | Player limb severing **off by default**; later via Sever Event (key mash, default Space, ~4-5 s, tie = defender wins) | 2026-12-01 10:48-10:51 | model plan §8B, §11 |
| D-018 | Any held sword counts as Nichirin (no per-sword sever lock) | 2026-12-01 10:48 | model plan §11 F |
| D-019 | Foundation before content: no new weapons/skills now; visual prototypes before mass assets; vertical slice before generalizing | 2026-12-01 11:08 | this thread |
| D-020 | Repo root = `D:\Project\KIMETSU`; build/cache/run/IDE files must be ignored, not committed | 2026-12-01 06:34 | AI Setup thread |
| D-021 | Roadmap §1.1/§1.2 rules recorded as **roadmap-sourced** baseline (no code change). Rank start stays OPEN (O-02) | 2026-12-01 11:30 | Tin via coordinator (O-01) |
| D-022 | Keep mod id `kimetsu-eternal-night` (VFX asset namespace stays `kimetsu`) | 2026-12-01 11:30 | Tin via coordinator (O-03) |
| D-023 | UI direction stays **Taisho anime book** style | 2026-12-01 11:30 | Tin via coordinator (O-04) |
| D-024 | Element palette master = **VFX style guide** §2 (roadmap table is reference only) | 2026-12-01 11:30 | Tin via coordinator (O-05) |
| D-025 | VFX guide moved to `docs/art/VFX_STYLE_GUIDE.md`; old path is a stub link. "Fills the screen" rule replaced by size rule (3-8 blocks, `size` factor) | 2026-12-01 11:30 | Tin via coordinator (O-07) |
| D-026 | Blood Art prototype sample = Akaza-style | 2026-12-01 11:30 | Tin via coordinator |
| D-027 | VS-1 approved: Water Form 1 data in JSON, damage via pipeline, one `ability_fx` event per cast, save `schema_version` + backup, first JUnit tests, same look | 2026-12-01 11:30 | Tin via coordinator |

## CONFIRMED in Tin's roadmap document (please re-confirm — see OPEN O-01)

Minecraft 1.21.10 · Fabric · Java · map 10,000×10,000 · public fan server · 200 concurrent **target** (not guaranteed) · one shared main world · factions HUMAN/DEMON · one active character per UUID · DEMON starts UNRANKED with 2 lives · HUMAN 3 lives · level never auto-grants Hashira/Upper Rank · 9 Hashira + 6 Upper Rank player positions.

## PROPOSED (in use or suggested, not locked)

| ID | Item | Where now |
|---|---|---|
| P-001 | All Stat.txt v0.1 numbers: start Lv 1, max 99, start stat 10, 3 pts/level, soft cap 100 (×0.35 above), hard cap 150, no stat reset | `StatBalance` |
| P-002 | Power formulas (Physical/Breathing/Blood Art), PvP ×0.85, armor cap 30%, level adjust 0.85–1.15, per-hit cap 30% / 38% ult | `StatBalance` |
| P-003 | XP curve `40 + 12L + 0.6L²`, mob XP = maxHP/2, player XP = 50 + 10×level | `StatBalance` (placeholder) |
| P-004 | MC mapping: sword base 2, `MC_DAMAGE_SCALE` 0.25, HP 0.2/VIT, move 0.0015/AGI, atk speed 0.004/AGI, stamina 100 + 2/STA | `StatBalance` |
| P-005 | Water form damage/cooldown/radius values | `WaterForms`; Form 1 now in `ability/water/surface_slash.json` (VS-1) |
| P-006 | 14 Breathing Styles + 10 BDA content target; 6 abilities per style | roadmap §1.3 |
| P-007 | Element palette values (master = VFX guide, D-024) | `docs/art/VFX_STYLE_GUIDE.md` §2 |
| P-008 | Hitbox vocabulary, damage pipeline order, status catalog | roadmap §2.4 → `docs/combat/` |
| P-009 | Data-driven JSON content with `schema_version` | roadmap §2.3 → `docs/data/DATA_SCHEMA.md` |
| P-010 | Package layout (modular monolith) | roadmap §2.2 → `docs/architecture/MODULE_BOUNDARIES.md` |
| P-011 | Performance budgets (MSPT, particles, packets) | `docs/operations/PERFORMANCE_BUDGET.md` |
| P-012 | Model plan open defaults: always hold sword (A), wide arm only (B), Main/Off labels (C), gore `stylized` (H) | model plan §11 |

## OPEN (ask Tin)

| ID | Question | Why it matters |
|---|---|---|
| ~~O-01~~ | Resolved → D-021 | |
| O-02 | HUMAN start rank: `UNRANKED` (roadmap) or `MIZUNOTO` (current code)? | Save data + UI text |
| ~~O-03~~ | Resolved → D-022 | |
| ~~O-04~~ | Resolved → D-023 | |
| ~~O-05~~ | Resolved → D-024 | |
| O-06 | Weapon set 1.0: roadmap 4 weapons or blueprint 7? **Skipped for now** (Tin) | Model/animation scope |
| ~~O-07~~ | Resolved → D-025 | |
| O-08 | Project license (now CC0 template) and IP review owner | Public release |
| O-09 | Final Selection length (30 min / 1 h), promotion quest cooldowns, Blood Gauge source, sunlight rules | Later systems |
| O-10 | Storage for public server: stay JSON or plan a DB (which)? | 200 players |
| O-11 | `KIMETSU_MASTER_CONCEPT_AND_AI_AGENT_PROMPT.md` is missing; **skipped** (Tin) | Roadmap says read it first |
