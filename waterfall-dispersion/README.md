# Waterfall Dispersion v0.1.2
Standalone Minecraft 1.21.1 / NeoForge 21.1.219+. No Fractured World dependency. The working fluid limiter and active-tail cleanup are unchanged.

## Continuous waterfall sheets
- Connected endpoints (horizontal/diagonal neighbors, up to one block vertically staggered) share one emitter. Local bounded discovery expands from observed tips into nearby valid neighboring tips, without loading chunks.
- Groups share a sublinear width-based rate. Smooth distance weighting and persistent fractional particle credits allocate the global per-tick budget proportionally instead of burst scheduling. Each group's particles are distributed across its visible endpoints in rotating order.
- Main mist and tip spray originate one block higher; additional short-lived splash particles start up to three blocks above the endpoint by default. Mist particles can overlap falling water during their first 24 ticks. They still disappear on encountering solid terrain.
- Group drift averages the estimated feeding-water direction. Previous wind controls, render range, density, global budget and mist travel settings retained.
- New Mods > Waterfall Dispersion > Config option: upper spray height (1–6, default 3).

## Testing
Pure tests cover fall length, mist profile, connectivity and budget math. Client visuals and FPS still require in-game verification. Vanilla particle settings, particle caps and distance culling can still affect appearance, particularly with many waterfalls; no claim of eliminating all popping. Discovery is bounded and starts from local vanilla display ticks. Existing worlds supported; back up saves. Dedicated server settings must match client waterfall length. Build: gradle :waterfall-dispersion:build. Release tag waterfall-v0.1.2.
