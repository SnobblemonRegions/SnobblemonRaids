# Detailed Sundering Sanctuary v04

**Historical geometry:** this study does not provide a closed playable perimeter. [Guarded v06](GUARDED-REVIEW-2026-11-30.md) corrects those fall paths and is the current playable review.

November 30, 2026. Built and reviewed in the owned disposable World Boss arena. No production deployment or commit. This continues the v03 authored architecture and preserves its gameplay layout and phase-light fixture coordinates.

![Native court and surrounding architecture](native/detailed-v04/court.png)

## Architecture

| Area | Detail pass |
| --- | --- |
| Fighting court | Quiet smooth-stone flagstone fields, weathered patches, restrained joints, a broken amethyst fracture and a differentiated outer frieze. All 54 permanent floor lights remain. The central court stays flat, full-block supported and clear for native battles. |
| Six ribs | Layered rock plinths, carved pilasters, recessed vertical reveals, gilded fittings, exterior buttresses and tapered broken inward crowns. |
| Cloister | Continuous curved arcades on stepped foundations, actual arch openings, deep window reveals, projecting cornices, flanking piers and warm inset lights. |
| Background | Six suspended rock-and-ruin fragments with broken stone silhouettes, permanent small lights and no decorative entities or falling-block materials. |
| Arrival | Refinished level causeway, capped parapets, chiseled masonry, detailed lamp posts, gate moldings and paired purple/gilded heraldic panels. The central reveal remains open. |
| Ward and observer areas | A framed single shrine, flush relay-route paving and marker accents, plus a patterned observer floor and rear light fittings. Existing glass sightlines and the tested standing positions remain. |

![Native arrival at dusk](native/detailed-v04/arrival-dusk.png)

![Native cloister window and arcades](native/detailed-v04/cloister.png)

## Delivered artifacts

- [Detailed v04 Sponge schematic](sundering-sanctuary-detailed-v04.schem), 249 x 88 x 249 blocks, including air.
- [Canonical v03-to-v04 delta](detailed-v04-commands.json), 13,467 bounded fills for 48,334 changed voxels. It is only for the exact preceding study, not arbitrary worlds.
- [Geometry/export validation](detailed-v04-validation.json) and [64 distributed baseline samples](detailed-v04-baseline.json).
- Offline source: `tools/worldboss_arena/finish_sanctuary.py`, with five new geometry regressions in `test_finish_sanctuary.py`. The toolkit remains a local prerequisite as documented in the tools README.

Final schematic SHA-256: `0b6e13fcfdbb4ac696d60caefc6c9cc5ce455d68e2472879bca060c2f195c735`. Gzip filename/time metadata is normalized so identical voxel exports have identical file hashes.

The native review used two backed-up checkpoints: the first detail pass, then a corrected arcade rasterization. Integer-degree samples at the rear-wall radius initially left disconnected strips; the final author rasterizes every wall voxel and adds continuous foundations. A regression checks the complete ground courses. The canonical exported delta targets v03 directly; it is not the two intermediate native command streams concatenated.

## Verification

- **Nine offline tests pass**, including continuous rear masonry, the supported R70 court with eight clear blocks above it, eight-block ward-route clearance, a broad level arrival path, all 25 observer stands and all 126 phase sockets/backings. Fifty disjoint study envelopes remain geometrically validated; this is not runtime attendance certification.
- Delta cuboids reconstruct the intended changed grid exactly, including air removals. Each command stays inside the declared export volume and the vanilla fill limit. The v03 source schematic is compared against the generated baseline before compilation.
- Native imports checked 64 baseline samples before writing, acknowledged each fill, and checked distributed final block samples. Actual configured-world backups include `level.dat`, nonempty file lists and passing ZIP CRC checks. They are world-only backups, not paired economic recovery sets.
- Native arena preflight reports **Arena basic geometry/arrival checks: ready**. Production calibration/season guards remain active.
- A physics-enabled client walked both 16-block ward legs, reaching the checkpoint and pylon at Y128. All 126 panes and 126 permanent backings were checked through native block reads. This run verifies walking/materials, not new ward-scoring or reward acceptance. An initial walk harness attempt began before the client consumed its teleport; the successful run waits for the client's own position acknowledgement.
- Nine untouched native framebuffer views cover day/dusk arrival, court, shrine, rib stonework, cloister, aerial composition and observer effects Off/Full. The first capture attempt contained an inventory menu and was rejected locally. Final captures use architecture capture mode, which closes menus before recording. Most detail views use a spectator architectural camera; `observer-full` is an actual Adventure observer position. The distant aerial view is an architecture overview and does not imply the boss is tracked from that distance.
- The temporary 600-second preparation setting was restored byte-for-byte after capture. The owned graphical client is left at the observer terrace with its main hand empty.

Native records: [import/preflight](native/detailed-v04/import-result.json), [route/material checks](native/detailed-v04/route-validation.json), [viewpoints](native/detailed-v04/review.json). No Java or mod resources were changed by this world-detailing stage; the mod CI and Radar hologram harness were not rerun for it.

## Remaining release acceptance

Final artistic acceptance, varied native battle-camera review of this revision, 30/50-player and observer capacity, target-client shader/frame-time approval, arena-specific recovery, production protection/anti-bypass checks, production coordinates/calibration/season and recorded voices remain separate gates. Existing phase colors were preserved; phase scoring/failure choreography was not re-certified by this geometry pass. No production activation, rewards or new encounter mechanics were added.
