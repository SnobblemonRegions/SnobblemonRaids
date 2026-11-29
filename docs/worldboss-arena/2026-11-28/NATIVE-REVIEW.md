# Sanctuary native rehearsal and first material study

Historical first-stage review. See the [November 29 authored architecture, active ward scoring and phase-lighting continuation](AUTHORED-PHASE-REVIEW-2026-11-29.md) for the current state. Statements below about unfinished ward scoring and lighting describe this earlier stage.

November 28, 2026. Private loopback TEST world only. No production deployment, release, new commit or push. Server/client mod artifacts were not changed during this arena rehearsal.

## Completed

- Backed up the owned private world after a flushed save, then imported the blockout at boss feet **(1024,128,1024)**. These are private test coordinates, not a chosen production location. Bounded vanilla fills reproduce the NumPy grid exactly; no WorldEdit installation, executable dungeon layout or datapack reload was needed.
- Initial import: **200,942 solid blocks**, **3,388 disjoint solid fills** and **256 bounded air clears**. Fill acknowledgements are retained in the private import journal. The initial import result and original command plan remain historical evidence; the current exported plan includes subsequent corrections.
- Installed the actual spawn, internal entrance, ward pylon, cache, checkpoint and observer markers. Native preflight reports **Arena basic geometry/arrival checks: ready**. Live start remains blocked by missing production calibration/season, as expected. No live launch guard was bypassed.
- Five physics-enabled headless accounts, each with one level-100 Glaceon, entered five actual native battles. All five submitted moves. The retained active snapshot records **38,237 / 40,000 HP**, four contributing accounts and five concurrent duels. This proves shared damage occurred; it does not claim every submitted move landed. TEST economics and outcome listeners were disabled.
- Stopping the encounter acknowledged teardown of all five native battles. One client then walked cache → checkpoint → pylon using normal forward movement and native physics. Both 16-block legs completed at floor Y128. This is route/collision evidence, **not a completed active ward delivery, scoring or channel test**.
- Added a first material study: one rib with differentiated stone/fluting/collars, an eastern shrine with a diamond seal, and integrated vanilla floor lighting. The v02 finish-study schematic preserves the clear court and proposed duel envelopes. This remains preliminary architectural work; the full monastery, finished buttress silhouettes, fractured scenery and phase-driven lighting are not complete.

## Corrections found through the rehearsal

1. **Observer arrival radius:** the initial -96-block center contradicted the native R+2..R+12 arrival band. Moved the marker to (-83,5,0) and narrowed its platform. Twenty-five study stands now pass floor/body-clearance/audience checks. This does not certify 25 simultaneous observer warps.
2. **Arrival reveal:** the native boss was absent from the 112-block foyer capture. Moved the foyer to 92 blocks and the gate inward. The final native screenshot shows Giratina before the player enters the participation sphere. Audience-only Veil/HUD metadata is absent at this external foyer by design; no fake metadata was injected to manufacture a pass.
3. **Balcony occlusion:** the original two-block stone railing obscured the boss. A solid lower barrier plus transparent glass upper barrier restores the view while retaining collision. A regression failed before the change and now passes.
4. **Ward visual hierarchy:** replaced the first study's bright vertical strips with a single diamond motif. This is a static architectural seal, not a new ward mechanic or the rejected rotating ground dial.

The first bot launch failed because its local adapter file had not yet been prepared; it was fixed and syntax-checked before the successful trial. The first capture harness also incorrectly demanded Veil metadata outside the audience. That assertion was corrected only for the external foyer; in-audience captures still require the probe metadata. The failed setup logs and earlier captures remain retained locally.

## Retained evidence

- [Five-player checks](native/player-checks.json), [active combat snapshot](native/combat-status.txt), [final preflight](native/preflight.txt).
- [Five native duels, observer overview](native/sanctuary-five-duels.png).
- [Arrival before correction](native/sanctuary-arrival-before.png), [arrival after correction](native/sanctuary-arrival-v3.png).
- [Observer railing before correction](native/sanctuary-observer-before.png), [corrected observer view](native/sanctuary-observer-v3.png).
- [Ward shrine with effects Off](native/sanctuary-ward-shrine-off-v3.png), [Full](native/sanctuary-ward-shrine-full-v3.png), [rib study](native/sanctuary-rib-study-v3.png), [court](native/sanctuary-court-after-v3.png).
- [Finish-study schematic](sundering-sanctuary-finish-study-v02.schem), [current base schematic](sundering-sanctuary-v01.schem), [current measured plan](measured-plan.png).

Four local Python regressions pass, including observer arrival band, 25 stand positions, transparent upper rail and exact cuboid reconstruction. Full-grid reconstruction is checked separately by the import compiler. Scripts are under workspace `tools/worldboss_arena/`; the unmodified user-supplied tool subset stays local, with its provenance retained. The final geometry/movement results do not replace the existing mod CI or production gates. No Java/mod resource changes were made, so the mod CI and shader harness were not rerun for this world-only rehearsal.

## Still open

Complete native ward focus/relay/channel scoring during active windows; actual player battle-camera presentation; varied full parties; native 30/50-player admission and load; 25-observer admission; protections beyond enrollment; return/recovery/backup rehearsal on this arena; final finished architecture; phase-specific effects; shader and target-client performance acceptance. The private runtime remains the cached Loader 0.19.5 environment rather than a certification of the source-pinned 0.19.3 stack.

The private review client is left in the sanctuary with a reward-free preparation scene. It may naturally expire after its countdown. Verify recorded ownership before further process control. No empty-population TEST scene should be mistaken for an active scheduled production event.
