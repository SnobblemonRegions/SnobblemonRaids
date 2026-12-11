# Giratina victory actor performance - 2026-12-04

## Result

Giratina now performs an eleven-second victory ending: the binding strikes, its wings struggle against restraint, its head lowers under tightening gold strands, and it raises its head for the existing final vow before withdrawing upward and backward into the rift. The native model contracts out of view by 10.6 seconds; the rift and captions finish on the existing eleven-second lease. The vow remains readable before withdrawal starts. The portal stays open later to accompany that timing.

[Native animated preview](victory-actor-2026-12-04/victory-preview.webp)

![Native performance sequence](victory-actor-2026-12-04/contact-sheet.jpg)

The gold strands were widened and moved outside the model silhouette after in-game review showed the initial binding was too deeply occluded. They tighten and travel with the render-only actor, with moving highlights. Existing ground detail was reallocated to retain the finale's 480 Full / 128 Minimal supplemental-quad limits. Those limits exclude the native Pokemon render and its usual model layers. Off draws no encore or finale geometry; existing title/subtitle preferences remain separate.

## Cleanup and authority

The gameplay showpiece is still removed at normal event cleanup. An optional client visual holds one already-rendered, verified showpiece reference; it never creates, registers, revives, ticks or moves an entity. It calls the native Pokemon renderer on the removed reference, using native textures and light, with scoped parent transforms. It bypasses dispatcher shadows/debug hitboxes. It refuses a second draw while that original entity is still present.

The memory is bound to the event and exact world/player/connection identities. Its next-use/frame checks expire references after 20 seconds and reject clock rewind. Disconnect clears it. Only the previously verified altered-form skeleton is captured; authored bone angles remain below 25 degrees and the exact native floats are restored after each draw. The render uses an isolated pose stack and its own buffers. A missing/expired/unmatched visual falls back to the existing rift and captions; it never fabricates a replacement Pokemon or blocks rewards. A resource reload during the performed encore retires its visual reference rather than reviving stale model state; ambient presentation may continue at its original time.

No reward, settlement, journal, server entity, travel, packet, dependency or version policy was changed. The finale still starts only after the existing durable TEST terminal state. Camera, player controls, menus and battle choices remain independent.

## Verification

Full Windows CI-equivalent gate passed: **1,578 JUnit tests (1,459 core + 119 companion), zero failures, errors or skips**. The score is sampled every millisecond for deterministic finite, bounded, continuous pose/scale/position, including the native handoff, final vow and withdrawal. Identity, expiry, rewind, explicit clearing and exact bone restoration are covered. New track/memory tests failed before implementation; the rift-timing regression failed against the previous earlier-closing score.

Fresh uniquely named framebuffer captures verify all performance beats, natural expiry, visible withdrawal, Full/Minimal/Off, missing-source fallback and skip/stop/dimension/new-event retirement without replay. Sampled actor draw/restore counts match and no bone pose remains applied. Native reload and reconnect checks passed. **Native death/respawn remains unverified:** the existing test account stayed at Health 20.0f after kill attempts both in the arena and overworld. No player-protection code was changed to force this case; identity replacement is covered by unit tests and the existing finale retains its dead-player guard.

A legitimate protocol fighter defeated the synthetic TEST boss through ordinary duel choices. The acknowledged state was inactive, defeated, paid and at zero shared HP, with no live reward plan, before the automatic non-rehearsal visual encore was captured. Temporary test settings were restored byte-for-byte. A separate actual ordinary Cobblemon/CobbleRaids BattleGUI remained active through a labelled victory encore and its cleanup. These checks preceded the final binding-radius/width adjustment; the actor, authority and lifetime code was unchanged, and the final candidate repeated the full visual/detail/cancellation matrix and CI gate.

Initial private fixtures were corrected for a screenshot arriving after the eleven-second deadline and for reused screenshot names across repeated runs. Final visual evidence uses unique requests and intact native framebuffers. The animated preview is a resized nominal-20fps rehearsal excerpt with notifications retained, not a GPU frame-time benchmark. The automatic-victory stills are identified separately.

[Verification/build hashes](victory-actor-2026-12-04/verification.json), [native rehearsal](victory-actor-2026-12-04/native-rehearsal.json), [actual victory receipts/render evidence](victory-actor-2026-12-04/natural-victory.json), [BattleGUI evidence](victory-actor-2026-12-04/native-battle.json), [reload/reconnect checks](victory-actor-2026-12-04/native-interruptions.json), [final cleanup/artifacts](victory-actor-2026-12-04/final-checks.json), and [CI output](victory-actor-2026-12-04/ci.log) are retained. Private cold backups, runtime config copies and raw commands are excluded.

The Minecraft development MCP was unavailable due to its native Node ABI mismatch. Pinned Minecraft Mojmap bytecode and VineFlower output were used to verify EntityRenderer lookup/render/light, Entity removal, PoseStack matrix copying, and Cobblemon 1.8.2's concrete native render path. Installed artifacts match the validated build. SnobblemonClient remains 2.26.0 and AscensionLib 1.1.1+fabric. The rig is idle with no active/staged season or daily launch enabled.

## Production limits

This remains the isolated Giratina TEST finale, authored against the current altered-form showpiece/arena. It does not enable live cinematic dispatch, validate other model forms/scales/resource packs, certify 30-50-player or target-GPU performance, or exercise live payouts. Late viewers without a verified showpiece receive the environmental finale and captions.

Recorded voice acting has not been added; the existing authored subtitles carry the vow. Escape/timeout actor choreography, recorded voice/sound work, broader cinematic production acceptance and the optional legacy reward-adapter compatibility issue remain open. Final artistic approval remains with the owner. No commit, push or production deployment was performed.
