# Timed entrance ritual — 2026-12-03

Later continuation: [independent presentation, late viewers, subtitles and interruption safety](WORLD-BOSS-ENTRANCE-INDEPENDENT-2026-12-03.md) supersedes the camera-bound lifetime and those corresponding unfinished items below. The original observations remain historical evidence.

Implemented and native-tested for the isolated Giratina/v10 camera rehearsal. This continues [camera ownership](WORLD-BOSS-ENTRANCE-PROTOTYPE-2026-12-03.md) and [paired timing/battle handoff](WORLD-BOSS-ENTRANCE-PAIRED-2026-12-03.md). No production deployment, commit or push.

[Silent native animation, 14.5 seconds](entrance-ritual-2026-12-03/entrance-ritual-preview.webp) — a compressed, full-resolution review copy. The original 290 PNG framebuffer frames and a lossless animated master remain in the private build evidence. No generated/composited footage or replacement gameplay imagery is used. Capture overhead excludes frame/performance approval.

![Native reveal midpoint](entrance-ritual-2026-12-03/entrance-13636800-complete-7.png)

## Authored score

The existing shared entrance elapsed time now drives a Minecraft-free visual score:

| Time | Presentation |
| --- | --- |
| 0–3.5 seconds | A warm moving trace travels along the processional axis toward the seal. Three textured, broken inward spirals gather around Giratina's feet. The existing boundary/mantle settle into a quieter presentation. |
| 2.5–7 seconds | A staggered wave climbs the six ribs through their actual lower/upper lamp banks. Soft emissive accents sit over the exposed pane faces, with a moving filament connecting each bank. The rose-window tracery resolves into a warm/violet halo. |
| 3.5–10 seconds | Two flowing, depth-tested rift sheets grow behind the real showpiece and frame its silhouette. Boundary and mantle brightness return progressively as the reveal resolves. |
| 10.5–14 seconds | The temporary sheets, seal energy and architectural accents recede. At fourteen seconds, the score is exactly neutral and the native camera/HUD return. |

These are textured client render layers, not changed blocks or propagated colored lighting. The arena's real backing light, collision and safety remain intact. There are no extra entities, particle packets, model copies, new shader requirements or runtime texture uploads. The existing SILK/MOTE textures are reused; the live showpiece retains its native pose/animation. This pass does not add an authored Giratina entrance pose or wing performance.

All 126 pane positions and exposed-face directions are checked against the authored arena socket manifest. The geometry is specifically the v10 layout relative to the preview's arena anchor; arbitrary arenas/seasonal bosses are not certified by this work.

The first native visual pass was too faint at the actual camera distance, despite passing technical checks. It was revised with broader textured ground traces, stronger pane/filament accents and the silhouette sheets. This note describes the final candidate, not that earlier pass. The earlier passing baseline remains private build evidence.

## Verification

Full Windows CI-equivalent gate: **1,433 core + 43 companion tests**, zero failures/errors/skips. Four new pure timing tests cover neutral boundaries, reveal ordering, finite/bounded/frame-continuous envelopes and rift growth/cleanup. A manifest regression verifies all 126 coordinates/faces. All **56 Python World Boss validation tests pass**. Red-before-green logs are retained.

Seven native cases passed: complete playback, explicit skip, movement interruption, TEST stop, pause-menu interruption, Minimal and Off. Natural playback kept the player's feet at 1024.5,128,1092.5 in normal non-spectator view while the camera moved. All four interruption cases had zero emitted ritual geometry both immediately after release and after later refreshes; the override counter did not reacquire ownership. Full controls and normal presentation returned after the scene.

Full samples emitted **294, 558 and 246 extra quads** during the score, then **0** after completion. Minimal emitted **86** in its sample, and Off **0** while the camera remained functional. Hard counters cap the entire additional layer at **640 Full / 160 Minimal quads** per render. Those limits and samples are geometry evidence, not measured GPU/network/client-FPS approval.

The final player artifacts and installed client hashes agree; verification.json records them. Only the optional companion's visual code changed in this pass; the existing server/common artifact and arena world were preserved during later client refreshes. The excluded capture probe gained bounded framebuffer recording and score/quad telemetry. No RCON credentials or economic stores are included here.

## Remaining production work

The ritual is still tied to an explicitly requested TEST camera preview. Live entrance dispatch, camera-disabled in-world presentation, late-viewer/reconnect behavior, subtitle/localization preference integration, reduced-motion choices, resource reload/focus cases, near-plane/low-render-distance checks and shader/target-client frame-time approval remain open. The earlier paired loopback clock result is not a WAN/30–50-viewer approval, and was not reclassified as one by this visual pass.

Recorded voices remain **0/9**. The animation is intentionally silent; no placeholder acting is presented as finished audio. Final sound design, showpiece pose/wing choreography, boss phases and victory/escape visual tracks remain separate work. Final artistic acceptance remains with the user. No live season or calibration was activated; daily launches remain disabled and no TEST event is left active.
