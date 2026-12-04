# World Boss captions and notifications — 2026-12-03

Implemented the caption safe-area and native notification findings from the [visual audit](WORLD-BOSS-VISUAL-AUDIT-2026-12-03.md). This follows the [camera/HUD polish](WORLD-BOSS-VISUAL-POLISH-2026-12-03.md). The core server artifact, live dispatch, seasons, rewards and history were unchanged. No commit or production deployment was made.

## Player-facing behavior

Entrance and finale captions use Minecraft's font wrapping at its native size. A central safe area leaves room for party portraits and the returning health/hotbar. Longer text pages inside the available height; it does not draw beyond a clamped background. The finale's checked short line now occupies two clear lines at high GUI scale. The renderer reserves additional bottom space when BattleGUI is open, although actual World Boss BattleGUI overlap remains unverified in this pass.

Native notifications defer during the directed entrance or displayed finale. The existing queue is retained; visible toast animation/display timestamps shift on resume so previously visible notifications retain their remaining lifetime. A continuous hold is capped at **14 seconds**, including consecutive cues. User release/menu changes or the scene ending return normal notification rendering; the camera/input lease is unchanged. The cap deliberately takes precedence if staff chain scenes continuously. Non-native notification renderers that bypass ToastComponent are outside this hook.

## Verification

**1,538 JUnit tests passed**: 1,452 core and 86 companion, zero failures/errors/skips. Caption tests cover high GUI scale, bounded paging and battle bottom reserves. Notification tests cover one-time resume offsets, clock rewind/stale time and the continuous-hold ceiling. The final complete Windows CI-equivalent gate passed, including compiled bytecode and artifact checks. The private graphical probe was rebuilt. See [verification.json](captions-notifications-2026-12-03/verification.json) for artifact hashes and log paths.

The native probe's notification clearing was explicitly disabled. A preserved pre-fix companion reproduced both notifications covering the entrance and the visible timer continuing to age. On the corrected build, the pre-existing toast stayed preserved, the second toast remained queued during the directed entrance, and both were displayed afterward. The native visible timer received a **13,990 ms** entrance resume offset. The same unfiltered test exposed finale overlap; after extending the policy to the displayed finale, its timer received a further **5,935 ms** offset on dismissal and the notifications returned. The final caption screenshots contain no notification obstruction.

Native captures checked normal captions at high GUI scale, a 256-character word-wrapped fixture across both pages, and a 256-character unbroken word. Stress text was injected only into the private client's presentation fixture; server-authored scripts were unchanged. Fixture text is not proposed narrative copy. Paging does not extend scene or chapter deadlines: long recorded/localized chapters still require reading-time review.

![Before and after with native notifications retained](captions-notifications-2026-12-03/contact-sheet.png)

## Remaining work

Actor silhouette/acting readability, near-plane and swept-path camera clearance, and hard-skip aura continuity remain open. These were inspected as follow-up areas but were not changed or approved here. BattleGUI caption placement, additional UI overlays, multi-GPU/shader behavior and 30–50-player acceptance still need targeted verification. Recorded voice and phase/defeat actor animation remain separate unfinished work. Cold-login approval remains excluded as requested.

The test scenes were stopped, caption fixtures disabled, and GUI/perspective settings restored. Native captures and previous test-client jars are retained in the owned rehearsal evidence folders.


## Camera, aura and readability follow-up

The subsequent [clearance/aura pass](WORLD-BOSS-CLEARANCE-AURA-2026-12-03.md) adds swept camera clearance, resets wing damping on authored pose changes, and applies scoped wing lighting. The final 1,546-test gate and native checks passed; the detailed release limits and remaining art/framing review are recorded there.
