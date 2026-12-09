# System Map (as built, 2026-12-01)

Modular monolith: one Fabric mod, two source sets. No external services.

```
src/main (common + server logic)                 src/client (client only)
KIMETSUETERNALNIGHT  ── registers ──┐            KIMETSUETERNALNIGHTClient
 character/  profile, storage, faction           screen/FactionSelectionScreen
 progression/ level, stats, StatBalance          book/CharacterBookScreen + ui/TaishoUi
 ability/    handler, scheduler, water/forms     SkillBindings, SkillHotbarOverlay
 combat/     HitShape, BreathDamage, WaterVfx*   WaterRibbonRenderer, particle/WaterParticles
 network/    payloads + receivers                CameraShake, ClientProfile, ClientFormState
 particle/   ModParticles (types only)           dummy/ renderer+model
 item/, dummy/, command/, player/                mixin/ (book, hotbar keys, renderer)
```
`*` `WaterVfx` lives in common/server but is presentation logic (see CLIENT_SERVER_BOUNDARY C6).

## Main flows
1. **Create character:** `/kimetsu select` → S2C open screen → C2S `choose_faction` → `CharacterStorage.create` → `Progression.refresh` → S2C `profile_sync`.
2. **Use form:** key → C2S `use_form(id)` → `AbilityHandler.use` (sword, faction, cooldown) → `WaterForms` cast + `AbilityScheduler` steps → `HitShape` → `BreathDamage` → `WaterVfx` → S2C `water_ribbon` ×N + vanilla particles + `camera_shake` + S2C `form_cooldown`.
3. **Stats:** book → C2S `allocate_stats` → `Progression.allocate` → save → `profile_sync`.
