# Shared-health duels and seasonal dispatch — December 13, 2026

**Fixed a reproduced duel leak.** Native `/stopbattle` ended Cobblemon's battle but left its registered World Boss encounter ACTIVE and its slot occupied. The native regression failed before the change and passes afterward: two separate battles contribute to one fixed pool, stopping one releases only that duel, the peer continues, a fresh duel can be admitted without health inflation, and full event cleanup removes both battles. Hidden copies remain hidden.

**Full live seasonal acceptance remains blocked.** Native season activation correctly rejects the missing/current-fingerprint calibration. Durable receipt dispatch and restart recovery passed through an explicitly labeled TEST fixture. No approved calibration was fabricated, no production gate was weakened, and no live daily launch or theatrical live-cinematic rollout is claimed.

## Reproduction and fix

Two initial trials observed the stale binding after one and then twelve seconds. The repeatable [native harness](../../validation/radar/shared_health_native.py) also failed with `encounterStatus=ACTIVE` and `nativeEnded=true` for the stopped duel, while the other native battle remained healthy. [Red matrix](evidence/shared-duels-seasonal-2026-12-13/native-red.json), [red output](evidence/shared-duels-seasonal-2026-12-13/red-run.txt).

Pinned Cobblemon 1.8.2 bytecode confirms `PokemonBattle.stop()` calls `end()`, which sets `ended` and emits `BATTLE_ENDED` with result `STOPPED`. The raid bridge subscribed only to victory/faint/flee. It now handles **only STOPPED** through the existing registered-raid abort/finalization path, inside its fault barrier. Unregistered PvP is ignored; other native results keep their existing handlers. An already-terminal raid refuses another abort, preserving idempotent finalization. This is a common registered-raid stop fix, verified here through owned World Boss duels.

The native regression exercises the actual server, two real clients, native action validation and real Showdown damage. No health/result injection or client battle-flag simulation is used. It is the behavioral regression at this Minecraft-bound seam; no Boolean-wrapper unit test substitutes for it. The shortened diagnostic preparation was eight seconds **only in the disposable configuration**. Final green acceptance restored the original sixty-second fixture preparation; neither timing is production calibration.

## Native shared-health acceptance

| Check | Observed |
| --- | --- |
| Opening | Two distinct encounter IDs and two native battle IDs; fixed HP 16000. |
| Real move input | Tester Ice Beam contributes 332; Witness Freeze-Dry contributes 297; shared damage and the contribution sum match. |
| Invisible copies | Each client reports both owned copies hidden during combat. |
| Independent stop | Stopped duel releases; the original peer battle remains. First successful post-stop observation: 0.015 seconds. |
| Re-admission | Exactly one fresh encounter replaces the stopped one; max HP stays fixed and no damage is restored or credited twice. Both clients again see exactly two hidden copies. |
| Event stop | No owned duels, both clients out of battle/alive. |

The cleanup observation is a functional check, **not** tick/p95 or attendance performance approval. [Green matrix](evidence/shared-duels-seasonal-2026-12-13/native-green.json), [green output](evidence/shared-duels-seasonal-2026-12-13/green-run.txt).

![Real shared-health World Boss combat](evidence/shared-duels-seasonal-2026-12-13/shared-damage.png)
![Only the stopped viewer leaves battle](evidence/shared-duels-seasonal-2026-12-13/independent-stop.png)
![Fresh duel after re-admission](evidence/shared-duels-seasonal-2026-12-13/rejoined.png)

## Seasonal gate and durable dispatch seam

The actual native stage command commits `qa-dispatch-20261213`. Native activate then returns: “measured calibration is missing or its rules fingerprint changed; use /cr worldboss preflight.” The staged identity remains staged, with no active season, daily launch or occurrence created by that rejected activation. [Preflight/activation](evidence/shared-duels-seasonal-2026-12-13/preflight.txt), [season matrix](evidence/shared-duels-seasonal-2026-12-13/season-dispatch.json).

The separate `dispatch-fixture` command deliberately supplies a **model-only campaign/occurrence context for an already running TEST event**, with daily launches disabled. It keeps TEST mode, validates the normal scheduled identity/entrance timestamp, records the actual registered voice hash through `WorldBossSceneLedger.record`, commits the journal, then calls normal `WorldBossScenes.dispatch` twice. Both viewer playback objects remain identical on the duplicate call. Both owned processes emit signal and the unpinned TEST voice adapter remains inactive. This tests the journal/recording/dispatch boundary; it does not cross the real daily wall-clock threshold or run native season activation successfully. No cinematic camera is dispatched by this seam.

The pin is `480ce1a6f601af6e8ae53e442584f3a86ad585ffe5b610d4a9f6fd4702b275a3`. Both isolated VOICE peaks were 0.17688. These are per-process signal measurements, not artistic listening approval. System volume and microphone were untouched. [Dispatch output](evidence/shared-duels-seasonal-2026-12-13/season-run.txt).

![Journalled normal scene caption](evidence/shared-duels-seasonal-2026-12-13/journalled-caption.png)

After stopping the TEST event and restarting the complete disposable server, the exact pin remains. Loaded receipt count and consumed count are both one; playback stays empty; the deliberately unbound fixture occurrence becomes `SKIPPED/OFFLINE_PREPARATION`; both meters stay zero; the TEST reward plan stays empty. [Restart matrix](evidence/shared-duels-seasonal-2026-12-13/restart-recovery.json), [restart output](evidence/shared-duels-seasonal-2026-12-13/recovery-run.txt).

## Artifact and release boundaries

The fixed private voiced core retains all twelve private voice namespace entries byte-for-byte and matches all **1,287 nonvoice entry bytes** from the fresh CI-validated public base. Voice Oggs, source performance, private core and pack remain outside public Git. [Core audit](evidence/shared-duels-seasonal-2026-12-13/fixed-core-audit.json), [runtime phases](evidence/shared-duels-seasonal-2026-12-13/artifact-phases.json). The public manifest stays empty. The fixed core’s actual script catalogue was executed from its compiled jar with the pinned Gson runtime. Exact bundle preflight passes for nine recordings/eighteen aliases against the unchanged generated pack. Its receipt retains release/audio-decode approval flags as false. [Exact consistency receipt](evidence/shared-duels-seasonal-2026-12-13/fixed-exact-bundle-receipt.json), [exact runtime catalogue](evidence/shared-duels-seasonal-2026-12-13/fixed-runtime-catalogue.json). The private handoff core/checksums/receipt were updated after backing up the earlier candidate; private media remain unpublished.

Accepted here: actual shared-health damage/ownership, native stop cleanup/re-admission, hidden copies, native stage/activation rejection, frozen receipt persistence, duplicate suppression and no-replay recovery. Not accepted here: live calibration, actual noon/20:00 start/threshold crossing, natural seasonal victory/entitlement settlement, live cinematic visuals, final listening, HTTPS/CDN/WAN delivery or 30–50-player/GPU/load approval. `DistortionVeilPrototype` and entrance/finale cinematic bridges retain their existing TEST rollout restrictions. Cold-login performance remains excluded by the user.

## Restoration, gate and review

The untouched original unvoiced core was hash-verified and restarted with its original complete recovery set. All synthetic season/receipt context and fixture party changes remain only in the discarded-from-use private clone. The two owned clients had their original options restored byte-for-byte before relaunch; only the hash-verified temporary pack was removed. They reconnected alive, out of battle, first person, without camera override or owned speech. The original server has no active event, active/staged season or daily launch. [Restoration](evidence/shared-duels-seasonal-2026-12-13/restoration.json), [restored captures](evidence/shared-duels-seasonal-2026-12-13/restored-captures.json).

Review identified one QA cleanup gap: diagnostic capture or evidence writing could prevent the harness from attempting cleanup. Three failure-injection regressions first failed, then passed after cleanup was made independent; a failed first stop cannot prevent the peer/event stop. The original run error remains primary, and success is reported only after cleanup. These tests are mirrored in local CI and GitHub Actions. [Cleanup red](evidence/shared-duels-seasonal-2026-12-13/cleanup-red.txt), [cleanup green](evidence/shared-duels-seasonal-2026-12-13/cleanup-green.txt). No application dependency was added.

The final full `bash validation/ci_local.sh` gate passed: **1,602 JUnit tests** (1,462 core, 140 client), zero failures/errors/skips, **seven** exact-bundle preflight tests, **three** native-harness cleanup tests, and all existing validators. Unchanged tasks reused outputs where reported. The separate optional probe compiled and the actual graphical native matrix passed above. [Gate summary](evidence/shared-duels-seasonal-2026-12-13/gate-summary.txt), [JUnit counts](evidence/shared-duels-seasonal-2026-12-13/junit-counts.json). Normal pre-push validation is required without bypass.

### Spec

The QA cleanup finding was resolved with independent attempts and red/green failure injection. No remaining actionable findings. The reviewer confirmed the STOPPED bridge matches the reproduced failure and that calibrated live dispatch remains explicitly incomplete. Native/final CI checks were not independently rerun.

### Standards

The same QA cleanup finding was resolved; the new tests are mirrored in both CI entry points. No remaining documented-standard violations or actionable baseline smells. The reviewer checked fault barriers, optional fixture boundaries, restoration and the exact-bundle receipt's false approval flags. Native/final CI checks were not independently rerun.
