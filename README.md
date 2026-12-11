# Fractured World — 0.1.1
Minecraft Java 1.21.1 / NeoForge. Create a new world and select Fractured World in the World Type selector. Normal worlds and the Nether/End are unaffected.

## 0.1.1 — Coastal drainage
- Preserve beach terrain, drain all generated fluids and meltable ice in beach columns and a roughly 20-block buffer around beaches, oceans and new fissures. Remove waterlogged fluid where possible.
- Replace generated fluid and meltable ice in the next roughly 12 blocks with solid stone, clay or deepslate; seal fluid within eight blocks of the carved underside outside the dry buffer. Inland rivers and ordinary player-placed fluids are unaffected by the generation pass. River mouths near void become dry or plugged. Not a global fluid tick disable.
- Sparse, seed-based narrow coastal fissures, not deliberately cutting river-tagged biomes. Full continental displacement still pending.
- Angular deepslate remnants with stepped rock faces and torn-out top sections; retain source blocks and ores. Calculate fragment geometry once per column and skip empty chunk sections.
- Expanded dimension Y=-512 through 511, source terrain elevation unchanged.

## Testing and limitations
New world recommended: only newly generated chunks receive these changes. Old waterfalls remain and mixed versions may produce generation seams. No runtime benchmark or in-game validation yet; fluid updates from unsealed features, unusually steep terrain, or mods can still occur. Natural river mouths are intentionally altered and some coastal aquatic materials lost. No universal worldgen compatibility, structure metadata remapping, continental displacement or overlap yet. The preset uses vanilla noise generation and compatible modifications; custom generators require adapters. Some structures may be severed. Back up saves.
Java 21, Gradle 8.14.3: gradle build. CI runs pure shape tests and publishes the versioned JAR on success.
