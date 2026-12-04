# Entrance presentation and camera independence — 2026-12-03

The Giratina/v10 TEST entrance now continues as a world presentation when a player leaves its directed camera. This supersedes the camera-bound lifetime and the corresponding unfinished items in the [timed ritual report](WORLD-BOSS-ENTRANCE-RITUAL-2026-12-03.md). It does not enable live cinematic dispatch, change combat/rewards, install NarrativeCraft, or constitute production approval.

## Player behavior

- Movement or opening a menu releases the camera permanently for that scene. The arena ritual continues on its original clock, with normal controls and HUD. Closing the menu does not pull the player back into a shot.
- Camera-disabled viewers receive the world presentation and current subtitle without acquiring the directed camera. The disabled prototype camera flag is separate from the existing Full/Minimal/Off effects preference.
- A staff catch-up route can add a late viewer to the current scene time. It does not restart the entrance or force a late camera cut. This remains an explicit TEST tool, not automatic live warp/reconnect enrollment.
- The existing saved subtitles preference is included in each presentation refresh. Switching it off hides captions without stopping the visuals; switching it on displays the current line without replaying earlier dialogue.
- Explicit scene skip dismisses both camera and world presentation for that viewer. Other viewers continue. Staff hold/stop, invalid event state, death, disconnect, and dimension changes invalidate the relevant playback.
- A real Cobblemon battle owns its normal camera/UI while the surrounding ritual can finish. Resource reload immediately releases the camera and suppresses temporary rendering while the loading overlay is present. Playback either catches up safely or expires; it never restarts after loading.

![Normal free view with the ongoing ritual and subtitle](entrance-independent-2026-12-03/freeview.png)

## Implementation boundaries

`EntrancePlayback` coordinates independently dismissible presentation and camera leases. Both use monotonic sequence checks, scene/event/dimension identity, the fourteen-second scene limit, and the existing 2.2-second refresh watchdog. Late presentation starts are allowed; late camera acquisition is refused. A dismissed scene cannot reacquire the camera through later refreshes or toggling the local flag. Camera acquisition also requires matching Veil metadata; a cue that arrives before that metadata remains world-only.

The client tick guard releases camera ownership even while menus or the resource overlay interrupt world rendering. Ambient captions retain the normal HUD and avoid drawing over a battle/menu. The server advances presentation cleanup before storage/control early returns, so staff hold cannot leave the rehearsal running until its normal timeout. No player teleport, game-mode mutation, arbitrary remote camera track, extra server entity, or economic action is introduced by this presentation code.

The preference-bearing message uses a separate `entrance_preview_v2` channel and `EntrancePresentationPayload` class. The original v1 packet class, channel and nine-argument constructor remain intact. Constructor regressions cover that boundary; the full old/new server/companion runtime matrix remains unverified. An optional companion without the v2 receiver is refused by the prototype's capability check.

Staff routes remain permission level 2 and isolated Giratina TEST preparation only. New `scene follow <viewer>` shares the source viewer's scene ID and original time. The fixed v10 entrance checks and remaining preparation-time guard remain enforced. Nothing automatically launches this presentation on the live daily schedule.

## Verification

The final full Windows CI-equivalent gate passed: **1,433 core + 51 companion JUnit tests**, zero failures, errors or skips, including six new playback regressions and two packet-constructor compatibility regressions. The stale-packet regression first failed and was fixed before the gate. The repository source, server-side boundary, logging, mixin, resource and artifact validators passed. The private graphical probe was subsequently rebuilt successfully with a fixture-only respawn control; it is excluded from player artifacts. Whitespace validation passed.

Two actual graphical clients on the owned loopback TEST server passed these native scenario groups:

| Group | Observed result |
| --- | --- |
| Free view, movement, subtitles, independent full skip | Camera-disabled viewer retained normal view and rendered ritual geometry/captions. Movement released the other camera; its effects continued through later refreshes. Subtitle off/on worked without rewinding. Full skip removed that viewer's geometry while the other continued. |
| Late dimension arrival | Second viewer arrived from a safe Overworld staging platform and caught up at 8,086 ms, with 540 ritual quads and no camera override. First viewer remained in its directed shot. These asynchronous samples are not a new clock-skew claim. |
| Staff hold | Both viewers lost camera and presentation promptly; later refreshes did not revive them. Server reported HELD. |
| Resource reload | Actual loading-overlay samples showed no camera override and zero ritual geometry. A separate completion check waited until the overlay disappeared, then sampled again two seconds later: no replay or camera reacquisition. This reload outlasted the playback watchdog, so the presentation safely expired. |
| Menu free view | Opening the real pause menu released the camera; closing it restored normal view with the ongoing world effects and no reacquisition. |
| Dimension cleanup | Leaving the realm cleared presentation; returning without a new cue did not resurrect it. |
| Native battle handoff | An ordinary CobbleRaids/Cobblemon battle reached `BattleGUI`, `nativeBattle=true`, and no cinematic override. The same sample retained 150 world ritual quads at 13,130 ms; the independent second viewer remained directed. This is not a world-boss phase/duel certification. |

The main suite, separate native battle check, and separate completed-reload check all finished PASS. [Verification and installed artifact hashes](entrance-independent-2026-12-03/verification.json), [main captures and telemetry](entrance-independent-2026-12-03/independent-report.json), [battle handoff](entrance-independent-2026-12-03/handoff-report.json), and [completed reload](entrance-independent-2026-12-03/reload-report.json) are retained with selected unmodified framebuffer captures. These are native observations, not generated mockups.

Earlier unsuccessful attempts are retained in private build logs: the first late-arrival fixture used an unfloored Overworld destination and died; subsequent harness fixes addressed client readiness, health parsing and the exact catch-up command acknowledgement. The final run used a real safe staging platform and an acknowledged respawn. No failed evidence was relabeled as passing.

Disk exhaustion initially prevented creating another rig. Only hash-identical dependency copies from stopped disposable rigs and an incomplete failed copy were pruned, with an audit. The existing cinematic rig was cold-backed up and restarted with its launch history intact. Worlds, configuration, recovery records, original captures, and the capacity reference rig were preserved. The final server/core and both installed client/companion hashes match their built artifacts. The second client is closed; the primary client remains available. No TEST event, active season or live daily launch remains enabled. No commit, push or deployment occurred.

## Remaining release work

Automatic live dispatch and real late warp/reconnect policy; player-facing camera/reduced-motion settings; focus loss, near-plane, low render distance and shader combinations; full mixed-version runtime coverage; 30–50-viewer/WAN and target-client frame-time approval; seasonal identity/localization; authored showpiece posing; phase and victory/escape visual tracks; recorded voice and final audio remain open. Recorded voices are still **0/9**.

This session deliberately makes no performance approval claim. The native battle check logged a 370 ms lobby warning while both capture clients were active. That observation remains in the evidence and was not treated as a passing timing measurement. Cold-login approval remains excluded as requested. Final artistic acceptance remains with the user.
