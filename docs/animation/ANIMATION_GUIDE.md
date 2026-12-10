# KIMETSU Animation Guide

How to add or change a player animation (walk, sword cut, breathing form, book, ...) without re-deriving anything.
Read this top to bottom once; afterwards the checklist at the end is enough.

## 1. Where things live

| What | Where |
|---|---|
| Clip source (generator) | `tools/anim/build_player_anims.py` (uses `tools/anim/player_rig.py`) |
| Clip files the game loads | `src/main/resources/assets/kimetsu-eternal-night/rigs/player/{locomotion,combat,water,misc}.bbmodel` |
| Loader | `client/anim/AnimLibrary.java` (reads Blockbench `animations`, converts to model space) |
| Player pipeline | `client/anim/PlayerAnimator.java` (layers, combo, reading, mirror) |
| Server sync | `anim/PlayerAnimSync.java`, `anim/PlayAnimPayload.java`, `anim/mixin/AbilityCastAnimMixin.java` |
| Book held while reading | `client/anim/BookLayer.java` |
| In-game check | `tools/anim/make_shot.py` + `client/anim/AnimAutoShot.java` + `tools/anim/contact_sheet.ps1` |

The `.bbmodel` files open in Blockbench (Generic model, box UV, 64x64). You can edit there, or edit the generator and run
`python tools/anim/build_player_anims.py --force` (this overwrites all four files, so pick one way per clip and stay with it).

## 2. Clip names

| Prefix | Use | Loop mode |
|---|---|---|
| `loco.*` | idle, walk, run, sneak, sneak_walk, jump, fall | `loop` (jump: `hold`) |
| `hold.*` | stance overlay while a sword is in hand (`hold.sword`, `hold.sword_run`) | `loop` |
| `combat.*` | sword combo `combat.slash_1..3` | `once` |
| `skill.<style>_<n>` | breathing forms, e.g. `skill.water_7`; the server plays it on cast | `once` |
| `misc.*` | book open/read/close and other one-offs | as needed |

A new breathing style only needs clips named `skill.<style>_<n>`; the cast mixin already sends `"skill.water_" + id`.
For a new style, add the same one-line call where that style's forms are cast.

## 3. Rig and axis card (Blockbench values)

Bones: `head`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`, plus two virtual bones:
`torso` (turns body + head + arms around the waist) and `root` (moves/turns the whole player around the waist).

Pivots (Blockbench units, y up): waist (0,12,0), head (0,24,0), right_arm (5,22,0), left_arm (-5,22,0), legs (±1.9,12,0).

| Bone | +X | +Y | +Z |
|---|---|---|---|
| arms / legs | swing forward and up | twist | right_arm: out to the side; left_arm: in (use -Z for out) |
| torso / root | lean back (use -X to lean forward) | turn to the character's own left | roll |
| head | look up | turn left | tilt |
| position (root / arm) | x+ right, y+ up, z- forward | | |

Useful values: arm straight up = X 175..185. Arm level forward = X 90. Sword guard: use `GUARD_R/GUARD_L/GUARD_T` from
`build_player_anims.py` (solved from the chudan grip, see 5b). Thrust = torso X -30, front leg X 55, back leg X -35, root pos (0,-2.5,-2).

The loader converts to Minecraft model space: rotation (x,y,z) -> (-x,-y,z) in radians, position (x,y,z) -> (-x,-y,z).
Never pre-convert values by hand.

## 4. Layers (what wins)

1. **Base**: idle/walk blend by speed (walk phase follows the real walk cycle), run, sneak, jump, fall. Cross-fade 0.15 s.
2. **Sword stance** (only with a sword): arms are replaced by `hold.*`; the torso twist is *added* on top of the base lean.
3. **Action** (`combat.*`, `skill.*`, book): fade in 0.05 s, fade out 0.15 s, replaces only the bones it keys.
   Key only the bones the move needs; unkeyed bones keep walking.
4. Head look is added after that, then torso, then root.
5. Left-handed players: the whole pose is mirrored. Always author right-handed.
6. Vanilla wins for swimming, elytra, riding, sleeping, riptide, and item-use poses (bow, shield, eating).

## 5. Timing rules (this is what makes it look right)

- 20 ticks = 1 s. A server tick `t` is `t / 20` seconds in the clip.
- **The hit frame must land on the tick the server spawns the hit/VFX.** Read the form's tick schedule in `WaterForms.java`
  (or the style's equivalent) before keying. Example: form 8 leaps, plunges at 6 ticks (0.3 s), hits at 10 ticks (0.5 s).
- Shape of a cut: anticipation 0.05-0.1 s (pull back), strike 0.05-0.1 s (`linear` interp, big angle), follow-through
  0.1-0.2 s (overshoot past the target), recover to guard by the end. Fast strike + slow recovery reads as power.
- Multi-hit forms: one strike per server step, alternating sides, and twist the torso ±10..15° with each step.
- Spins: key root Y 0 -> 360 with `step` at the wrap (see water_6 / water_10) so it never spins back.
- Leaps: raise `root` position (y +1..3.5) only for the airborne part; the server moves the real player.
- End every `once` clip at the stance it started from (guard), so the fade-out is invisible.
- Interp: `catmullrom` (default) for smooth motion, `linear` for the strike key, `step` for instant snaps.

## 5b. Katana (default for every sword unless the weapon type says otherwise)

**One hand on the katana, and the game has a wrist.** The virtual bone `right_wrist` (and `left_wrist`) turns
the held item about the fist, in the arm's own space (`client/anim/mixin/ItemInHandLayerAnimMixin`). Without it
Minecraft keeps the blade square to the arm, which forced twisted arms and blades pointing the wrong way.

Author sword keys with `tools/anim/katana.py`, never by guessing angles:
`hand_keys([(t, arm_aim, blade, edge_or_None), ...])` returns `(right_arm_keys, right_wrist_keys)`.
- `arm_aim`: direction shoulder -> hand (the hand sits at arm's reach). The solver nudges it out of the body.
- `blade`: where the blade points. Exact (the wrist does it).
- `edge`: where the cutting edge (ha) faces = the way the blade travels in a cut. `None` in a stance keeps the
  natural edge (along the forearm).
- The arm's roll about its own axis barely shows, so the solver picks it to keep the wrist turn small and close to
  the previous key. This is what stops the sword "flicking" between keys (Euler interpolation of big turns).

Measured in game (keep these when changing the item model or the mixin):
- Arm (0,0,0) = blade level forward, edge down (the item model's +x side is the edge).
- Wrist pivot = where the arm's axis crosses the grip: item frame (-side/16, -2/16, +2/16) from vanilla's item
  origin. Turning about the origin swung the tsuka out of the fist.
- Arms are 4x4 boxes; **no arm may pass through the body** (body box x -4..4, y 12..24, z -2..2, graze 0.8 px).

Katana style rules:
1. **Stance**: right hand forward at the belt (`STANCE_AIM`), blade forward with the tip at throat height
   (`STANCE_B`), torso (-3,-6,0), head (2,6,0), right foot leads (right_leg 14, left_leg -16), root y -0.6.
   Breathing over 3 s. The left arm is **not keyed** in stances, so idle / walk / run swing it naturally.
2. Every cut has 5 beats: **stance -> raise (0.1 s) -> strike through the target (0.05-0.07 s) -> zanshin (blade
   still 0.15-0.2 s) -> back to the stance (0.2 s, ease-out).**
3. Ha-suji: the edge faces the way the blade travels on every strike key. At the hit of a straight cut the arm and
   blade make one line.
4. The cut comes from the hips: torso yaw swings 30-55 deg, the front foot steps (right_leg 30-40,
   left_leg -22..-32), root drops 1.4-2 and moves forward 1.6-2.8 on the hit. The head counter-turns. The free left
   arm counter-swings (forward on the raise, back on the hit).
5. Combo set: 1 kesa-giri (raised over the right shoulder -> diagonal down, edge down-left, ends low left),
   2 do-giri (drawn back right -> flat sweep to the left, edge leading), 3 shomen-giri (overhead -> straight down the
   centre, arm and blade in one line at the hit).
6. **Run: normal and smooth.** Sword hand stays forward in the stance, left arm swings with the run.
   Jump/fall: `hold.sword_air` (hand a bit higher, blade more upright).
7. Special weapon types (double blades, whip, axe, ...) get their own `hold.<type>` and `combat.<type>_N` clips.

Motion feel (AnimPlus rules that carry over to a 3D rig):
- **Blade is the lead.** Everything else supports it and lands on its hit frame.
- **Ease-out recovery.** `hand_keys(..., ease_out=True)` and `_cut()` add a key at 35% of the last segment that is
  already 75% home. Same ease-out family on every channel, never ease-in.
- **Overlap, not queue.** Head leads the turn by `HEAD_LEAD` 0.03 s; the front foot lands `STEP_LEAD` 0.015 s
  before the hit.
- **Short cuts.** Left click is high-frequency: 0.6-0.7 s per cut, hit by 0.17-0.24 s.
- **Interruption.** A new action fades from the current pose (0.05 s in), so a re-click retargets.

Shots while someone plays in KANIM: copy the save to `run/saves/KANIM_SHOT` (any `KANIM_*` name runs the
marker) and launch with `--quickPlaySingleplayer KANIM_SHOT`. `near:<clip>:<sec>[:n]` shoots the side mannequin's
sword hand up close.

## 6. Making a new clip (workflow)

1. Find the move's tick schedule (server code) and write it as a comment above the clip.
2. Block the key poses at the important ticks: guard -> anticipation -> hit (on the server tick) -> follow-through -> guard.
3. Add it in `build_player_anims.py` (or Blockbench), run the generator with `--force`.
4. In game: `/kanim reload`, then `/kanim play <clip>` (plays on you and avatars within 16 blocks), `/kanim base <clip>|auto`, `/kanim read on|off`.
5. Shoot it: `python tools/anim/make_shot.py run/kimetsu_animshot.txt skill.water_7:0.75:4 e2e:7` then
   `gradlew runClient --args="--quickPlaySingleplayer KANIM"` (a copy of the test world named KANIM; the marker only runs there,
   so other dev runs leave it alone). Specs: `clip:seconds[:frames]`, `base:<clip>`, `read`, `e2e:<form>` (real cast with VFX).
6. Make a grid: `powershell tools/anim/contact_sheet.ps1 run/screenshots "skill" out.png 6 200 90 460 300`. Look at both
   mannequins (front and side) and fix what reads wrong. Repeat 3-6.

## 7. Sync

- Breathing forms: the server mixin on `AbilityHandler.use` broadcasts `PlayAnimPayload(entity, "skill.<style>_<n>", ONCE)` to the caster and everyone tracking them. Nothing else to do.
- Book: the client sends `ReadingPayload` when `CharacterBookScreen` opens/closes; the server relays `state.reading` and resends it when a new player starts tracking.
- Sword combo: each client sees `swinging`; the combo (3 steps, 22-tick window) runs on every client, so no packet.
- New server-driven animation: call `PlayerAnimSync.playOnce(player, "<clip>")`.

## 8. Pitfalls we already hit

- Torso from the stance overlay replaced the sneak lean: overlays that are small offsets must be *added*, not blended.
- The held book floated at the waist: the hands of a reading pose (arms X 52, Z ±20) sit about 0.47 down / 0.54 forward of the body pivot.
- Head looking down more than about 20° on top of a torso lean looks like a broken neck. Split the angle between torso and head.
- Arms at Z ±60..70 hide the blade from the front: fine during spins, but give the camera a clear blade frame on the hit.
- Molang and bezier keys are not supported by the loader (Molang reads as 0, bezier as linear). Use numbers.
- `run/kimetsu_animshot.txt` is deleted when it runs. Don't leave it behind in commits.

## 9. Checklist for a new animation

- [ ] Name follows section 2; loop mode correct.
- [ ] Hit keys sit on the server ticks of the move (comment lists them).
- [ ] Starts and ends in guard (`once` clips).
- [ ] Only needed bones keyed.
- [ ] Generator re-run, `/kanim reload` shows the clip count.
- [ ] Contact sheet checked from front and side; `e2e:<form>` checked with VFX.
- [ ] Left-handed check (mirror) if the move is asymmetric.
- [ ] `gradlew build` passes.

## 10. Guard (block / perfect block)

| What | Where |
|---|---|
| Clips | `rigs/player/guard.bbmodel`, built by `tools/anim/build_guard_anims.py --force` (writes only this file) |
| Layer | `client/guard/GuardAnimLayer.java`, called from `PlayerAnimator.apply` as step 3b (after the action, before the mirror) |
| First person | `client/guard/GuardFirstPerson.java` + `ItemInHandGuardMixin` (moves the main hand about the hand pivot) |
| Sync | server `guard/GuardServer.java`: `guard_state` (stance per player, resent on start tracking), `guard_fx` (one event per blocked hit) |
| Check | `tools/anim/make_guard_shot.py` (poses + e2e with `/kguard down|up`), `tools/anim/make_guard_damage_check.py` (real numbers) |

Clips: `guard.<sword|fist>_in / _hold / _out / _hit / _perfect`, plus `guard.staggered` (the attacker, sent with `PlayerAnimSync.playOnce`).

Rules:
1. **In** is short (0.10-0.12 s) with a small overshoot past the guard, then settles. The layer fades in over 0.06 s, so the guard is up by the second frame. Blocking is a reaction: it must be faster than any attack wind-up.
2. **Hold** loops with slow breathing only. Feet, hips (`root`) and legs are applied only when standing still; walking while guarding keeps the walk.
3. **Out** plays while the layer weight eases to 0 (smoothstep), so it lands on whatever is underneath (sword stance or idle) with no pop.
4. **Hit** (normal block) and **perfect** start and end on the hold pose and cut in at full weight. Contact key at 0.04-0.05 s (the event arrives on the hit tick). Shape: contact (linear, big) -> short hold -> ease-out back to guard.
5. Hit = pushed back (hands towards the face, torso leans back, root slides back, back foot takes the weight). Perfect = the opposite direction: snap out and step in. The two must never look alike.
6. Sword guard (uke): one hand on the tsuka, blade across the face at brow height, tip to the left, edge out towards the attacker (`hand_keys` with an edge). The free left hand comes up under the middle of the blade. Perfect = the blade snaps out to the right, edge leading (ha-suji), hips turn into it.
7. Fist guard: no elbows in Minecraft, so both arms rise forward-up and meet in front of the face, the left a little lower (no z-fight). Perfect = the arms burst open and the body steps in.
8. Raised arms turn inward with **Y**, not Z (Z inverts once the arm is above level). Author raised free arms with `r_at(hand)` / `l_at(hand)` in `build_guard_anims.py` (solved by `katana.arm_euler`); the generator warns if an arm sinks into the body.
9. Head down at most about 12 deg total with the torso lean (chin tucked, not a broken neck).

## 11. Cinematic camera (third person)

Plan: [cinematic camera plan](https://claude.ai/artifact/VQaSppamseKQNM7E6Rkkov) · Quest `Q-20261210-cinematic-camera`.

| What | Where |
|---|---|
| Normal framing (rig) | `client/camera/CameraRig.java`: behind the player, over the right shoulder (0.75 blocks, `/kcamera shoulder`), 4.5 blocks, pivot +0.6 above the eyes (character low and off centre). Back and front view |
| Skill frames | `client/camera/SkillFrames.java`: hand-tuned table `SkillCameraProfiles` first, else computed from the form's ability JSON (`camera/SkillReach` -> `CameraMath.distanceFor`), else `FALLBACK` |
| Player | `client/camera/SkillCamera.java`: out in 6 ticks (ease-out cubic), hold to `holdEnd`, back in 20 ticks (ease in-out sine); a new cast blends from the current values; `cancel(n)` on stagger |
| Hooks | `client/camera/mixin/`: `AnimPlayCameraMixin` (start), `CameraSkillMixin` (distance, pivot, ULT shift, soft walls), `GameRendererFovMixin` (FOV) |
| Crosshair | `client/camera/ThirdPersonCrosshair.java`: drawn on the real aim point (aim stays at the eyes), back view only |
| Settings | `camera/CameraSettingsData` (model) + `client/camera/CameraSettings` (file `config/kimetsu-camera.properties`); `/kcamera`, `/kcamera rig|vfxfade|ultshift|crosshair on|off`, `/kcamera zoom|shake <0..1>`, `/kcamera shoulder <-1.5..1.5>`, `/kcamera off|low|full` |
| Test | `/kcamera test skill.water_10`, `/kanim play skill.water_10`; unit tests `camera/CameraMathTest` |

Rules:
1. Third person only. First person never changes (`getMaxZoom` only runs for a detached camera).
2. Distance in blocks: rest 4.5, skills up to 10, Blood Demon Art basics up to 5.5. Projectile range counts at most 6 blocks.
3. Auto frame: reach = movement + largest hit shape of the form; distance = reach / tan(fov/2) x 1.15. Put a hand-tuned frame in `SkillCameraProfiles` when the VFX is bigger than the hitbox (dragon, tiger, dome) or the form has no JSON.
4. Fast out, slow back. Punch (FOV kick, at most +-0.08) only on hits that already shake.
5. ULT only: camera-only side shift (1.5 blocks) to the freer side, view turn 12 degrees. Player yaw and pitch are never touched.
6. Walls stop the camera through vanilla `getMaxZoom`; the wall ratio snaps in and grows back slowly. Pivot rise and side shift are ray-checked.

## 12. Hold pose (hold-and-release forms)

| Thing | Where / value |
|---|---|
| Rule | Every breathing form: key down = hold the form's ready pose, key up = the form fires (server `charge/ChargeServer`, client `client/charge/ChargeClient`) |
| Third person | `client/anim/ChargeAnimLayer.java`, step 3c of `PlayerAnimator.apply` (after guard). Pose = the form's own clip `skill.water_N` sampled at `HOLD_AT[N]` (its wind-up) + slow breathing (torso X ±1.4°, root y ±0.25 px). No new clips |
| Release | `PlayerAnimator.play` starts `skill.water_N` at `RELEASE_AT[N]` so it continues from the held pose. Dead Calm: hold = `skill.water_11` @ 0.5 s (blade upright), release starts @ 0.95 s (sweep lands t0.15 s = server ring tick 3) |
| First person | `client/charge/ChargeFirstPerson.java` (+ `ItemInHandChargeMixin`): blade drawn back to the right, tip up; Dead Calm = blade upright in the centre, fine tremble while charging, still at full |
| Fades | in 0.08 s (3p) / 110 ms (1p); after release the pose holds until the clip arrives (≤ 0.8 s), then hands over at once |
| Adding a form | add `HOLD_AT` / `RELEASE_AT` entries; pick a hold time where the clip is wound up and the root is not mid-spin |
