# Visual approval pack (VP-1, VP-3, VP-5) — 2026-12-01

Status: **PROPOSED, waiting for Tin**. Nothing here is gameplay: it is a client-only preview (`/kvfx katana [0-2]`, `/kvfx blood`, `/kvfx clear`, dev runs only). No packets, no damage, no item.
Shots: `gradlew.bat runVp` (TESTMOD_ world, 1600×1000, sky platforms at x=600 grass / x=700 snow, y=199). Code: `src/client/java/.../client/vfx/proto/`, textures `src/client/resources/assets/kimetsu-eternal-night/textures/vfx/`.

## VP-1 Standard Katana trail (normal attack) — `VP-1_katana_trail.png`
- Rows: day, night, snow, first person with training dummy. Columns: combo hit 1 (high right → low left), hit 2 (flat), hit 3 (low left → high right).
- Steel palette (PROPOSED): core `#FFFFFF`, light `#E6EEF6`, mid `#AEBBCB`, dark `#5E6B7C`, outline `#1A2029`.
- Size: arc radius 1.9, 150°, about 5 blocks long, width 0.42, 5 ticks, few cubes (18%). Quieter than any Breathing form on purpose.
- Check: readable on day / night / snow ✅ (dark outline carries it on snow). 3rd person never covers the player ✅.
- ⚠ First person: the arc crosses the dummy's face for ~1-2 frames. Option A keep (short, thin). Option B lower the arc 0.3 block in first person only. Need Tin's pick.
- Not hooked to real left-click yet: the animation thread owns the combo timing. Hook later through the Quest board.

## VP-3 Demon Blood Art, Akaza-style — `VP-3_blood_art.png`
- Rows: day, night, snow. Columns: tick 2, 5, 9 after cast.
- Shape language: straight punch line + stacked shock rings, then an 8-point compass star cracked into the ground (long / short spokes, crossbars), ground ring of cubes. Straight and radial only, so it never reads as Water's curves.
- Blood palette (PROPOSED, also for D-016a/b severing blood): core `#FFF0F2`, light `#FF9AAE`, mid `#E8213F`, dark `#8C0A22`, outline `#24040A`.
- Size: punch reach 5.5 blocks, ground radius 3.6 (inside D-010's 3-8 rule). 14 ticks.
- ⚠ From behind (3rd person back) the punch at tick 2 is mostly hidden by the player body; the ground star carries the read. Side view would show the punch.
- ⚠ Budget: one cast = ~20 client strokes (all made on the client from 1 event, 0 packets in preview). `VFX_PERFORMANCE_BUDGET.md` says "≤ 4 strokes per player" — propose changing that line to cubes + band quads instead of stroke count.

## VP-5 UI reference master — `VP-5_ui_master.png`
- Existing faction picker and character book (no change), GUI scale 2 / 3 / 4 at 1600×1000.
- Readable at all three. At scale 2 the book text is very small. Asking Tin to confirm this as UI master (D-023 already keeps the Taisho book style).

## Not done here
- VP-2 (Water re-shoot) and VP-4 (models, animation thread).
- low / med / high quality shots: there is no quality option in code yet.
- Crowd shot.

## Tin decides
1. VP-1 look OK? First person: A keep or B lower.
2. VP-3 look OK as the Demon art direction?
3. Steel + Blood palettes OK to add to the VFX guide?
4. VP-5 screens = UI master?
