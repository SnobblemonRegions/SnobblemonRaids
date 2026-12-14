# Cinematic death and respawn verification - 2026-12-11

## Result

The TEST entrance, victory and escape presentations now have native death/respawn evidence on the unchanged player implementation from 10f12e1. All three cases passed. The only Java change is bounded lifecycle diagnostics in the private QA probe, which is excluded from the player companion artifact. No damage protection, scene behavior, camera code, reward, dependency or version policy changed.

![Native before/dead/third-person sequence](cinematic-death-2026-12-11/contact-sheet.jpg)

Earlier checks read Health 20 after kill but did not observe death directly. The new control measured Health, DeathTime, an isolated vanilla deathCount objective and the actual native screen. In the protected arena, kill reported success but health stayed 20, DeathTime stayed zero and the death counter stayed zero. Outside the arena in the overworld, health became zero, DeathTime advanced, the counter incremented and native DeathScreen appeared. Immediate respawn was false and the account's invulnerability flags were false. The arena ALLOW_DAMAGE guard deliberately rejects native damage in its protected columns; it was not removed or weakened.

## Native transition

A temporary, test-player-only function performs a same-tick relocation beyond the protected radius and a native kill in the same dimension. Its selector is limited to WorldBossTester. This keeps protection intact and prevents a server tick between the two fixture commands. It tests the combined range-exit/death transition; it does not independently isolate damage death at an unchanged location inside the protected area.

Each case starts with verified visible authored acting (and a directed camera for entrance), then captures a real DeathScreen and finally native respawn and third-person camera use:

- The test objective records exactly one additional death per case (cumulative 1, 2, 3).
- The client is genuinely not alive; dead ticks increase. Player and world generations remain unchanged up to the dead capture, proving no dimension replacement caused that part of the handoff.
- The entrance camera releases, the finale actor stops, authored actor elapsed becomes inactive, draw/restore counts match and no authored pose remains applied.
- Native respawn replaces the client player object; the world generation stays the same in this fixture. The old scene does not resume after returning to the arena.
- Third-person back view reaches approximately four blocks from the player, with no cinematic override. First-person view is restored for cleanup. This directly checks that the native camera can zoom away from the player after release.

The labelled rehearsals do not create gameplay outcomes. An individual death never fabricates a community defeat or awards a victory. This is one observer client, not a native participant BattleGUI death or a live settlement test.

## Verification and cleanup

Full Windows CI-equivalent gate passed: **1,583 tests (1,459 core + 124 companion), zero failures/errors/skips**. The private diagnostics use reference equality plus bounded counters and write only into requested capture metadata. Native API verification used the pinned Mojmap jar because the Minecraft-dev MCP still fails with its native Node ABI mismatch.

Temporary scoreboard objectives were removed and both keepInventory and doImmediateRespawn were restored to false. The temporary function was hash-verified, removed only from its unique disposable pack directory, and the rig was cleanly restarted without it. Vanilla data-pack reload intentionally invalidates the private simulator until restart; an initial rejected fixture setup was not counted as a passing cinematic case. The completed matrix loaded the function at cold startup and performed no live data-pack reload during cases. The final check confirms the simulator is ready again, no event/season/daily launch is active, artifact hashes match, the player artifact excludes the probe, and the client is alive in first person with no active battle, cinematic override or visual actor. Two successive captures additionally verify the observer settled at entrance (1024.5, 128, 1092.5), with native first-person eye distance below 0.05 and no detached camera.

[Native matrix](cinematic-death-2026-12-11/native-death.json), [arena control](cinematic-death-2026-12-11/arena-control.json), [overworld control](cinematic-death-2026-12-11/overworld-control.json), [final cleanup/artifacts](cinematic-death-2026-12-11/final-checks.json), [test/API verification](cinematic-death-2026-12-11/verification.json), [CI output](cinematic-death-2026-12-11/ci.log), [test-player-only function](cinematic-death-2026-12-11/same-tick-death.mcfunction).

Historical reports retain their original unverified status; this follow-up supplies the new evidence. Raw runtime configs, credentials, cold world backups and raw command logs are excluded.

## Remaining scope

Presentation remains TEST-only. This closes the native observer death/respawn gap for the tested same-dimension range-exit/death transition. Death without a simultaneous audience-range exit, participant battle/death combinations, additional models/resource packs, recorded voice/audio, live dispatch/payouts, target GPU/30-50-player acceptance and final artistic approval remain separate. Cold-login performance approval remains excluded as requested. No production deployment or protection change occurred.

## Standards

Review found zero actionable documented-standard violations or significant baseline smells. The lifecycle diagnostics are bounded and remain in the excluded QA probe. Evidence links resolve and no credentials or runtime configuration copies are included.

## Spec

Review identified one P2 cleanup-evidence gap: the first clean-client capture was still in void recovery. The final checker now explicitly parks the observer at the entrance and requires two successive stable position and native-camera captures. The independent recheck confirmed the correction and zero remaining findings. The combined same-dimension range-exit/death limitation remains explicit.

Findings: Standards 0; Spec 1 corrected, 0 remaining.
