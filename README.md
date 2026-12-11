# Fractured World — 0.1.0
Experimental Minecraft Java 1.21.1 / NeoForge mod. Create a **new** world and select **Fractured World** in the World Type selector. Normal worlds and the Nether/End are unaffected. Creative-mode testing is recommended.

## Prototype
- Uses the ordinary Overworld biome source and noise settings, including compatible datapack/mod modifications.
- Runs a seed-deterministic carving pass on newly generated protochunks after features/structures, before initial lighting.
- Ocean-tagged columns become void; rivers and beaches remain. Coast proximity and smooth seeded noise vary underside depth; inland cores retain deep ores and caves.
- Sparse rounded underground remnants can survive beneath former oceans. They are real source blocks, not newly painted deepslate.
- Expanded dimension: Y=-512 through 511. Initial terrain is still at source altitude.
- Removes bedrock from remaining land to expose the underside. Rebuilds heightmaps and removes deleted block entities.

## Known limitations
This is a first carving experiment, not the final coordinate-remapping engine. No continent offsets, horizontal shifts, overlapping continents, river fractures or external source-world cache yet. Structures may be cut; locate metadata can point at removed structures. Vanilla aquatic progression is not guaranteed. Cross-chunk decoration, fluid updates, spawn safety, modded generators and performance require in-game testing. A large dimension may be expensive. Do not install on existing survival saves.
The preset uses vanilla noise generation; mods replacing the generator need an adapter or a custom preset using the fractured dimension type. Compatibility is not guaranteed.
See Actions for build status; a successful compile is not an in-game test.

## Build
Java 21, Gradle 8.14.3. Run `gradle build`. GitHub Actions compiles and runs the shape tests, then uploads the versioned JAR. 
