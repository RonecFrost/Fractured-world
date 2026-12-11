# Fractured World — 0.1.2
Minecraft Java 1.21.1 / NeoForge. Create a new world and select Fractured World in the World Type selector. Normal worlds and the Nether/End are unaffected.

## 0.1.2 — Natural fractures and drainage
- Removes the artificial clay, stone and deepslate fluid plugs entirely. Drain generated fluids and meltable ice within roughly 32 blocks of coast/beach/fissure masks (20 for river-tagged columns); dry waterlogged blocks when possible. Drain fluids within six blocks of the carved underside. Normal inland fluids and player-placed water retain normal physics; some waterfalls remain possible.
- Smooth coast-distance interpolation and rolling interior keels replace the uniform underside floor. Preserve original rock and ores wherever the mask retains terrain.
- Seed-stable warped Voronoi boundaries create narrow, branching coastal cracks at block resolution. Cracks taper into the continent and do not directly cut river-tagged columns. Related grooves cut upward into the underside without splitting whole inland continents.
- Deep fragment candidate probability increases from 32% to 47% (+15 percentage points per generation cell). Actual island counts depend on ocean coverage and source terrain. Round their undersides while retaining torn, angular upper surfaces.
- Expanded dimension Y=-512 through 511, source terrain elevation unchanged. Empty sections skipped, geometry calculated once per column.

## Testing and limitations
Use a new world with the same seed for comparisons. Existing chunks retain old clay plugs, waterfalls and shapes; mixed versions may produce seams. CI tests pure geometry and compiles the mod; no automated in-game visual or performance validation. Removing plugs may allow more waterfalls than 0.1.1; drainage buffers reduce but do not guarantee elimination of spills. Source underground material can be lost due to carving. No universal worldgen compatibility, structure metadata remapping, continent displacement or overlap yet. The preset uses vanilla noise generation and compatible modifications; custom generators require adapters. Some structures may be severed. Back up saves.
Java 21, Gradle 8.14.3: gradle build. CI publishes the versioned JAR on success.
