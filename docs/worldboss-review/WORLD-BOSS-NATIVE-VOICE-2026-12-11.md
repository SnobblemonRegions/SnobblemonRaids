# Native Giratina voice and subtitle integration — 2026-12-11

Follow-up: [storage diagnosis and complete ten-case native acceptance](WORLD-BOSS-STORAGE-ACCEPTANCE-2026-12-11.md) closes the earlier entrance-camera/slider test gap on the isolated rig. Production storage and multi-client acceptance remain open.

The optional cinematic client now plays the approved-direction Giratina recordings during TEST entrance, victory and escape rehearsals. The production voice manifest remains empty: listening approval and private in-game verification do not publish a redistribution-ready pack or enable live dispatch.

## Behavior

Entrance scripts receive explicit v2 IDs with subtitles at 0 / 4,500 / 8,500 ms. First victory receives v2 at 0 / 4,000 / 7,400 ms. Respectful victory and escape keep their v1 scripts. All nine historical scripts remain in the fourteen-version catalogue; saved chapters retain their frozen text, timing and recording hash.

The common packet carries bounded immutable cue identity, event, dimension, script fingerprint, kind, duration, elapsed time and preference gain. The optional client starts one streamed VOICE sound against the matching active visual source. It retires late, stale, altered or completed cues. A large timeline correction, including accumulated small corrections beyond 250 ms of the actual speech clock, stops speech because a streamed native sound cannot seek. Repeated packets never restart it. Authored caption transitions are sent immediately alongside the presentation heartbeat.

Skip, replacement, reload, disconnect, player/world replacement and source disappearance stop only the exact owned SoundInstance. An unrelated instance using the same sound resource must survive. The bridge's short viewer lease ducks only event-owned music; it does not change user volume settings. Private probe controls isolate and restore audio options solely for the loopback QA rig.

A chapter with a pinned recording hash cannot use the new unpinned visual sound lookup. Its existing verified legacy route remains authoritative. Regression coverage changes recording bytes while retaining the script fingerprint, proving that another take cannot silently replace the pinned recording.

## Verification

Final acceptance: **six complete scenes and eight recorded interruption/preference cases passed** on the final installed companion. [Scene snapshots](evidence/native-voice-2026-12-11/scenes.json), [interruption cases](evidence/native-voice-2026-12-11/interruptions.json), [exact installed artifact hashes](evidence/native-voice-2026-12-11/installed-artifacts.json) and [gate output](evidence/native-voice-2026-12-11/gate-summary.txt) are preserved. The installed server core hash matches the final build; the final client install supersedes the earlier companion hash in that record. The Windows gate passed 1,602 unit tests (1,462 core, 140 companion), with zero failures, errors or skips, and the source/resource, artifact, API, mixin and Showdown validators. The normal pre-push hook additionally requires `bash validation/ci_local.sh`; the Windows result above does not replace that hook.

The private QA pack contains six complete Ogg scene studies and three generic aliases, keyed by the full script fingerprint in the dedicated namespace. Raw performances, clone identifiers, service receipts and pack audio are excluded from this repository.

Native output checks use the Windows per-process audio meter for the birth-verified owned Java client, with VOICE isolated temporarily. No microphone/audio recording or other application's audio is collected. This verifies emitted signal in addition to native sound bookkeeping; it does not establish every player's speaker output. The [Pycaw API documentation](https://andremiras.github.io/pycaw/api/index.html) describes the metering interface.

Two earlier fixture assumptions were corrected openly: SoundManager.isActive can remain true when the Voice slider is zero, and Minecraft's zero-gain callback stops the native channel. Therefore the test verifies zero output while muted, no restart of the old line on unmute, and successful playback of a fresh cue. These were test expectations, not evidence that an old stream resumed. Targeted clock tests were observed failing before the drift fix; the final suite passes.

Spec and Standards reviews completed. The pinned-recording substitution finding and duplicated validation finding were resolved. Standards also inspected the final cumulative-correction regression and found no new actionable issues.

Recorded native cases cover: skip with an independently owned same-resource sound surviving; server voice preference; minimal/off detail with subtitles disabled; resource reload; missing/restored private pack; reconnect; and combined arena exit with real death/respawn. The last six use inactive removed-source finales to isolate audio cleanup from active-event storage holds. The separate Voice-slider run passed once, including zero signal at mute and a fresh cue after unmute, but was not part of the final complete matrix. Active entrance camera-release acceptance remains open: repeated runs encountered delayed checkpoints and correctly held/cancelled presentation before a valid camera assertion. These failed runs are retained locally; they are not counted as passing audio cases. All six scenes started exactly once, emitted a nonzero isolated process signal, and relinquished the owned instance at the end.

![Native entrance subtitle](evidence/native-voice-2026-12-11/entrance.png)

![First-victory vow](evidence/native-voice-2026-12-11/victory-vow.png)

## Limits

This is an isolated single-client rehearsal, not live deployment or 30–50-player/GPU approval. Missing local pack coverage does not replace a server-delivered pack acceptance/decline matrix. Late speech handling has unit coverage; a true multi-client late-join rehearsal remains open. The death test combines leaving the protected arena range with real native death/respawn; it does not simulate damage inside the protected arena.

The musical/effects score scheduler remains a foundation; this change connects recorded dialogue. Final full-scene listening, rights evidence and release-pack publication, live dispatch and target hardware approval remain release work. No campaign, rewards, Merit, blessing, awakening, battle timing or durable economic state is changed by local replay.
