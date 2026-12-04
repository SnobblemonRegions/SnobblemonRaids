# Processional sanctuary v10

This pass finishes the arrival approach as part of the sanctuary's architecture. Framed stone paving, three inset diamonds and a broken violet centre thread lead toward the arena. Six outward light piers give the approach and outer landing a stronger silhouette without placing obstacles on the route. The gate gains layered stone mouldings and a small backed amber/violet rift window in place of the earlier blocky gold crest and wing slivers.

The initial native gate view showed its new window mostly hidden behind the projecting arch moulding. The final window assembly is brought forward: backing at local Z96, glazing at Z97 and its front frame at Z98. A continuous gabled stone pediment embeds it in the gate's roofline. A visibility regression checks the main upper glazing from the level approach. The deep lower sill naturally masks part of the bottom pane from below; this does not claim every part of the glass is visible from every position.

## Artifacts

- Export: `sundering-sanctuary-processional-v10.schem`, Sponge v3, 249 × 88 × 249.
- Boss standing point: `(124,17,124)` relative to the schematic minimum corner.
- SHA-256: `06c533e5caf663b3ce0681d6a321d8358c71621bc5e71b9fd82a0fcbe23d162d`.
- Canonical delta: 451 bounded fills, reconstructing 2,036 changed voxels against exact vaulted v09, including removals.
- The private rig received a 372-fill study, a separately baseline-checked 57-fill window correction and a 109-fill pediment refinement. Those intermediate plans are not interchangeable with the canonical v09-to-v10 plan.

## Verification

- 40 geometry tests passed. They cover support and eight-block approach clearance, guard containment, unchanged gate tower cores and observer structure, all 35 foyer fall-return candidates, and the gate window's backing, frame, pediment and primary sightline.
- Native arrival/geometry preflight: ready. A checked world-only backup preceded each geometry application; these archives are not a complete economic recovery set.
- One native Adventure physics client walked from the outer landing at local Z116 to the entrance at Z68, then back: two 48-block legs, ending at floor Y128.
- All 16 native sprint/jump attempts remained inside the court, bridge, landing and observer boundaries after the outward piers were installed.
- 170 final native checks passed for landing support/headroom, window layers, pediment and outward pier materials. The walks and edge tests preceded only the final high gate-window/pediment refinements; their floor/guard geometry is unchanged by those refinements.
- Final entrance views are raw framebuffer captures with dimension, camera position and angles matched twice before retention. Evidence is in `native/processional-v10/`.

All geometry is static. This pass adds no server tick logic, entities or particles, and does not configure production warps or activate scheduled events. Only the owned disposable loopback realm was modified. Production deployment, artistic approval and existing release/performance gates remain open. No commit or push was made.
