# Native activation failures and private Polymer voice composition — 2026-12-12

Follow-up: [the actual registry callback and unmodified generated ZIP passed using a synthetic QA tone](WORLD-BOSS-REGISTRY-CALLBACK-2026-12-12.md). This verifies the callback without approving real recorded performances.

Two owned offline graphical clients passed native pack activation and reload-failure checks on the isolated loopback rig. This follows [transport/consent acceptance](WORLD-BOSS-SERVER-PACK-2026-12-12.md). Gameplay code, dependencies and release assets were unchanged in this follow-up.

## Observed outcomes

| Test | Native outcome | Observed presentation |
| --- | --- | --- |
| Correct zip/hash with malformed pack metadata | `ACTIVATION_FAILED` | Connected caption fallback remained usable; the independent viewer kept speaking. |
| Correct zip/hash with invalid core shader JSON | `ACTIVATION_FAILED` | Actual resource reload failed and recovered; caption fallback and independent speech passed. |
| Valid replacement after failures | `APPLIED` | Both viewers resumed normal TEST entrance playback with measurable VOICE-only signal per owned Java process. |
| Prompted invalid update during an active cinematic | `ACTIVATION_FAILED` | Affected speech and retained player/world references cleared; camera control returned and native third person worked. The other viewer continued the same cue. Opening consent can itself release the camera, so this case alone does not isolate reload handling. |
| Automatic invalid update during an active cinematic | `ACTIVATION_FAILED`, no consent prompt observed | With the saved server-pack policy already enabled, a real automatic update released camera control, cleared owned speech/references and did not restart that cue. The player generation stayed unchanged. Native third person moved the camera away from the head; the other viewer continued its original cue without restarting. |

The negative fixtures deliberately change metadata or `assets/minecraft/shaders/core/position.json`; their offered hashes match their downloaded bytes. These are native activation failures, not transport or hash failures. The existing QA observer delegates the real native feedback and never fabricates status. Each offer has a fresh UUID/hash. The client source connector remains unavailable because of its Node ABI mismatch; native APIs were verified from the installed Minecraft 1.21.1 named jar bytecode.

Evidence: [activation matrix](evidence/activation-polymer-2026-12-12/activation-native.json), [prompted midscene matrix](evidence/activation-polymer-2026-12-12/midscene-native.json), [automatic midscene matrix](evidence/activation-polymer-2026-12-12/automatic-reload-native.json), [native shader error](evidence/activation-polymer-2026-12-12/native-shader-failure.txt), and run output for [activation](evidence/activation-polymer-2026-12-12/activation-run.txt), [prompted](evidence/activation-polymer-2026-12-12/midscene-run.txt) and [automatic](evidence/activation-polymer-2026-12-12/automatic-run.txt) checks.

![Native third person after automatic reload failure released the cinematic camera](evidence/activation-polymer-2026-12-12/automatic-recovered-third-person.png)

## Polymer composition and its limits

The real `polymer generate-pack` command generated a baseline with **1,514 files**, with Polymer auto-host disabled. The shipping manifest remains empty, so no voice namespace appeared in that baseline. A private post-build overlay added nine unchanged Ogg files under the production namespace/path layout, plus their 18 legacy and fingerprinted aliases. The resulting pack has **1,524 files**, **8,928,664 bytes**, pack format **34**, and zero voice-path collisions. Directory entries are excluded from file counts.

The candidate viewer disabled its local voice zip before the native offer. The private composite reached `APPLIED`, registered the previously absent sound and played through the normal cinematic adapter on both viewers. A separate native `playsound` request also resolved the first-entrance legacy alias and produced a measured process peak of 0.368. This checks one legacy resource alias, not all aliases or the approved recording registry. [Bundle audit](evidence/activation-polymer-2026-12-12/polymer-bundle-audit.json), [native playback](evidence/activation-polymer-2026-12-12/polymer-native.json) and [run output](evidence/activation-polymer-2026-12-12/polymer-run.txt) preserve hashes and observations.

This composite mirrors packaging layout after generation. It does **not** exercise the registry's generation callback with real approved entries and does not certify a final release bundle. No Ogg or private zip was added to Git. A private review candidate has measured durations and content/script hashes, but every entry retains `redistribution_approved: false` and pending credit/license evidence. No approval was inferred from the user's preferred voice direction.

## Restoration and release gates

All offered packs were popped, the loopback HTTP host was closed, and original local voice selection, audio options and server-pack policy were restored. Both clients returned to first person with no owned speech, retained speech references or adapter failure. No active event, active/staged season or daily launch remained. Saved cleanup covers [activation](evidence/activation-polymer-2026-12-12/activation-cleanup.json), [prompted midscene](evidence/activation-polymer-2026-12-12/midscene-cleanup.json), [automatic midscene](evidence/activation-polymer-2026-12-12/automatic-reload-cleanup.json) and [Polymer playback](evidence/activation-polymer-2026-12-12/polymer-cleanup.json).

[Installed artifact hashes](evidence/activation-polymer-2026-12-12/verified-artifacts.json) identify the unchanged gameplay/client jars and reused QA probes. This follow-up changes documentation/evidence only; it does not claim a new gameplay fix. The full `bash validation/ci_local.sh` gate passed, with 1,602 tests and zero failures/errors/skips; unchanged test tasks reused Gradle cached results. [Gate summary](evidence/activation-polymer-2026-12-12/gate-summary.txt) records the result. The normal pre-push hook is also required with no bypass.

## Spec review

No findings. The reviewer inspected the diff and saved evidence; native tests were not independently rerun.

## Standards review

No documented violations or actionable baseline smells. The reviewer inspected the diff, links and saved evidence; native tests and CI were not independently rerun.

Remaining release gates are documented redistribution/credit approval, an actual approved-registry build and native acceptance of that exact final Polymer bundle, HTTPS/CDN/WAN delivery, production storage/load, final listening, and 30–50-player/GPU approval. Nothing was deployed or published.
