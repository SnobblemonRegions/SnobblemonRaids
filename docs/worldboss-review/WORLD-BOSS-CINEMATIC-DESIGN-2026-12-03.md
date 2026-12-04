# World Boss cinematics — design and implementation recommendation

December 3, 2026. Research/design only. No cinematic mod installed; no camera hooks, new gameplay pauses, recordings or production changes implemented by this review. Companion source assessment: [cinematic sources](WORLD-BOSS-CINEMATICS-SOURCES-2026-12-03.md).

## Recommendation

Build one server-authoritative event presentation timeline in the existing World Boss system, with a small optional client cinematic director. Everyone sees the same boss, architecture and phase outcome in the real arena. Players may opt into authored camera shots for the entrance and finale. Active combat keeps the native battle camera and controls. A skipped or unavailable camera sequence still leaves the full in-world reveal, voice/subtitles and readable objective cues.

Treat NarrativeCraft as an integration candidate to prove in isolation, not an assumed solution to synchronized community playback. Its [official description](https://modrinth.com/mod/narrativecraft) distinguishes individual-player multiplayer stories from co-op. A camera or story editor cannot by itself establish shared event timing, Cobblemon camera compatibility, recovery semantics or fifty-player capacity. See the cited source assessment before choosing a dependency.

The reviewed [NarrativeCraft cutscene initializer](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/editors/cutscene/CutsceneMakerEditorMaker.java) changes the real player to spectator and teleports them to the playback origin. Its production story path uses this class. This is a concrete integration concern for bubble membership, ward actions and native battle cameras, not proof that NarrativeCraft is broken. Its server playhead packets also do not by themselves prove synchronized client playback. The current recommendation is therefore our own view-only runtime, with NarrativeCraft considered separately for a private authoring/adapter proof. No official camera-track export or converter was verified; one would be new implementation work. The source assessment documents matching platform pins, MIT licensing, cleanup semantics, alternatives and remaining tests.

The memorable hook is that the sanctuary responds to the community: its lights awaken the boss, successful wards visibly bind it, failed wards scar the architecture, and victory leaves a quiet golden aftermath. The camera records the community's real event; it does not replace it with a separate staged fight.

## Verified local foundation and gaps

The implementation inspected is in the nested SnobblemonRaids repository. In the core copy of this document, see [scene playback](../../src/main/java/com/cobbleraids/worldboss/WorldBossScenes.java), [authored scripts](../../src/main/java/com/cobbleraids/worldboss/WorldBossSceneScript.java), [scene ledger](../../src/main/java/com/cobbleraids/worldboss/WorldBossSceneLedger.java), [wards](../../src/main/java/com/cobbleraids/worldboss/WorldBossWards.java), [service authority](../../src/main/java/com/cobbleraids/worldboss/WorldBossService.java) and [voice validation](../../src/main/java/com/cobbleraids/worldboss/WorldBossVoicePack.java):

- `WorldBossSceneScript`: ENTRANCE, VICTORY and ESCAPE; Giratina entrance is 14 seconds, victory 10–11 seconds, escape 8 seconds. Entrance scripts are bounded to 15 seconds and finales to 12. Dialogue varies with awakening and preserves the returning-boss vow.
- `WorldBossSceneLedger`: immutable, persisted transcript/voice identity tied to the campaign/event/character/awakening. Presentation never grants a reward.
- `WorldBossScenes`: per-viewer playback, eligible audience filtering, skip, transcript/replay, effects Full/Minimal/Off, voice volume, owned sound stop and music ducking. Current eligible viewers must be outside a native battle. Entrance offsets can catch up; delayed audio does not pretend to seek. This is not frame-synchronized client cinematics.
- `WorldBossSceneTimeline`: monotonic subtitle cursor; missed lines collapse to the latest due beat rather than a backlog burst.
- `WorldBossWards`: authoritative 70% and 35% crossings; sequential ward windows and actual success/failure receipts. A large hit can cross both thresholds; presentation must follow the opened window serial.
- `WorldBossService`: victory presentation follows secured rewards and persisted outcome; ESCAPE is a natural timeout. Staff cancellation, storage hold and individual duel loss are different states.
- Existing v10 arena/phase fixtures, Distortion Veil, Umbra Mantle, HUD and dedicated void sky provide the actual visual vocabulary. They are not yet one authored cinematic track.
- `worldboss_voice/manifest.json` contains zero recordings. The current catalogue has nine script variants. Film-quality acting, custom showpiece animation, camera control, synchronized phase tracks and final GPU/network approval remain new work.

Keep existing historical receipts valid. Do not silently add a new phase enum to version-1 historical saves or rewrite old transcripts. Phase presentation can use a separate versioned cue keyed by event and ward serial, with save migration only where restart replay needs it.

## Storyboard: The Sanctuary Remembers

Durations below fit existing scripts; they are proposed staging, not claims of implemented animation. Frame shots against the real showpiece's measured pose bounds, not a concept image or a fixed assumed wing span. Paths are authored relative to registered arena anchors, then validated in the actual dimension.

### Entrance: 14 seconds, before combat opens

| Time | Arena action | Optional camera and sound |
| --- | --- | --- |
| 0–3 s | The rose window dims from its normal gold. One violet current travels along the processional inlay toward the central seal. Persistent safety lights remain readable. | Low, slow approach along the entrance axis. A low resonance replaces the busy music; the first subtitle lands immediately. |
| 3–7 s | Current climbs the six architectural ribs in order. The Veil draws inward; a narrow silhouette and two eyes resolve around the real showpiece. | A restrained upward reveal, keeping the cathedral in the composition. First voice line: “You built your sanctuary upon my prison.” |
| 7–11 s | Giratina's mantle opens in a smooth wing-following sweep. Dust and violet fragments travel outward in a shallow ring, without hiding trainers. | One shoulder/three-quarter view, not a fast orbit. A single wing/roar accent; “Did you believe I would never wake?” |
| 11–14 s | The ground traces settle into the readable combat state. Boss name and awakening resolve in the approved HUD treatment. | Ease back to the exact native player view. “Step forward. Let your bonds face the dark.” Control returns before the authoritative battle opening. |

Reveal masking of the showpiece would be a new, explicitly scoped client visual state. Never toggle all Pokémon invisibility, spawn cinematic duel copies, or manipulate the shared boss model separately for each player. If showpiece animation cannot be driven safely, stage the silhouette/lighting around its real idle animation instead of promising a custom wing performance.

### Ward/phase moments: approximately 2–3 seconds, combat stays playable

At the first opened ward, let a violet fracture travel through the seal, bend upward along the ribs and converge on the pylon. Briefly frame the objective in the HUD with a resonant boss line, such as “Then hold your sanctuary together.” No camera takeover, full-screen fade, menu dismissal or extra gameplay invulnerability.

On actual ward success, gold binding filaments tighten toward the boss; the seal rings once and the cathedral returns a warm pulse. On failure, a restrained crimson fissure reaches the next rib and the mantle becomes more agitated. Both paths retain the objective/result text; color and sound alone never carry the information.

At the second opened ward, deepen the void backdrop and draw the mantle closer to the body. Use a new authored contour and a stronger sound motif rather than doubling particle density. A line such as “Your light is thinning” is optional new script work, not one of the nine existing recordings.

Display the authoritative window serial and outcome. If a single hit crosses both thresholds, do not overlap two speeches or play a result for a ward that has not opened. Coalesce cosmetic pulses, never reorder the actual mechanics. On hold, cancel transient phase beats and show the stable held presentation. Recovery restores the correct stable phase without replaying the entrance.

### Community victory: 11 seconds, after the result is secured

| Time | Action | Emotional purpose |
| --- | --- | --- |
| 0–2 s | The final damage resolves through native combat. Begin the cinematic only after authoritative closure and battle cleanup permit it; briefly reduce the music. | Players recognize that their own action ended the event. No fabricated final hit. |
| 2–6 s | Violet strands pull inward along the mantle toward the gate. Gold light reconnects the processional route and ribs. Giratina remains dignified, with no duplicate explosion model. | A powerful being has been repelled through cooperation. |
| 6–9 s | The gate catches the remaining shadow; Giratina delivers the recorded vow. | Preserve character and season legacy: “I will remember every wound. I will return stronger.” |
| 9–11 s | The final shadow recedes. Show the community result and only the viewer's already-secured qualification/reward status. Settle into a warm, quiet aftermath. | Clear payoff, space for celebration and screenshots. |

Use one short community recognition strip for combat/ward/support contributions if supported by real receipts. Do not reduce the finale to a top-damage leaderboard or announce a chase item before its entitlement is secured. Named boss and awakening come from frozen campaign identity. A new seasonal boss gets its own identity; do not carry Giratina's numeral into a different character. A vow to return stronger must not imply unimplemented stat increases.

### Community defeat/escape: 8 seconds, natural timeout only

At 0–3 seconds the seal loses cohesion in a directional violet withdrawal. At 3–6 seconds the boss recedes into the gate with the existing warning, leaving two controlled crimson scars on the ribs. At 6–8 seconds the arena settles to a safe, legible state and presents the real result and any secured participation benefits.

The feeling is an interrupted containment ritual and a reason to return, not a punishment montage. Do not knock back, launch or kill the players for visual drama. Do not award victory colors or title. A trainer losing one private duel is not a community defeat. Staff stop, outage, simulator fault, storage hold and season replacement get neutral recovery/cancellation language rather than the boss mocking a technical failure.

## Camera and audience rules

Use three independent preferences: voice volume, effect intensity, and cinematic camera. Default camera is the native free view until an explicit player preference enables directed scenes. Keep subtitles available independently; a reduced-motion option removes shakes, roll, fast zooms, flashes and large exposure changes. Optional letterboxing must respect GUI scale, safe area and subtitle readability.

A camera is a temporary owned client lease, never a spectator-mode switch or a player teleport. Input to move, Escape/Skip, a native battle starting, dimension change, death, disconnect, resource reload, staff hold or replacement event releases that lease. Only restore a camera/HUD value if the cinematic still owns it; otherwise do not overwrite Cobblemon's newer camera state. A watchdog expiry restores control even if no stop packet arrives. This requires verification against the pinned native camera render path before implementation.

A player skipping affects only their own camera, voice and optional effects. It never cancels a shared ritual, delays combat, changes attendance/Merit or restarts another player's scene. Camera-disabled players see the same core world action. Observers follow the same event timeline without becoming combatants. People elsewhere on the server are not pulled into the scene.

Preflight camera paths and the full viewport, not just the camera point: loaded chunks, wall clipping, all supported GUI scales/aspect ratios and representative Glaceon/Wailord-size parties. Use a small number of smooth, eased shots, no roll and no rapid FOV pumping. If a path or anchor is unavailable, use the native view; do not move a player or synchronously load distant chunks to save a shot.

## Timing, recovery and concurrency contract

The server owns the event/season/ward/outcome and committed scene intent. The client owns interpolation, sound mix and cosmetic rendering. Animation completion must never be a condition for opening combat, delivering rewards or clearing recovery state.

A versioned start/snapshot describes event UUID, character/awakening, scene ID/version, ordered cue sequence, ward serial where applicable, elapsed logical time/duration and verified asset revision. Bind the receiver to the current connection and event. Accept duplicate starts idempotently; reject stale event/sequence/version data and oversized or invalid payloads. No arbitrary commands, file paths, URLs or evaluated scripts arrive in a scene packet.

Maintain a server-to-client time offset estimate and render from a local monotonic clock. Do not resend all keyframes every server tick or start a fresh full scene at each arrival. Late viewers derive the current stable visual state. If enough safe time remains, they may join a current shot at its elapsed time; otherwise retain native camera and show the current subtitle/objective. If the audio engine cannot seek, omit the missed voice segment rather than restart it out of sync. Reconnect never replays a reward announcement as a new entitlement.

Render model pose, mantle, sky and architectural accents from the same scene time where APIs support it. Existing per-viewer server particle loops are a fallback, not the basis for fifty independent copies of the spectacle. Avoid one cinematic NPC per viewer, per-viewer world edits, full floor replacements, shader compilation, texture uploads or audio decoding in a threshold tick. Preload only bounded local assets; a slow/unsupported client falls back without delaying the community.

Scene replays between events are local and explicitly labeled. They must not alter the shared arena's current phase or animate the real boss for other viewers. If a replay cannot be made local without adding a separate renderer, offer the transcript/recorded scene replay later rather than mutate the world.

## Audio and asset production

Record the nine existing variants before extending the catalogue. Make Giratina's performance controlled and resonant: a clear primary voice, a quiet low layer and environmental tail, with Pokémon cry/wing accents around the lines. Keep the words intelligible on ordinary headphones; continuous distortion makes the performance smaller, not more imposing. Record the spoken voice separately from ambience so music can duck cleanly and volume options work.

Supply processed and clean masters, short OGG playback assets, exact cue sheets, performer/redistribution evidence, script fingerprint, file hash and measured duration. The existing voice validator requires a one-second tail margin and bounds each file to 4 MiB. Do not install an unrecorded placeholder as a finished performance. Test quiet music, loud music, voice muted, no resource pack and delayed loading. The complete meaning remains in subtitles.

All custom camera motion, wing animation and model-attached VFX need in-game approval on the pinned Cobblemon renderer and common shader/no-shader configurations. A cinematic mod's generic NPC animation support does not prove it can animate a Cobblemon Pokémon's bones.

## Implementation order and release evidence

1. Prove a single 14-second entrance with one native client, one opt-in camera lease, immediate skip/restore and no camera ownership leak. First verify the actual pinned camera/mixin/API seams. Keep this on a separate private prototype.
2. Verify optional NarrativeCraft playback on the exact modpack only if its source assessment supports a bounded integration. Test two clients first: different start delays, independent skip and simultaneous native battle UI. Reject an integration that needs a second event authority or unstable internals.
3. Author the four arena tracks and stable states, using the existing v10 geometry, receipts and approved visual language. Add phase cues without changing ward scoring or duel rules.
4. Produce final voices/audio and validate their hashes, rights, cue duration, ducking and subtitle timing.
5. Test event interruption at each beat: skip, disconnect/reconnect, hold/recover, timeout, victory settlement delay/failure, restart, staff stop, missing asset, stale packet and season replacement. Test a threshold jump across both wards and delayed/duplicate delivery.
6. Measure 10, then 30 and 50 real native clients with camera/effects combinations. Keep cold login outside the selected performance gates as requested, while retaining its raw evidence. Repeat the existing p95/p99/max-tick/tick-start gates; separately measure client frame times, memory and bytes per second. Set target-device GPU/frame and synchronization tolerances from baseline measurements before approval; these are still open acceptance values, not invented passing numbers.
7. Capture the actual entrance, both ward outcomes, victory vow and timeout from participants and observers. Approve the camera-disabled and reduced-motion versions equally. Only then consider production activation.

The December 3 ten-player run passed post-login server timing before cinematic additions. It is a baseline, not evidence that this proposed work is already performant. Thirty/fifty-player and final graphical acceptance remain open. The next concrete development deliverable should be the isolated entrance proof with correct camera ownership, not a large untested cinematic dependency installation.
