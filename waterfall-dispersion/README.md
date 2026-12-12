# Waterfall Dispersion v0.1.0
Standalone Minecraft 1.21.1 / NeoForge 21.1.219+ mod, no Fractured World dependency. Install the waterfall-dispersion JAR independently or alongside Fractured World. Does not change world generation.

## Configuration
Minecraft title screen > Mods > Waterfall Dispersion > Config. Built-in NeoForge config screen; no extra config mod. Common: enable, maximum fall length (8–256, default 64), trim active over-limit tails (default true). Client: mist enabled, dispersal distance (0–40, default 20), density (1–3, default 2). Changes are read on subsequent fluid/display ticks. In singleplayer the common config controls gameplay. Dedicated servers use their own common file; client mist assumes its local length matches server settings (no custom sync yet).

## Mechanics
Limits consecutive vanilla falling-water blocks in the same column, not water sources, horizontal channels or bubble columns. Interruptions reset the count. The limiter affects enclosed flowing-water shafts too. Existing active over-limit tails can be trimmed on fluid ticks; dormant waterfalls aren't scanned, and changes to stopped falls may require breaking/replacing the water source or otherwise re-triggering flow. Back up existing worlds before testing. No lava limit, custom shaders, fading water mesh, or custom particle assets. Mist is nearby vanilla splash/cloud particles; it is not a fluid or an entity. Actual in-game flow, particle appearance, multiplayer, performance and compatibility with other fluid mixins are unverified until tested.

Build: gradle :waterfall-dispersion:build. Independent prerelease tag waterfall-v0.1.0.
