# Biome Remover

Fabric mod for Minecraft Java 26.4.1.

## Behavior
- Every configured interval (30 seconds to 60 minutes; default 2 minutes), a random registered biome is selected.
- Blocks in that biome are cleared to air in chunks currently loaded by the server, across the Overworld, Nether, and End.
- Newly generated chunks containing the selected biome are cleared as they are generated.
- Existing chunks loaded from disk are left unchanged if they were not loaded when the biome was selected.
- End obsidian, iron bars, and bedrock are preserved for the End spike towers.

## Configuration
Install Mod Menu and open Biome Remover's configuration screen. Set the interval in seconds (30–3600).

## Build
Use Java 25 and run `gradle clean build remapJar`. The installable JAR is placed in `build/libs/`.
