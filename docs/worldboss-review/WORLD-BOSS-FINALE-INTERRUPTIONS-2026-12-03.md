# Finale interruptions and battle overlap - 2026-12-03

Later continuation: [frozen cinematic identity and authored awakening chapters](WORLD-BOSS-CINEMATIC-IDENTITY-2026-12-03.md) updates the seasonal-identity item below.

Continues the [shared finale audience](WORLD-BOSS-FINALE-AUDIENCE-2026-12-03.md). TEST-only; no live dispatch, deployment, commit, version bump or new dependency.

## Fixed reload failure

The real native reload reproduced premature retirement: loading blocked packet processing for more than the 2.2-second freshness watchdog, and the still-current finale could not return afterward. Position/dimension remained unchanged and its original 11-second deadline had not elapsed. The failed run is retained at the path recorded in verification.json.

Only the actual client resource overlay now permits the finale clock to tolerate a packet gap. After the overlay closes, a bounded 2.2-second catch-up window allows a fresh snapshot. Scene time keeps advancing throughout; the 8/11-second hard deadline is unchanged. Normal gaps still retire the cue. Stop, skip, dimension/event identity, sequence checks, connection ownership and cue retirement remain in force. Existing entrance callers retain their original strict watchdog; the new lease overload is used only by the finale clock.

Three pure regression tests cover reload timing/hard expiry, bounded catch-up versus normal stale packets, and stop/dimension retirement during reload. The native failure and compile-red test were captured before implementation.

## Final verification

Full Windows CI-equivalent gate: **PASS**. JUnit: **1445 core + 66 companion = 1,511**, zero failures/errors/skips. Matching built/runtime artifact hashes are in [verification.json](finale-interruptions-2026-12-03/verification.json).

| Native case | Observed result |
| --- | --- |
| Completed resource reload | Actual overlay sampled on five captures, then completed. Same cue advanced from 1395 to 6943 ms, with no player movement or camera takeover; zero finale quads after its original deadline. |
| Skip during reload | Scene remained retired after the actual overlay finished and on a later capture. |
| Death and respawn | Server Health was 0.0f; presentation cleared. Actual respawn returned to a live, menu-free view without replay. |
| Ordinary Cobblemon raid battle | Native BattleGUI and server battle stayed active before, during and after the finale; finale quads returned to zero. Battle buttons and battle log remained visible. |

![Native BattleGUI during labelled finale rehearsal](finale-interruptions-2026-12-03/battle-overlap.png)

The death fixture initially proved that arena protection correctly rejects even the kill command. For the actual death test, protection was temporarily disabled through config only on this closed isolated TEST rig, then the original config bytes were restored. No protection behavior was changed in player/server code. The TEST player's respawn was set to the safe arena floor. Raid fixtures were left/despawned; the server was left inactive, daily launches off, no active season, and the primary graphical client returned to the entrance. [Raw native measurements](finale-interruptions-2026-12-03/report.json).

## Remaining scope

This is one graphical client and a labelled visual rehearsal overlapping an ordinary raid, not simultaneous 30-50-player approval or a live World Boss settlement test. Native move-button input after overlap, escape-specific reload timing, forced network loss during reload, and multi-client death/reload combinations were not exercised. Prior real TEST victory, natural timeout and shared-audience evidence remains dated in its original reports; it was not rerun on this client-only correction. Recorded acting remains 0/9; final sound, actor-visible posing, seasonal identity integration and final artistic/live/capacity approval remain open. Cold-login approval remains excluded as requested.
