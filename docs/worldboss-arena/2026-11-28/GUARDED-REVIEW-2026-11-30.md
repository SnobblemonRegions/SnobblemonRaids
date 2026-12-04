# Guarded sanctuary v06: fall-protection correction

The current styled review is [balustrades v07](BALUSTRADES-REVIEW-2026-11-30.md), which preserves this containment contract and replaces the plain court/landing glass sheets with sculpted masonry and violet insets.

November 30, 2026. Guarded base geometry, superseding v05. Installed only in the owned private test world. No commit or production deployment.

The earlier architecture passed support and battle-clearance checks but did not contain players. The v03 rib-replacement mask cleared blocks above the floor between radii 74 and 103, removing most of the original court parapet. Later architecture inherited that gap. The arrival bridge also had an open outer end. Basic arrival preflight was not a perimeter-safety certificate.

## Correction

- Continuous guards cover all **735 boundary columns** of the court, bridge and widened arrival landing. A full blackstone base and two full glass blocks give three blocks of height, with carved stone uprights. These use ordinary visible collision blocks, not invisible barriers.
- The bridge's outer end is closed. Its supported turnaround landing is wider, with the old internal bridge rails/posts removed from that landing and the guard wrapping the transitions and corners.
- The observer terrace receives the same three-block guard height above its raised floor, preserving glass at eye level and the 25 tested stand positions.
- The court's R70 clearance, five-block ward route, markers, enrollment radius, 54 permanent lights and 126 phase panes/backings remain unchanged. The cathedral and gateway architecture are retained.

![Native closed arrival landing](native/guarded-v06/landing-exterior.png)

![Native court guard](native/guarded-v06/court-guard.png)

## Evidence

The initial regression was run against unmodified v05 and failed on the missing north court guard, unsupported/open arrival end and missing extra observer row. The correction then passed **17 geometry tests**. Every boundary column is checked for support and three full collision blocks; an eight-neighbor floor-level flood also confirms no walk path escapes the enclosure. This graph check is not used as a substitute for native jumping physics.

An Adventure-mode, physics-enabled native client then made **16 two-second forward+sprint+repeated-jump attempts** against cardinal/diagonal court edges, bridge sides, the landing end/corner and all four observer sides. All remained inside; sampled minimum physics Y never dropped below the starting floor. Native server positions were checked after each attempt. [Edge results](native/guarded-v06/edge-validation.json).

Both native 16-block ward walks passed again at Y128, and native block reads verified all 126 phase panes plus 126 permanent backings. [Route/material results](native/guarded-v06/route-validation.json). Native arena preflight still reports geometry/arrival readiness; production calibration/season guards remain active.

The backed-up import checked 64 baseline samples, acknowledged 558 bounded fills and checked distributed final block samples. [Import/preflight record](native/guarded-v06/import-result.json). Fourteen untouched native views retain the guardrails, landing, architecture and observer sightline. [Viewpoints](native/guarded-v06/review.json). The temporary preparation setting was restored after review; the owned client is left on the observer terrace.

## Artifacts and scope

[Guarded v06 schematic](sundering-sanctuary-guarded-v06.schem), [v05-to-v06 delta](guarded-v06-commands.json), [baseline samples](guarded-v06-baseline.json), [export validation](guarded-v06-validation.json). The delta changes 2,675 voxels and reconstructs exactly, including removals. SHA-256: `8e3542bd908a070636156469f910277359162f559f30d142255ee854652775d3`. The retained core generator reproduced the same hash.

Source: `tools/worldboss_arena/fall_safe_sanctuary.py` and `test_fall_safe_sanctuary.py`. This guard pass must run after architecture. Earlier v03-v05 schematics are historical studies and must not be selected as the current playable release geometry. The export still contains air and is not an arbitrary-world paste command.

The native evidence covers normal player movement, not flying/riding, teleportation, deliberate terrain modification, unusual knockback or a server-side void-return system. Those bypass/operating protections remain release checks. No new teleport, battle, reward or runtime Java logic was introduced. The full mod CI was not rerun for this world-only correction; no Radar hologram harness was launched.
