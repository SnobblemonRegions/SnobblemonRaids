# Varied parties and battle UI review

November 29, 2026. Continues the [authored sanctuary review](AUTHORED-PHASE-REVIEW-2026-11-29.md). Private TEST world only; no production deployment, release, commit or push.

## Native six-Pokémon parties

Five fresh physics-enabled native clients received six level-100 Pokémon each, rotating the first slot through Glaceon, Garchomp, Venusaur, Corviknight and Wailord. Each roster also included Snorlax. The existing graphical WorldBossTester joined as a sixth fighter with its existing Glaceon; its party was not replaced or expanded.

The initial trial passed **42 checks**, including all 30 native grant acknowledgements. All five varied leads entered native battles, submitted moves, resolved a turn and received another prompt. The native GUI player entered the sixth battle. The retained active snapshot records **47,285 / 48,000 shared HP**, three damage contributors and six current duels. This does not claim every lead damaged Giratina: status moves, misses and immunities remain native battle behavior.

On event stop, all five bot duels acknowledged teardown. The persisted party stores contained six slots per account, the expected species/level order, 30 distinct Pokémon identities and positive health for every party member. This proves the roster survived this stop/logout path; it does not prove every healing boundary, a forced switch, full-party faint, restart or crash recovery.

Evidence: [initial 42-check report](native/varied-parties/initial-report.json), [original native battle camera](native/varied-parties/battle-before.png).

## Movement-hint overlap and fix

The actual Glaceon battle camera exposed Cobblemon's translated “Press R to move around” hint drawing across the Rift Crown health track. Pinned Cobblemon 1.8.2 bytecode shows `BattleGUI` placing this hint at GUI height/5 and passing it through the concrete `RenderHelperKt.drawScaledText` overload. At the captured 640×360 GUI, that coordinate intersects the authored HUD.

The optional client now moves only `cobblemon.battle.ui.hide_label` below the owned HUD's maximum two-row reservation, with six GUI pixels of separation. It preserves the native translated text, rebound key display and movement action. Ordinary battles, forfeit text, an already-lower hint and the tiny-window native-bar fallback retain their original positions. The optional `@Pseudo` mixin introduces no Cobblemon runtime dependency and contains failures, returning the original coordinate and restoring the native bossbar fallback if the adjustment fails.

Both named-development and intermediary-runtime overload descriptors are explicit, taken from the pinned helper signature. The actual native client verifies the production/intermediary path; the named-development runtime path and Cobblemon-absent graphical startup have not been separately exercised for this new mixin.

The new regression failed before the fix and passes afterward across GUI widths 240, 320, 426, 640 and 1280. These unit cases are coordinate checks, not rendered acceptance at every resolution.

The first updated-client replay completed the native first-turn checks but failed its screenshot assertion: the local relaunch helper omitted the capture JVM flag. Its failed report remains local. The helper now explicitly restores the private capture flags. The final replay reuses the same persisted five parties and records its own report and actual screenshot; no synthetic HP, renderer position or ward-state override was used.

The final replay passed **17 checks**. The actual screenshot shows the movement hint below the bossbar. Comparing the two persisted party snapshots also confirms that all 30 UUID/species/level tuples remain identical across the replay.

Evidence: [final replay](native/varied-parties/final-report.json), [updated battle camera](native/varied-parties/battle-after.png), [verification and artifact identity](native/varied-parties/verification.json).

## Verification scope

The full Windows CI-equivalent gate passed after the client fix: **1,421 core + 31 optional-client tests = 1,452**, zero failures/errors/skips. Four offline geometry/import regressions also passed. The dedicated core remains SHA-256 `2211748264426e1a2c8d1c0f0d5c1883d2f43b2a859a828885d0d1e2c1562cf5`. The updated optional companion is `354477157e8bc56ef0a65d04f4ee025c4bdcd047928add722919a0766238ee68`; versions are unchanged.

The existing Radar graphical harness was **not reopened**, following the user's feedback. Its earlier Iris/Complementary pass belongs to the preceding companion artifact and is not shader approval for this updated companion. The actual sanctuary client and real battle provide this stage's native visual evidence. Final shader, low-resolution and target-hardware frame-time acceptance remain open.

## Remaining arena gates

Native switches and forced switches; full-party faint/recovery paths; varied lead cameras from each player's own view (this stage's GUI camera used Glaceon); crowd placement/admission at 30 and 50; concurrent observer arrivals; arena-specific crash/return recovery; final architecture/visual approval and production calibration. The earlier 50-lane geometry witness is still not capacity certification. No voice recordings or production season were added in this stage.
