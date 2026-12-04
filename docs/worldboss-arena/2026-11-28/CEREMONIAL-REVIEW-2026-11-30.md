# Ceremonial sanctuary v08

This continuation responds to the five supplied November 30, 18:54 screenshots after completing the dedicated void realm work. It is a private rehearsal revision, not a production deployment or final artistic sign-off.

## Findings and changes

The overhead view exposed large repeated paving patches, arbitrary material boundaries and exposed floor lights. v08 replaces that composition with six lancet inlays, paired vault curves, a central stone rose and a north/south processional axis. Double stone contours and recessed, tinted light diamonds give it a consistent masonry vocabulary. All paving remains flush, with no raised dial, trenches or collision changes inside the fighting court.

The close cathedral view showed an older cloister bay in front of its lower windows. Rather than cutting an arbitrary hole in the finished façade, the generator now omits that specific -100-degree bay and its detailing at their source. The cathedral's four lower lancets and rose-window composition remain intact; the two nearby ribs and their authoritative phase fixtures stay in place.

The outside views exposed abrupt ends to the rear arcades. Four terminal piers now provide foundations, corner pilasters, inset violet panels, stepped caps and lantern finials. Open ruin intervals remain part of the design; the playable perimeter remains physically enclosed by the independently tested balustrades.

## Reproducibility

Final export: `sundering-sanctuary-ceremonial-v08.schem`, Sponge v3, 249 × 88 × 249. Boss standing point: `(124,17,124)` relative to its minimum corner.

SHA-256: `992b9aab1309bc58c154b7a865f158892be6e2e7e64570c252541314045ad4a9`.

The canonical `ceremonial-v08-commands.json` targets the exact archived v07 grid. Its 2,954 bounded fills reconstruct 16,360 changed voxels, including removals. The private rig first received a 2,161-fill study, then a separately baseline-checked 615-fill refinement. Those intermediate plans are not interchangeable with the canonical v07-to-v08 plan. World-only backups were CRC-checked before each geometry application; the earlier server restart also has a cold world/config/core recovery backup.

## Verification

- 25 offline geometry tests passed in both the authoring workspace and retained repository copy, including the new cathedral sightline and floor-light regressions.
- Native arena geometry/arrival preflight: ready.
- Native material checks: all 126 phase panes and 126 permanent backings retained.
- One physics client walked both 16-block ward legs at floor Y128.
- All 16 native sprint/jump attempts remained inside the court, bridge, landing and observer guards. This does not certify flight, riding, teleport or terrain-modification bypasses.
- The private server restart initially omitted the previously used Distortion Veil JVM flag. This was corrected before the final capture set. Captures showing the older fallback dome are rejected evidence for the final presentation.
- Final native capture set and machine-readable checks are retained in `native/ceremonial-v08/`. The dedicated realm and its fall-recovery checks are described in `VOID-REALM-2026-11-30.md`.

Production import coordinates, live activation, final artistic approval and the existing 30/50-player release/performance gates remain separate. No live server was changed, and no commit or push was made in this continuation.
