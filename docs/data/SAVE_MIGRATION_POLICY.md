# Save Migration Policy

1. Every persistent root has `schema_version` (int). Bare map file = implicit v0.
2. On load: read version → run migrations `v(n) → v(n+1)` in order → write.
3. **Before** the first write after a migration, copy the old file to `characters.json.v<old>.<yyyyMMdd-HHmmss>.bak` next to it.
4. Unknown future version = refuse to load, log error, deny gameplay that needs the profile (fail closed). Never overwrite.
5. Parse error = same as 4. Never replace with an empty map.
6. Writes: temp file + atomic move (already done ✅). Server thread owns the in-memory map.
7. Every migration has a unit test with a real sample file (T-2).
8. `normalize()` style silent fixes must log what changed.
9. ID renames: keep alias table `data/.../aliases.json` + migration step.

| Version | Change | Status |
|---|---|---|
| v0 | bare map uuid→profile | live |
| v1 | wrapper `{schema_version, characters}` | live (VS-1, `CharacterSaveFormat`; v0 auto-migrated + backup, then saved at once) |
| v2 | + `graveyard` array (ended characters, never deleted); profile + `status, mastery, unlockedSkills, injuries, safeTicksLeft, deaths, rebirths, endedAt`. Old characters: status ALIVE, every form of their art unlocked, safe 0, deaths 0 | **live** (Character Core 2026-12-03; tested `CharacterSaveFormatTest`, in-game CORETEST world) |
