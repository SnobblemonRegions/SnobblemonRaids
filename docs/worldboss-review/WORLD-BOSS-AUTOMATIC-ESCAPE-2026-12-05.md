# Automatic World Boss escape verification - 2026-12-05

## Result

The automatic timeout visual now passes on committed source **10f12e1**, including the reviewed cue-expiry guards. The private graphical probe was rebuilt after the pre-push clean, the final companion installed with verified hashes, and the test client relaunched. The server artifact stayed unchanged. No gameplay or Java source changes were needed for this follow-up.

![Actual automatic escape](finale-timeout-2026-12-05/automatic-escape.webp)

One legitimate idle protocol participant and one graphical observer remained in the TEST event while the existing **900,000 ms active clock expired naturally**. Only the preparation countdown was temporarily shortened to five seconds. No deadline, damage, outcome or terminal receipt was injected. Both fixture stop commands (before launch and after the ending) returned no active World Boss; neither ended the event. [Stop-command audit](finale-timeout-2026-12-05/stop-command-audit.json). Periodic actual screenshots checked the client was responding and rendering the native showpiece, avoiding the previous late discovery of a closed client.

The acknowledged terminal snapshot is TEST, inactive, paid, EXPIRED/TIMEOUT, remaining zero, not defeated, with full shared HP and no live reward plan. The ensuing cue is non-rehearsal escape. Native framebuffer captures show Giratina's gather, rise/wing flare, taunt and retreat after removal of the server showpiece, followed by cue expiry and an empty arena. Captured actor draw/restore counts match; no authored bone pose remains applied. The viewer remains alive, in first person with free camera/control, without a detached cinematic camera or menu obscuring the performance. Subtitles and normal HUD are retained.

The native recording is resized to 960x540 and played at nominal 20 fps, including time before expiry and after the ending. It is not a target-GPU or multiplayer performance benchmark. Native notifications are retained. Stills, receipt snapshots and build hashes are linked below.

## Cleanup and evidence

Temporary server config was restored byte-for-byte, the protocol participant disconnected, the viewer returned to the normal entrance, and the rig ends without an active event, active/staged season or daily launches. The final frame contains no encore, ward presentation, authored actor pose or cinematic camera override. Built and installed core/companion/probe hashes match; SnobblemonClient remains 2.26.0 and AscensionLib 1.1.1+fabric. No actor/finale fault lines were found in the client log. The client reports the existing unknown AscensionLib sound event `ascensionlib:world_event.zone` and embedded Chromium CRL verification errors. Those third-party diagnostics remain outside this actor check; this pass does not certify their behavior or provide recorded voice acting.

[Actual timeout receipts and captures](finale-timeout-2026-12-05/natural-timeout.json), [final cleanup, pins and artifact checks](finale-timeout-2026-12-05/final-checks.json), [client installation hashes](finale-timeout-2026-12-05/install.json), [contact sheet](finale-timeout-2026-12-05/contact-sheet.jpg).

The [previous consolidated report](WORLD-BOSS-FINALE-ACTORS-2026-12-05.md) preserves the failed first attempt and the final source's full CI-equivalent **1,583 passing tests**, plus the earlier native matrix and BattleGUI checks. An [intermediate follow-up fixture](finale-timeout-2026-12-05/intermediate-fixture-failure.json) incorrectly aborted when an inventory opened during the idle phase; its health check was corrected to allow menus while waiting and require an unobstructed view only for the finale recording. A [second fixture failure](finale-timeout-2026-12-05/expired-checkpoint-fixture-failure.json) rejected the legitimate EXPIRED-but-still-active checkpoint before settlement finished. Its cleanup called staff stop, so that ending was not counted as automatic-dispatch evidence. The corrected fixture accepts ACTIVE and EXPIRED while waiting for the separate durable inactive/paid closure. These interrupted attempts are not counted as passes. This completed follow-up resolves the final-source automatic visual check; it does not replace or hide the historical failures. No Java source changed in this evidence follow-up; the source gate and native artifact hashes are recorded separately.

## Remaining acceptance

The implementation remains TEST-only. Final artistic approval, recorded voice/sound, native death/respawn, other model forms/scales/resource packs, live dispatch, target-GPU/30-50-player acceptance, live payouts and the optional legacy reward adapter remain outside this pass. No live season or production deployment was enabled. PR #45 remains draft for artistic and production acceptance.

## Standards

Publication review on 2026-12-11 found no actionable documented-standard violations or significant baseline smells. Relative evidence links resolve; diagnostic assets contain no runtime config copies or credential values. Passing checks, historical fixture failures and remaining production scope are distinguished.

## Spec

Publication review on 2026-12-11 found no actionable gaps against the requested final-artifact automatic-timeout check. The receipts, native captures, cleanup checks and no-op stop audit support the stated result. TEST-only scope and outstanding artistic/audio/live/capacity acceptance remain explicit.

Findings: Standards 0, Spec 0; no outstanding review findings in this evidence-only follow-up.

## Lifecycle follow-up - 2026-12-11

[Native observer death and respawn verification](WORLD-BOSS-CINEMATIC-DEATH-2026-12-11.md) now covers entrance, victory and escape during the combined same-dimension range-exit/death transition, with native third-person camera restoration. The prior historical limitation remains above; participant battle/death and death without a range exit remain unverified.
