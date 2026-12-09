# Sound Style Guide + Event Catalog

Status: IN USE (2026-12-03, Q-20261203-sfx). v2: 88 custom events / 140 files built from CC0 field recordings (`tools/audio/build_sfx.py`, sources `design/audio/SOURCES.md`). Code: `sound/KimetsuSounds` (server `play/at`), `client/sound/ClientSfx` (UI, own swing). Mix: `config/kimetsu-eternal-night/sfx.json` (defaults `kimetsu-eternal-night/audio/sfx.json`, live reload).
Also covers roadmap `SOUND_EVENT_CATALOG.md`.

## Layers
whoosh · blade contact · block/parry · charge/cast · travel loop · impact · status loop/end · UI · ambient faction cue.
Rule: max 2 layered sounds per hit (VFX guide §5 already says this for Water).

## Mix (v2, in files)
Direction: grounded and serious. Real steel, cloth, water, fire, rope recordings; dry core, short dark room tail, low sub weight only on forms/impacts; no synth tones. Anime refs are used only for feel and timing (whoosh, then contact transient, then ring or tail), never for audio.
Every file is leveled at build time by role (K-weighted momentary max, 400 ms) and soft-limited at -1 dBFS, so `sfx.json` defaults stay 1.0.

| Role | Target (LUFS-M max) | Events |
|---|---|---|
| ultimate | -10 | water form_10, flame form_9, thread form_11 |
| form | -12.5 | other breathing/demon-art forms |
| crit / hit / impact | -11.5 / -13 / -12.5 | sword hits, guard parry, water/flame impact, blood burst |
| block | -14 | guard block |
| layer | -16 | cast/cut/splash/slash layers |
| swing_heavy / swing | -16.5 / -18 | sword swings |
| levelup / cue | -18 / -17 | level up, art learn, scroll |
| charge / move / foley | -19 / -19 / -20 | charge start, dash, sheath |
| bed | -21 | rain, ripple, hiss, crackle |
| ui_cue / ui / ui_soft | -22 / -26 / -28 | book, buttons, slots, charge tick |

### Anime reference pass (v3, 2026-12-03)
Watched three anime fight compilations on YouTube (water forms, flame forms, Rui fight with sword clashes) and measured them live in the browser with an analyser: band balance at each hit (sub <120, low-mid 120-500, mid 500-2k, presence 2-6k, air 6-16k), level dip before the hit, and tail length. Nothing was recorded or downloaded; only these numbers were kept. `tone()` in `build_sfx.py` then pushes our forms toward them:

| Group | Anime (band dB vs loudest) | Change |
|---|---|---|
| water forms | sub -11, mid -5, presence -7, long wet tail | presence +6 dB at 3.5k, mid +4 at 1.2k, light sub at the strike, longer tail |
| flame forms | roar in 120-2k, sub -13 | sub cut 12 dB, +4 at 1k, longer tail |
| thread forms | low-mid body, bright snaps, ~0.75 s tail | octave-down body layer, +9 dB at 300 Hz, small sub under the cut |
| sword hits | clash centred 500 Hz-16 kHz, little sub | sub cut 9 dB, a touch of 1.5k and air |
Hits in all clips sit about 8-10 dB above the second before them, so forms keep the quiet breath before the strike.

Pitch jitter ±5% (`pitch_variation`). Attenuation default 16 blocks.

## Event ids
`kimetsu-eternal-night:sfx/<style|weapon|ui>/<thing>[_<variant>]`, e.g. `sfx/water/surface_slash_cast`. Each id maps to `sounds.json` entry with 2-4 variants.

## Catalog (today)
| Event | Plays now |
|---|---|
| water cast | `PLAYER_ATTACK_SWEEP`, `TRIDENT_THROW` |
| water travel/splash | `PLAYER_SPLASH_HIGH_SPEED`, `PLAYER_SPLASH`, `BUCKET_EMPTY` |
| water heavy impact | `GENERIC_EXPLODE` (low vol, high pitch), `AMBIENT_UNDERWATER_ENTER` |
| level up | `PLAYER_LEVELUP` |

## Sources and license
Every custom sound: `design/audio/SOURCES.md` row (author, license, link). No ripped anime audio (IP, O-08).

## Catalog (2026-12-03)
| Group | Events (`sfx/...`) | Played from |
|---|---|---|
| sword | swing, swing_heavy (combo 3), hit, hit_crit, hit_light | `ClientSfx.swing` (PlayerAnimator combo), `PlayerAttackSoundMixin` (vanilla attack sounds swapped while Nichirin held) |
| sheath | draw, sheathe | `SheathServer.set` |
| dash | dash, evade | `DashServer`, `DashClient` (own, predicted) |
| guard | raise, block, block_fist, parry | `GuardServer.onInput/feedback` |
| charge | start_water/flame/thread, full, release | `ChargeServer`; UI ticks `ClientSfx.chargeBar` |
| water / flame / thread | form_1..11 (signature on cast tick) + layers | `AbilityHandler.use` -> `KimetsuSounds.formCast`; layers in form code |
| blood | burst, cast | `BloodThread` |
| scroll / art | open, gather, learn_water/flame/thread, forget | `ArtScrolls`, `SkillArts` |
| ui | book_open/close, page_turn, click, deny, select, charge_tick, charge_full, slot_pick, slot_place, level_up | `CharacterBookScreen`, `FactionSelectionScreen`, `ClientSkillMode`, `SlotClickSoundMixin`, `Progression` |

## Element sounds of the data-driven arts (2026-12-04, Q-20261204-sfx-breaths)
Each art owns `sfx/<art>/` events: `cast`, `slash`, `move`, `impact`, `finisher`; the 12 breathings also have `form_1..11`.
Built with the sound-effects skill (synthesis + CC0): breathings `tools/audio/breath/build_breath_sfx.py`, Blood Demon Arts `tools/audio/bda/build_bda_sfx.py`.
Rebuild: build the project, `sfx.py render` into a new folder, then `python tools/audio/install_sfx.py <breath render> <bda render> --ffmpeg <ffmpeg with libvorbis>`.
Role targets (LUFS-M): cast -15, slash -16.5, move -19, impact -13, finisher -10, form -12.5 (ultimate form -11.5). Demon arts have no `move` render and fall back to `dash/dash`.
Engine (`BreathEngine`): form signature or `cast` on tick 0; `slash` per drawn stroke (+ quiet `sword/swing` for breathings); `move` on dashes; `impact` per step that hits; `finisher` on tier 3 steps.

| Art | Sounds like |
|---|---|
| thunder | hilt click, static crackle, flash crack, rolling thunder |
| wind | hard gusts, whistle, razor shear |
| stone | flail chain, grinding rock, boulder crack, debris |
| mist | hush, vapour, faint shimmer, muffled hit |
| serpent | rattle, hiss, whipping blade, bite |
| sound | taiko, chained cleavers, exploding beads |
| insect | wing flutter, needle thrust, poison drops |
| flower | petals, silk, chimes, singing bowl |
| love | whip-crack flexible blade, ringing ribbon, bells |
| beast | roar, serrated saw, rip |
| sun | rushing fire, kagura bell, bright halo tone |
| moon | low dread, heavy sweep, cold ringing crescents |
