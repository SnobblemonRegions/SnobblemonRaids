# First ward actor reaction — 2026-12-04



## Result



The first opened ward now gives the real Giratina showpiece a three-second authored reaction, synchronized to the existing event/ward cue. It recoils, raises its head, opens its shoulders and wings into a restrained threat with a brief snarl pose, then eases into the native animation. The existing violet ground fractures, rib pulse and links toward the real pylon remain synchronized with that cue. This adds actor motion to the existing phase presentation; it does not add another particle layer or claim new arena geometry.



[Animated native preview](phase-i-actor-2026-12-04/first-phase-preview.webp)



![Native actor and battle checks](phase-i-actor-2026-12-04/contact-sheet.jpg)



## Implementation and bounds



`WardActorTrack` is an absolute-time additive score over the already inspected altered-form skeleton. Quintic easing bounds its entry, recoil/threat transition, and three-second release. Authored joint offsets remain below 25 degrees. It reuses the verified scoped pose adapter: original native floats are restored after every draw, including signed zero. Unsupported or aliased resource-pack skeletons keep native animation.



The adapter selects this score only for serial I / opening. Ward II and success/failure actor performance are separate work. An entrance score takes priority; each phase cue supplies its own mantle smoothing epoch. This phase does not inherit the entrance-only wing lighting floor. There are no new Minecraft API calls, mixins, payloads, server timers, entities, particles, block writes, dependencies, version bumps, or save schema changes.



The ward status plaque now reserves room for both community health/status caption rows. At normal GUI widths the badge sits beside the central silhouette, beyond the party panel gutter. Unexpectedly wide labels and constrained windows retain a centered fallback; those small-window artistic limits are not claimed resolved. Rehearsal badges keep their explicit REHEARSAL marker with compact outcome wording. During its three-second cue, Cobblemon’s movement hint is placed below the plaque. A separate layout regression test covers narrow and wide GUI widths, non-owned HUD fallback, and unrelated text remaining untouched. The old fixed y=108 placement overlapped the second community row in an actual combat capture; the first spacing correction also crossed the raised head from the common viewing angle, so both candidates were rejected; that candidate was rejected and the final layout rechecked natively.



The reaction observes the existing bounded ward lease, event/showpiece identity, dimension, connection, and effects settings. Full and Minimal play the pose; Off does not apply it. Skip, staff hold and dimension change stop it. The pose itself claims no camera, movement, inventory or menu ownership. No new sound or recorded voice was added; the snarl is an animation pose only. Existing geometry budgets remain 480 Full / 112 Minimal quads, not a frame-time approval.



## Verification



- Full Windows CI-equivalent gate: PASS for 0.8.211-worldboss-playtest. **1,554 JUnit tests: 1,452 core + 102 companion; zero failures, errors, or skips.** The missing actor track first failed its new timing test before implementation. Added coverage checks the recoil/threat/native sequence, every-millisecond continuity and finite bounded angles, invalid cue values, unrelated serial/results remaining native, deterministic sampling, and exact native bone restoration across phase draws.

- Native graphical rehearsal: 19 saved checkpoints cover recoil, threat, release, natural expiry, unchanged Ward II/results, Full/Minimal/Off, and immediate plus later skip/hold/dimension cleanup. Sampled draws equal restores; no pose remained applied after rendering.

- A legitimate protocol fighter dealt real damage to the synthetic TEST pool. The first actual ward opening produced the non-rehearsal actor cue, then ward I completed SUCCESS and ward II completed FAILED. This complete two-result run preceded the title-spacing correction; its actor score is unchanged. The final installed build separately repeated real damage through the automatic first opening, observed natural expiry, and confirmed readable title spacing. No success or phase receipt was injected. The graphical client was an observer in this run, not the protocol fighter. Temporary TEST balance/countdown changes were restored byte-for-byte.

- Separate coexistence check: a real ordinary Cobblemon/CobbleRaids battle retained native BattleGUI and camera while a labelled first-ward rehearsal played, then remained active after actor/effect expiry. This is not an automatic World Boss opening inside Fractured Wings, nor proof of clicking every battle control.

- The clearer labelled preview uses the established farther arena viewing distance. The close-angle rehearsal can place the head behind the top HUD. Native tutorial notifications remain visible; no toast-clearing or edited game framebuffer was used to manufacture acceptance.



[Verification/hashes](phase-i-actor-2026-12-04/verification.json), [native rehearsal telemetry](phase-i-actor-2026-12-04/native-rehearsal.json), [real ward telemetry](phase-i-actor-2026-12-04/real-ward-telemetry.json), and [battle telemetry](phase-i-actor-2026-12-04/battle-telemetry.json), and [final automatic opening](phase-i-actor-2026-12-04/final-automatic-opening.json) are retained. The installed companion/probe hashes match the final native rehearsal, battle, preview, and automatic-opening checks; the earlier complete outcome run’s hashes are recorded separately. Test runtime remains AscensionLib 1.1.1+fabric with the user-pinned SnobblemonClient 2.26.0.



## Release status



This remains within the existing isolated Giratina TEST prototype. No live season or daily dispatch was activated; no live reward payout, commit, push, or deployment was performed. Remaining work includes Ward II and result actor scores, victory/defeat actor performance, recorded audio, small-viewport UI overlap, live cinematic dispatch and target GPU/30–50-player acceptance. The optional legacy Halloween reward adapter issue remains as documented in the preceding framing report. This phase does not resolve or certify those items.



Continuation: [Distinct Ward II actor reaction](WORLD-BOSS-PHASE-II-ACTOR-2026-12-04.md) supersedes the earlier Ward II opening-actor remaining-work item.
