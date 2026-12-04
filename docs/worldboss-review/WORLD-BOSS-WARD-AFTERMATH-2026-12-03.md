# Real ward transitions and earned aftermath — 2026-12-03

The Giratina/v10 TEST arena now retains an event-scoped visual aftermath from its actual completed wards. A native run also proved the automatic phase presentation against legitimate duel damage, scoring and recovery. This continues the [ward presentation prototype](WORLD-BOSS-WARD-PRESENTATION-2026-12-03.md); it does not activate live scheduling or grant production approval.

## Player experience

Successful containment leaves quiet gold tracery and warm architectural accents. Failed containment leaves restrained crimson ground scars and accents. Each ward owns alternating banks of the six authored ribs and part of the cathedral rose, so the arena can show a mixed result rather than replacing the whole community's history with one color. These are textured client render layers over the existing arena, not terrain destruction or propagated colored block lighting.

The stable layer follows completed ward receipts. A staff rehearsal cannot earn or change it. Re-entering the realm receives the current environment without replaying an opening or result beat. Scene skip dismisses the transient presentation while the earned environment remains; Full/Minimal/Off controls its decorative rendering. During HELD or REGROUP, the new layer becomes dimmer and still. Returning to ACTIVE restores its quiet motion without replaying the ward cinematics.

The aftermath lasts for the current active event, including its supported recovery. Event end removes it. It is not a permanent world edit, cross-season scar, victory finale, or new gameplay modifier.

![Native arena with real ward I success and ward II failure](ward-aftermath-2026-12-03/stable-results.png)

## Authority and implementation

The dedicated adapter reads the existing completed `WorldBossWards` history and sends a separate, versioned `ward_aftermath_v1` snapshot. Each result is bounded to none/success/failure; cancelled windows remain neutral. The payload also identifies the event, dimension, sequence, active state and held state. It contains no executable track, reward instruction or client-authoritative action. It is capability-gated and restricted to the existing enabled TEST prototype. The original entrance and ward-beat packet formats remain unchanged.

The client matches its current connection, world, dimension and Veil event before rendering. Stale sequence numbers are rejected. A new event replaces the old environment; missing refreshes fade it out through the existing six-second watchdog. Snapshot restoration is independent of the three-second beat clock, so a late arrival or resource reload restores results rather than manufacturing a new cinematic. No existing save format is changed: the authoritative ward history already persists the required results.

The new renderer reuses the established SILK/MOTE textures and v10 pane sockets. Hard caps are **224 Full / 72 Minimal additional quads**; Off emits none. The separate transient beat still has its own **480 / 112** caps. Held state freezes only this new aftermath layer, not every existing environmental animation. No new entity, server particle stream, shader requirement or runtime texture upload is introduced.

## Real native proof

One real protocol fighter with a legitimate Blissey party and one graphical observer exercised the existing Cobblemon battle-choice channel. The driver selected legal moves from current requests with positive PP; it did not inject damage or ward outcomes. The fighter had no visual companion, while the graphical observer had the updated companion.

An isolated **synthetic TEST** reference produced a 1,000-HP opening pool. This was a fixture for reaching thresholds, not a balance calibration or proposed live value. Preparation and duel timeout were also temporarily adjusted only in the owned disposable rig. The original configuration was restored byte-for-byte afterward.

Observed sequence:

1. Real damaging turns crossed 70% and opened ward I. The observer received an automatic opening with `rehearsal=false`.
2. Three legitimate combat-turn receipts met the one-person quorum. Success was announced only after the full authoritative window closed, and the automatic success cue was non-rehearsal.
3. Further real damage crossed 35% and opened ward II. After its opening turn, the driver withheld further choices. It finished below the required charge and failed naturally. The automatic opening and failure cues were non-rehearsal.
4. The three-second beats ended while the mixed earned aftermath remained. Full emitted **215** quads, Minimal **61**, and Off **0** in the captured samples. Scene skip retained the environment. Leaving the realm cleared it locally; returning restored the same results without replaying a phase beat.
5. Staff hold retained the earned results in the dim, still presentation. Actual staff recovery entered the normal **two-minute REGROUP**, then completed and returned to ACTIVE. No recovery clock was shortened or forced.
6. The final acknowledged resumed snapshot retained the same **SUCCESS / FAILED** receipts and exactly **264,000 / 1,000,000 milli-HP** as before recovery. No extra damage, healing or health recalculation was inferred from the visuals.
7. A coordinated real resource reload during REGROUP was sampled with its loading overlay visible and then complete. The same held results returned without camera acquisition or a transient scene replay.
8. Event stop removed the aftermath. The original configuration, disabled daily launches and inactive event state were verified afterward.

The first real-run harness incorrectly waited three seconds before every second-ward capture, including a ward that opened after the first result had already ended. Its missed capture is retained as failed evidence. The wait was corrected to use the first result's actual observation time. A corrected baseline passed before the aftermath changes, and the full extended run passed on the final aftermath artifacts. The simultaneous-threshold-jump ordering case remains covered by the existing pure regression; this native run crossed the two thresholds through separate legitimate actions.

## Build and evidence

Final full Windows CI-equivalent gate: **1,437 core + 59 companion tests = 1,496**, zero failures, errors or skips. Four new pure aftermath tests cover stable restoration, stale snapshots, held results, event replacement, expiry/stop, connection reset and malformed result ordering. The first slice has retained red-before-green evidence. Repository source/resource, logging, physical-side, mixin, command and artifact checks passed. Whitespace validation passed. The development-only graphical probe was rebuilt separately and is excluded from player artifacts.

The final dedicated core and primary client core/companion hashes match the built artifacts. See [verification and resumed-state hashes](ward-aftermath-2026-12-03/verification.json), [real ward and recovery telemetry](ward-aftermath-2026-12-03/real-wards-report.json), [completed resource reload](ward-aftermath-2026-12-03/reload-report.json), [held aftermath](ward-aftermath-2026-12-03/held-aftermath.png), and [resumed aftermath](ward-aftermath-2026-12-03/resumed-no-replay.png). Images are unmodified native framebuffers.

The owned cinematic rig was cold-backed up before installation and retains its restart history. Disk maintenance removed 49,715 byte-identical compiled-class copies from inactive archived builds, reclaiming 248,377,723 bytes with an audit; original jars, source, reports, worlds and captures were retained. The primary graphical client remains at the arena entrance. No TEST event, active season or daily live launch is enabled. No commit, push or deployment occurred.

## Remaining release work

This proves a one-fighter functional path, not 30–50-player attendance, gameplay balance, WAN behavior or GPU/frame-time approval. Actual multiplayer ward quorum/focus/relay combinations, native simultaneous-threshold jumps, process-kill/restart with completed ward presentation, disconnect/reconnect, focus loss, shader and low-distance combinations, localization and arbitrary seasonal arena geometry still need acceptance. The renderer remains authored for Giratina/v10.

Victory/escape visual tracks, authored showpiece posing, final sound design and recorded acting remain separate work. Recordings are still **0/9**. Live cinematic dispatch remains disabled and final artistic acceptance remains with the user.
