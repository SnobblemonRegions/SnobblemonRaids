# Victory and escape presentation — 2026-12-03

Later audience continuation: [shared timeline, late arrivals and real reconnects](WORLD-BOSS-FINALE-AUDIENCE-2026-12-03.md) supersedes the missing audience policy below.

Later continuation: [full natural timeout and automatic escape](WORLD-BOSS-NATURAL-TIMEOUT-2026-12-03.md) supersedes the unverified native timeout item below. The original observations remain historical evidence.

Implemented the first independent, camera-free Giratina/v10 finale layer. It plays after normal event cleanup without delaying settlement, retaining the boss, or keeping a battle alive. This continues the [cinematic design](WORLD-BOSS-CINEMATIC-DESIGN-2026-12-03.md) and [earned ward aftermath](WORLD-BOSS-WARD-AFTERMATH-2026-12-03.md). New visual dispatch remains TEST-only; no live deployment, commit or push occurred.

## Authored visual score

| Finale | Presentation |
| --- | --- |
| Victory — 11 seconds | A violet rift marks the real event anchor. Ground filaments draw inward as gold light reconnects the six actual architectural ribs and cathedral rose. Warm moving glints replace the busy combat presentation. The existing first-awakening transcript culminates in “I will return stronger.” The gate and gold traces then recede completely. |
| Escape — 8 seconds | Violet/crimson traces spread away from the anchor, architectural links pull back toward the rift, and the remaining shadow withdraws. It uses no victory gold. The existing escape transcript accompanies the retreat. |

The prototype uses the existing Giratina first-awakening transcript. It does not claim seasonal/frozen-name integration, new recorded acting, or an implemented stat increase behind the returning-boss vow. Existing historical scene scripts and recording fingerprints were not rewritten.

These are world render layers and a short gold-framed result/subtitle treatment. No full-screen flash, camera takeover, input capture, menu dismissal, player teleport or invulnerability is introduced. Players can move, open menus, change subtitle/detail preferences, or skip the scene. Normal battle UI is preserved if another battle is present; a full native battle/finale overlap matrix remains unverified.

![Native finale after a legitimate TEST victory](finale-2026-12-03/natural-victory.png)

The real showpiece is still removed by normal event cleanup. The rift represents its retreat at the saved anchor; there is no duplicate Pokémon or hidden retained actor. Authored body/wing performance and an actor-visible defeat shot remain future work. This pass is intentionally silent: recorded voices are still **0/9**, and final sound design is unfinished.

## Outcome and cleanup safety

`WorldBossFinalePolicy` permits automatic prototype playback only for a closed, secured TEST event. Victory requires a defeated pool and no cancellation/timeout close reason. Escape requires an undefeated pool, the exact TIMEOUT reason and an EXPIRED authoritative clock. An active event, pending settlement, cancellation or technical hold does not qualify. Live dispatch remains explicitly refused by this policy.

The service invokes the guarded presentation callback only after successful final closure flushes. The existing payout, campaign, Worldheart, listener, showpiece and chunk-release ownership paths are retained. A presentation failure cannot gate those paths. The finale has its own anchor and bounded lifetime because the Veil, boss bar, ward aftermath and showpiece are correctly cleaned up when the event closes.

The optional client receives a separate versioned `finale_v1` S2C packet containing bounded identity, anchor, kind, elapsed time and display text. No executable track or economic instruction arrives in that packet. Capability checks keep the companion optional. Current connection/world/player identity, dimension, cue retirement, monotonic sequence handling and the existing 2.2-second refresh watchdog protect playback. The kind cannot change within a cue; expiration/skip cannot be reversed by a later refresh. Resource overlays suppress drawing while the clock continues, but the finale-specific native reload matrix remains open.

Staff stop clears a running finale. Starting a new occurrence invalidates the old one. Leaving the allowed area, death, disconnect, dimension change or invalid state also ends that viewer's playback. A completed event is not polled as a reason to create repeated scenes. Newly arriving viewers are not automatically enrolled into an already-running finale in this first prototype; reconnect/late-arrival policy still needs implementation and acceptance.

## Rehearsal route

While free inside a **closed isolated Giratina TEST arena**, a permission-level-2 player can use:

```text
/cr worldboss scene finale victory
/cr worldboss scene finale escape
/cr worldboss scene skip
```

These previews are explicitly labelled REHEARSAL and change no outcome, reward or historical receipt. Automatic playback from an actual completed TEST event uses the TEST EVENT label. Neither label presents test activity as a secured live community reward.

## Verification

Final full Windows CI-equivalent gate: **1,441 core + 63 companion JUnit tests = 1,504**, zero failures, errors or skips. Eight new pure tests cover terminal eligibility, settlement/active-state refusal, cancellation versus timeout, disabled live dispatch, distinct bounded visual scores, exact deadlines, late snapshots, stale stop messages, skip, connection reset and kind-change rejection. Initial policy, score and clock slices have retained red-before-green logs. Repository source/resource, logging, physical-side, command, mixin and artifact checks passed; whitespace validation passed. The development capture probe was rebuilt separately and is excluded from player artifacts.

The final artifacts passed nine native rehearsal groups: complete victory playback, complete escape playback, Minimal, Off, subtitle toggles/free movement/menu, explicit skip, staff stop, dimension return, and interruption by a new event. All interruption groups remained dismissed through later refreshes. Staff cancellation did not manufacture an escape scene. Full victory samples emitted **465 / 471 / 375** quads, then **0** after completion. Minimal emitted **125**, and Off **0**. Hard caps are **480 Full / 128 Minimal** additional quads per render. These are geometry observations, not GPU/frame-time approval.

A separate run used a real protocol fighter with a legitimate Glaceon party and current legal move requests. It did not invoke force-win or inject damage. An isolated synthetic TEST reference produced a 400-HP opening pool; the original configuration was restored byte-for-byte afterward. Actual damaging moves defeated that pool. The acknowledged journal snapshot recorded TEST mode, inactive state, defeated pool, zero remaining health, secured completion and an empty test reward plan. The graphical observer then received a non-rehearsal victory finale after normal cleanup, saw its later return vow, and had zero finale geometry after the deadline.

The first visual candidates passed behavior checks but read too quietly at arena distance. Six flowing architectural links were added, then their elevated ribbon faces were corrected to face the viewer rather than remain nearly edge-on from the floor. The complete rehearsal suite and legitimate-victory run were repeated on the final build. Earlier candidates and their evidence remain private and were not relabelled as the final result.

See [verification and installed artifact hashes](finale-2026-12-03/verification.json), [native rehearsal telemetry](finale-2026-12-03/visual.json), [legitimate TEST victory](finale-2026-12-03/natural-victory.json), [escape rehearsal frame](finale-2026-12-03/escape-rehearsal.png), and [native return-vow frame](finale-2026-12-03/return-vow.png). Images are unmodified native framebuffers. The dedicated core and primary client artifacts match their built hashes. The rig was cold-backed up and retains its restart history. No TEST event, active season or daily live launch remains enabled; the primary client is available at the arena entrance.

## Remaining production work

The full natural **15-minute timeout-to-escape** path was not run natively in this pass. Escape visuals were tested through the labelled rehearsal route; timeout eligibility was covered by the pure gate and inspected post-closure hook. Live settlement-failure injection and live outcome dispatch were also not exercised. Existing live text/voice behavior is unchanged by the new TEST-only visual path.

Final actor posing, recorded voice/audio, seasonal identity/localization, camera options, late-viewer/reconnect handling, finale reload/focus and native battle overlap, low-distance/shader combinations, multiplayer/WAN and target-client frame-time approval remain open. All authored geometry is still specific to Giratina/v10. Final artistic acceptance remains with the user.
