### 2026-12-09 — Q-20261209-character-creation — Character creation screen
- Status: ready-to-close
- Owner: Claude (project thread "ทําหน้าสร้างตัวละครแบบในรูป")
- Goal: after faction confirm, a Taisho-style screen to pick look (body, skin, anime hair, eyes, Taisho outfit, height, shuffle) and a character name; everyone sees that name and painted skin.
- Files: src/main/java/com/kimetsu/eternalnight/character/{Appearance,AppearanceSync}.java, character/mixin/PlayerDisplayNameMixin.java, CharacterProfile/CharacterCore/CharacterStorage (fields + create overload), command/CharacterCommands.java (rename), progression/Progression.java (sync name), src/client/java/.../client/appearance/**, client/screen/{CharacterCreationScreen,FactionSelectionScreen}.java, mixin jsons, fabric.mod.json, AppearanceTest, docs/data/DATA_SCHEMA.md, docs/ui/SCREEN_FLOW.md
- Context: reference screenshot from Tin (layout only), docs/ui/UI_DESIGN_SYSTEM.md
- Validation: 2026-12-09 `gradlew compileClientJava` and `gradlew test build` pass (copy of branch on Tin's PC). Not run in game yet.
- Next action: Tin tests in game: /kimetsu select → pick faction → create; check skin, name tag, chat, tab list, height.
