# Native optional resource-pack delivery fixture

This opt-in server probe exists only for isolated Minecraft 1.21.1 rehearsals. It is excluded from the gameplay and player-client jars. The artifact validator rejects its package in either shipping artifact.

Build the separate probes with Java 21:

```
gradlew.bat --offline -PradarSmoke :radar-client:remapSmokeJar :radar-client:remapPackSmokeJar
```

The server fixture requires `-Dcobbleraids.voicePackProbe=true` and `-Dcobbleraids.voicePackProbe.control=<private JSON file>`. It registers permission-4 non-player-source `voicepackqa offer <viewer>` and `voicepackqa pop <viewer>`. It refuses any server binding other than `127.0.0.1:25741`. The bounded control file supplies a UUID and, for offer, a loopback HTTP URL on port 25743 beneath `/voice-qa/<uuid>/voice.zip` plus its SHA-1. Offers are always optional. Pop is limited to a UUID this fixture offered to that exact player; it never sends a global pop.

The HTTP host is a separate private test harness, not this mod. Never use public URLs or expose the server beyond loopback. The private voice zip stays outside the repository, and the shipping voice manifest remains untouched. Use a persistent local workspace directory for the disposable rig; cached temporary runtimes may be incomplete when reused. Restore complete recovery sets from a stopped archive rather than repairing a mixture of newly generated defaults and old journal files.

The client capture probe supports:

- `pack-prompt:<nonce>`: retain the current server policy and request a native prompt on the next offer.
- `pack-watch:<uuid>:<nonce>`: observe Minecraft's native `waitForPackFeedback` future. Only one pending watch is permitted. Disconnect drops the test observer after native connection cleanup; it never fabricates a final result for an interrupted offer. Invalid controls are captured as diagnostics without starving screenshot ticks. The native feedback delegate continues sending real packets; no result is fabricated.
- `pack-accept:<nonce>` / `pack-decline:<nonce>`: press the real Yes/No button only on a ConfirmScreen whose narration contains the fixture's unique marker. These controls cannot answer unrelated dialogs.
- `pack-policy-restore:<nonce>`: restore the recorded server policy using the native server-list save path.

The probe records prompt choice, native final feedback, server policy and a sound-registry lookup selected by `-Dcobbleraids.voicePackProbe.soundPath=<script>_<full-script-hash>`. Existing local voice-pack controls allow proving absence before delivery. No resource-pack payload or status packet is forged on the client, and no recording is played directly by the fixture. Resource-pack delivery tests use the normal TEST presentation adapter. The separate pinned-receipt fixture below covers the registered legacy route.

Keep the HTTP service loopback-only, use fresh pack IDs/hashes for cold failure cases, preserve the accepted EULA and complete recovery set, and restore pack selection, policy and audio options after tests. This fixture does not certify a production Polymer bundle, WAN delivery, rights approval or event attendance.

## Pinned recording with a directed camera

`voicepackqa pinned <first-player> <second-player>` is a separate permission-4, non-player-source command behind the same opt-in and exact loopback binding. It requires two distinct connected, alive arena viewers and an active, non-quarantined Giratina TEST event in PREPARING. A compatible registered first-entrance recording must exist in the private voiced core. Both viewers must have scene voice enabled. Keep the private generated pack selected for its legacy aliases.

The fixture constructs an ephemeral receipt with the actual recording SHA-256, invokes normal `WorldBossScenes.start`, and checks that its registered legacy sound was selected. It then starts the real entrance presentation with the same pinned identity, which disables the unpinned native voice adapter. It prints the cue, script and recording hash only after both starts pass. It does not insert a campaign occurrence or receipt; ledger size is checked before and after. This is deliberately a presentation fixture, not proof of live campaign dispatch. A failed second start can leave the first presentation playing: always skip scenes for **both** viewers and stop the disposable TEST event in the harness `finally` block.

For a distance comparison, pause both participants during PREPARING, place them on clear arena floor around `(1022.5, 128, 1060.5)` and `(1026.5, 128, 1060.5)`, enable the real entrance camera on one client, and disable it on the control. Isolate VOICE in the owned clients without changing system volume. Mute the control client and sample the voice after approximately 2.6 seconds, while captured diagnostics confirm the directed camera is more than 24 blocks from the player, alive/connected, screen-free, with the native TEST adapter inactive. Require signal only from the unmuted process. Repeat with clients swapped, then with both muted. Reject expired or released camera shots rather than counting them as distance coverage. Capture diagnostics and preserve earlier inconclusive attempts separately.

Also verify inactive-event and duplicate-viewer rejection, one viewer skipping while the other remains audible, and muting the remaining voice. Restore client options and selections and the original stopped server recovery set afterward. See the [December 13 evidence](../../../docs/worldboss-review/WORLD-BOSS-PINNED-VOICE-CAMERA-2026-12-13.md). This fixture is excluded from shipping jars and does not certify mono audio, live campaign triggering, battle-camera playback or WAN delivery.

## Real battle handoff

`voicepackqa duel <first-player> <second-player>` starts a real native PvP battle between the two isolated QA viewers. It uses the same permission-4, non-player-source, opt-in, exact loopback, alive/connected/dimension, Giratina TEST/PREPARING and distinct-viewer guards as the pinned fixture. Both viewers must be free of battle, with usable parties. The verified Cobblemon 1.8.2 `BattleBuilder.pvp1v1` overload clones and heals the **battle teams**; it does not heal or replace the stored parties. It reports the real battle ID only if both participants resolve to the same native registry battle. This is not a shared-health World Boss duel or a simulated client battle flag.

Start pinned speech and the directed camera, capture measurable signal and active camera overrides, then invoke this battle fixture. Confirm the real client `nativeBattle` flag, released entrance camera and silence on each client: existing `WorldBossScenes` eligibility intentionally stops entrance speech when a viewer enters battle. Stop the native battle with the verified `stopbattle <viewer>` command. Capture both clients again **before the original 14-second scene ends** to prove that the old camera/voice does not resume merely because battle ended. Check eventual first-person eye position and run a fresh event/cue to confirm later scenes can still acquire control.

Reject inactive events, duplicate viewers and attempts to start a second battle while participants are busy. In a `finally` block, call `stopbattle` for each owned viewer, skip both scenes and stop the disposable TEST event. Preserve rejected or inconclusive trials separately. If a fixture needs a Pokémon, supply it only in the disposable server clone, then restore the complete untouched original recovery set afterward. [Native handoff evidence](../../../docs/worldboss-review/WORLD-BOSS-PINNED-BATTLE-HANDOFF-2026-12-13.md) records the actual bounds. These results do not certify live campaign dispatch, the shared-health duel lifecycle, battle move execution, final listening, WAN delivery or production load.

## Shared-health regression and seasonal receipt seam

`voicepackqa state` reads pool/contribution values, exact owned encounter and native battle identities, native `ended`/actor-choice state, frozen receipt hashes, consumed/playback counts and TEST reward plans. `voicepackqa move <viewer> <move-id>` accepts input only for an active TEST World Boss and that viewer's exact owned native battle. It delegates to Cobblemon's verified `MoveActionResponse` and `BattleActor.setActionResponses`; native legality checks and real Showdown damage remain authoritative. It does not inject health changes or results.

The standard-library regression harness is:

```
python validation/radar/shared_health_native.py --proof <owned-private-fixture> --output <new-output-directory> --moves icebeam freezedry
```

The proof directory supplies `rig-path.txt` and identity-verified `clients.json`; the separate server/client probes must be installed. The server must be inactive, loopback-only and owned by the recorded process. Both QA avatars need ready parties with the selected legal moves and clear arena ground. The harness starts a real TEST event, admits two independent native battles, checks hidden copies and shared accounting, pauses/stops one battle, verifies the peer survives, resumes a fresh duel without health inflation, and stops the event. The native `/stopbattle` regression failed before the STOPPED-event bridge and passed after it. No application dependencies were added. Output folders are never overwritten. The harness independently attempts both owned battle stops and the TEST event stop in `finally`, even if state capture, evidence writing or a peer stop fails. Three failure-injection tests run in both CI entry points.

`voicepackqa dispatch-fixture <first> <second>` is a **fixture seam, not a live launch**. It requires TEST/PREPARING, free connected viewers, a fresh native-staged season with a `qa-` identifier, no active season and no occurrence history. It deliberately constructs a model-only campaign/occurrence context for the existing TEST event with daily launches disabled, records and validates the exact pinned entrance receipt using the registered private recording, durably flushes the journal, and invokes normal `WorldBossScenes.dispatch` twice. Both playback objects must remain identical on the duplicate call. The fixture preserves TEST mode; native seasonal activation/preflight is never changed or reported accepted. The real schedule identity and entrance timestamp are retained, while this seam explicitly supplies its model context ahead of that timestamp. It does not test the wall-clock threshold crossing.

Use the actual season stage/activate commands first to capture the native calibration gate. After dispatch, stop the TEST event and restart the whole isolated server: the receipt pin must survive, consumed count must match the loaded receipt, playback must stay empty, and the unbound fixture occurrence must become `SKIPPED/OFFLINE_PREPARATION`. This intentional orphan tests recovery; it is not a completed live seasonal event. No TEST rewards may appear. A failed fixture setup can leave its model context in the disposable journal; discard that rig rather than repairing or copying it into production. Always restore the untouched original recovery set and client options afterward.

[Shared duels and seasonal-dispatch evidence](../../../docs/worldboss-review/WORLD-BOSS-SHARED-DUELS-SEASONAL-DISPATCH-2026-12-13.md) separates accepted behavior from missing production calibration, untested actual daily crossing/live start, and TEST-gated cinematic rollout.
