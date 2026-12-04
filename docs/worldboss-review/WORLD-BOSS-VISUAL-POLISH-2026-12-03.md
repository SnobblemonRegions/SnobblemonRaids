# World Boss camera and HUD polish — 2026-12-03

Follow-up to V1–V3 of the visual audit. Implemented and checked in the owned localhost client. No production deployment, commit, server artifact replacement, live season activation, or reward/history changes.

## Changes

- **Return motion:** the dolly blends back over the final seven seconds instead of two, retaining the 14-second authored deadline. Fixed-reference regression sampling at 16 ms steps reduced maximum return translation from **43.98 to 10.28 blocks/s**. This is an engineering budget for this shot, not a motion-comfort certification.
- **Result readability:** the outcome is derived independently from the packet kind and receives a separate line. Only the displayed identity is shortened. A centered panel leaves 72 logical pixels on each side at supported small GUI sizes; the native legal 64-character name/awakening XXXVIII case retains **CONTAINMENT RESTORED** and clears the party portrait. The payload protocol is unchanged. BattleGUI placement is below its top cards, but that branch was not visually revalidated in this pass.
- **HUD handoff:** quintic cinematic chrome eases in over 500 ms and out over the final second. Early release allows at most 300 ms of cosmetic fade; camera/input ownership releases immediately. Captions rise above returning health/hotbar elements. Resource reload, owner loss and disconnect reset presentation safely.

The native HUD is rendered over a copy of the current world frame during partial fades. This preserves vignette/crosshair destination-dependent blending. The first transparent-target prototype produced an opaque black world near the end and was rejected. The corrected compositor uses a constant RGB blend factor, preserves destination alpha, restores framebuffer/shader/blend/depth/clear state, and allocates a color/depth target only during partial fades. It bypasses capture if another framebuffer is active. GPU/shader-pack compatibility and 4K overhead remain approval work.

## Verification

**1,532 JUnit tests passed** (1,452 core + 80 companion), zero failures/errors/skips. The focused camera regression failed on the old return before the fix. The complete Windows equivalent of `validation/ci_local.sh`, including bytecode/JAR validators, passed on the final tree; the private graphical probe was rebuilt. Exact artifact hashes and log paths are in [verification.json](visual-polish-2026-12-03/verification.json).

The final native entrance recording contains **290 frames**. Sampled late-return intervals reached **9.13 blocks/s**, compared with the earlier audit's 27.68 blocks/s interval; these are different recording samples, not a frame-rate benchmark. A bounded image scan found no nearly black floor frames in the corrected recording, and native handoff images were visually inspected. Movement and third-person changes released camera ownership without reacquisition. A GUI/window resize during the fade rendered correctly after allowing a fresh frame, followed by a normal HUD. The probe's first resize capture was taken in the same tick as framebuffer recreation and was blank; it is retained as a capture artifact, excluded from acceptance, and replaced by the post-render capture. All test scenes were stopped and GUI/perspective settings restored.

![Native entrance preview](visual-polish-2026-12-03/entrance-polished-preview.webp)

![Long legal name preserves result](visual-polish-2026-12-03/long-name-high-gui-scale.png)

## Remaining visual work

V4–V8 remain open: actor silhouette/acting readability; notification behavior without recorder toast clearing; caption wrapping and safe areas; near-plane and swept-path obstruction; hard-skip aura continuity. At high GUI scale the finale caption can intrude into the lower party HUD, so V6 now also needs a caption safe-area check, not just longer translations. The recorder still clears toasts and cannot prove notification acceptance. No new assurance is claimed for World Boss BattleGUI overlap, model/resource packs, multiple GPUs/shaders, WAN or 30–50-player performance. Recorded voice and phase/defeat actor animation are separate unfinished work. Cold-login approval remains excluded as requested.


## Caption and notification follow-up

The subsequent [caption/notification pass](WORLD-BOSS-CAPTIONS-NOTIFICATIONS-2026-12-03.md) addresses native notification deferral and caption safe areas with fresh unfiltered graphical proof and a 1,538-test gate. Actor readability, camera clearance, hard-skip aura continuity and the acceptance limits recorded there remain open.
