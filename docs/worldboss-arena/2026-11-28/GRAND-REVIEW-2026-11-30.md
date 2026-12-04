# Grand Sundering Sanctuary v05

**Historical geometry:** use [guarded v06](GUARDED-REVIEW-2026-11-30.md) for the current playable review. V05 inherited missing court guardrails and an open bridge end; those fall paths are corrected in v06.

November 30, 2026. Built in the owned private test world following the request for more detail and grandeur. Continues [detailed v04](DETAILED-REVIEW-2026-11-30.md). No production deployment or commit.

The skyline now reads as a ruined sanctuary complex rather than isolated pillars. A cathedral facade rises behind Giratina, secondary towers add depth, and the arrival passes through a much taller pointed gateway. The battle court and objective route retain their existing footprint.

![Native cathedral, rose window and layered skyline](native/grand-v05/cathedral.png)

## Added architecture

| Element | Result |
| --- | --- |
| Rear cathedral | Deep structural facade, four lower lancets, an illuminated rose window with real glass/recess/backing depth, stepped gable, projecting moldings and carved piers. |
| Twin rear spires | Gold-tipped cores rise 65 blocks above boss feet, with finials at 66. Layered cornices, narrow windows and corner pilasters give them depth. All geometry remains inside the existing export bounds. |
| Entrance | Two 56-block tower cores, a deep pointed archivolt, secondary inner piers, stepped cap molding and a gilded winged crest. The level causeway and headroom remain clear. |
| Outer skyline | Four additional bell towers and longer curved crowns on the six existing ribs. The sky remains open above the central court. |
| Fine finish | Stair/slab window reveals, differentiated masonry planes, small actual-gold fittings, projecting bridge corbels and flush border marquetry. All 54 permanent court lights remain. |

![Native wider gateway view](native/grand-v05/grand-gate-wide.png)

![Native court with Giratina and the rear cathedral](native/grand-v05/court.png)

## Artifacts and verification

- [Grand v05 schematic](sundering-sanctuary-grand-v05.schem): same 249 x 88 x 249 export volume, including air. SHA-256 `2d7e9594b4893da3401b15f16b416ff20da0a62bba3cbeee982c74a3736fff2d`.
- [Canonical delta against exact v04](grand-v05-commands.json): 6,083 bounded fills, 62,081 changed voxels, including removals of the old low entrance roof. [Validation](grand-v05-validation.json) and [baseline samples](grand-v05-baseline.json).
- Reproducible offline source: `tools/worldboss_arena/grand_sanctuary.py`. Running the source from the retained core checkout reproduced the same schematic hash. It verifies the exact preceding v04 schematic and reconstructs the complete delta before writing the command plan.
- **13 geometry tests pass.** The four new regressions cover the grand shell's gameplay/fixture contract, tall spire endpoints, clear entrance width/headroom and the rose window's recess/backing. Earlier court, relay, observer and masonry tests remain green.
- Native import used a verified nonempty configured-world backup with ZIP CRC checks, 64 baseline samples, acknowledged fills and distributed post-import samples. [Native preflight](native/grand-v05/import-result.json) still reports **Arena basic geometry/arrival checks: ready**.
- Both 16-block ward legs passed with a physics-enabled client at floor Y128. Native reads verified all 126 phase panes and 126 permanent backings. [Route/material report](native/grand-v05/route-validation.json). An initial route harness parser incorrectly read a digit from the temporary username as a coordinate; the successful run parses only the bracketed native position array. No game geometry or movement rule was changed to resolve it.
- [Thirteen raw native views](native/grand-v05/review.json) include day/dusk arrival, cathedral, gateway, court, stonework, shrine, cloister, observers and two architectural overviews. Most are spectator composition views; the normal observer view uses Adventure mode. The high overhead and distant gateway views are outside the audience sphere and do not claim boss/VFX tracking at those positions. The diagonal aerial is limited by the existing render distance; no view-distance increase was made for these images.
- The temporary preparation duration was restored after review. The owned client is left on the observer terrace with an empty main hand. No Radar hologram harness was launched.

## Release boundary

This is an architectural finishing pass, not a new ruleset. No Java/mod resources, economy, rewards, enrollment radius or marker positions were changed. The full mod CI was not rerun for this world-only change. Phase sockets are preserved and their materials verified; ward scoring and full phase choreography were not re-certified here.

Final visual acceptance, varied battle-camera checks for this revision, 30/50-player and observer capacity, target shader/frame-time measurements, arena recovery/protections, production location/calibration/season and recorded voices remain release gates. The schematic and delta are review artifacts, not an arbitrary-world or production paste command.
