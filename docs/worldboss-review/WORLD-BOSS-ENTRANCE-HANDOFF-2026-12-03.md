# Giratina facing and camera handoff correction - 2026-12-03

Supersedes the facing/handoff behavior in the [first actor preview](WORLD-BOSS-ENTRANCE-ACTOR-2026-12-03.md). TEST-only; no deployment, commit, version bump or dependency change.

## Reproduced causes

The native red run recorded body/head headings of -101.25 and -59.0625 degrees. The standing showpiece inherited its spawn orientation rather than being directed toward the processional entrance. Its movement lock did not establish a stage-facing heading.

The camera lease also ignored deliberate perspective changes. Both rear and front third-person choices remained under cinematic control. Near the final blend the first-person camera was 0.41044 blocks from the player's eyes while detached rendering was still enabled, so the player's own head could obstruct the view. Movement release already restored normal third-person distance; the failures were perspective ownership and the close blend, not a permanently changed zoom setting.

## Corrections

Only the isolated Giratina TEST/v10 showpiece is directed: yaw is derived from the standing boss to the fixed processional entrance, synchronized across entity/body/head and previous rotations. Its autonomous AI is disabled so it retains that staging. Private combat copies, ordinary raids, other species, legacy roaming bosses and live dispatch are outside this guard.

A perspective change now permanently retires camera ownership for the current cue while preserving the independent actor/world score. Changing back cannot reacquire it through a heartbeat. A genuinely new cue can acquire the camera again. The pose hook no longer renders the player's model when the cinematic camera is within one block of the eyes, including a blend begun from third person. When no cinematic pose exists, the hook leaves vanilla/Cobblemon setup untouched. No player perspective, FOV or zoom option is changed by player-facing code.

## Verification

Full Windows CI-equivalent gate: **PASS**. JUnit: **1452 core + 73 companion = 1,525**, zero failures/errors/skips. Four regression tests cover entrance-facing geometry/invalid anchors, perspective release/new cue behavior, and the reproduced close-head distance policy. Native and unit red evidence preceded implementation.

| Native case | Final result |
| --- | --- |
| Directed facing | Showpiece body/head stayed at 0 degrees toward the entrance across the shots. The corrected image shows Giratina's front. |
| Rear perspective change | Cinematic camera released; native eye distance 4.000 blocks. Actor continued. |
| Front perspective change | Cinematic camera released; native eye distance 4.000 blocks. |
| Natural first-person completion | Camera returned to the native eye position with detached rendering off; no head obstruction in the recorded handoff. |
| Natural third-person completion | Native third-person distance restored at the original deadline. |
| Movement release | Native third-person distance restored without stopping the actor's world score. |
| Ordinary raid control | Directed showpiece serialized NoAI=1b; ordinary raid omitted NoAI, the pinned Mob serializer's false representation. |

The ordinary-raid verifier initially expected an explicit 0b and reported failure. The pinned Mob bytecode confirms NoAI is written only when true. A focused native positive/negative control on the same artifacts verified both cases; the prior report is retained alongside the corrected report. The completed camera checks were not discarded or silently rerun into a different result.

![Corrected facing and handoff preview](entrance-handoff-2026-12-03/entrance-camera-fixed-preview.webp)

The preview uses 289 native captures at nominal 20 fps and a 960x540 review encode. Original PNGs remain in the recorded source prefix. It is not a frame-rate benchmark. [Verification/hashes](entrance-handoff-2026-12-03/verification.json), [native measurements](entrance-handoff-2026-12-03/report.json), [ordinary-AI control](entrance-handoff-2026-12-03/ordinary-ai-control.json).

## Test-rig storage incident

An earlier recording exhausted available disk space, causing failed PNG writes and a STORAGE_FAILURE hold in this isolated TEST event. Capture stopped; 13,926 byte-identical archived compiled-cache files (157,808,757 bytes) were removed only after hash/path checks, retaining references and unique binaries/data. The rig was gracefully restarted and the held TEST event cleared. The installer was also corrected to back up its configured `rehearsal-world` directory rather than assuming `world`; the final cold archive was checked for the actual level.dat and archive integrity. Failed-run evidence and the duplicate-cache audit remain local.

The final recording checks at least 1 GiB free before starting and aborts capture below 512 MiB. Final config bytes match the prior baseline exactly, the event is inactive, daily scheduling is off, no season is active and no storage hold remains. These safeguards and the incident do not establish power-loss or production storage approval.

## Remaining scope

Phase/defeat actor work, recorded acting, final artistic approval, broader resource-pack/mount/battle/camera-mod combinations, and live/GPU/capacity/WAN approval remain open. The fixed heading intentionally follows the existing v10 entrance axis; arbitrary live arena orientation is not introduced. Cold-login approval remains excluded as requested.
