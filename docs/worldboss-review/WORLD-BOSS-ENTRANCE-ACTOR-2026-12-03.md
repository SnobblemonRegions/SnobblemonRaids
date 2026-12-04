# Giratina entrance actor prototype - 2026-12-03

Correction: the original clip below has random boss facing and close-head camera handoff bugs. Use the [corrected facing/handoff build and preview](WORLD-BOSS-ENTRANCE-HANDOFF-2026-12-03.md); original evidence remains historical.

Continues the [frozen cinematic identity](WORLD-BOSS-CINEMATIC-IDENTITY-2026-12-03.md). This is the first cosmetic actor entrance for the inspected altered-form Giratina skeleton and v10 arena, on the isolated TEST path. No live activation, commit, version bump or dependency change.

## Performance

The 14-second score begins with a bowed head and folded-back wings. The head and neck lift, shoulders open, then wing roots spread into a deliberate challenge. Small delayed tip motion follows the roots; a short jaw opening accompanies the final challenge. Every contribution eases back to the native pose at the original deadline. The actor shares the entrance's absolute presentation clock and continues in free view when the camera is released.

Motion uses bounded additive joint angles with quintic easing, not per-frame integration, vertex deformation or UV animation. One pose snapshot is reused across material passes for each entity draw. The original textures and private model assets were not edited or copied into our mod. The existing aura samples the posed joint hierarchy before rendering, so it follows the actual wings.

## Ownership and restoration

Only the entity matching the active Veil entity ID and UUID is eligible, during its matching entrance presentation. There is no additional entity, server AI change, teleport, collision change, health change or retained actor. FULL and MINIMAL permit the authored pose; OFF keeps native Cobblemon movement. Native idle animation continues underneath the additive score.

The adapter binds all required distinct head/neck/shoulder/wing/mouth bones and rejects missing or aliased skeletons. All native rotation floats are saved before applying angles and restored at the root render return, with dispatcher/world-pass cleanup safeguards. Current native rotations are captured afresh on each draw; a previous pose is never cached as the next entity's baseline. Positions/scales are not changed. Unsupported skeletons remain native; resource packs that reuse the names with materially different geometry still require visual acceptance.

The existing concrete final ModelPart five-argument render hook is reused. The pinned Cobblemon 1.8.2 ModelPartMixin was inspected: its Bone render method delegates to that exact overload. Minecraft 1.21.1 public rotation fields and render methods were verified in pinned bytecode. The minecraft-dev MCP inspection failed due to its Node/native SQLite ABI mismatch; local pinned bytecode was the fallback. No vanilla ancestor target was assumed.

## Verification

Full Windows CI-equivalent gate: **PASS**. JUnit: **1450 core + 71 companion = 1,521**, zero failures/errors/skips. Four new tests cover staged movement and endpoints, 1 ms continuity/bounds across the whole score, exact native float restoration including signed zero/new baselines, and incompatible/aliased/non-finite pose rejection. A missing-class red run preceded implementation.

Final native graphical checks passed:

| Case | Observed result |
| --- | --- |
| Full entrance | Bowed head/folded wings, lifted head/spread wings, then native idle. Actual bone hooks fired. |
| Restoration | 3942 posed draws, 3942 restores across the acceptance cases; no pose left applied at capture. |
| Skip | Camera and actor released; later captures showed no reapplication. |
| Free view | Movement released the camera while the actor/world score continued. |
| MINIMAL / OFF | MINIMAL retained the performance; OFF added no authored actor draws. |
| Staff stop | Actor/camera cleared and normal event cleanup completed. |

![Native entrance preview](entrance-actor-2026-12-03/entrance-actor-preview.webp)

The preview contains 290 native captures at nominal 20 fps, resized to 960x540 and encoded as WebP for review. Original 1280x720 PNGs are retained at the source prefix recorded in [preview metadata](entrance-actor-2026-12-03/preview.json). Recording cadence is not a game frame-rate or server-performance certification.

[Build/runtime hashes](entrance-actor-2026-12-03/verification.json), [native measurements](entrance-actor-2026-12-03/report.json). Original config hash matched exactly; the rig was left inactive, daily scheduling off, no active season, and the primary client at the entrance with effects restored to FULL.

## Remaining scope

This is a reviewable entrance prototype, not final artistic or performance approval. Phase-transition and defeat/escape actor performances are not implemented. Recorded acting remains 0/9. Broader resource-pack/model compatibility, native multi-entity/shared-model/reload and battle overlap matrices for this new pose layer, 30-50-player/GPU/WAN acceptance, and live dispatch remain open. Prior cinematic/timeout/settlement evidence remains dated in its own reports; those full suites were not rerun for this cosmetic actor pass. Cold-login approval remains excluded as requested.
