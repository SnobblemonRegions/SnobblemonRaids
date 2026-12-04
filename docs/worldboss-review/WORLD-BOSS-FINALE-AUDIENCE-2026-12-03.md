# Shared finale audience — 2026-12-03

Later continuation: [resource reload fix, real death/respawn and native battle overlap](WORLD-BOSS-FINALE-INTERRUPTIONS-2026-12-03.md) updates the interruption items below.

Continues the [finale presentation](WORLD-BOSS-FINALE-PRESENTATION-2026-12-03.md) and [natural timeout verification](WORLD-BOSS-NATURAL-TIMEOUT-2026-12-03.md). This supersedes the earlier missing late-arrival/reconnect policy. TEST-only; no live activation, commit or push.

## Player behavior

A community finale has one saved anchor, cue and monotonic start time. Eligible players entering the arena join its current moment. Reconnecting resumes that moment, subject to the original deadline; it never extends the scene or reruns settlement. A voluntary skip remains dismissed for that scene across reconnects. Death, dimension change, leaving the viewing sphere or disabling audience views dismiss an enrolled viewer. Starting another occurrence or staff stop clears the shared presentation.

New or reconnected viewers are admitted only with at least one second remaining; existing viewers can finish normally. Membership is capped at 75 unique player UUIDs including dismissed members, preventing churn from evicting skip state. Connection identity distinguishes a returning player from their old session. State is transient, bounded to an 11-second victory or 8-second escape; a server restart ends presentation rather than replaying it.

The staff-only `scene finale community victory|escape` route uses a closed isolated Giratina TEST arena and explicitly labels itself REHEARSAL. The existing local preview stays private. Its lifetime is independent of shared expiry. Packets retain the existing `finale_v1` schema. No reward, result, history or world entity ownership was added to presentation. A failed optional send retires that viewer instead of retrying/logging every tick.

## Verification

Full Windows CI-equivalent gate: **PASS**. JUnit: **1445 core + 63 companion**, zero failures/errors/skips. Four pure audience tests cover late entry/reconnect epoch, sticky dismissal/new scene, expiry/cutoff/rewind and 75-member retention.

Two actual graphical clients passed all six acceptance groups on the final matching artifacts:

| Case | Observed result |
| --- | --- |
| Late entry | Same cue; scene ages 3813 / 4158 ms, then both inactive at the original deadline. |
| Real disconnect/reconnect | Primary advanced from 1544 to 3794 ms with the same cue; witness continued. Both expired normally. |
| Skip then reconnect | Primary stayed inactive with zero quads after a real reconnect; witness remained active. |
| Dimension exit and return | Primary stayed dismissed; witness continued. |
| Private preview overlap | Independent staff preview remained active after the shared scene expired. |
| Escape and staff stop | Both received the shared escape; staff stop removed both presentations. |

A legitimate TEST fighter then defeated the synthetic TEST pool through normal Cobblemon combat. The acknowledged journal snapshot was inactive, paid, defeated, zero health, with an empty TEST reward plan before automatic playback. A second graphical observer arrived after closure and saw the same **non-rehearsal** cue at 5722 ms. Both cleaned up at the original deadline. Config bytes were restored exactly; the server was left inactive, daily scheduling off, no active season. The witness was closed; the primary was returned to the arena entrance. These checks are not live reward or combat balance approval.

![Late graphical observer after real TEST victory](finale-audience-2026-12-03/natural-late-viewer.png)

[Verification and artifact hashes](finale-audience-2026-12-03/verification.json), [two-client captures/measurements](finale-audience-2026-12-03/report.json), [natural-victory measurements](finale-audience-2026-12-03/natural-victory.json).

## Remaining release work

Recorded acting remains 0/9, final sound design and actor-visible posing are unfinished, and seasonal/frozen boss-name integration is still open. Final cinematic artistic approval, battle/finale and reload/death overlap matrix, actual 30–50-player/WAN/GPU acceptance, and live settlement/dispatch approval remain open. The prior full 15-minute timeout passed on its recorded earlier build; it was not rerun for this audience-only change. Cold-login approval remains excluded as requested. No claim of zero bugs or overall production approval is made.
