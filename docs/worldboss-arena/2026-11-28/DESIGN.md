# The Sundering Sanctuary

Arena concept and build specification v01 — November 28, 2026.

The player should feel that the community has arrived at an ancient sanctuary which is barely containing Giratina. Its architecture explains the fight: six broken ribs hold the skyline, the Veil defines participation, one ward station gives the group a clear rallying point, and the sanctuary visibly regains its warmth when the group wins.

This is a design package and an exported geometry study. No production world, server configuration, encounter rules or resource pack was changed. The concept sheet shows the intended finished architecture and authored effects. The schematic is an early volume/clearance blockout; it does **not** contain that finished decoration, Giratina, phase effects or functioning markers. The measured plan and manifest govern dimensions; the generated concept's miniature plan and scale bar are illustrative.

![Architectural concept and phase study](sundering-sanctuary-concept-v01.png)

## What the player gets

- **An immediate reveal.** Arrival faces the boss through a broad, framed causeway. Giratina is the first focal point; the six ribs and broken monastery support its silhouette. The spawn stays outside automatic enrollment, allowing time to look, prepare a party and read the event status before stepping into the Veil.
- **Confidence about where to stand.** A continuous pale court, restrained dark floor joints and a visibly different boundary apron distinguish fighting, support and observation. No deep cracks, unstable slabs, compulsory parkour or lethal edge route. The apparent catastrophe happens around a dependable floor.
- **A community-scale battle.** Trainers spread across the court and face inward toward the shared showpiece. Fifty candidate private-duel envelopes fit geometrically. These are an invisible planning overlay, not fifty fenced cubicles or a huge mandatory seating grid.
- **A readable contribution besides damage.** A five-block-wide eastern relay strip contains cache, checkpoint and pylon on one level. A single inset ward altar is the destination. Six decorative ribs do not imply six interactable ward objectives. Existing battle turns still charge the ward, so players already in a duel are not expected to abandon it.
- **A change they can feel.** Gold sanctuary lighting, violet distortion and sparse crimson fracture accents have distinct roles. Phase changes alter the skyline and light rhythm, while the floor, routes, hitboxes and safe exits remain stable.
- **A victory worth staying for.** The boss's existing return vow plays against a slowing violet current. Warm light returns outward through the sanctuary. A quiet group-photo moment follows, with the boss's name/awakening and existing reward UI providing the memory. No reward chest race, new loot roll or capture promise is introduced.

## Spatial plan

All positions below are **proposed offsets from the boss's standing position**, with +X east, +Z south and +Y up. They are not applied configuration. Dimension and real world anchor remain unselected.

| Element | Proposed geometry | Reason |
|---|---|---|
| Continuous fighting court | Radius 70, flat full-block surface at feet Y0 | Native duel support and unobstructed camera clearance |
| Enrollment sphere | Radius 74, center at boss standing position | Contains the court and eastern support route; remains a true 3D sphere |
| Supported apron | Radius 78, perimeter protection outside participation | Margin around the court; a wall must not coincide with the Veil |
| Shared boss composition | Center (0,0,0); inner 12-block visual clearing | Open silhouette; no raised collision dais in private-duel space |
| Candidate duel rings | Radii 22/40/62, with 8/16/26 candidate trainers | Fifty nonoverlapping native-style envelopes with inward 6-block targets |
| Ward route | Cache (70,0,-16), checkpoint (70,0,0), pylon (70,0,16) | Two straight level 16-block legs, separated from candidate duel envelopes |
| Arrival foyer | (0,0,92), south approach, 13-block supported bridge | Shortened after the 112-block native view lost the tracked boss; optional ordinary server warp outside enrollment |
| World Boss entrance marker | (0,0,68), inside the sphere | Existing `/cr worldboss warp` contract requires an internal safe entrance |
| Observer balcony | Center (-83,5,0), platform 13 × 35 | Corrected for the native R+2..R+12 arrival band; usable stands remain within the R+16 audience volume |
| Six outer ribs | Bases near radius 88; heights 42–58 | Framing on the rear/sides, leaving the southern reveal open |
| Export volume | 249 × 88 × 249 | Includes approach, balcony and architecture; not a chunk-ticket or live-player budget |

![Measured layout](measured-plan.png)

The observation platform is intentionally separate, served by the existing observer route. Native preflight review corrected the initial -96-block center: an observer marker must lie outside R+2 but within R+12, and the audience volume ends at R+16. The revised center is (-83,5,0); 25 proposed stand positions have support, body clearance and audience membership checked. It is not a walkable participant shortcut or a new enrollment platform. Add an accessible permanent walkway only after proving that external travel cannot bypass observer/admission rules. Party management, return instructions and clear participant/observer choices belong at arrival; no new healing or economy station is assumed.

The current World Boss preflight explicitly requires a safe entrance **inside** the bubble (`WorldBossService`, entrance preflight). Therefore the proposed external foyer is a separate ordinary warp/arrival experience which still needs configuration; it cannot simply replace the existing World Boss entrance marker. Keep the internal marker at (0,0,68) and its admission/return guarantees intact. The external bridge, ribs and balcony also need protection beyond the enrollment sphere; that coverage is not assumed from the spherical participation boundary.

The pale court is a texture hierarchy, not a blank white disc: mostly weathered stone/andesite, smaller quiet tuff/stone-brick repairs, dark stepped perimeter masonry, and narrow broken amethyst inlays. Hand-authored relief concentrates at the gate, rib bases, external cloister walls and terrace. Floor detailing remains flush. The prior rotating gear/dial is not reused; moving ground traces come from the authored VFX layer.

## Phase choreography tied to actual mechanics

The current implementation has two **45-second**, nonoverlapping ward windows crossed at **70%** and **35%** HP. Entrance scripts last 14 seconds; first-victory dialogue lasts 11 seconds, later victory dialogue 10, escape dialogue 8. These facts come from `WorldBossWards`, `WorldBossRelay` and `WorldBossSceneScript`; the arena does not create a new boss ruleset.

| State / trigger | Environmental presentation proposal | Player information / constraint |
|---|---|---|
| Idle / preparation | Gold lamps mark the causeway. Outer seams breathe very slowly; the court remains lit with effects Off. | Safe arrival, party preparation, visible enrollment threshold. No premature battle claim. |
| Entrance, existing 14-second scene | Low resonance; violet travels upward through the ribs in sequence, then into the Veil. Existing Giratina/wing wisps provide the reveal. | Keep free look and movement; subtitles carry the same dialogue. No forced camera or new combat pause. |
| Opening combat, above 70% | Thin violet floor traces and restrained wing current; skyline stays calm. | Boss, party and move UI remain the highest contrast elements. |
| First ward actually opens | One clear cue; eastern cache/checkpoint/pylon acquire a directional violet pulse. Two rear ribs carry the same pattern. | Show serial, remaining time and objective. Battle turns still count; fresh admission follows existing ward rules. |
| Ward reaches its goal | Progress motif becomes steady, without falsely declaring the window closed. | Current code finalizes success/failure at the window deadline. |
| Ward closes: success / failure | Success: short gold return pulse. Failure: contained crimson fracture accent and lower sound. Route cue turns off in either case. | Do not invent a damage multiplier, HP barrier, lost reward or floor hazard. |
| At/below 35%, second ward when eligible | Stronger violet sky flow, small crimson rib tips, fuller mantle accents; the same eastern support route is reused. | Health-based atmosphere and ward-window serial are separate. If one hit crosses both thresholds, never display two simultaneous ward objectives. |
| Final push after second window | Faster but bounded currents at the edge; central floor stays readable. | No permanent screen flash, strobe, fog wall or obligatory overworld dodge while players are in battle UI. |
| Victory, existing 10–11-second scene | Keep the returning-boss vow intact. Violet recedes toward the gate; gold returns through the architecture. Allow a warm, quiet aftermath. | The persistent outcome determines reward messaging. No duplicate reward presentation on reconnect. |
| Escape / timeout, existing 8-second scene | Gold dims, current withdraws, ribs retain a few dark crimson scars. | End clearly; preserve safe movement and return. Avoid showing the victory lighting. |
| Hold / regroup / recovery | Suppress escalation, keep baseline lighting, show the actual held/regroup state. | Reconstruct current visuals from saved state; do not replay the entrance globally. |

Phase-specific architectural illumination, success/failure pulses, sky currents and aftermath are **new presentation work**, not capabilities supplied by this schematic. Bind them to authoritative event identity, phase, ward serial/result and existing scene receipts. Do not infer a successful ward from HP alone, run a parallel countdown, or attach economic effects to a particle animation. On late join, derive the current look directly; on stop/disconnect/season replacement release only owned effects. A threshold animation can be skipped during recovery; the correct stable state cannot.

## Buildable visual language

| Layer | Minecraft construction | Finishing direction |
|---|---|---|
| Sanctuary masonry | Deepslate tiles, polished blackstone bricks, cracked/mixed stone, stairs and slabs | Thick bases, staggered joints, eroded caps; no unsupported single-block spaghetti arches |
| Rib silhouette | Stepped 5–7-block-thick buttresses, partial broken heads, offset gold collars | Read as ruined structural supports, not six identical straight pillars |
| Quiet court | Full stone/andesite/tuff-family blocks with restrained dark joints | Large readable surfaces; keep the active surface and 8 blocks above it free of clutter |
| Gold identity | Gilded blackstone, small gold-block brackets, warm lamps | Focus gold at gate, rib collars, ward altar and victory route; avoid gold carpeting |
| Distortion | Amethyst/crying-obsidian accents outside clear lanes; existing Veil and mantle | Recessed-looking **flush** seams plus thin particle-drawn traces; no actual floor holes |
| Distant fracture | Static solid-block floating rock and broken monastery fragments outside traversal | Composed background silhouettes, not hundreds of animated display-entity rocks |
| Safety / lighting | Full-supported protected walkways, solid perimeter barriers and integrated froglights/lamps | Must remain legible without shaders, custom sky, particles or a pack |

The concept's dusk sky and bloom express mood; they are not a promise of vanilla colored light. Colored materials, emissive-looking textures and authored particles can communicate violet energy without a shader. Actual light sources provide ordinary Minecraft illumination. Do not alter global server weather/time for a local encounter. Select the dimension/sky approach after the production stack is confirmed. A dedicated arena dimension is an option, not a dependency silently added by this design.

The boss model remains the existing shared showpiece. Build the composition around its measured pose/render bounds and supported form. Do not replace it with a decorative boss statue, add duplicate models, or assume that invisible private opponents automatically retarget the native battle camera/attack origins to the showpiece. Verify sightlines from real native battle cameras, especially the outer ring and large player Pokémon.

## Using the supplied worldgen tool

Inspected `D:/Downloads/ascension-worldgen-tools.zip`. Its README identifies Ascension tools from commit `2f4f0f0`; it contains a NumPy block grid, Sponge v3 schematic writer, NBT reader, approximate voxel previews and a separate authored-dungeon mechanics DSL. Some deployment/test drivers contain machine-specific paths. None of those drivers was executed.

Used an **unmodified local subset** (`kit.py`, `nbt.py`, `preview.py`, `render3d.py`) to generate [the schematic](sundering-sanctuary-v01.schem). The input ZIP and extracted-file hashes are recorded in `tools/worldboss_arena/vendor/provenance.json` at the workspace root. No distribution license is established by this ZIP; keep the copied tools local until that is settled. The existing toolkit writer's author metadata is inherited unchanged; the provenance record distinguishes that implementation from this new arena study.

Do not import the dungeon `layout.json` into World Boss or reuse its generic shield/mob/loot/completion system. It is a different engine and could introduce conflicting boss or reward authority. This export has a dedicated [arena manifest](arena-manifest.json) and no executable dungeon mechanics.

Rebuild from the workspace root:

```powershell
python tools/worldboss_arena/build_sanctuary.py
python tools/worldboss_arena/vendor/render3d.py docs/worldboss-arena/2026-11-28/sundering-sanctuary-v01.schem --shots docs/worldboss-arena/2026-11-28/shots.json --out docs/worldboss-arena/2026-11-28/voxel-views --width 800
```

The export is Sponge schematic v3 with the toolkit's Minecraft 1.21.1 data version 3955. Its boss feet are at schematic **(124,17,124)**; relative world coordinates are `chosen boss feet + schematic position − (124,17,124)`. No actual paste coordinate is selected. The export contains air across its bounding volume: use a backed-up **disposable** world and inspect importer air/offset settings before pasting. It is not safe to paste blindly over an existing build. No importer or in-game paste has been tested yet.

Spawn, entrance, observer, pylon, relay-cache and checkpoint markers still need to be installed and linked through the actual World Boss API/configuration. The existing marker blocks have no collision, so the side altar must leave the channel position free and preserve the continuous floor below. The vanilla gold floor inserts are visual placeholders, not functioning markers.

## What the blockout proves, and what it does not

`geometry-validation.json` passes: fifty pairwise-disjoint native-style axis-aligned lane envelopes; inward target separation of six blocks by construction; all lane corners within proposed enrollment; full floor support and eight-block empty clearance throughout the declared R70 court; level 16+16-block relay separation; schematic v3 dimension round trip. [Placement coordinates](duel-placement-study.csv) are a reproducible packing witness.

The current allocator searches near each player's actual position and facing; it does **not** assign these fifty study positions. Therefore the packing witness does not certify arbitrary crowd placement, fifty concurrent admissions, real Pokémon body sizes, full parties, battle-camera framing or camera movement. No auto-placement or camera override is implemented here. Validate the build against native admission, including supported player Pokémon, before accepting the radius.

The [voxel views](voxel-views/sundering-sanctuary-v01_views.png) render the actual exported geometry. They show an intentionally plain massing study, not finished art. The supplied renderer approximates blocks as cubes, ignores actual light levels, omits certain thin/transparent blocks, and uses fixed ambient/fog. Its dark views are not Minecraft lighting/performance evidence. No shader, custom model or rendered boss was inserted into those views.

## Build sequence and acceptance

1. **Native massing rehearsal:** paste the schematic into an isolated world; install real markers; test one actual native duel from inner/outer positions and the complete ward walk/channel. Verify the true sphere at height, observation separation and safe arrival/return. Resolve any geometry issues before decoration.
2. **Finish one representative slice:** hand-author one rib, a gate segment, a court-edge strip and the side altar to concept quality. Judge them with vanilla lighting and the approved HUD/Veil. Only then repeat modules, introducing deliberate wear and silhouette variation.
3. **Finish the sanctuary:** cloister ruins, safe observer terrace, underside and background fragments. Protect airspace, prevent fly/teleport bypass and prove normal Pokémon spawning is scoped correctly. Keep route width and native clearance intact.
4. **Implement phase presentation:** event-owned state-driven accents with Full/Minimal/Off. Off must retain the route, readable objective text and safe lighting. No floor swaps, chunk-wide rebuild or thousands of new server particle packets at HP thresholds. Prefer a bounded client overlay; particle/quads/packet/CPU/GPU budgets must be measured rather than declared passed.
5. **Rehearse at 30 and 50:** include observers, varied parties, simultaneous ward use, late arrivals, a threshold-crossing burst, disconnect/recovery and victory/escape. Measure server time, client frame time and network traffic on the intended hardware/modpack. The R74 proposal changes the current private arena footprint; ticket retention and client tracking/view distance must be validated for it. Do not silently increase production view distance.
6. **Approve the finished scene:** native entrance, opening fight, both ward outcomes, final push, victory vow, escape, hold and reconnect on supported shader/no-shader clients. Asset rights, final coordinates/dimension and production activation remain separate decisions.

The first native continuation is recorded in [NATIVE-REVIEW.md](NATIVE-REVIEW.md). The [November 29 continuation](AUTHORED-PHASE-REVIEW-2026-11-29.md) adds the authored v03 architecture, 25 passing active ward checks, TEST-only authoritative phase windows and actual Adventure-mode observer captures. Earlier untested/unfinished statements in this concept document describe the initial proposal; the dated reviews define current verification scope. The observer upper rail uses glass above its solid lower barrier. The external foyer shows the native boss without audience-only Veil metadata; that is intentional.

The [varied-party continuation](VARIED-PARTY-REVIEW-2026-11-29.md) records five six-Pokémon rosters, six concurrent native duels, persisted party identity checks and the movement-hint overlap fix found through the actual battle camera.

This package begins the arena design and gives it a buildable spatial foundation. It is not a final artistic acceptance, a fifty-player capacity certificate or a production deployment.

The [November 30 detailed v04 review](DETAILED-REVIEW-2026-11-30.md) records the completed architecture detailing pass, continuous rear arcades/foundations, revised court and arrival paving, native ward-route walks and final schematic. It supersedes the earlier unfinished-detailing notes for that geometry; the release acceptance gates remain explicit in the dated review.

The subsequent [grand v05 review](GRAND-REVIEW-2026-11-30.md) adds the monumental entrance, cathedral/rose window, twin rear spires and layered skyline requested after v04. It records 13 geometry tests, native route/material checks and the architectural views of that revision.

[Guarded v06](GUARDED-REVIEW-2026-11-30.md) introduced the complete playable enclosure. V03-v05 inherited open court edges and a bridge without an end guard. V06 closes the complete playable perimeter and landing, raises observer guards, and records 17 geometry tests plus 16 native sprint/jump edge attempts. The earlier support/clearance and arrival-readiness results did not prove containment.

**The current styled playable review is [balustrades v07](BALUSTRADES-REVIEW-2026-11-30.md).** It retains the guarded envelope, replaces the plain court/landing glass sheets with sculpted masonry and violet insets, frames the observer view, and records 21 geometry tests plus the repeated 16 native edge attempts. The full raised observer floor is explicitly preserved after decoration.


The [ceremonial v08 continuation](CEREMONIAL-REVIEW-2026-11-30.md) replaces patchwork paving, clears the cathedral overlap and finishes arcade terminations while retaining the closed guards. The [dedicated realm review](VOID-REALM-2026-11-30.md) records the opt-in void dimension, scoped sky and independent fall recovery. These dated reviews supersede the earlier undecided-dimension proposal for this implementation; production activation remains separate.


The [vaulted v09 continuation](VAULTED-REVIEW-2026-11-30.md) develops six rear galleries, cathedral window tracery and eye-level floor inlay detail. The complete arch-depth regression, final native block checks and camera-verified views define its current verification scope.


The [processional v10 continuation](PROCESSIONAL-REVIEW-2026-11-30.md) finishes the approach paving, outward light piers and integrated gate-window pediment. It records the 96-block native arrival walk, rerun boundary attempts, final block checks and camera-verified entrance views.
