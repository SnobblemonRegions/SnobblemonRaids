# Ward result actor performance - 2026-12-04

## Result

Giratina now reacts to both ward outcomes instead of keeping its ordinary idle animation. A secured ward produces a short binding flinch, then a lowered head, inward wings and delayed tips settling under restraint. A broken ward gathers inward before lifting its head, opening its mouth and flaring its wings. Ward II uses a slightly stronger version of each result. The existing gold binding or red fracture effects remain the environmental score.

[Secured ward animation](ward-result-actors-2026-12-04/success-preview.webp) | [Broken ward animation](ward-result-actors-2026-12-04/failed-preview.webp)

![Native opening/result comparison](ward-result-actors-2026-12-04/contact-sheet.jpg)

## Implementation and safety

Both scores use the existing three-second server cue and the inspected altered-form skeleton. Quintic envelopes stagger head, neck, shoulder, wing and tip motion. The first and second opening scores are unchanged. Actor offsets are additive to native playback; every draw restores exact native joint floats, including signed zero, before a shared model can render again. The existing cue identity resets mantle smoothing for the new score.

The actor adapter now selects opening, secured or broken scores from the already validated cue kind. Entrance choreography retains priority. There are no new entities, particle layers, packets, gameplay effects, state files, dependencies, camera tracks or input hooks. Detail Minimal retains acting; Off draws no authored actor reaction. Expiry, skip, hold and dimension interruption return to native playback without replay. Incompatible skeletons retain the existing native fallback.

## Verification

Full Windows CI-equivalent checks passed: **1,571 JUnit tests (1,458 core + 113 companion), zero failures, errors or skips**. Each outcome first failed a behavior test against the previous native-only result. All six opening/result combinations are sampled at every millisecond for finite deterministic angles below 25 degrees, continuous steps and eased endpoints. Exact bone restoration is tested across both wards and all three cue kinds.

The native rehearsal matrix verifies all four results, natural expiry, unchanged openings, Minimal/Off and skip/hold/dimension cancellation. Sampled actor draw/restore counts match, with no pose left applied after a draw. The first private recording attempt timed out because its capture command included a nonce that the recording command does not accept. A first automatic-result capture also waited too long after receiving an already-visible cue and incorrectly treated its release pose as the peak. Both private helpers were corrected, the latter using reported cue age, and their complete scenarios rerun successfully. The player build did not change for these fixture corrections.

Legitimate duel damage to a synthetic TEST pool then opened actual wards. Ward I completed SUCCESS and selected the secured actor; Ward II completed FAILED and selected the broken actor. Both non-rehearsal cues were captured during their visible score. No ward opening, completion or outcome receipt was injected. Temporary pool/countdown/duel settings were restored byte-for-byte.

A separate ordinary Cobblemon/CobbleRaids battle retained actual BattleGUI through labelled secured and broken visual rehearsals and their cleanup. This checks coexistence with a battle interface; it does not claim the graphical player personally completed both actual World Boss outcomes. Automatic outcome verification used a legitimate protocol fighter with the graphical participant observing.

[Final installed hashes and cleanup](ward-result-actors-2026-12-04/final-checks.json), [Build/install verification](ward-result-actors-2026-12-04/verification.json), [native rehearsal telemetry](ward-result-actors-2026-12-04/native-rehearsal.json), [actual ward receipts/render telemetry](ward-result-actors-2026-12-04/real-ward-telemetry.json), [BattleGUI telemetry](ward-result-actors-2026-12-04/battle-telemetry.json), and [CI output](ward-result-actors-2026-12-04/ci.log) are retained. Still images are unchanged native framebuffers. Animated previews are resized nominal-20fps excerpts from the native capture sequence, with notifications retained; they are not frame-time benchmarks. Private config backups and raw commands remain outside the documentation.

No new Minecraft/Fabric/Cobblemon API was used: the scores reuse the previously verified actor binding, world render path and ward lease. Installed companion/probe hashes match the validated artifacts. The server core was unchanged and its hash was checked before updating the owned test client. SnobblemonClient remains 2.26.0 and AscensionLib 1.1.1+fabric.

## Production status

Result acting retains the existing isolated Giratina TEST prototype scope. No live season, daily launch, live reward payout, commit, push or production deployment was performed. The TEST event was stopped and the owned rig restored to normal effects, viewport and first-person control after testing.

Victory/defeat acting, recorded voice lines, stronger stable phase lighting, live cinematic dispatch and 30-50-player/target-GPU acceptance still need production work. This change does not resolve the optional legacy Halloween adapter compatibility issue or certify every small-window battle control. Final visual approval remains with the owner.
