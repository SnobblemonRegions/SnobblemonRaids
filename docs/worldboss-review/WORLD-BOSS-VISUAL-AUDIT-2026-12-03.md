# World Boss visual audit - 2026-12-03

Audited the corrected entrance recording, sampled native PNGs, a fresh high-GUI-scale long-name rehearsal, and the current render paths. Player-facing code was not changed. The 1,525-test build is the prior verified baseline; no new full CI run was needed for this analysis/documentation pass. The layout harness completed its capture successfully; that is not a visual-quality PASS.

## Findings, in recommended work order

### V1 - Fast return travel (P1, observed and measured)

Two native camera samples moved 27.68 blocks/second over 0.505 seconds near the end, compared with about 4.58 blocks/second over the earlier sampled approach. The final composition visibly rushes from a close three-quarter view back to the player. This is rapid travel, not evidence of frame-rate stutter. Redistribute the return travel, start it earlier or finish the authored shot closer to native view. Preserve immediate control for movement, perspective changes and emergency dismissal.

### V2 - Result lost behind a long name (P1, reproduced)

A legal 64-character name with awakening XXXVIII was accepted. At the higher GUI scale, the banner showed the rehearsal prefix and name followed by an ellipsis; CONTAINMENT RESTORED disappeared. The wide banner also covered the upper party-slot portrait. The stored packet still contained the full result, so this is a layout defect rather than lost game state. Reserve outcome space independently, abbreviate only the displayed name, and place the banner within HUD safe areas. The screenshot's actual render dimensions are retained; the fixture requested a smaller window and GUI scale 3, so it must not be represented as a guaranteed 320-pixel-wide GUI measurement.

![Valid long name hides the result](visual-audit-2026-12-03/long-name-high-gui-scale.png)

### V3 - HUD/letterbox pop (P2, observed polish issue)

Frames 274 and 288 show the full cinematic chrome switching directly to party slots, hotbar and large boss HUD. `WorldBossEntranceGuiMixin` cancels native Gui.render while the camera owns the frame; the letterbox is drawn at fixed opacity. Ease the visual chrome out and restore HUD elements coherently while leaving input handoff immediate. Avoid fixing a UI transition by keeping camera ownership after the player asks for control.

### V4 - Actor readability (P2, art-direction assessment)

Dark wing surfaces lose detail against the void sky at several angles; their thin violet edge does most of the separation. The head-lift beat also occurs during the wider part of the shot, reducing the readability of face/neck acting. Prefer restrained separation light behind the silhouette and better coordination of medium framing with that beat. Full-bright materials would flatten the intended shadow treatment. This is a visual assessment, not a newly demonstrated geometry or lighting-engine bug.

### V5 - Notifications masked by the recorder (P1 verification gap)

Pinned Minecraft 1.21.1 GameRenderer bytecode calls Gui.render and later ToastComponent.render. Our cinematic cancellation targets Gui.render only. The private capture probe clears queued toasts during recording and before stills (`VeilCaptureProbe.java:79,124`), so the preview cannot establish an unobstructed real notification stack. Queued notifications have an exposed render path over the scene; an unfiltered native notification occurrence was not replayed in this audit. Verify without that cleanup, then define a bounded display/defer policy. Do not copy the recorder's destructive toast clearing into production behavior.

### V6 - Long caption overflow (P2, code-supported risk)

The entrance and finale clamp subtitle background width but draw the complete centered text without wrapping or fitting (`EntrancePreviewClient.java:113-115`, `FinaleClient.java:55-57`). Current short English lines fit in the checked views. Longer recorded chapters/localization can overflow the panel or screen. Wrap into a bounded readable safe area, and validate actual World Boss BattleGUI transition states separately from ordinary raid UI.

### V7 - Near-plane/path clipping (P2, unverified risk)

The camera guard checks only the center block's collision shape (`EntrancePreviewClient.java:94-96`). An empty center does not establish clearance for the near plane or the travel segment. Test corner/partial-block obstruction and off-center starts within the allowed entrance radius. The current inspected v10 path did not show clipping. Keep obstruction fallback safe; do not move through geometry to hide a cut.

### V8 - Aura lag on hard skip (P2, unverified risk)

WingMotion intentionally smooths distal anchors with up to a 100 ms time constant. Owner/model/filter state survives an actor-only skip, while the model immediately returns to native pose. This can briefly leave distal wisps trailing the old spread-wing pose; current sampled frames did not demonstrate separation. Capture a hard skip at full spread at higher cadence before calling it a defect, and reset filter state on discontinuous pose exit if needed.

## What looked correct in this recording

Directed boss facing and the corrected first/third-person handoff remained correct in the inspected footage. The sampled wing surfaces did not show an obvious new folding fault, and the sampled aura stayed attached during continuous movement. These observations do not replace multi-client, model-pack, mount, battle, GPU or capacity acceptance.

![Entrance contact sheet](visual-audit-2026-12-03/entrance-contact-sheet.png)

## Scope and next order

Recommended next pass: return-motion pacing, semantic result layout/HUD safe areas, then chrome transition and actor readability. Unfiltered notifications should be an approval check alongside that work. The remaining caption/collision/skip-filter risks need targeted reproduction. No fixes are claimed by this audit. The bounded native rehearsal was stopped and its window/GUI setting restored. Live dispatch, actual 30-50-player approval, phase/defeat acting and recorded voice remain open. Cold-login approval remains excluded as requested.


## Follow-up

V1–V3 were addressed in the [camera/HUD polish pass](WORLD-BOSS-VISUAL-POLISH-2026-12-03.md), with a fresh 1,532-test gate and native graphical evidence. Remaining findings above retain their open status.


## Caption and notification follow-up

The subsequent [caption/notification pass](WORLD-BOSS-CAPTIONS-NOTIFICATIONS-2026-12-03.md) addresses native notification deferral and caption safe areas with fresh unfiltered graphical proof and a 1,538-test gate. Actor readability, camera clearance, hard-skip aura continuity and the acceptance limits recorded there remain open.


## Camera, aura and readability follow-up

The subsequent [clearance/aura pass](WORLD-BOSS-CLEARANCE-AURA-2026-12-03.md) adds swept camera clearance, resets wing damping on authored pose changes, and applies scoped wing lighting. The final 1,546-test gate and native checks passed; the detailed release limits and remaining art/framing review are recorded there.
