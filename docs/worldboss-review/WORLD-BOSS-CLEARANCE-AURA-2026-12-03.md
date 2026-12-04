# World Boss camera clearance, aura and wing readability — 2026-12-03

Follow-up to V4, V7 and V8 of the [visual audit](WORLD-BOSS-VISUAL-AUDIT-2026-12-03.md). Implemented in the optional client companion and checked in the owned localhost rehearsal. No core server artifact replacement, version bump, commit, live launch, reward/history change or production deployment.

## Camera clearance

The directed camera now checks an envelope enclosing the pinned Minecraft near plane, with a conservative minimum quarter-block margin, across the segment from the last accepted pose to the proposed pose. Collision shapes are tested as their actual constituent boxes, so a diagonal segment does not reject every obstacle in its broad bounding box. A loaded-chunk check precedes collision reads; unsupported projection envelopes and movement discontinuities over eight blocks return control to the native camera. The guard does not alter blocks or camera collision rules.

In the native obstruction check, a temporary stone wall stopped the shot while the proposed camera center was still in an **air block**. Its X coordinate was about 1029.759, against a wall beginning at X=1030; the 0.25-block envelope caught the contact. The old center-only check would accept that air block. The actor continued its scene after camera release. Removing the wall allowed the full normal route to complete. All 20 fixture blocks were verified as air before placement and after restoration; raw commands and fixture receipts are retained.

The envelope is intentionally conservative and can reject tight shots that a corner-only test would allow. It tests block collision geometry, not every visible non-colliding surface or entity. Standard camera settings were checked; exotic projections, partial-block native fixtures, unloaded-chunk transitions and very low-FPS discontinuities remain acceptance cases.

## Aura continuity

Wing damping now receives the identity of the authored pose cue. Entering or leaving an authored pose, replacing a cue, or losing a compatible model resets the filter to the actual captured anchors. Continuous movement still uses the existing time-based damping. A camera-only obstruction does not end actor choreography or reset its pose unnecessarily.

At full spread, staff skip restored the native actor pose and advanced the motion-reset count by one. The cue identity became empty and the reset count stayed unchanged in a later sample, demonstrating that ordinary damping was not reset every frame. Pure tests assert that the first anchor update after an exit or cue replacement equals the new pose exactly. Later native samples have nonzero normal damping error as the native wings continue moving; those samples are not represented as zero-error first-frame measurements.

## Wing readability

During the compatible owned Giratina's authored scene, the two wing roots receive a block-light floor of at most **7 out of 15**. Existing brighter light and the original sky-light coordinate are preserved. The floor eases through Minecraft's native light levels at the authored entrance/exit; it does not replace the material, colors, textures, shaders or directional shading. No additional draw calls are added. OFF detail, unsupported skeletons, ordinary entities, UI portraits and frames outside the authored scene return their native packed light.

The native render hook applied the floor while the scene was active and stopped changing light after skip. The visual comparison shows a restrained lift in dark wings and red wing projections; it is not a new luminous/full-bright skin. Separate rehearsal captures are shown, not a pixel-exact synchronized A/B. Final artistic approval and coordination of medium framing with the early head-lift beat remain open.

![Wing lighting comparison](clearance-aura-2026-12-03/lighting-comparison.png)

## Verification

**1,546 JUnit tests passed** (1,452 core + 94 companion), zero failures/errors/skips. The new tests cover near-plane margin, thin-shape tunneling, a diagonal broad-phase false positive, invalid geometry, pose-epoch discontinuities and light-map preservation/scene endpoints. The complete Windows CI-equivalent gate and artifact/bytecode validators passed on the final source tree. Pinned methods, light-map packing and the actual entity shader's integer light lookup were inspected; this implementation does not assume fractional light-map filtering.

Native checks passed for the temporary obstruction, normal 14-second route, full-spread skip and scoped lighting. The final private recording contains **184 frames**; the preview takes every other frame at a nominal 10 FPS. Native notifications were retained during recording. Exact installed artifact hashes, diagnostics and test output paths are in [verification.json](clearance-aura-2026-12-03/verification.json).

![Hard-skip preview](clearance-aura-2026-12-03/hard-skip-preview.webp)

![Native checks](clearance-aura-2026-12-03/contact-sheet.png)

## Release limits

These changes address the identified clearance and pose-continuity risks for the tested route and improve scene readability. They are not approval of all geometry, models, shader packs, GPU budgets or 30–50-player operation. World Boss BattleGUI transition overlap, final art/framing approval, phase/defeat acting and recorded voice remain work. Cold-login approval remains excluded as requested.

The disposable event was stopped and the temporary wall fully restored. Previous test-client artifacts and all raw evidence remain in the rehearsal folders.


Follow-up: [Actor framing and actual battle handoff validation](WORLD-BOSS-FRAMING-HANDOFF-2026-12-04.md).
