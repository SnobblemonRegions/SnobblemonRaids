# Ward phase presentation — 2026-12-03

Later continuation: [real ward scoring, earned aftermath and native recovery](WORLD-BOSS-WARD-AFTERMATH-2026-12-03.md) supersedes the corresponding unfinished real-event and aftermath items below. Earlier observations remain historical evidence.

Implemented the first camera-free phase presentation for the Giratina/v10 TEST arena. This follows the [cinematic design](WORLD-BOSS-CINEMATIC-DESIGN-2026-12-03.md) and [independent entrance playback](WORLD-BOSS-ENTRANCE-INDEPENDENT-2026-12-03.md). It remains a tested prototype, with no live season activation, commit, push or deployment.

## Visual beats

Each beat lasts three seconds and leaves native movement, battle selection and camera ownership intact.

| Actual ward state | Presentation |
| --- | --- |
| Opening | Sweeping violet ground fractures, bright moving points and three flowing links toward the real pylon. A staggered architectural pulse highlights the arena objective. Ward II uses a four-arm contour rather than simply doubling particle density. |
| Success | Larger gold binding strands draw inward outside Giratina's silhouette, with moving warm glints, a reversed rib pulse and a warm rose-window response. |
| Failure | A restrained crimson fracture expands through the same arena vocabulary. It is tied to an actual failed ward window, not a trainer losing a private duel. |

A short gold-beveled status plaque carries the ward numeral and explicit result. Its text remains readable with decorative effects Off; this is objective/result information, not an optional spoken subtitle. The rehearsal route prefixes it with REHEARSAL. No new dialogue, recordings, voice placeholder or stat increase is implied.

The underlying Veil's ground currents quiet during the beat so the new visual motion can read clearly, then return to their stable presentation. The new layer uses the existing textured SILK/MOTE assets, depth testing, smooth envelopes and bounded geometry. It adds no entity, server particle stream, block edit, propagated light or shader requirement. Maximum additional geometry is **480 Full / 112 Minimal quads** per render; Off emits none. These are geometry limits, not frame-time approval.

![Native gold binding rehearsal](ward-presentation-2026-12-03/binding.png)

## Authority and interruption policy

`WorldBossWardPresentation` observes the existing authoritative ward snapshot without changing it. A new opening produces one beat. Meeting the goal early does not announce success: the actual 45-second window must finish and its receipt must say SUCCESS. Cancelled windows do not produce a mocking failure beat.

If damage crosses both thresholds, the observer uses opened-window serials and completion receipts. Ward one's result is queued before ward two's opening; cosmetic playback never delays either ward's mechanics. Duplicate snapshots do not enqueue duplicate beats. First observation, event replacement, clock rewind and hold/recovery establish the current baseline rather than replaying historical openings/results. No existing save schema or transcript receipt is rewritten; these transient cosmetic cues are not economic receipts.

The server adapter is restricted to the enabled Distortion Veil prototype, an active isolated Giratina TEST arena, a matching real ward pylon, a valid clock and non-quarantined event. Automatic beats require ACTIVE combat. Staff hold, invalid state and event cleanup stop transient playback. The bridge runs before the service's storage/control early returns. A separate versioned, capability-gated S2C packet contains only bounded scene identity, ward kind/serial, elapsed time and relative pylon coordinates.

Client playback binds the connection, world/player identity, event and current Veil metadata. Sequence checks, cue retirement, a three-second lifetime and the existing refresh watchdog prevent stale cues from restarting. A late snapshot joins the current elapsed beat. It cannot acquire a cinematic camera. The entrance takes visual priority over a phase rehearsal. Disconnect, dimension mismatch, death, explicit scene skip and missing matching scene data suppress the presentation. Menus/resource loading can suppress drawing while the short clock continues; the full phase-specific reload/focus matrix remains open.

## Staff rehearsal

Inside the isolated TEST arena during PREPARING, a permission-level-2 player can use:

```text
/cr worldboss scene ward 1 open
/cr worldboss scene ward 2 open
/cr worldboss scene ward 2 success
/cr worldboss scene ward 2 failed
/cr worldboss scene skip
```

The selected visual is shown only to that viewer, explicitly labelled REHEARSAL. It does not fabricate a ward receipt or change health, scoring, rewards, timers or the community's outcome. Finish or skip an entrance rehearsal before requesting a ward rehearsal. Normal Full/Minimal/Off controls apply.

## Verification

Final full Windows CI-equivalent gate: **1,437 core + 55 companion JUnit tests**, zero failures, errors or skips. The eight new pure tests cover ordered threshold-jump playback, history/recovery suppression, actual success versus early goal satisfaction, cancellation/replacement/clock rewind, expanding versus contracting motion, smooth bounded envelopes, late expiry, stale stop messages and connection reset. The initial tracker, score and clock slices have retained red-before-green logs. The first Gradle filter invocation selected the wrong project; corrected root-specific red/green evidence is retained separately. Repository source, resource, logging, dedicated-server boundary, mixin, command and artifact checks passed. Whitespace validation passed.

The final installed artifacts passed **nine native scenario groups**:

1. Ward I opening: actual textured geometry, native view and natural cleanup.
2. Ward II opening: its distinct contour and natural cleanup.
3. Ward II success: gold binding and natural cleanup.
4. Ward II failure: crimson fracture and natural cleanup.
5. Minimal: visible bounded geometry.
6. Off: zero new ritual geometry while the result remains available.
7. Explicit skip: immediate release and no later refresh replay.
8. Staff hold: immediate release and no later refresh replay.
9. A real ordinary CobbleRaids/Cobblemon battle: BattleGUI, normal selection UI and native camera remained active during a labelled ward rehearsal and after its geometry cleared.

The first visual candidate passed behavior checks but was too faint beside the existing Veil. The revised candidate widened the binding contour, added brighter glints and reduced competing ground currents. Native battle inspection also caught the status plaque crowding Cobblemon's movement hint; the plaque was tightened, then the full visual suite and battle check were rerun on the final companion. Earlier evidence is retained without being presented as the final result.

The final source build, dedicated core, primary client core and primary companion hashes agree. [Verification and hashes](ward-presentation-2026-12-03/verification.json), [visual telemetry](ward-presentation-2026-12-03/visual-report.json), [native battle telemetry](ward-presentation-2026-12-03/battle-report.json), and the [native battle frame](ward-presentation-2026-12-03/native-battle.png) are retained. Screenshots are unmodified game framebuffers. The capture probe is development-only and excluded from player artifacts. The owned disposable server was cold-backed up and retains its restart history; no fresh performance certification was inferred from reusing it. The primary client remains available at the entrance. No TEST event or daily live launch is active.

## Remaining work

The nine native cases exercise the labelled visual rehearsal route. The automatic observer's ordering and recovery policies are covered by pure tests and the dedicated-server adapter loaded successfully, but a full native multiplayer run producing real 70%/35% openings and both scored outcomes remains required. The ordinary battle test does not certify World Boss duel/ward scoring or the complete Fractured Wings layout under every battle state.

Persistent success/failure architectural aftermath, any stronger Ward II stable state, live dispatch, seasonal arena/boss generalization, localization, phase-specific reconnect/reload/focus tests, shader/low-distance combinations, WAN/30–50-viewer and target-client frame-time approval remain open. The exact v10 pane geometry is still authored specifically for this arena. Victory/escape visual tracks and recorded acting remain separate work; recordings are still **0/9**. Final artistic acceptance remains with the user.
