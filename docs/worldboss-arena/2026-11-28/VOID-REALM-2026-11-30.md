# Dedicated sanctuary realm

The mod now supplies `cobbleraids:world_boss_realm`: an empty, independent dimension on the same server. It has no skylight, weather, sun or moon. Its dark violet biome fog and End-style fallback are supplied by server registries. The optional visual companion replaces the sky only in this dimension with a dark gradient and slow violet currents. Normal Overworld/End rendering is unchanged.

## Installation contract

This is an opt-in arena destination. Installing the mod does not move an existing arena, markers or players. Restart the server to register the dimension, import the schematic there, place the six arena markers there, and set `spawn.dimension` to `cobbleraids:world_boss_realm`. Use the arena geometry preflight before enabling events. The current schematic's boss standing point is `(124,17,124)` relative to its minimum corner; preserve that placement relationship. Keep daily launches disabled until the separate release checks are complete.

The dedicated-realm fall safeguard requires exactly one spawn marker in this dimension. The sanctuary contract reserves safe foyer standing candidates at marker-relative X `0, ±2, ±4`, Z `92,96,100,104,108,112,116`, at the spawn marker's Y. It operates without an active event. Twelve blocks below that floor, it cancels the affected player's pending arrival/chain, pauses that participant and aborts their owned duel. It never replaces their original durable warp-return ticket or grants rewards.

Landing checks use the actual player's dimensions, loaded chunks, collision, support, fluids, hazards and the world border. The foyer chunk is requested asynchronously and kept loaded. When every candidate is blocked, native position corrections hold the player until repair; no persistent `NoGravity` flag is modified. Dead players, spectators and players outside this dimension are excluded. Missing/ambiguous markers disable this safeguard, so marker integrity remains a release requirement. Fall recovery supplements the physical balustrades.

## Verified in the owned disposable rig

- Full repository validation passed; 1,426 core tests and 31 visual companion tests passed.
- Dedicated dimension loaded on the existing single server; v07 imported using 25,758 bounded fills; arena geometry/arrival preflight ready.
- Native Adventure player returned from Y113 to the Y128 foyer with no active event.
- Same-height Overworld travel remained in the Overworld.
- All 35 candidate standing cells were temporarily blocked, individually tracked and restored. Native player held at Y113, then recovered after repair; no `NoGravity` tag was introduced.
- A TEST event warp, void recovery, and `/cr worldboss return` returned to the exact original Overworld coordinates.
- Clean shutdown backup retained the world, configuration, server metadata and previous core JAR, with archive CRC verification. Unchanged dependency JARs remain pinned by manifest.

Evidence remains under the outer workspace's `build/sanctuary-native/void-realm`. This is private rehearsal evidence, not production deployment or renewed 50-player performance approval. Five final camera-verified framebuffer views were reviewed on the owned modpack, with the Distortion Veil opt-in restored. Artistic sign-off and compatibility with arbitrary third-party sky shaders remain unverified.
