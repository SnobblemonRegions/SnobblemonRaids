# World Boss cohort benchmarks — December 1, 2026

This study measures accepted shared damage from three synthetic five-player cohorts in the owned disposable loopback realm. Each account has one Pokémon, with a preferred attacking move. The level-40, level-70 and level-100 labels organize fixtures; they do not establish the real server's novice/midgame/veteran population distribution. Results are not an approved production reference DPM.

## Method

Every run uses the existing reward-free TEST entry point, current native admission/re-entry policy and a frozen five-player pool. It samples the forced journal plus its matching external head, rather than rounded boss-bar text. Sampling starts after all five first native duels have started and each native request contains its intended move. It therefore excludes the initial admission wave and is not a whole-event completion-time measurement.

Each window spans at least ninety active-clock seconds. The denominator includes all five opening players, including those who deal no damage. Fainting, breathers and re-entry delays inside the window remain part of elapsed time. DPM is accepted shared HP lost during the window, multiplied by 60,000 and divided by elapsed active-clock milliseconds and opening-player count. Fixed-health milli-HP units are converted to HP exactly before the reported rounding.

The portable read-only reporter rejects mixed event/rule/roster identities, changing pools, held/regroup/recovery samples, backwards clocks/health/contributions, noninteger or negative accounting, unknown damage contributors, disagreement between the pool and contribution ledger, exhausted pools and windows under sixty seconds. Zero observed damage remains zero rather than becoming a usable positive reference. It never emits an installable `calibrations` object.

## Fixtures and limits

| Cohort | Pokémon and preferred moves |
| --- | --- |
| Level 40 | Raichu / Thunderbolt; Lapras / Aurora Beam; Arcanine / Flamethrower; Vaporeon / Water Pulse; Umbreon / Snarl |
| Level 70 | Absol / Night Slash; Gardevoir / Moonblast; Flygon / Dragon Claw; Corviknight / Brave Bird; Lapras / Ice Beam |
| Level 100 | Glaceon / Ice Beam; Garchomp / Dragon Claw; Weavile / Icicle Crash; Tyranitar / Crunch; Sylveon / Moonblast |

Native Pokémon snapshots retain the actual movesets, IVs, natures and Ascension profiles. Those traits are not standardized or assumed equivalent between cohorts. The existing bot prefers the requested move and falls back to its native available moves; it is not an optimal human controller or a reliable full-party switcher. A single short window per cohort cannot establish steady-state damage, variance, whole-event duration, ward participation, human behavior or 30/50-player performance. Production calibration still requires representative mixed full-party runs and the remaining performance checks.

The first attempt failed because its fixture check expected the preferred move in the first move slot. The corrected check accepts that move in any native request slot. Failed-attempt output is excluded from the results.

## Verification and operation

The reporter's tests use a worked one-minute example and reject invalid evidence. All 49 existing/new World Boss rehearsal and reporting tests passed. No player Java, resource pack or gameplay artifact changed in this pass; the previously passed Java/full repository gate was not rerun for these Python-only additions.

The native driver is retained outside the distributable source tree at the workspace's `tools/worldboss_arena/measure_cohort_benchmarks.py`. It is restricted to the recorded throwaway rig and loopback ports. It stops each TEST event and disconnects only its generated bot accounts. It checks that the configuration file is byte-for-byte unchanged and that daily scheduling remains disabled. No calibration is installed or season activated.

## Results

| Fixture level | Active seconds | Shared HP dealt | DPM per opening player | Contributors | Native battles started | Rejected-choice messages |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 40 | 92.847 | 227 | 29.339 | 3/5 | 16 | 0 |
| 70 | 93.047 | 3,541 | 456.672 | 5/5 | 11 | 0 |
| 100 | 92.851 | 13,695 | 1,769.932 | 5/5 | 9 | 6 |

All three measurements independently replayed through the final reporter. Exact saved party files verified all fifteen owner identities, single-Pok�mon parties, species, levels and preferred moves; their stats and Ascension traits are retained in the report. One nearby-entity snapshot returned Tyranitar instead of Sylveon. That original response is preserved with a false matching flag; the exact-owner saved-party record is the authoritative metadata.

The level-100 driver received six rejected-choice messages. Those delays remain in the measured window and are not silently removed. This driver behavior is another reason to require a PP-aware full-party controller and mixed human playtests before approving production calibration. The observed level differences support preserving meaningful ward qualification for weaker players; they do not justify scaling rewards by damage or guessing the population mix.

Rules fingerprint: `655a209d8d7837c0b67b71b14ece525a3e3df3d28af431c5899082fe721a4d96`. Loaded gameplay JAR SHA-256: `a31c7f7bd9c00996712d471f0691eac3dfb8b91daf1dc73efe7973e6958f750a`.

Raw sanitized samples, native setup commands, bot logs and verified-party metadata are retained in `cohort-benchmarks-2026-12-01/`. No calibration, schedule or player gameplay artifact was changed. No production deployment, commit or push was performed.
