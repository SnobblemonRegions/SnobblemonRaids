# Private World Boss copy visibility — 2026-12-01

The phase-presentation rehearsal exposed a private Giratina duel copy obscuring the ward shrine. This was reproduced with one paused native duel and a fixed normal Adventure camera. The server retained an infinite invisibility effect; the client nevertheless reported the copy as visible. Inspection of the pinned Cobblemon 1.8.2 bytecode found `PokemonClientDelegate` explicitly calling `setInvisible(false)` during its send-out sequence, including a scheduled animation callback.

The optional World Boss companion now receives a bounded server-authoritative set of exact live duel entity UUIDs per dimension. Its entity dispatcher guard suppresses the complete draw of those copies, including their shadows and render layers, independently of Cobblemon's animation flag. The shared showpiece, player Pokémon and ordinary entities are excluded. No combat, placement, health, reward or native animation state is changed.

The new `cobbleraids:hidden_duels_v1` channel is capability-gated and S2C only. Updates refresh at the existing presentation cadence and immediately after a duel starts. The client lease expires after six seconds without a refresh; disconnect and world replacement clear it. Full snapshots replace previous identities, and sequence numbers reject stale snapshots. UUID matching prevents recycled entity IDs from hiding unrelated entities. The payload accepts at most 64 identities, covering the configured maximum of 50 participants. The server checks ownership before publishing a live entity.

## Verification

- The original one-duel native image check failed at 59.6% changed pixels in its fixed ward-view region. After the fix, it passed at 10.1%, below its 18% obstruction threshold. The remaining image change includes the visible trainer and Glaceon; this is an obstruction check, not a pixel-identical assertion.
- Client diagnostics identify exactly one suppressed private copy. The shared showpiece and the player's Glaceon are not suppressed. The framebuffer was visually inspected: the ward shrine is unobstructed.
- Lease regressions cover exact UUID matching, dimension separation, expiry, full replacement, stale updates, revocation and reconnect sequence reset. The new test first failed to compile because its implementation did not exist, then passed; the native image test provides the red/green proof of the actual rendering defect.
- Full repository gate passed: 1,426 core tests and 33 companion tests, with no failures, errors or skipped tests. Source, resource, artifact-boundary, mixin, Showdown and JAR checks passed. Existing UI tests remain 44/44; UI assets were unchanged by this fix.
- Full five-fighter/one-support native presentation rerun passed all 54 checks, retaining nine camera-verified frames. Actual combat crossed the 70% and 35% ward thresholds. Focus and relay were each durably acknowledged once; duplicates were refused, and both receipts survived event stop. Native walking proved the relay route. Gold/violet/crimson/held lighting, staff hold, the two-minute native regroup, resumed timing, staff TEST victory fixture and gold aftermath all passed. This is not proof of a combat-earned final kill or live reward settlement.
- Separate staff entrance, victory and escape previews passed native subtitle-delivery checks and retained framebuffer captures. The final victory vow, “I will return stronger.”, reached the real graphical client. This verifies local rehearsal playback, not live seasonal dispatch. Recorded voice assets remain absent; the code falls back to text and vanilla sound cues. Audible quality was not evaluated.

Evidence is retained under `native/duel-visibility-2026-12-01/`, `native/phase-playthrough-2026-12-01/` and `native/scene-previews-2026-12-01/`. The private operational drivers remain outside the distributable source tree under the workspace's `tools/worldboss_arena/`; they are hard-bound to the recorded throwaway rig.

## Operating limits

Install the matching updated core and World Boss companion for this render guarantee. Clients without the companion retain native invisibility behavior and are susceptible to Cobblemon's reset. The channel does not alter the existing Distortion Veil v1 format or the battle-UI lease.

Only the owned disposable loopback rig was changed, after a clean shutdown and verified cold backup. No production deployment, scheduled event activation, commit or push was performed. TEST victory uses an explicitly labelled staff fixture and does not dispatch live seasonal victory scenes or rewards. Recorded voice assets and production visual/performance approval remain separate release work.
