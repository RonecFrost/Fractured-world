# Fractured World — 0.2.1
Minecraft Java 1.21.1 / NeoForge. New Fractured World preset worlds only. Normal worlds and Nether/End unaffected.

## 0.2.1 — Vertical displacement prototype
- Identify coarse land connected components using a 64-block sampling grid. Finite components up to 2048 cells share a seed-stable vertical offset from -224 to +192, in four-block steps. 45% of rolls use lower offsets (-224 to -64), 45% use higher offsets (+64 to +192), and 10% use the central band (-48 to +48). Oversized components share a seed-based fallback of -112 or +112; no unbounded searches. Fine coast connections can be missed or merged by the coarse map.
- Eligible finite components have a 25% split roll. Try up to seven candidate cut positions on each axis, preferring balanced connected pieces, with an approximately 18-block void gap. Assign the second piece an opposite-sign elevation of magnitude 112–224 blocks (positive maximum 192). Reject candidates if the two coarse sides are too small or disconnected. Actual realized split rate can be lower. No splits for oversized components yet.
- Coastal satellites use 40-block candidate spacing (was 64), 94% selection (was 68%), broader eligibility and narrower river exclusion. Small fragments get an additional independent vertical offset of 32–96 blocks (reverse direction at limits); use the fragment center's parent plan across coarse cell boundaries. Deep remnants move down 288 blocks as a lower tier.
- Stronger curved upper bevel and thin rounded rim at coastal cuts; narrow river outlets remain un-beveled to retain water. No synthetic solid plugs.
- Move retained source blocks after features before initial lighting; remap block entity NBT positions, scheduled ticks, postprocessing marks, stored entity Y and biome sampling. Rebuild heightmaps. Structure bounding boxes, locate metadata, embedded mod-specific coordinates, spawn safety and cross-chunk feature timing are not fully remapped or validated. Source structures can be severed at splits and edges.
- World height -512 through 511. No horizontal displacement or overlap yet. Waterfall Dispersion is optional.

## Testing
Fresh world required; existing chunks retain old positions and will create seams. Use creative flight for first tests. CI compiles and runs pure geometry tests; no actual Minecraft playtest or performance benchmark. Terrain compatibility and coarse component detection are experimental; a large mainland fallback can make multiple continents share one altitude.
Java 21, Gradle 8.14.3: gradle :build. CI publishes versioned JAR.

## Standalone companion: Waterfall Dispersion
Independent [waterfall-dispersion](waterfall-dispersion/README.md) JAR, release waterfall-v0.1.2. Not changed by this update.
