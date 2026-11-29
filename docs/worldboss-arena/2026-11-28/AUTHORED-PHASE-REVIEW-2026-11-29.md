# Authored sanctuary and active ward review

November 29, 2026. Private loopback TEST rehearsal only. No production deployment, release, commit or push. This continues the historical [first native review](NATIVE-REVIEW.md).

The subsequent [varied-party and battle UI review](VARIED-PARTY-REVIEW-2026-11-29.md) records six-Pokémon parties and a client movement-hint overlap fix. Test counts and artifact identities below describe this architecture stage; the later review identifies the updated companion.

The [commit review](COMMIT-REVIEW-2026-11-29.md) records a further automated correction that preserves staff pane edits through stop and inactive reconciliation, and identifies the final source checkpoint's verification boundary.

## Architecture delivered for review

The [v03 schematic](sundering-sanctuary-authored-v03.schem) replaces the primitive rib study with six differentiated curved buttresses, fluted dark masonry, rock footings, gold knuckles/collars, five ruined cloister bays with illuminated pointed windows, a pointed arrival gate, weathered flush paving, 54 integrated floor lights and the eastern ward shrine. The balcony retains its transparent eye-level rail. Full floor support and eight-block empty clearance across the R70 fighting court remain validated. The proposed enrollment radius remains R74.

The current authored delta contains 4,585 bounded fills, including removals, **against the preceding v02 study**. This is neither an arbitrary-world patch nor a production paste command. The private boss feet remain (1024,128,1024). The 249×88×249 schematic contains air; inspect importer placement/air settings in a disposable world.

The silhouette, warm windows and clear court have been inspected in the actual Minecraft client. This is a more developed authored pass, not final artistic acceptance or a claim of matching the concept image 1:1. Distant scenery, bespoke hand detailing and final battle-camera composition remain review items.

## Authoritative architectural phase accents

`SanctuaryLightingPlan`, `SanctuaryLightingLease` and `SanctuaryLightingPrototype` add **14 three-by-three windows / 126 panes**, with fixed ochre-froglight backings. The geometry generator and JUnit resource agree on every socket coordinate.

| Event state | Window material |
|---|---|
| Preparation / opening | Yellow stained glass |
| First ward / middle phase at 70% | Purple stained glass |
| Newly successful ward | Six game-second gold response |
| Failed ward / final phase at 35% | Red stained glass |
| Held, quarantined or regrouping | Black stained glass |
| Event stopped | Authored gold baseline |

This is TEST-only and requires the existing distortion prototype JVM property, an arena encounter and the event's frozen R74 radius. It does not enable itself in scheduled live events. It checks the full fixture signature, uses only loaded chunks, changes no collision/floor and avoids rewriting an unchanged palette. A manual pane edit invalidates that event's ownership; subsequent updates preserve it. Matching owned panes restore when possible, with unloaded restores retried without loading chunks. Newly acquired leases do not replay old ward completions.

The fixtures are shared world blocks and remain visible with scene effects Off. Their vanilla backing light is permanent; stained-glass color does **not** claim shader-style colored light propagation. No strobes, new particle broadcast loop or chunk-wide phase rebuild were added. Bounded writes do not by themselves certify CPU, networking or GPU budgets.

## Native active ward scoring: 25 checks passed

The [retained report](native/phase/active-wards-report.json) records five native fighters and one support account. Each had one level-100 Glaceon. Combat damage opened both ward windows; no HP, ward status or admission-state injection was used.

- The supporter entered during the first active ward through the ordinary ward-waiter path, without starting a native duel.
- Six seconds of stationary focus acknowledged **20 Merit**. A repeat request was refused.
- The supporter walked to the cache, collected a spark, walked both 16-block checkpoint/pylon legs with native physics, and channeled for six seconds. The acknowledged total became **50 Merit**. A repeat delivery was refused.
- The acknowledged journal/head pair contained exactly one focus receipt and one relay receipt, matching the active ward snapshot. Both receipts remained after event stop. This is not a restart/crash-recovery rehearsal or a claim that the supporter qualified for rewards at 50/100 Merit.
- Native material probes observed violet at the first ward, gold on success, crimson at the second ward, dim on hold and gold after stop. These prove authoritative block transitions. This trial deliberately ran headlessly, and its three phase screenshots are explicitly recorded as deferred.

Two preceding harness trials failed and are retained locally. The first expected duplicate-command errors in bot chat, although the RCON caller received the correct refusal. The second treated a battle-end packet as proof that admission was ready. The successful trial used a separate ordinary supporter and waited for the actual focus acknowledgement; no gameplay guard was weakened.

## Native visual evidence

The actual sanctuary client was reviewed in Adventure mode with the World Boss observer role. Vanilla Spectator mode can reveal invisible duel entities and is unsuitable for judging their player-facing visibility. No Radar test client was opened for these captures, and the sanctuary player's Radar clear check found no such item.

- [Observer, Full effects](native/phase/sanctuary-authored-observer-full.png), with actual Veil capture metadata.
- [Observer after chat fades](native/phase/sanctuary-authored-observer-clean.png), with actual Veil capture metadata.
- [Observer, Off effects](native/phase/sanctuary-authored-observer-off.png), with permanent architecture/lighting still readable.
- [External arrival](native/phase/sanctuary-authored-arrival.png), outside audience-only Veil/HUD range; no Veil metadata was demanded there.

The private server view distance was raised to 14 for the architectural preview. Production settings were not changed. This is not evidence that the production server can afford that distance. The observer rail remains visibly present in the normal eye-level view; native battle-camera framing with varied parties still needs approval.

## Verification and artifact identity

- Full Windows CI-equivalent gate: **PASS**, 1,421 core tests + 30 optional-client tests, zero failures/errors/skips. Six lighting tests include coordinate agreement, phase selection, ownership/manual-edit protection, unloaded restoration and unchanged-state writes.
- Four offline Python geometry/import regressions: **PASS**. Authored generation also validates court support/clearance and lane packing.
- Final Iris/Complementary graphical compatibility harness: **GRAPHICAL HOLOGRAM: PASS**. It is the existing Radar compatibility test, **not sanctuary shader/FPS approval**. Two earlier client-exit attempts remain recorded; a development-only shutdown diagnostic was added without changing assertions/deadlines. The successful client closed after stage 6. Per user feedback, that harness is not being reopened for arena review.
- Native preflight: **Arena basic geometry/arrival checks: ready**. Live launch remains blocked by calibration and season setup; no live guard was bypassed.
- Dedicated core JAR SHA-256: `2211748264426e1a2c8d1c0f0d5c1883d2f43b2a859a828885d0d1e2c1562cf5`, version unchanged at `0.8.211-worldboss-playtest`.

The retained [verification summary](native/phase/verification.json) distinguishes CI, native checks and visual scope. Raw private worlds, RCON configuration and economic journals are not copied into this review package.

## Backup correction

An audit found two later helper archives were empty because they selected `world` instead of the configured `rehearsal-world`. They are marked **DO NOT RESTORE** in the local backup audit. The original pre-import backup was intact. The helper now resolves `level-name` within the owned rig, requires `level.dat`, and checks archive contents. A new stopped-world archive was verified with 131 files and a passing ZIP CRC check. These are **world-only** backups, not complete paired journal/head/economy recovery sets.

## Production gates still open

Native 30/50-player admission, varied full parties and battle cameras; 25 concurrent observers; server/client frame and network budgets; arena-specific restart/crash/return recovery; full ward contention and failure presentation; production protections/anti-bypass checks; final visual and supported-shader acceptance; production calibration, season and chosen location; recorded voice assets and their quality/rights. Preflight currently reports 0/9 voice recordings and uses text/vanilla cues.

The authored generator, schematics and review evidence are retained with the integration source. The user-supplied toolkit subset remains local and ignored because distribution rights are not established. No production activation is included in this stage.
