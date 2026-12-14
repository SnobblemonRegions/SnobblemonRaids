# Pinned voice → real battle handoff — December 13, 2026

Three native two-client trials passed. A real Cobblemon PvP battle releases the entrance camera and stops pinned entrance speech for both participants. Ending the battle does not resume that old shot or speech, even while its presentation timeline is still active. A later fresh event/cue can acquire camera and voice again. No shipping playback or camera fix was needed.

## Scope and fixture

The separate optional server probe adds `voicepackqa duel`. Its verified Cobblemon 1.8.2 builder overload starts real native PvP with cloned, healed battle teams. Existing scene eligibility intentionally excludes battling viewers, so entrance speech should stop rather than continue underneath battle. Native camera lease handoff is independently handled by the client. No client flags, packets or audio-meter readings are fabricated.

The command is confined to the existing opt-in permission-4 non-player-source loopback fixture at `127.0.0.1:25741`, active non-quarantined Giratina TEST/PREPARING and two distinct connected, alive same-dimension viewers. Native registry checks reject busy participants and confirm both share the same real battle before success is reported. It does not insert campaign occurrences or receipts. [Artifact hashes and API verification](evidence/pinned-battle-handoff-2026-12-13/artifacts.json). Private audio/core/pack bytes remain outside public Git.

## Actual observations

Each trial first measured both voice processes above 0.005 linear peak with camera overrides active approximately 29 blocks from the players. Starting the native battle changed both client `nativeBattle` values to true, released both entrance camera overrides (`camera-handoff`, camera age −1), and reduced each isolated VOICE meter to zero. The final trial held the battle for 3.2 seconds before capture.

After `stopbattle`, both clients were out of battle with their original scene presentation still below 14 seconds. Camera age remained −1 with no override; neither voice resumed. Later captures settled at the player's first-person eye position. Starting a new event/cue in the repeat runs restored normal directed playback, then released it correctly again. Inactive-event, duplicate-viewer and already-battling commands were rejected. [All three native matrices](evidence/pinned-battle-handoff-2026-12-13/native-matrix.json), [first](evidence/pinned-battle-handoff-2026-12-13/native-first-run.txt), [repeat](evidence/pinned-battle-handoff-2026-12-13/native-repeat-run.txt), [held](evidence/pinned-battle-handoff-2026-12-13/native-held-run.txt) assertion output.

| Stage | Expected and observed |
| --- | --- |
| Before battle | Pinned legacy recording audible; native TEST voice adapter inactive; directed camera active on both clients. |
| Real battle | Cobblemon battle state and HUD present; cinematic camera released; pinned speech silent. |
| After battle, before scene expiry | Old shot and voice stay stopped; presentation captions can continue. |
| Fresh event/cue | Camera and voice can start again; same handoff checks pass. |

![Directed scene before battle](evidence/pinned-battle-handoff-2026-12-13/before.png)
![Native battle owns the view](evidence/pinned-battle-handoff-2026-12-13/during.png)
![Scene captions continue after battle without reclaiming the camera](evidence/pinned-battle-handoff-2026-12-13/after.png)

The first battle setup was rejected and **is excluded** from passing acceptance. Its pre-battle camera and voice checks passed, but no battle started. After giving the disposable Witness a test Glaceon through Cobblemon's verified `pokegiveother` command, all three trials passed. [Rejected trial](evidence/pinned-battle-handoff-2026-12-13/initial-rejected-evidence.json), [output](evidence/pinned-battle-handoff-2026-12-13/initial-rejected-run.txt). The fixture's coarse rejection alone does not prove the exact original party error.

These are per-process output measurements from the two identity-verified owned clients, with categories temporarily isolated; system volume and microphone were untouched. They demonstrate current stereo first-entrance playback cancellation and native PvP handoff, not artistic listening approval. This does **not** certify a live seasonal trigger, every boss phase/scene, a shared-health World Boss duel, battle move execution, HTTPS/CDN/WAN delivery or 30–50-player/GPU/load acceptance. Cold-login performance remains outside scope.

## Restoration, gate and review

The voiced fixture stopped gracefully. The preserved original unvoiced core hash was verified before restarting its untouched complete recovery set, discarding the disposable Witness party addition. Both client processes were identity-checked, their options restored byte-for-byte before launch, and only the hash-verified fixture pack was removed. Both reconnected alive in first person, out of battle, without a directed camera override or owned speech. No active event, active/staged season, or daily launch remains. [Restoration](evidence/pinned-battle-handoff-2026-12-13/restoration.json), [restored captures](evidence/pinned-battle-handoff-2026-12-13/restored-captures.json).

The full `bash validation/ci_local.sh` gate passed: **1,602 JUnit tests**, zero failures/errors/skips, seven preflight regressions and all existing validators. Unchanged tasks reused cached outputs where reported. The separate optional server probe built in seven seconds and ran in the real graphical trials above. [Gate summary](evidence/pinned-battle-handoff-2026-12-13/gate-summary.txt), [JUnit XML counts](evidence/pinned-battle-handoff-2026-12-13/junit-counts.json). Normal pre-push validation remains required without bypass.

### Spec

No actionable findings. The reviewer checked the pinned legacy route, three native matrices, camera/speech cancellation, fresh-cue reacquisition, guard rejections, excluded failure and PvP/production scope limits. Native/CI checks were not independently rerun.

### Standards

No documented-standard violations or actionable baseline smells. The reviewer checked the shared prepared guard, optional server-side reflection, unchanged dependencies/version pins, cleanup instructions and explicit acceptance limits. Native/CI checks were not independently rerun.
