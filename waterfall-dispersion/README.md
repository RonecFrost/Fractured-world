# Waterfall Dispersion v0.1.1
Standalone Minecraft 1.21.1 / NeoForge 21.1.219+ mod. No Fractured World dependency. Waterfall propagation and active-tail cleanup are unchanged from v0.1.0.

## Mist overhaul
- Existing client display ticks discover nearby waterfall tips (including from up to four falling blocks above a tip); a bounded local cache then emits continuously on client ticks, instead of relying on a rare random tick for each particle.
- Real vanilla splash/falling-water particles form the dense wet tip. Custom translucent cloud puffs grow, move downward and fan outward, slow their descent and fade as they age. Reuses vanilla cloud textures. No fluid blocks, server particle traffic or entities.
- FLOW estimates the horizontal direction at the top of a falling column, using the fluid flow vector or upstream neighbors. Ambiguous sources fall back west. Cardinal directions and STILL available. This is an estimate, not a stored history of the actual water path.
- Distance-based emission frequency and global per-client budget; particle setting still applies. No world scans or chunk loading. Discovery is limited by vanilla nearby display ticks, so a distant or newly visible tip may take a moment to appear.
- Existing config values retained. Mods > Waterfall Dispersion > Config: density 1–3 (default 2), mist distance 0–40 (20), render range 8–48 (32), global particles/tick 16–256 (96), drift direction FLOW, drift strength 0–200% (100). Near medium emitters request 12 particles/tick, subject to budget and vanilla settings. Lower density/budget for weak computers.

## Limitations
Visual appearance and frame rate require real client testing. Particle settings and vanilla distance culling can reduce density; mist is not drawn as distant LOD terrain. Dedicated server gameplay config is separate; client assumes matching max fall settings. Existing stopped falls may need a fluid update after changing length. Enclosed falling shafts are still limited. Back up existing worlds.
Build: gradle :waterfall-dispersion:build. Separate release tag waterfall-v0.1.1.
