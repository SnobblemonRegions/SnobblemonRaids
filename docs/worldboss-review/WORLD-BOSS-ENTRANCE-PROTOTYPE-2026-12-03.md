# Entrance camera prototype — 2026-12-03

Implemented and verified in a fresh cinematic-only, loopback rehearsal. No production deployment, commit or push. NarrativeCraft was not installed. This is the camera/control foundation, not the finished entrance production.

![Native midpoint](entrance-prototype-2026-12-03/entrance-45906300-complete-7.png)

## What changed

A staff-only `/cr worldboss scene camera` command starts the fixed fourteen-second camera track during TEST preparation, with at least fifteen seconds left. It requires the existing distortion prototype flag, the updated visual companion, a living, unmounted, non-spectator player outside native combat, and a position within eight blocks of the processional entrance. The client separately opts in with `-Dcobbleraids.worldboss.entranceCameraPrototype=true`. This cannot automatically activate on a live occurrence.

The server publishes a bounded, versioned S2C scene identity, anchor and elapsed time, refreshed at most every ten ticks. There are no client combat/reward instructions, arbitrary scripts, actor copies or server camera entities. The local lease rejects stale sequences, prevents skipped snapshots reacquiring the camera, preserves forward progress and expires within 2.2 seconds without a heartbeat. Disconnect resets connection-local state.

One eased Bezier dolly begins at the processional entrance and rises toward a three-quarter boss view. It blends into and out of the native camera. There are no cuts, roll or FOV changes. Camera.setup receives only a render-frame position/rotation/detached override; the native setup owns the next frame. Player location, dimension, game mode and movement are never changed by the implementation.

The camera frame suppresses the native HUD and held hands for that frame only, draws clean subtitles and a restrained gold title/letterbox, and leaves saved HUD/FOV/camera preferences alone. A screen, movement, death, mount, changed camera entity/world/connection, unavailable battle adapter or active native battle dismisses the lease. A blocked/unloaded camera point falls back to native view; no chunks or collision blocks are changed to force a shot. The prototype uses existing Giratina/Veil/Mantle visuals and the first entrance transcript; it does not yet choreograph the gate/lighting or play recorded acting.

## Verification

Full Windows CI-equivalent gate: PASS. **1,433 core + 38 optional companion tests**, zero failures, errors or skips. The five new pure tests cover lease expiry, skip/stop and stale packets, clock correction/duration, world/event changes and late packets, plus bounded smooth path/native-view restoration. Red-before-green logs are retained. Both new render hooks have compiled fault barriers.

The Minecraft-dev MCP could not run because its better-sqlite3 binary targets a different Node ABI. Rather than changing global tooling, exact pinned 1.21.1 Camera/Gui signatures and the Cobblemon 1.8.2 camera wrapper/client-battle getter were inspected via javap. The graphical run proves both new concrete render hooks execute; bytecode evidence is retained.

Five final native cases passed on the exact installed artifacts:

| Case | Observed result |
| --- | --- |
| Full fourteen-second playback | Directed views at 2/7/12 seconds, native camera/HUD/hand back at 15.5 seconds. |
| Staff scene skip | View released; later timing refreshes did not reacquire it. |
| Movement input | One private probe movement tick released the view; refreshes did not reacquire it. |
| TEST event stop | View released and stayed native. |
| Pause menu | Private probe opened the real PauseScreen, released the view and retained the menu/native state. |

During natural playback, all captures retained player feet at **1024.5, 128, 1092.5** while the camera moved. Final server NBT reads confirmed Adventure mode (`playerGameType=2`), the same position and an empty inventory. No Raid Radar item was used. The movement test intentionally exercises real input and is not presented as a no-movement assertion.

The first native collector looked outside Minecraft's screenshots subdirectory; that attempt was incomplete. PNG output is asynchronous, so final capture collection validates each complete PNG before copying. A later run encountered an already-open inventory and correctly declined camera ownership; the final suite explicitly closes menus before each case, then opens the pause menu deliberately. The final report is PASS; earlier interrupted attempts remain under the private build evidence.

Final status: no active World Boss, daily launches disabled, no active/staged season. Runtime and installed client artifact hashes are in verification.json. No economic stores or RCON credentials are included in this review package.

## Still open

This single-viewer proof does not certify simultaneous multi-viewer camera/audio sync, native Cobblemon battle-start handoff, focus/resource reload/reconnect behavior, reduced-motion preferences, arbitrary arena camera clipping/near-plane safety or target-client frame/network budgets. Those paths need native evidence before release. Camera point collision checks are a fallback, not a full near-plane/path clearance proof.

No recorded voices were added (catalogue remains 0/9). Showpiece pose/wing choreography, timed architectural reveal, sound design, scene option UI/localization, authoritative entrance dispatch/late-viewer behavior, ward/phase tracks and victory/escape tracks remain further implementation. The prototype requires explicit per-viewer staff invocation; it is not yet a community-wide scheduler. The prior ten-player performance pass predates these render additions and is only a baseline.

Next: validate two-viewer timing and native battle handoff, then author the reveal/light/audio track on this safe camera foundation. Keep outcome/legacy/reward authority in the existing durable event system.
