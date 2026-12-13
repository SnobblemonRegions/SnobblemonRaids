# Native server-delivered voice pack acceptance — 2026-12-12

Follow-up: [native activation/reload failures and private Polymer composition](WORLD-BOSS-ACTIVATION-POLYMER-2026-12-12.md) closes the activation-failure test gap. The final approved-registry release bundle remains open; the limitations below describe this earlier run.

Two owned offline graphical clients completed four optional pack-delivery outcomes plus an interrupted-prompt recovery check over loopback HTTP. The candidate viewer's local voice zip was disabled before delivery; its sound-registry entry was absent. The other viewer kept the local pack as an independent control. This tests real vanilla packet, prompt, download, hash-check and application behavior with a private QA voice zip. It does not certify the final generated Polymer release bundle.

## Native outcomes

| Offer | Native feedback and transport evidence | Cinematic behavior |
| --- | --- | --- |
| Accepted | The marked vanilla Yes button was pressed. HTTP GET returned the private zip; the native pack-specific future completed successfully (`APPLIED`) and the previously absent sound appeared. | Both viewers played the normal TEST entrance through the cinematic adapter, with measurable VOICE-only signal per owned Java PID. Removing only this pack stopped candidate speech while the other viewer continued. |
| Declined | The native No button was pressed. The future reported `DECLINED`, the server preference changed to disabled, and no HTTP request was made for that fresh offer. | The client stayed connected, rendered current subtitles and skipped unavailable speech. The other viewer kept speaking. |
| HTTP 503 | The native Yes button was pressed, then the loopback host deliberately returned HTTP 503. The future reported `DOWNLOAD_FAILED`; the sound remained absent. | Captions remained visible, missing-asset fallback retired speech without a start, and the other viewer continued. |
| SHA-1 mismatch | A fresh zip was delivered with HTTP 200 but a deliberately wrong offered hash. The future reported `DOWNLOAD_FAILED`; the sound was not registered. | The same connected, caption-only fallback passed without affecting the other viewer. |

Every offer uses a fresh UUID and zip comment/hash to prevent a cached successful download from hiding a failure. The archive comment changes only the test container; recorded audio bytes and script fingerprints remain unchanged. The native future is armed before the offer and correlated to its UUID. Its original feedback delegate still runs; the client probe never sends a fabricated pack-status packet or plays audio directly.

The extra interruption check disconnects a real client while the native prompt is still unanswered. Its native player generation changes on reconnect, no download occurs, and the private observer resets. `connection-ended` is explicitly an observer lifecycle marker, not a fabricated native final result. The next real offer then reaches `APPLIED` normally.

[Outcome matrix and captures](evidence/server-pack-2026-12-12/native-matrix.json), [run output](evidence/server-pack-2026-12-12/native-run.txt), [installed artifact verification](evidence/server-pack-2026-12-12/verified-artifacts.json), [full gate](evidence/server-pack-2026-12-12/gate-summary.txt), [separate probe build](evidence/server-pack-2026-12-12/probe-build.txt) and [cleanup](evidence/server-pack-2026-12-12/cleanup.json) preserve the evidence.

![Actual native optional-pack prompt](evidence/server-pack-2026-12-12/native-prompt.png)

![Connected caption fallback after decline](evidence/server-pack-2026-12-12/declined-captions.png)

## Fixture boundaries and corrections

The new [server packet fixture](../../validation/radar/resourcepack-server-probe/README.md) is opt-in, permission-4 non-player-source and restricted to the owned loopback endpoint and HTTP host. It offers optional packs and pops only IDs it offered to that same viewer. The client probe answers only the uniquely marked native ConfirmScreen through its real Yes/No button. It records native feedback and sound lookup rather than inserting an application result. The artifact validator rejects both probe packages in the shipping gameplay/client jars.

The Minecraft source connector remained unavailable because of its Node ABI mismatch. Constructor signatures, native prompt callbacks, feedback delegation and disconnect behavior were verified against the exact installed 1.21.1 named jar bytecode before use; the probes compiled and ran against it.

The reused temporary rig was incomplete on restart. A fresh complete copy of the stopped archive, including its already accepted EULA and all 377 hash-verified recovery files, was restored under the persistent local workspace path. No EULA was accepted afresh and no mixed default/old recovery state was repaired in place.

Earlier failed attempts exposed a rejected underscore in capture filenames, a test observer left pending by an unanswered prompt, and restoration racing an in-flight pack removal. The harness now validates filenames, resets observer references on disconnect, reports invalid controls without starving captures, and waits for native removal before restoring local selection. Those attempts remain private failed evidence, not passing outcomes. The complete final rerun passed, including exact restoration of both clients' original sound options and the candidate's original server-pack policy.

The full gate passed **1,602 tests** with zero failures/errors/skips and all source/resource/artifact/API/mixin/Showdown checks. The separate server probe was explicitly rebuilt. Installed probe class/resource bytes match the final build. Gameplay core and player companion hashes are unchanged; only QA instrumentation/build wiring and artifact-boundary validation changed. The shipping voice manifest remains empty.

Spec and Standards reviews found no actionable findings. Reviewers inspected the source and saved evidence; they did not independently rerun the native tests.

## Cleanup and release work

All offered test packs were popped. The loopback HTTP service shut down. Both local private zips and original audio options were restored, as was the candidate's server policy. Final captures show no owned speech, retained player/world speech references or voice failure. No event, active/staged season or daily launch remained. The delivery fixture is confined to the isolated QA installation; nothing was deployed or published.

The final Polymer bundle, native activation/reload-failure path (`ACTIVATION_FAILED`), CDN/HTTPS/WAN delivery, production storage/load, rights/release-pack approval, final listening and 30–50-player/GPU approval remain open. Four transport/consent outcomes on loopback do not establish production pack readiness.
