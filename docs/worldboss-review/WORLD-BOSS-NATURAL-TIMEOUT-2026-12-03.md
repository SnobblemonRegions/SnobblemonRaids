# Natural timeout and automatic escape — 2026-12-03

The full natural fifteen-minute TEST timeout passed on the unchanged finale build. This closes the native timeout-to-escape gap in the [finale presentation report](WORLD-BOSS-FINALE-PRESENTATION-2026-12-03.md). No production code change, rebuild, live activation, commit, push or deployment was needed for this check.

## Native run

One legitimate protocol participant and one graphical observer remained in the owned loopback Giratina/v10 arena. The participant had a real Blissey party and sent no battle choices. Only preparation was shortened to five seconds; the active clock remained its full **900,000 milliseconds**. No active-time override, force-win, injected damage, forced expiry, hold or recovery was used.

From the first acknowledged ACTIVE snapshot through observed closure, **900.187 seconds** elapsed. The harness retained **188 acknowledged snapshots**, with a monotonic countdown, zero recoveries and an undefeated shared pool. The snapshot-versus-wall-time difference peaked at 1.951 seconds; these observations include persisted-snapshot lag and polling and are not server tick or performance measurements.

Nine private battles started and ended during the run. Earlier individual timeout cycles released and reopened private battles without ending the community event. The participant stayed connected through the test and selected zero actions. The shared pool remained at **8,000 / 8,000 HP**. An independent midpoint framebuffer/telemetry capture confirmed an active event, no finale geometry and no cinematic camera override.

The final acknowledged state was:

| Field | Observed value |
| --- | --- |
| Event active | false |
| Authoritative phase | EXPIRED |
| Close reason | TIMEOUT |
| Remaining active time | 0 ms |
| Pool defeated | false |
| Remaining shared health | 8,000 HP |
| Completion flag | rewards_paid=true, with an empty TEST reward plan |
| Recovery count | 0 |

The empty TEST plan does not certify live payouts or announce a player entitlement. This was an isolated functional test with live rewards and economic outcome listeners disabled.

## Automatic presentation

After secured closure, the graphical observer received the **automatic escape** cue: kind 1, `rehearsal=false`, and the TEST EVENT label. Native samples at approximately 1.56 and 4.57 seconds showed the retreat geometry and current captions, each emitting **471 quads**, within the existing 480-quad Full cap. The later caption was “Next time, bring more than courage.” The scene remained camera-free and non-spectator.

At the post-deadline sample, elapsed time was inactive, captions were absent and emitted finale geometry was **0**. Normal boss/bubble cleanup proceeded independently. No victory scene or victory gold was selected for the undefeated timeout.

![Automatic non-rehearsal escape after natural timeout](natural-timeout-2026-12-03/escape-withdrawal.png)

## Evidence and final state

See [verification, timing and hashes](natural-timeout-2026-12-03/verification.json), [all snapshots and capture telemetry](natural-timeout-2026-12-03/report.json), [active midpoint](natural-timeout-2026-12-03/active-midpoint.png), and [post-finale cleanup](natural-timeout-2026-12-03/cleanup.png). Images are unmodified native framebuffers. The acknowledged terminal snapshot hash is retained; the raw native evidence remains in the private build directory.

The installed dedicated core and primary client core/companion hashes match the previously validated artifacts. That unchanged build passed **1,504 Java tests** and the repository's full Windows CI-equivalent gate; those checks were not unnecessarily repeated for a read-only acceptance run. The only temporary configuration change was restored byte-for-byte and its hash matches the original. No TEST event, active season or daily live launch remains enabled. The primary client remains at the arena entrance.

## Scope remaining

Natural timeout eligibility, closure and automatic escape are now natively verified for this one-participant TEST path. This does not certify live qualified payout/failure injection, timeout combinations with completed wards, multiplayer/WAN or target-client performance. Live visual dispatch, seasonal identity/localization, late arrival/reconnect, actor posing, voice/audio and the remaining cinematic compatibility matrix are still open. Recordings remain **0/9**. Final artistic acceptance remains with the user.
