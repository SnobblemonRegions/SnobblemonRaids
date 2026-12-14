# Pinned Giratina voice and directed camera — December 13, 2026

The actual private first-entrance recording remained audible with the directed camera approximately **29 blocks** from the player on both owned Minecraft clients. The suspected distance failure was **not reproduced**. No production playback, protocol, dependency, version, voice asset or campaign code was changed.

## What the fixture covers

The optional server probe now supports a bounded paired pinned-receipt fixture. An actual Giratina TEST event is in PREPARING. The fixture constructs an ephemeral receipt with registered recording hash `480ce1a6f601af6e8ae53e442584f3a86ad585ffe5b610d4a9f6fd4702b275a3`, calls normal `WorldBossScenes.start`, verifies its selected legacy sound and starts the real entrance presentation with the same pinned identity. The unpinned native TEST voice adapter remains inactive. Receipt count stays zero. No receipt or campaign occurrence is inserted; this is not live campaign trigger acceptance.

The private voiced core and generated pack are the same nine-recording candidate tested on December 12. [Artifact hashes](evidence/pinned-voice-camera-2026-12-13/artifacts.json) bind this run. No private voice media or source recording is included in this evidence.

## Native observations

| Trial | Camera distance | Tester peak | Witness peak | Result |
| --- | ---: | ---: | ---: | --- |
| Witness directed camera, Tester muted | 28.98 blocks | 0 | 0.08567 | Voice audible only on Witness |
| Tester directed camera, Witness muted | 28.96 blocks | 0.09375 | 0 | Voice audible only on Tester |
| Both muted | Native first person | 0 | 0 | Negative control silent |

Peaks are linear per-process Windows audio-session measurements over the recorded sample window, not loudness or artistic approval. Both captures confirm alive, connected, screen-free viewers with the native TEST voice adapter inactive; directed-camera overrides are active only on the intended viewer. Audio categories were temporarily isolated in these owned clients. System volume and microphone were untouched. [Full snapshots](evidence/pinned-voice-camera-2026-12-13/native-distance.json) and [assertion output](evidence/pinned-voice-camera-2026-12-13/distance-run.txt) preserve the result.

![Pinned voice during the distant directed camera shot](evidence/pinned-voice-camera-2026-12-13/pinned-distant-camera.png)

The cancellation test observed both voices at peak 0.20372, then Tester at zero while Witness remained at 0.09375 after Tester skipped. Muting Witness then produced zero on both. Inactive-event and duplicate-viewer calls were rejected. [Cancellation evidence](evidence/pinned-voice-camera-2026-12-13/native-cancellation.json), [run output](evidence/pinned-voice-camera-2026-12-13/cancellation-run.txt).

Earlier samples are excluded: opening-track distances were only 2–3 blocks; a later trial opened an inventory and released its camera, while the valid counterpart was still only 9.57 blocks away. Those trials did not establish distant-camera coverage. The final matrix moves viewers closer to the boss before the same authored dolly, verifies distance and override state, isolates one audible process at a time, and includes a silent negative control.

## Scope and release boundary

This covers the actual current **stereo** Ogg candidate and pinned first-entrance route on a loopback disposable server. It does not establish behavior for hypothetical mono recordings, every scene at every camera position, a live seasonal campaign trigger, battle-camera playback, final full-scene listening, HTTPS/CDN/WAN delivery, or 30–50-player load/GPU acceptance. No positional-audio cause or fix is claimed. The Minecraft source connector still failed with a Node ABI mismatch; native route verification used bytecode from the exact installed named Minecraft 1.21.1 jar.

## Restoration and gate

The voiced fixture stopped gracefully. The preserved original unvoiced core hash was verified before restarting its complete recovery set. Both owned client processes were identity-checked before replacement; only the hash-verified temporary pack was removed. Original client options were restored byte-for-byte before launch. Both clients reconnected alive, first person, with no voice ownership or directed-camera override. There is no active event, active/staged season, and daily launches remain disabled. [Restoration](evidence/pinned-voice-camera-2026-12-13/restoration.json), [post-reconnect captures](evidence/pinned-voice-camera-2026-12-13/restored-captures.json).

The full `bash validation/ci_local.sh` gate passed for `0.8.211-worldboss-playtest`: **1,602 JUnit tests** (1,462 core and 140 client), zero failures/errors/skips, seven preflight regressions and all existing validators. Unchanged tasks reused outputs where reported. The separate optional server probe built successfully and ran in the actual graphical two-client matrix above. [Gate summary](evidence/pinned-voice-camera-2026-12-13/gate-summary.txt), [JUnit counts](evidence/pinned-voice-camera-2026-12-13/junit-counts.json). Normal pre-push validation is required without bypass.

## Spec review

No actionable findings. The reviewer confirmed pinned legacy playback, the disabled unpinned adapter, unchanged campaign/receipt insertion, isolated signal/negative control and the stated scope limits. Native/CI checks were not independently rerun.

## Standards review

No documented-standard violations or actionable baseline smells. The reviewer confirmed optional QA confinement, loopback/TEST guards, side/version boundaries, partial-start cleanup instructions and acceptance limits. Native/CI checks were not independently rerun.
