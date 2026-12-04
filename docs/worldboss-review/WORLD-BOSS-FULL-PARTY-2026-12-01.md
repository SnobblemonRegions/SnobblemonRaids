# Full-party World Boss rehearsal — December 1, 2026

The private battle driver now decodes Cobblemon 1.8.2's actual singles request: current PP, disabled moves, trapping, forced replacement and each party member's UUID, health and active state. Exhausted/disabled moves are excluded. Forced replacements select a living inactive member from that request. Requests clear after responding and at battle boundaries; undecodable, truncated, unsupported or unexpected packet layouts do not reuse an earlier request.

Packet layout was verified against the pinned `ShowdownActionRequest`, `ShowdownMoveset`, `InBattleMove`, `ShowdownSide`, `ShowdownPokemon`, `SwitchActionResponse` and buffer utility bytecode. The new driver is separate from the original one-Pokémon arena bot. Neither is packaged in the player mod.

## Verification

Seven controller/audit tests cover PP, disabled state, forced replacement, unavailable/trapped actors, native-offered Struggle, malformed/truncated packets, unexpected trailing bytes, rejection of responses without a matching native packet, and transport/uncaught failures. Three real native packets—initial six-member party, forced replacement and exhausted PP—are retained as replay fixtures. All seven tests and the existing 49 World Boss rehearsal/reporting Python tests pass.

A one-player native test confirmed two replacements at the server and observed exhausted PP with no rejected choice. That test ended when the exhausted-PP request arrived; it does not by itself establish a subsequent PP-aware response. The longer mixed-party run supplies that proof.

The first mixed run used five six-Pokémon parties: two level 40, two level 70 and one level 100, including a Blissey-led durable party to exercise PP depletion. All thirty saved Pokémon were checked for the intended species, level and four moves. Actual IVs, natures, abilities and Ascension traits are retained; no optimal-human-controller claim is made.

Across 153.300 active seconds, the first run recorded 4,217 shared HP, or 330.098 DPM per opening player. All five players contributed. A raw-packet audit confirmed 121 requests, 93 move responses, 24 valid switches acknowledged by subsequent native party state, and 19 responses choosing a usable move while another move had zero PP. There were no rejected choices or decoder failures.

This run used the rig's existing 240-second duel limit. At its final acknowledged snapshot, the level-40 players had 80 and 60 Merit, the level-70 players 60 and 50, and the level-100 durable party 50. Combat Merit is capped at 50 per duel; staying in a long-lived party does not bypass that cap. These are partial-event qualification observations, not reward delivery.

## Pacing comparison

The implementation spec selects a provisional 90-second duel limit. A separate paired run reuses the same thirty Pokémon at 90 seconds, rather than generating another cohort. Only the disposable rig configuration is changed temporarily, with an exact backup and automatic byte-for-byte restoration. Native admission still uses its frozen 15-second breather; the legacy JSON breather fields are not the new admission authority.

The 240-second run's rules fingerprint is `655a209d8d7837c0b67b71b14ece525a3e3df3d28af431c5899082fe721a4d96`; the 90-second comparison uses `bd931d5f1365c46b5957eed8bbbd8d8f1ba9f632252c1a66cc20a8f9de97eb15`. They must not be merged into one calibration sample. Battle randomness is not seeded, so an observed damage difference cannot be attributed solely to the timer.

Both runs are reward-free TEST fixtures. No production calibration, balance reference, schedule activation or performance approval follows from these samples. Representative mixed-player duration distributions and human playtests remain necessary.

## Paired results

All thirty Pokémon retain the same UUIDs, species, levels, IVs, EVs, natures, abilities, moves and Ascension traits across the two runs. This was verified from the exact owners' saved party files. HP/PP are healed by normal admission/completion behavior rather than held constant mid-battle.

| Duel limit | Sample seconds | Shared HP dealt | DPM per opening player | Confirmed switches | Responses avoiding exhausted PP | Rejected choices |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 240 seconds | 153.300 | 4,217 | 330.098 | 24 | 19 | 0 |
| 90 seconds | 150.100 | 4,658 | 372.392 | 22 | 7 | 0 |

| Same player/party | Merit at 240 seconds | Merit at 90 seconds |
| --- | ---: | ---: |
| Level 40, Raichu-led | 80 | 80 |
| Level 40, Lapras-led | 60 | 80 |
| Level 70, Gardevoir-led | 60 | 100 |
| Level 70, Corviknight-led | 50 | 90 |
| Level 100, Blissey-led | 50 | 100 |

The 90-second sample reached two qualified players without changing the 100-Merit requirement or the per-duel cap. Ward actions were not performed. These are partial-event observations: 80 or 90 Merit does not establish that a player will fail to qualify later. No live reward was paid by either TEST event.

Keep the design's 90-second limit as the release candidate for further testing. It bounds a durable party's time in one capped-Merit duel and permits another qualification opportunity. Measure future reference DPM against the 90-second fingerprint; do not average these two timer configurations or promote either short sample as production calibration.

The original private configuration was restored byte-for-byte, and preflight again reports the original 240-second rules fingerprint. No event is active and daily scheduling remains disabled. The production configuration has not been changed.

Evidence is retained in `full-party-2026-12-01/`, including both reports, audited raw request logs, exact driver/protocol sources used by the experiments, sanitized Merit receipts and test output. Current driver-source cleanup removed obsolete comments and unused bookkeeping from the borrowed one-Pokémon harness; the packet decoder and action-selection behavior are unchanged. No player gameplay Java, resources or artifacts changed, so the prior Java/full repository gate was not rerun for these developer-tool additions. No commit, push or deployment was performed.
