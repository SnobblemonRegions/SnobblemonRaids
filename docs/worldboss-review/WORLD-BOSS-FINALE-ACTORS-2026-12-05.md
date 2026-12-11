# World Boss finale actors - 2026-12-05

## Implemented

Giratina has two separate smooth terminal performances. Victory lasts eleven seconds: impact, struggle, tightening gold bindings, bow, the existing final vow, and withdrawal into the rift. Escape lasts eight seconds: inward gather, outward wing flare and rise, the existing taunt, then an upward/backward retreat. The portals remain open through their respective departure beats. Existing subtitle timings are preserved; recorded voice acting is not included.

Both performances share one render-only cache of an already verified showpiece, tied to the event and exact world/player/connection identity, expiring on next use/frame after twenty seconds. The gameplay entity is removed at ordinary cleanup. The encore never spawns, registers, revives, ticks or moves an entity, and it refuses a duplicate draw while the original remains present. Missing sources keep the environmental finale and captions. Exact native bone floats are restored after each draw. Camera/player controls and existing BattleGUI remain independent.

No server settlement, journal, reward, payload, dependency, version or live-dispatch policy changed. Automatic presentation remains TEST-only. Full/Minimal preserve the 480/128 supplemental-quad ceilings; these exclude the one native Pokemon mesh. Off draws neither the encore nor finale geometry.

## Evidence

- Final source passed the full Windows CI-equivalent gate: **1,583 tests (1,459 core + 124 companion), zero failures, errors or skips**. [CI](finale-actors-2026-12-05/ci.log), [counts and build hashes](finale-actors-2026-12-05/verification.json).
- Escape native checks passed 28 performance/detail/cancellation/regression snapshots, including retained victory. The ordinary BattleGUI stayed active through the removed-source escape and cleanup. [Native matrix](finale-actors-2026-12-05/native-escape.json), [BattleGUI evidence](finale-actors-2026-12-05/native-battle.json), [unobstructed battle capture](finale-actors-2026-12-05/ordinary-battle-escape.png). Some earlier non-battle rehearsal captures had an inventory open and are not artistic acceptance evidence.
- A genuine **900,000 ms** TEST active clock expired naturally with an idle protocol participant and full 8,000 HP. Only the preparation countdown was shortened; no active deadline, damage, outcome or receipt was injected. The recovered acknowledged journal confirms the same event is EXPIRED/TIMEOUT, inactive, paid, not defeated, remaining zero, full HP, with no reward plan. Temporary config was restored byte-for-byte; no season/daily launch is active. [Terminal receipt](finale-actors-2026-12-05/natural-terminal.json).
- **Automatic timeout visual capture did not pass.** The graphical client closed normally before the near-expiry screenshot request, which timed out. The server completed its natural timeout independently. This failed attempt is preserved, not presented as a visual success. [Failed capture and active-clock samples](finale-actors-2026-12-05/natural-capture-failed.json).
- Review found an expiry-boundary race: repeated cue lookups could become null between calls. FinaleActor and WingAttachments now use checked local cue references, reject negative ages, and reuse the checked cue. A deterministic harness compiled the actual playing() method against a deadline-crossing client stub: the reviewed original throws NullPointerException, the fixed method safely returns false. [Red](finale-actors-2026-12-05/expiry-red.log), [green](finale-actors-2026-12-05/expiry-green.log). This extracted-method harness is not a native render test. The full gate was repeated after the fix; the final guard-only correction was not reinstalled/natively rerun because the graphical client had closed.

The [victory report and animated preview](WORLD-BOSS-VICTORY-ACTOR-2026-12-04.md) retain their historical candidate evidence, including a legitimate automatic TEST victory, reload/reconnect, cleanup and BattleGUI overlap. The final renderer is now shared as FinaleActor; the victory score/bindings remain intact. Minecraft-dev MCP was unavailable due to native Node ABI incompatibility; pinned Mojmap bytecode and decompiled Cobblemon verified the renderer APIs during that work. Escape adds no new external APIs. SnobblemonClient remains 2.26.0 and AscensionLib 1.1.1+fabric.

## Review

Standards: one P2 expiry-boundary finding identified and corrected; independent reviewer recheck confirms zero remaining actionable findings. Spec: zero actionable implementation findings, with automatic visual acceptance explicitly incomplete. No live dispatch or production deployment occurred. This PR should remain draft until the final native timeout visual pass and artistic acceptance.

## Remaining acceptance

Rerun the automatic timeout visual on the final artifact with a persistent graphical client. Native death/respawn remains unverified because the previous protected account stayed at full HP; identity replacement is unit-tested. Live cinematic dispatch, other forms/scales/resource packs, recorded voice/sound, target-GPU/30-50-player acceptance, live payouts and the optional legacy reward-adapter issue remain separate production work. No blanket error-free or release-ready claim is made.

## Follow-up - 2026-12-05

The final committed build now passes the real automatic-timeout visual check. [Actual recording, receipt and cleanup evidence](WORLD-BOSS-AUTOMATIC-ESCAPE-2026-12-05.md) supersede the automatic-visual limitation above. The historical failed attempts remain preserved. Artistic and broader production acceptance remain open; PR #45 stays draft.
