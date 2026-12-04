# Sculpted sanctuary balustrades v07

November 30, 2026. Current private playable review, replacing the plain glass presentation of guarded v06. No commit or production deployment.

![Native masonry landing and sculpted perimeter](native/balustrades-v07/landing-exterior.png)

## Architectural treatment

The court, bridge and landing use a full blackstone plinth, narrow violet inset panels, an opaque stone cornice, carved piers and lantern/gilded fittings. The cornice projects outward on stone stair moldings; buttress corbels support the piers from outside. There are no new inward steps for a player to climb. This replaces the two-row clear glass sheet with a primarily masonry balustrade.

The observer frontage becomes a framed loggia: carved posts, shouldered stone tracery, taller clear sight windows and a raised cornice. Its principal centre window stays clear of posts and arch shoulders. Glass remains where an observer needs to see the fight; it is not the court/landing wall's main surface.

![Native violet insets, masonry cornice and piers](native/balustrades-v07/court-guard.png)

## Safety and verification

- **21 geometry tests pass.** All 735 boundary columns retain three full collision blocks. The accepted palette contains full blocks only; the projecting stairs/slabs are outside that structural core. Floor-level diagonal reachability remains contained. Court clearance, the level ward route, markers, stand positions and all phase fixtures remain intact.
- The first native edge run caught a real integration error: court-level ornament at the west edge replaced eight blocks in the raised observer walking floor with caps/lanterns. A new regression failed on the complete terrace floor plane. The final build restores that plane exactly from v06 before final validation; the regression and native rerun both pass. The fix did not loosen the movement threshold.
- **All 16 native sprint/jump edge attempts pass** on the final styled geometry: cardinal and diagonal court edges, bridge sides, landing end/corner, and four observer sides. The same forward+sprint+repeated-jump controls, server-position checks and minimum physics-Y assertions used for v06 remain. [Edge report](native/balustrades-v07/edge-validation.json).
- Both native ward legs pass again at Y128. Native reads verify all 126 phase panes and 126 permanent backings. [Route/material report](native/balustrades-v07/route-validation.json). Ward scoring/rewards were not retested by this geometry pass.
- Fourteen raw framebuffer views show the new edge, landing, architecture and observer view. [Viewpoints](native/balustrades-v07/review.json). Most closeups are spectator composition views; the final observer view is Adventure mode. The original preparation configuration was restored afterward.
- The checked world backup, baseline samples, acknowledged fills and native preflight remain recorded. Native application used an initial style checkpoint and then the eight-block observer-floor correction. [Initial import](native/balustrades-v07/first-import-result.json), [correction/preflight](native/balustrades-v07/import-result.json). These are private world operations, not production activation.

## Retained build

[v07 schematic](sundering-sanctuary-balustrades-v07.schem), [canonical v06-to-v07 delta](balustrades-v07-commands.json), [baseline samples](balustrades-v07-baseline.json), [export validation](balustrades-v07-validation.json). The final canonical delta changes 2,904 voxels in 1,526 bounded fills and reconstructs exactly. SHA-256: `a813b6f884d4c1846b584df3f5d9f07482680b2c7f2a6712cfa75de4aa7858c3`; the retained core generator reproduced this hash.

Source: `tools/worldboss_arena/ornate_balustrades.py` and `test_ornate_balustrades.py`. The v06 validator now accepts an explicit full-block palette for the styled shell; its default historical v06 behavior is unchanged. The complete court/ward/observer geometry is revalidated after styling.

This is still normal-movement containment evidence, not flying/riding, teleport, terrain-edit or unusual-knockback acceptance. No server-side void-return system or gameplay rules were added. Full attendance, shader/frame-time, recovery/protection and production gates remain separate. No Java/mod resources changed, so the mod CI and Radar hologram harness were not rerun.
