# Ten-player World Boss rehearsal — 2026-12-03

Result: PASS for the six declared post-login phases on this host, modpack and v10 arena. No production, 30/50-player, human-playtest or client-FPS approval.

The fresh disposable rig copied runtime dependencies and authored test configuration only. It did not copy the earlier world, player data, economy, journal or restart history. The recovery recorder guard was retained. Ten native clients each used six Pokémon in a repeated 2/2/1 mix of level-40, level-70 and level-100 parties. Duel limit: 90 seconds. No graphical observer was connected.

| Phase | p95 ms | p99 ms | Max tick ms | Max tick-start interval ms |
| --- | ---: | ---: | ---: | ---: |
| admission | 4.211 | 8.552 | 43.690 | 53.532 |
| combat | 5.036 | 7.666 | 19.572 | 64.105 |
| hold | 3.625 | 6.328 | 8.936 | 52.880 |
| regroup | 3.236 | 4.292 | 7.640 | 58.927 |
| resumed | 7.655 | 10.400 | 21.816 | 52.181 |
| cleanup | 3.129 | 3.934 | 4.512 | 51.294 |

All phases retained ten actual players, at least 100 complete ticks each, p95 <50 ms, p99 <100 ms, max tick and tick-start interval <=250 ms. Raw initialization samples remain in ticks.json but are excluded from the declared gates at the user's request. No JFR or diagnostic runtime instrumentation was used.

Protocol audit: 223 packets, 162 moves, 34 server-confirmed switches, 18 responses avoiding exhausted PP, zero rejected choices. Exact saved owners' six-Pokémon parties were verified. Shared damage: 8285.0 HP over 125.002 active seconds; this is synthetic evidence, not production calibration.

Staff hold ended all ten duels. Durable regroup preserved shared HP, maximum HP, roster, event identity, active time and automatic-recovery history. All ten fighters resumed native battles after the real two-minute regroup. Cleanup completed; original private config was restored byte-for-byte, daily launches remain disabled and no TEST event remains active.

An earlier interrupted attempt incorrectly expected staff resume to increment the automatic restart-recovery counter. WorldBossClock.resumeByStaff explicitly preserves this counter. The test harness was corrected and now also waits for a newer durable REGROUP acknowledgement. Three regression cases cover this seam; all 55 Python validation tests and 7 native party-protocol tests passed. No gameplay Java changes were made in this pass.

The ten-player evidence supports a separate thirty-player trial. Fifty-player timing, representative production calibration, recorded voice assets and final visual/client performance approval remain open. Nothing was committed, pushed or deployed.

Raw report, full tick samples, request logs, protocol sources and validation output are retained in attendance10-2026-12-03/.
