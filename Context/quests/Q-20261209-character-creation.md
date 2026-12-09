### 2026-12-09 — Q-20261209-character-creation — Character creation screen
- Status: active
- Owner: Claude (project thread "ทําหน้าสร้างตัวละครแบบในรูป")
- Goal: after faction confirm, a Taisho-style screen to pick look (body, skin, anime hair, eyes, Taisho outfit, height, shuffle) and a character name; everyone sees that name and painted skin.
- Files: src/main/java/com/kimetsu/eternalnight/character/{Appearance,AppearanceSync}.java, character/mixin/PlayerDisplayNameMixin.java, CharacterProfile/CharacterCore/CharacterStorage (fields + create overload), command/CharacterCommands.java (rename), progression/Progression.java (sync name), src/main/java/.../character/HairStyles.java, src/client/java/.../client/appearance/** (SkinPainter, HairLayer), client/screen/{CharacterCreationScreen,FactionSelectionScreen}.java, mixin jsons, fabric.mod.json, AppearanceTest, docs/data/DATA_SCHEMA.md, docs/ui/SCREEN_FLOW.md
- Context: reference screenshot from Tin (layout only), docs/ui/UI_DESIGN_SYSTEM.md
- Round 2 (Tin 2026-12-09): fix freeze (full-screen wave pattern per frame), wording not copied from reference, 3D hair (HairStyles + client HairLayer, 25 per body), second hair colour.
- Round 3 (Tin 2026-12-09): all skins redesigned skin-only (base + hat/jacket, no 3D hair): 25+25 styles, 5 eye shapes (1 white + 1 iris px), 6 outfits, soft shading. Art lives in tools/appearance/kit.py, exported to assets/kimetsu-eternal-night/appearance/skinkit.json (tools/appearance/export_kit.py) and painted by character/SkinKit.java; HairLayer, 3D boxes and ClientAppearance.lookOf/mapLook removed.
- Validation: 2026-12-09 `gradlew compileClientJava` and `gradlew test build` pass (copy of branch on Tin's PC). Round 2: `gradlew test build` passes (HairStylesTest, AppearanceTest). Hair geometry checked with an offline render only; not run in game yet.
- Next action: Tin tests in game: /kimetsu select → pick faction → create; check skin, name tag, chat, tab list, height.
