# World Boss actor framing and battle handoff — 2026-12-04

## Implemented

Giratina holds its bow through the opening wide shot, then lifts its head and neck during the closer camera approach. The head lift finishes around 7.4 seconds. Camera travel, the 14-second deadline, native restoration, and wing/jaw limits remain unchanged.

Finale captions have a compact battle layout: maximum 192 GUI pixels wide, a header starting at y=48, and captions in the y=86–154 region with bottom safety clearance. Once a finale encounters BattleGUI, it retains that layout until its cue ends, preventing the caption dock from jumping when battle cleanup closes the screen. Too-small caption viewports are rejected. Existing world-view caption layout is preserved.

The private capture probe can record a UI sequence beyond camera release and exposes finale layout diagnostics. It does not clear notifications in these final runs.

## Verification

Full Windows CI-equivalent validation passed for 0.8.211-worldboss-playtest. JUnit: 1,549 tests (1,452 core, 97 companion), zero failures, errors, or skips. Added tests cover the delayed head beat, battle caption bounds, and long-caption paging. The old head timing failed the new regression test before the change.

Two actual TEST World Boss duels opened native BattleGUI, at standard and high GUI scale. The preparation entrance was accepted with sufficient time before battle, respecting the existing 15-second admission guard. TEST-only forced victory produced the automatic event finale and closed the real duel. Metadata confirms the battle dock remains latched at y=48 after BattleGUI closes. This does not test interruption of a running battle by a forced entrance.

The final native frames were inspected. The bow-to-lift beat reads clearly, victory text stays separate from its header, and neither the obsolete Ascension HUD nor the missing hud.html error remains. The high GUI-scale fallback still has crowded native controls/log and overlapping top bars: **small-viewport battle UI is not visually approved for release**. The first-time Cobblemon party tutorial toast also remains visible during combat. Notifications were not removed to improve screenshots.

![Native comparison](framing-handoff-2026-12-04/review-sheet.jpg)

[Victory handoff preview](framing-handoff-2026-12-04/victory-handoff.webp)

## Test runtime migration

The rehearsal rig had AscensionLib 1.0.0. Both owned test server and client now use AscensionLib 1.1.1+fabric from main commit 779064c56193e1ea3149d2dfa41c35eb45851776, successful [Build CI run 47236400387](https://github.com/SnobblemonRegions/AscensionLib/actions/runs/47236400387). GitHub's artifact archive digest was verified, and the contained runtime JAR matches the installed files. SnobblemonClient remains pinned to the user's 2.26.0 version. Other organization mods were not comprehensively refreshed in this pass.

Archive SHA256: `4c43d68e81389ed9b0b243995e5b7387848fc0cbdec9d4485bc714210a966a29`.
Runtime JAR SHA256: `4596630d185c5a42c5d7729471bc8257b011b7569b1ceb6b8f00e72a6fcad161`.

The owned rig was stopped before a validated cold backup of its actual rehearsal-world, configuration, and server state. A stale WebGUI auto-HUD setting was disabled because the updated library no longer supplies hud.html. A local WebGUI token secret inadvertently included during config inspection was rotated and reloaded. Private configuration and cold backups are excluded from these report assets.

AscensionLib logs an API 1-versus-2 incompatibility for its optional legacy Halloween Spooky Essence World Boss adapter. Source inspection narrows this to that adapter; core community, Merit, and Worldheart rewards are separate. If Halloween Spooky Essence integration is wanted, migrate the adapter to API 2 qualified recipients and validate eligibility before enabling it. Do not lower the API version to silence the warning.

## Scope and remaining work

The owned test rig is idle: no active/staged season, daily launches disabled, no active World Boss. No live event, live reward payout, commit, push, or deployment was performed. These runs do not confer 30–50-player performance approval, all-GPU approval, recorded voice approval, or final phase/defeat actor-animation approval. High GUI-scale fallback layout remains a concrete visual follow-up.
