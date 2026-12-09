# KIMETSU VFX Style Guide

All skill VFX follow this guide. Water Breathing is the reference style. Copy it.

Home: `docs/art/VFX_STYLE_GUIDE.md` (moved from `docs/VFX_STYLE_GUIDE.md` 2026-12-01). Related: [VFX_EVENT_GRAMMAR.md](VFX_EVENT_GRAMMAR.md), [VFX_PERFORMANCE_BUDGET.md](VFX_PERFORMANCE_BUDGET.md), [VFX_REVIEW_CHECKLIST.md](VFX_REVIEW_CHECKLIST.md).

---

## 1. The Look

Minecraft first. Blocky. Glowing. Readable.

- **Blocky.** Pixels you can count. Real 3D cubes. Stair-step edges.
- **Glowing.** White core. Bright colour around it. Additive light on top.
- **Outlined.** Dark navy rim on the strip and on the pixel sprites. It keeps shapes readable on snow and sky.
- **Sized to read, not to fill.** Strokes about 3 to 8 blocks. A form must **not** fill or clutter the screen (Tin 2026-12-01, D-010). Max screen cover: see VFX_PERFORMANCE_BUDGET. Forms use a `size` factor (Water: 0.65-0.72).
- **Crisp.** Hard edges only.

Never use:

| No | Why |
|---|---|
| Blur, soft halo, gradient glow | Not Minecraft. Looks pasted on. |
| Mist, fog, haze, soap bubbles | Muddies the lines. |
| High-res painted textures | Not Minecraft. |
| Stretched textures | Texels smear. Always tile by world length. |
| Vanilla `SWEEP_ATTACK` | Grey. Off style. |
| Lit / shaded entity quads facing away | Turn dark grey. See pitfalls. |

---

## 2. Palette

Each element gets **5 colours**. Nothing else in sprites and cubes.

| Slot | Role | Used for |
|---|---|---|
| 1 Core | almost white | strip centre, foam, bright cubes |
| 2 Light | pale tint | next to core, ice cubes, shard tips |
| 3 Mid | full saturated colour | main body, glow layer |
| 4 Dark | deep colour | inner edge, shadow cubes |
| 5 Outline | very dark | rim of strip, sprite outlines |

### Water (live, in code)

Constants in `WaterRibbonRenderer` and in the generator `PAL`:

| Slot | Name | Hex |
|---|---|---|
| Core | `WHITE` | `#FFFFFF` |
| Light | `ICE` | `#CDF2FF` |
| Mid | `CYAN` | `#5AC8FA` |
| Mid 2 | `MID` | `#2896EB` (cubes only) |
| Dark | `ROYAL` | `#1E64DC` |
| Outline | `NAVY` | `#0C1640` |

### Template for other elements (suggested, tune in game)

| Element | Core | Light | Mid | Dark | Outline |
|---|---|---|---|---|---|
| Water | `#FFFFFF` | `#CDF2FF` | `#5AC8FA` | `#1E64DC` | `#0C1640` |
| Flame | `#FFFDF0` | `#FFE27A` | `#FF9A1F` | `#D8380E` | `#3A0A05` |
| Thunder | `#FFFFF4` | `#FFF59A` | `#FFD91A` | `#E09A00` | `#3A2400` |
| Wind | `#FFFFFF` | `#E2FFF2` | `#8CF0C4` | `#2FB884` | `#0A3A2A` |
| Stone | `#F4EFE6` | `#D6CBB8` | `#A89478` | `#6E5A44` | `#241A12` |
| Sound | `#FFFFFF` | `#FFD9F2` | `#FF6BC8` | `#B0218C` | `#2E0628` |
| Insect | `#FFFFFF` | `#EADCFF` | `#B48CFF` | `#6A3FD6` | `#1C0E40` |
| Mist | `#FFFFFF` | `#EEF2F6` | `#BCC8D6` | `#7C8CA2` | `#232A36` |
| Love | `#FFFFFF` | `#FFD6E6` | `#FF7AAE` | `#E0306E` | `#3A0A1E` |
| Serpent | `#FFFFFF` | `#E4D9FF` | `#9C7CE8` | `#5A3CB0` | `#1A1036` |
| Moon | `#FFFFFF` | `#F0D9FF` | `#C08CFF` | `#7A3ACC` | `#1E0A36` |
| Sun | `#FFFFFF` | `#FFF4B8` | `#FFC83C` | `#FF7A14` | `#3A1A00` |

Rule: Core must stay near white. The glow only reads if the core is the brightest thing.

---

## 3. Layers of a Stroke

File: `src/client/java/com/kimetsu/eternalnight/client/WaterRibbonRenderer.java`

A stroke is drawn in this order each frame (event `WorldRenderEvents.END_MAIN`):

| # | Layer | Texture | RenderType | Width | Notes |
|---|---|---|---|---|---|
| 1 | Core strip | `water_band.png` 32x8 | `RenderType.entityCutoutNoCull` | 1x (`frame.width`) | opaque, writes depth |
| 2 | Cube lanes | `water_voxel.png` 16x16 | `RenderType.entityCutoutNoCull` | lanes both sides | real 3D cubes |
| 3 | Spike edge | `water_band_spikes.png` 32x16 | `RenderType.energySwirl(tex, 0, 0)` | `SPIKE_WIDTH = 2.8F` | additive, scrolls |
| 4 | Glow | `water_band_glow.png` 32x8 | `RenderType.energySwirl(tex, 0, 0)` | `GLOW_WIDTH = 1.75F` | additive |
| 5 | Bloom | `water_band.png` again | `RenderType.energySwirl(tex, 0, 0)` | 1x | additive, makes core burn |

### Strip rules

- Strip faces camera. `+side` points to the outside of the curve (`bandSide`).
- **Never stretch.** Texture tiles by world length. One tile = `frame.width * BAND_TILE` (`BAND_TILE = 4.0F`, because 32x8 is 4:1).
- Quads split exactly at tile edges (`renderBand` adds stops at `k * tile`).
- Texture is pinned to the curve. It does not slide while the head grows.
- Segment length `SEGMENT_LENGTH = 0.25F` blocks. Curve smoothed with Catmull-Rom, `SUBDIVISIONS = 5`.
- Tail is thin: width goes 35% to 100% over first 30% of the stroke.
- Additive layers are pushed back from camera (`push` arg) so the opaque core hides them except at the rim. Bloom is pulled forward a little (`-0.02F`).
- Spikes scroll forward: `SPIKE_SCROLL = 2.5F` tiles per second.

### Additive pipeline

- Use `RenderType.energySwirl(texture, 0.0F, 0.0F)`. It is the charged-creeper aura pipeline: `ADDITIVE` blend, `EMISSIVE`, `NO_CARDINAL_LIGHTING`, no cull.
- Do **not** use `RenderType.eyes`. In 1.21.10 it is `TRANSLUCENT` blend, not additive. It darkens.
- Colour of additive layers = vertex colour. Fade = scale RGB down.

### Lighting trick (important)

- `entityCutoutNoCull` lights back faces with the light flipped. Back faces go dark grey.
- Fix: `quad(...)` always winds each quad to face the camera, normal `(0, 1, 0)`. Then it is always full bright.
- Light is `LightTexture.FULL_BRIGHT`. Overlay `OverlayTexture.NO_OVERLAY`.

### Cubes

Built once when the payload arrives (`buildStrokeCubes`). Animated by time.

| Thing | Value |
|---|---|
| Lanes per side | `round(width / 0.9)`, clamp 1..3 |
| Lane offset | `(0.24 + 0.30 * (j + 0.5) / lanesPerSide) * width` from centre |
| Cube size | `width * 0.11`, clamp 0.10..0.30 |
| Size along stroke | 50% at tail -> 110% at head, random 75%..125% |
| Spacing | `size * 1.25` |
| Random skip | outer 15%, inner 35% |
| Inner side colours | far: `ROYAL` (30% `NAVY`), near: `MID`/`CYAN` |
| Outer side colours | far: `WHITE` (foam), near: `ICE`/`CYAN` |
| Foam lumps | extra white/ice cube beside 50% of foam cubes |
| Pop-in | when head passes. 90 ms, small overshoot |
| Drift | up to 0.25 block outward over 500 ms |
| Break | when tail passes. Fly out + up, gravity `GRAVITY = 14`, shrink over `BREAK_SECONDS = 0.55F` |
| Foam break | foam cube splits into 3 tiny white/ice cubes |
| Shade | top 100%, sides 80%, bottom 60% (`0.8 + 0.2 * n.y`) |
| Faces | only faces toward camera are emitted |

Timing helpers: `headAt`, `tailAt`, and their inverses `headReaches`, `tailReaches`. Head runs out in first 28% of life (ease-out cubic). Tail chases from 42% (ease-in quad).

### Caps

| Cap | Value |
|---|---|
| `MAX_CUBES_PER_FRAME` | 2500 (newest strokes drawn first) |
| `MAX_CUBES_PER_STROKE` | 520 |
| `MAX_ACTIVE` strokes | 160 |
| Render distance | 96 blocks |
| Payload points | `WaterRibbonPayload.MAX_POINTS = 28` |

### Payload styles

Packet: `WaterRibbonPayload(float[] points, float width, int lifetime, int style)`.

| Style | Const | Points | Width means | Draws |
|---|---|---|---|---|
| 0 | `STYLE_BODY` | curve, tail -> head | stroke width | strip + spikes + glow + bloom + cubes |
| 1 | `STYLE_AFTERIMAGE` | curve | stroke width | glow only (ghost) |
| 2 | `STYLE_BURST` | centre, centre+axis | radius | cubes flung out (hit) |
| 3 | `STYLE_RING` | centre, centre+axis | radius | ring of cubes hopping outward |

Server sends with `WaterVfx.sendRibbon` (styles 0/1, width x `GRAND_WIDTH = 0.9`, lifetime + `GRAND_LINGER = 3`) or `WaterVfx.sendShape` (styles 2/3, raw radius).

**New path (VS-1, Water Form 1):** server sends one `AbilityFxPayload` (form, caster, position, facing, seed). Client `AbilityFxClient` runs the same `WaterVfx` shape code into a `ClientVfxSink`. All new skills use this path; old forms move over one by one. Shape methods take a `VfxSink`, not a `ServerLevel`.

---

## 4. Particles

Pixel art only. 16x16 (or 8x8 for tiny ones). Palette only. Nearest filter (particle atlas default, nothing to set).

### Water set

| Particle | `ModParticles` | Frames | Textures | Size (`quadSize`) | Life (ticks) |
|---|---|---|---|---|---|
| Foam burst | `WATER_FOAM` | 4 | `water_foam_0..3` | 0.40..0.70 | 7..13 |
| Wave curl | `WATER_CURL` | 4 | `water_curl_0..3` | 0.50..0.85 | 10..16 |
| Shard | `WATER_STREAK` | 4 | `water_shard_0..3` | 0.30..0.55, shrinks to 50% | 6..10 |
| Droplet | `WATER_DROPLET` | 1 | `water_droplet` (8x8) | 0.16..0.26 | 18..27 |
| Spark | `WATER_SPARK` | 1 | `water_spark` (8x8) | 0.16..0.28 | 7..11 |

Not used any more (keep off): `WATER_GLOW`, `WATER_MIST`, `WATER_BUBBLE`, `WATER_BODY`, `WATER_ARC`, `WATER_SLASH`, `WATER_RIPPLE` (ripple is now `STYLE_RING` cubes).

Shards fly fast: send with speed (`level.sendParticles(..., count, dx, dy, dz, 0.45..0.55)`). Shard roll follows its velocity.

### How to add one

1. **Type.** `src/main/java/com/kimetsu/eternalnight/particle/ModParticles.java`: add `public static final SimpleParticleType FLAME_SHARD = FabricParticleTypes.simple(true);` and `registerParticle("flame_shard", FLAME_SHARD);`. Namespace is `kimetsu`.
2. **JSON.** `src/main/resources/assets/kimetsu/particles/flame_shard.json`:
   ```json
   { "textures": ["kimetsu:flame_shard_0", "kimetsu:flame_shard_1", "kimetsu:flame_shard_2", "kimetsu:flame_shard_3"] }
   ```
3. **PNGs.** `src/main/resources/assets/kimetsu/textures/particle/flame_shard_0.png` ... (16x16).
4. **Client class.** Copy a class in `src/client/java/com/kimetsu/eternalnight/client/particle/WaterParticles.java` (e.g. `WaterStreakParticle`). Keep:
   - `extends SingleQuadParticle`
   - `getLightColor` returns `15728880` (full bright)
   - `setSpriteFromAge(sprites)` in constructor and `tick()` (multi-frame)
   - `getLayer()` returns `Layer.TRANSLUCENT`
5. **Register.** In `WaterParticles.register()`: `registry.register(ModParticles.FLAME_SHARD, FlameShardParticle.Provider::new);`

---

## 5. Choreography Rules

Server side. Files: `src/main/java/com/kimetsu/eternalnight/combat/WaterVfx.java` (shapes), `src/main/java/com/kimetsu/eternalnight/ability/water/WaterForms.java` (timing, damage).

- **Curves go tail -> head.** Build points in swing order. Client sweeps head along them.
- **Size.** Form 1 radius 4.5 x size 0.67, arc 160 deg. Width 1.1..3.0 (before x `GRAND_WIDTH` 0.9). Numbers for data-driven forms live in JSON (`kimetsu-eternal-night/ability/<style>/<name>.json`).
- **Lifetime.** Ribbon lifetimes 12..34 ticks, +3 linger. Short flying frames 6..9.
- **Helix streams.** `ribbon(...)` also sends 2 thin spirals around the main stroke (width x0.28 and x0.22).
- **Shards.** `ribbon(...)` flings 2 shards every 2nd point, droplets every 3rd.
- **Head.** `headCurl(...)`: 3 foam, 1 curl, 6 shards, spray.
- **Hit.** `WaterVfx.impact(...)`: `STYLE_BURST` radius 0.6, 2 foam, 8 shards, spray, vanilla `BUBBLE`, `CRIT`.
- **Ground.** `WaterVfx.ripple(...)`: `STYLE_RING` (min radius 1.2) + vanilla `SPLASH`.
- **Big impact.** `foamBurst(...)`: burst + ring + foam + shards.
- **Camera shake.** `WaterVfx.cameraShake(level, player, intensity, ticks)`. Only for heavy hits. Range 1.6..2.6, 8..12 ticks.
- **Sound.** `WaterVfx.sound(...)`. Water uses `PLAYER_ATTACK_SWEEP`, `PLAYER_SPLASH_HIGH_SPEED`, `PLAYER_SPLASH`, `TRIDENT_THROW`, `BUCKET_EMPTY`, `AMBIENT_UNDERWATER_ENTER`, `GENERIC_EXPLODE` (low volume, high pitch). Two layered sounds per hit is good.
- **Hitbox = visual.** Hit shape must match the drawn stroke (`HitShape.arc`, `sector`, `sphere`, `sphereAt`). Form 1 draws radius 4.5, hits arc 5.5 / 170 deg.
- **Multi-step forms.** Each step re-reads facing: call `HitShape.horizontalLook(player)` inside the step, not once at cast.
- **Delays.** `later(level, player, ticks, () -> ...)` in `WaterForms`. It wraps `AbilityScheduler.schedule(...)` and skips if caster died or changed level.
- **Flying waves.** `flyingWave(...)`: 7 steps, every 2 ticks, each hits a target once (`Set<UUID> struck`).
- **Registering a form.** `register(id, "kimetsu.form.water.N", cooldownTicks, WaterForms::method)`.

---

## 6. Recipe: Make a New Skill VFX

1. **Pick palette.** Fill the 5-colour row (section 2).
2. **Make textures.** Open `design/vfx-textures/generate_pixel_textures.html` in a browser. Change `PAL` to the new colours. Rename outputs (`flame_band`, `flame_band_glow`, `flame_band_spikes`, `flame_foam_0..3`, `flame_shard_0..3`, ...). The page saves with a small local PUT server; or right-click each canvas and save PNG. Put PNGs in `src/main/resources/assets/kimetsu/textures/particle/`.
3. **Copy client renderer.** Copy `WaterRibbonRenderer` to `FlameRibbonRenderer`. Swap texture names and colour constants. Register it in `KIMETSUETERNALNIGHTClient.onInitializeClient()`.
4. **No new payload per stroke.** Use `AbilityFxPayload` (one event per cast). Client draws via a `VfxSink` (see `SurfaceSlash.drawCast/drawLater` + `AbilityFxClient`).
5. **Particles.** Add types + JSON + client classes (section 4).
6. **Server VFX.** Copy `WaterVfx` to `FlameVfx`. Keep `ribbon`, `headCurl`, `impact`, `ripple`, `foamBurst`, `shards`, `sendRibbon`, `sendShape`. Swap particle types and sounds.
7. **Forms.** Copy `WaterForms` pattern. Curves tail -> head. Hitboxes match visuals. Use `later(...)`.
8. **Build.** `gradlew.bat build` (runs unit tests). Must pass.
9. **Look in game.** `gradlew.bat runClient`, open a world, hold a sword, `/kimetsu form <id>`. Third person (F5). Check list below.

---

## 7. Checklist

- [ ] Only the 5 palette colours (plus `MID`) in sprites and cubes.
- [ ] White core is the brightest thing. Dark outline is visible.
- [ ] Strip texels are square. Nothing stretched.
- [ ] Spikes and glow are additive (`energySwirl`). Nothing darkens the scene.
- [ ] No strip turns dark grey from any angle.
- [ ] Cubes pop in with the head, fall after the tail.
- [ ] No mist, no soft halo, no vanilla sweep.
- [ ] Hitbox matches the drawn stroke.
- [ ] Cube count stays under 2500 when spamming the form.
- [ ] Reads on snow, grass, sand, night, and against sky.
- [ ] Form does not fill the screen (3rd person, see budget).
- [ ] Build passes.

## Known Pitfalls

| Problem | Cause | Fix |
|---|---|---|
| White core vanishes on snow | white on white | Keep the navy outline and the cyan glow. Never drop the outline row. |
| Camera inside effect = screen full of glow | additive sheet right at the lens | Keep strokes away from the camera path. Consider fading layers when the camera is within ~1 block. |
| Smeared, stretched texture | U mapped to stroke length | Tile by world length (`BAND_TILE`). Split quads at tile edges. |
| Half the strips dark grey | `PER_FACE_LIGHTING` on back faces | Use `quad(...)`: face camera, normal up. |
| Glow makes things darker | used `RenderType.eyes` (translucent) | Use `RenderType.energySwirl`. |
| Clouds paint over the stroke | layer with no depth write | Opaque layers use `entityCutoutNoCull` (writes depth). |
| Thin dark slivers where a band twists | strip folds edge-on | Known. Keep curves smooth; avoid tight twists. |
| Texture or particle missing (purple/black) | wrong namespace | VFX assets live under `kimetsu` (`assets/kimetsu/...`, `ModParticles` registers `kimetsu:`). Items, lang and blocks live under `kimetsu-eternal-night`. Do not mix. |
| PNG not found after edit | resource cached | Rebuild and restart the client. |
| `javac: illegal character '﻿'` | file saved with BOM | Save Java files as UTF-8 without BOM. |

## Files

| What | Path |
|---|---|
| Client renderer | `src/client/java/com/kimetsu/eternalnight/client/WaterRibbonRenderer.java` |
| Client particles | `src/client/java/com/kimetsu/eternalnight/client/particle/WaterParticles.java` |
| Payload | `src/main/java/com/kimetsu/eternalnight/network/WaterRibbonPayload.java` |
| Server shapes | `src/main/java/com/kimetsu/eternalnight/combat/WaterVfx.java` |
| Forms | `src/main/java/com/kimetsu/eternalnight/ability/water/WaterForms.java` |
| Scheduler | `src/main/java/com/kimetsu/eternalnight/ability/AbilityScheduler.java` |
| Particle types | `src/main/java/com/kimetsu/eternalnight/particle/ModParticles.java` |
| Textures | `src/main/resources/assets/kimetsu/textures/particle/` |
| Particle JSON | `src/main/resources/assets/kimetsu/particles/` |
| Texture generator | `design/vfx-textures/generate_pixel_textures.html` |
| Old VFX backup | `design/vfx-backup-20261201/` |

## 8. Guard VFX (block / perfect block)

Not an element, so it has its own small palettes. Code: `client/guard/GuardVfx.java`. One semantic event per blocked hit (`guard_fx`, ~24 bytes), never per-particle packets.

| Palette | Core | Light | Mid | Dark | Outline |
|---|---|---|---|---|---|
| Spark (sword block) | `#FFFFFF` | `#FFF1B8` | `#FFC23C` | `#E07A10` | `#3A1E04` |
| Chip (fist block) | `#FFFFFF` | `#F4EFE6` | `#D6CBB8` | `#A89478` | `#241A12` |
| Perfect | `#FFFFFF` | `#FFF8D6` | `#FFE066` | `#FFB020` | `#3A2400` |

Rules:
- Everything is a real cube: opaque cutout + an additive twin 1.7x (`energySwirl`), full bright, faces wound to the camera. Same lighting trick as strokes.
- **Block (sword)**: 12 sparks, each a 2-cube streak along its velocity, gravity, 0.2-0.5 s. Tiny flash cube (0.2) for 0.07 s.
- **Block (fist)**: 9 dull chips, slower, heavier, no glow. Flash 0.16.
- **Perfect** must read as a different event, not a bigger block: white core cube that pops (x1.9) for 0.16 s, a 4-arm pixel star in the plane facing the attacker, a ring of 16 cubes racing outward (outline colour every 4th cube so it reads on snow and sky), 20 fast sparks, 8 vanilla `CRIT`.
- Contact point: 0.55 block towards the attacker, blade height (1.45) or chest (1.3).
- First person (own guard): the effect is drawn 1.25 blocks in front of the eyes at 0.6 scale, so it is visible without covering the screen.
- Caps: 420 cubes total for guard effects.
- Sound (server, max 2 per hit): sword block `SHIELD_BLOCK` + quiet high `ANVIL_PLACE`; fist block `PLAYER_ATTACK_WEAK` + low `SHIELD_BLOCK`; perfect `ANVIL_PLACE` (sword) or `PLAYER_ATTACK_KNOCKBACK` (fist) + `AMETHYST_BLOCK_CHIME`. Pitch ±8%.
- Camera: own block shake 0.5 / 4 ticks, own perfect 1.2 / 6 ticks.

## 9. Water dragon head (forms 3, 6, 10)

Only the head is a model; the body is water. File: `client/vfx/DragonHeadFx.java` (boxes via `client/vfx/VoxelDraw.java`).

| Part | Look |
|---|---|
| Skull / snout | `ROYAL` skull, `MID` snout, `CYAN` top plate + cheeks, `ICE` nose ridge, `NAVY` brows, nostrils and mouth roof (outline role) |
| Jaw | hinged, idles slightly open; opens wide over the last 7 ticks before the bite and snaps shut on the bite tick (= the server hit) |
| Eyes | `WHITE` cubes + additive `ICE` glow (brightest thing on the head) |
| Horns / mane / whiskers | horns `ICE`→`WHITE` swept back; 9-spike mane `NAVY`→`MID`→`CYAN` rippling; 7-cube whiskers `CYAN`→`ICE` waving |
| Rim | additive `CYAN` shell at 16 % on skull + snout (energy swirl, never darkens) |
| Body | every 2 ticks a water stroke (`WaterVfx.stroke`) along the last 4 ticks of the head's path, plus droplets and foam |
| Near camera | boxes shrink from 2.6 blocks to nothing at 1.0 (`VoxelDraw.nearFade`) |

Paths (client, `AbilityFxClient`): form 10 coils 1.5 turns around the caster climbing with each hit, then dives along the facing and bites at the end of the server's dive line (t26); form 3 swims the last serpent (t10-15) and dives into the ground; form 6 climbs out of the vortex centre (t14-22), arcs over and bites the ground ahead (t27). All three send one `ability_fx` per cast.

## 10. Hold / charge VFX

`client/charge/ChargeWorldFx.java` + `ChargeHud.java`. Dead Calm: voxel ring on the ground at the exact hit radius, growing with the charge (navy shadow cube under each), inner ring turning the other way, ghost rings every 8 ticks, white + additive at full charge with a ripple. Other forms: small turning ring at the feet + climbing droplets. HUD: pixel bar under the crosshair (charge or "ready" pulse) and a thin line for the time left before the form fires by itself.

## 11. Blood Demon Art sigils (ground marks and standing set pieces)

`client/vfx/SigilFx.java` + textures from `tools/bda/make_sigils.py` (`assets/kimetsu/textures/particle/<art>_sigil.png` and set pieces). Same layers as strokes: cutout core at full bright + additive energySwirl twin that flashes bigger on spawn and carries the fade; pop-in with a small overshoot; core drops out at 75 % life. Texture rule: crisp pixels, 5 colours drawn in five passes (outline widest, core last). Every cast opens the art's sigil under the caster (Akaza's numbered 12-point Compass Needle snowflake does not spin); hits leave the art's mark sized to the hitbox; ultimates add a radius-10 sigil plus a set piece (ice Bodhisattva, ring of shoji doors, arrow ring, giant eye ...). Cap 48 decals.
