# Paired entrance and native battle handoff — 2026-12-03

PASS for the declared private prototype checks. This continues [the first entrance proof](WORLD-BOSS-ENTRANCE-PROTOTYPE-2026-12-03.md). No production deployment, commit or push; no NarrativeCraft dependency installed.

## Shared epoch and scoped controls

The TEST-only staff command now supports `/cr worldboss scene camera with <viewer>`. It validates both viewers before starting either, rejects selecting oneself, and assigns both the same immutable scene UUID, event anchor and server monotonic start time. The existing preparation/entrance/battle/companion gates remain. Each client must still explicitly enable the prototype flag. This is a two-viewer rehearsal route, not an automatic community-wide camera takeover.

Client skip ownership remains local: stopping one viewer removes only that viewer's playback and retires its camera lease. The other viewer continues against the common timeline. A new pure regression exercises two leases sharing a scene identity and verifies one cannot cancel or resurrect the other.

## Native evidence

Two actual graphical Minecraft clients ran with the exact same main/companion/probe/UI mod set, separate game directories, offline identities WorldBossTester/WorldBossWitness and separate capture outputs. They shared a host and loopback server; there was no injected latency or packet loss.

Four samples at approximately 2, 5, 8 and 11 seconds found a maximum **1 ms difference in sampled clock-origin estimates**. Each estimate is capture wall time minus current client scene elapsed time. Both processes use the same host wall clock, at millisecond resolution. This measures local elapsed-clock agreement, not monitor presentation timestamps, exact rendered-frame synchronization, audio skew or clocks on different computers. It cannot approve WAN or fifty-viewer playback. The 100 ms guard used by this private fixture is a provisional local regression threshold, not a validated release target.

Skipping WorldBossTester left WorldBossWitness playing. The skipped client's render-override counter remained unchanged through later heartbeats while the other client's camera continued. Raw captures and metadata are under paired-playback/.

A separate ordinary Giratina raid was then recruited through existing native admin/lobby paths while the reward-free World Boss TEST remained in preparation. The first fixture attempt encountered the Ascension reveal screen caused by granting a test Pokémon; the camera correctly yielded. The final fixture closes that reveal before camera acquisition and waits for the source-verified `battle started=true ended=false` diagnostic.

The final handoff capture shows WorldBossTester's real Cobblemon client battle present, entrance override false and native battle HUD restored; at the same time WorldBossWitness has no native battle and retains its entrance camera. Both remain non-spectators. This proves combined server/client handoff for a real ordinary native battle. It is not a completed World Boss duel, phase transition or battle-logic certification. Ordinary raid rewards were forfeited on withdrawal, the raid bosses were removed, the World Boss TEST was stopped and daily launches remain disabled.

## Validation and boundaries

Full Windows CI-equivalent gate: **1,433 core + 39 companion tests**, zero failures/errors/skips. The command path was first observed failing against the old native server; the shared route then compiled, passed the gate and executed on the new private rig. Native probe changes are confined to the excluded graphical harness: capture time and real Cobblemon client-battle presence. Installed artifact identity for both clients is retained in verification.json. No economic stores or RCON credentials are included.

Thirty/fifty-viewer capacity, real remote-player timing under jitter/loss, late joins/reconnects, resource reload, focus changes, measured client frame/network budgets, reduced-motion settings and final audio/voice timing remain open. Recorded voice catalogue remains 0/9. Timed cathedral/ground/Veil reveal choreography, showpiece animation, public scene dispatch and phase/victory/escape tracks remain further work. This pass verifies the camera foundation; it does not label the entrance experience production-finished.

The secondary owned client is closed after validation. The primary preview client remains available, with no active TEST event.
