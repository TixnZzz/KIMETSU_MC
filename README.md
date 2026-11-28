# KIMETSU: ETERNAL NIGHT

## Setup

For setup instructions, please see the [Fabric Documentation page](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up) related to the IDE that you are using.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.

## Faction selection prototype

Run the development client with `gradlew.bat runClient`, enter a world, then use `/kimetsu select` to open the faction selection screen. Select Human or Demon with the faction panels or A/D (arrow keys also work), then confirm with Enter or the on-screen button. Escape backs out.

The client sends only the selected faction. The server rejects invalid faction names and duplicate character creation, and derives rank and lives from the existing faction definitions (Human: MIZUNOTO / 3 lives; Demon: UNRANKED / 2 lives).

The current previews render 3D player models using the supplied 64×64 Rengoku and Akaza skins. The GUI animates their inward movement and head/stance motion. The source skins are stored under `src/main/resources/assets/kimetsu-eternal-night/textures/entity/showcase/`.
