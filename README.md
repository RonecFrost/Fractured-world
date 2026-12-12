# Fractured World — 0.1.3
Minecraft Java 1.21.1 / NeoForge. Use a new Fractured World preset world. Normal worlds and Nether/End are unaffected.

## 0.1.3 — Rounded coastal fragments
- Replaces long inland Voronoi fractures with compact coastal ring cuts around selected source land pieces (roughly 16–34 blocks across, gaps 5–10 blocks). Some coast remains intact; rings avoid nearby rivers. No horizontal or vertical displacement yet.
- Signed coast distances and top bevels round the edges and vary the underside. Original coastal blocks can be removed, including vegetation/structures; no new solid material is placed.
- River-tagged surface water and narrow projected outlets through adjacent beach/coastal terrain retain existing shallow water up to the cut. Postprocessing is requested at exposed mouths. No fabricated water channels or guarantee of waterfalls where source terrain blocks the path. Non-river coastal water is still drained; some extra waterfalls and lag possible.
- Deep fragments use 144-block candidate spacing rather than 192, 73% chance rather than 47%, somewhat smaller individual radii, rounded bottoms and unquantized pointed tops with gouges. Actual counts depend on ocean coverage.
- Expanded height Y=-512 through 511; source terrain elevations unchanged. No artificial clay/stone plugs.

## Testing
Use fresh worlds (same seed for comparison). Existing chunks retain old terrain. CI compiles and runs pure geometry tests; visual results, water flow and performance need in-game testing. Source structures may be severed; metadata remapping and full compatibility with other generators still pending.
Java 21, Gradle 8.14.3: gradle build. CI publishes the versioned JAR on success.

## Standalone companion: Waterfall Dispersion
A separate NeoForge mod and JAR lives in [waterfall-dispersion](waterfall-dispersion/README.md). It limits long continuous water falls and adds optional client mist. Install either mod or both. See its independent release tag, waterfall-v0.1.1.
