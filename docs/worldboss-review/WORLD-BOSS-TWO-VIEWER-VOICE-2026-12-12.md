# Two-viewer cinematic voice acceptance — 2026-12-12

Subsequent verification: [native optional server-pack delivery passed four outcomes and interrupted-prompt recovery](WORLD-BOSS-SERVER-PACK-2026-12-12.md). Final Polymer bundle activation, remote delivery and release approval remain open.

Two actual offline graphical Minecraft clients passed eight voice/presentation cases on the isolated loopback TEST server. The clients used separate game directories, identities, Java processes and capture controls. The previously accepted core, companion, capture probe and private pack hashes matched on both clients. No production Java, mod pin, persistence policy or shipping audio asset changed.

## Results

| Case | Verified behavior |
| --- | --- |
| Paired entrance | Both clients start one native speech instance for the same cue/script. Both owned Java processes emit measurable signal with only VOICE enabled. Captured normalized presentation origins differ by 5 ms. |
| Independent skip | One viewer releases speech and presentation; later heartbeats do not restart it. The other keeps the same active cue and start count. |
| Independent voice preference | Muting one viewer stops only that viewer. Unmuting cannot restart the old line; the other viewer remains active on the same cue. |
| Late entrance after reconnect | A real client reconnect occurs during the first viewer's private entrance. Staff explicitly sends the existing cue through `scene follow`; the late viewer gets current captions with its native camera and no restarted speech. The first viewer continues. |
| Independent resource reload | Reloading the first client's resources retires its speech without a second start. A focused follow-up waits for the overlay to close and confirms two post-reload samples with no restarted speech while the second client continues the same cue. This is not a server-delivered pack-decline test. |
| Automatic late finale audience | A viewer enters the eligible area after a labelled shared TEST finale begins. It automatically joins the current cue/epoch, receives captions and skips late speech. The first viewer continues. |
| Shared finale reconnect | A real client reconnect rejoins the current shared finale caption timeline without restarting old speech. Its native player generation changes; the other viewer's voice remains active. |
| Skip followed by reconnect | A viewer that explicitly skipped remains dismissed after reconnect. The other viewer's same speech cue continues without an extra start. |

The 5 ms result is one normalized captured sample on one machine and loopback. It is not a WAN synchronization bound or a target for a 30–50-player event. Late entrance coverage uses explicit staff follow; automatic audience admission is verified separately for the shared finale.

[Native matrix](evidence/two-viewer-voice-2026-12-12/native-matrix.json), [run output](evidence/two-viewer-voice-2026-12-12/native-run.txt), [verified artifacts](evidence/two-viewer-voice-2026-12-12/verified-artifacts.json) and [final cleanup](evidence/two-viewer-voice-2026-12-12/cleanup.json) retain the evidence. The remaining full capture set stays private; the matrix preserves the relevant captured fields and the two screenshots below.

The owned-process audio meter was filtered to each exact Java PID. Game sound options were temporarily isolated and restored by the private loopback-only probe. No system volume or microphone setting changed and no raw audio was recorded. Native bookkeeping is backed by measured process signal for the initial paired entrance; individual later cases verify ownership/counters and presentation state.

![First native viewer](evidence/two-viewer-voice-2026-12-12/viewer-1.png)

![Second native viewer](evidence/two-viewer-voice-2026-12-12/viewer-2.png)

## Fixture and cleanup

The earlier cached temporary rig failed startup because required accepted runtime/config files were missing. No test client was launched by that failed attempt. A fresh disposable copy was restored from the intact stopped archive, including its already accepted EULA; all 377 world/recovery files matched the archived copy record. Both the archive and earlier evidence were preserved. This setup failure is separate from the eight passing native cases.

The completed suite stopped the TEST, dismissed both viewers, restored audio options and the private pack, restored camera controls, and returned both players to first person in the arena. Final snapshots show no owned speech, retained player/world sound reference or voice failure for either viewer. Status confirms no active event, active/staged season or enabled daily launch. Nothing was deployed or published.

Spec and Standards reviews found no actionable findings in this docs/evidence follow-up. Reviewers inspected the saved artifacts; they did not rerun the native tests.

## Release work

True remote/WAN clients, server-delivered resource-pack accept/decline/failure, production storage under load, final full-scene listening and 30–50-player/GPU approval remain open. These local tests close the two-viewer ownership/reconnect gaps; they do not establish live release readiness. The shipping voice manifest remains empty and automatic native cinematic dispatch stays TEST-only.
