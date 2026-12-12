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

The probe records prompt choice, native final feedback, server policy and a sound-registry lookup selected by `-Dcobbleraids.voicePackProbe.soundPath=<script>_<full-script-hash>`. Existing local voice-pack controls allow proving absence before delivery. No resource-pack payload or status packet is forged on the client, and no recording is played directly by the fixture. Cinematic speech still travels through the normal TEST presentation adapter.

Keep the HTTP service loopback-only, use fresh pack IDs/hashes for cold failure cases, preserve the accepted EULA and complete recovery set, and restore pack selection, policy and audio options after tests. This fixture does not certify a production Polymer bundle, WAN delivery, rights approval or event attendance.
