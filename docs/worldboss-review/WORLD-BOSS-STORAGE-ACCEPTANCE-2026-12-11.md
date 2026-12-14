# World Boss rehearsal storage diagnosis — 2026-12-11

Subsequent verification: [eight two-viewer loopback cases passed](WORLD-BOSS-TWO-VIEWER-VOICE-2026-12-12.md), including late admission, real reconnect and independent dismissal. Remote clients and server-delivered pack acceptance remain open.

Follow-up to [native voice integration at b28ebdc](WORLD-BOSS-NATIVE-VOICE-2026-12-11.md). This work investigates the storage holds that prevented a clean active-entrance camera-release matrix. No production persistence code, timeout, durability forcing or recovery policy was changed.

Finalized on 2026-12-12 from measurements recorded on 2026-12-11. The saved server PID failed ownership validation during follow-up; no unverified process was touched.

## Measured cause

A JFR profile of the original, owned disposable server measured 1,484 ms inside `FileChannel.force(true)` on the server thread during a staff stop, and 1,236 ms on the periodic checkpoint worker. A second profile measured checkpoint-worker forces up to 1,381 ms; the largest recorded GC pause in that run was 43 ms. Those samples identify long elapsed time inside durable I/O. They do not establish that a physical disk is defective or that every earlier hold has the same cause.

The original rehearsal directory resolves through the workspace junction onto the L: volume. An independent Java scratch probe used the same forced-write primitive: eight 64 KiB journal appends and a forced 128-byte head per location. Complete journal/head pairs took 66.5–191.7 ms on the workspace-backed path, versus 1.2–2.1 ms in local temp. This small sample demonstrates a substantial path-dependent cost; it is not a production storage certification or a power-loss test.

The existing two-second pending-checkpoint deadline remains intact. Delayed writes hold gameplay and end an entrance whose preparation phase is no longer valid. Raising that deadline, disabling force, or pretending an unacknowledged write was durable would conceal the condition.

## Controlled rehearsal change

The original JVM was stopped cleanly with no active event, active season or staged season. Its entire disposable rig was copied to a unique local temporary directory. All 377 world/recovery files were hash-verified after the stopped copy, including the journal and recovery heads. The original rig was retained without restarting its JVM. During acceptance, only the copied rig owned the original loopback ports. The unchanged offline QA client was restarted against it.

Local temporary storage is appropriate only for this disposable rehearsal. A live server needs a persistent local volume and backups of the complete recovery set. This is not a recommendation to move live worlds into temp or relocate only one journal/head file.

## Acceptance

Four consecutive active entrance trials on the original rig passed after the environment settled: speech remained active when the directed camera was released, the presentation continued, and no hold occurred before the ending sample. These replace the earlier missing camera evidence; they do not erase the earlier failed runs.

**All ten interruption/preference cases passed on the local-storage rig**, including active entrance camera release and the complete Voice-slider mute/unmute/fresh-cue sequence. Skip ownership, server voice preference, minimal/off detail with subtitles disabled, client resource reload, missing/restored pack, reconnect and real range-exit/death/respawn also passed. None of the checks bypassed a storage hold or changed the two-second threshold.

[Native matrix](evidence/storage-acceptance-2026-12-11/native-matrix.json), [four earlier camera trials](evidence/storage-acceptance-2026-12-11/earlier-camera-trials.json), [JFR timings and call stacks](evidence/storage-acceptance-2026-12-11/jfr-summary.json), [scratch measurements](evidence/storage-acceptance-2026-12-11/scratch-probe.json), [copied recovery/artifact verification](evidence/storage-acceptance-2026-12-11/rig-copy-verification.json), [run log](evidence/storage-acceptance-2026-12-11/native-run.txt) and [cleanup scope](evidence/storage-acceptance-2026-12-11/cleanup.json) preserve the evidence. The original six complete-scene tests at the same core/companion revision remain documented in the preceding report. The [artifact cross-check](evidence/storage-acceptance-2026-12-11/artifact-cross-check.json) confirms matching core, companion and probe hashes. In the local-storage recording, no journal/head force reached the configured 10 ms event threshold, and no JFR data-loss event was recorded. This is a measured recording window, not an upper bound for future live load.

The [scratch probe source](evidence/storage-acceptance-2026-12-11/CheckpointStorageProbe.java.txt) is preserved as evidence, not a runtime feature. Copy it to `CheckpointStorageProbe.java` and run `java CheckpointStorageProbe.java <scratch-parent>` with Java 21 to repeat the two-location comparison. It creates fresh scratch directories and deletes only those files/directories it created; it never opens a live journal.

![Speech continuing after entrance camera release](evidence/storage-acceptance-2026-12-11/free-camera.png)

Recorded audio remains in the private test pack. No live event or season was launched, no audio pack was published, and no campaign/reward migration occurred.

Spec and Standards reviews of this docs/evidence follow-up found no actionable findings. Reviewers inspected the saved records; they did not rerun the native tests.

## Release boundary

Production storage latency under realistic load, true multi-client late join and independent skip, server-delivered pack accept/decline, final listening and 30–50-player/GPU approval remain separate release checks. Successful disposable-rig tests cannot approve an unknown live storage volume.
