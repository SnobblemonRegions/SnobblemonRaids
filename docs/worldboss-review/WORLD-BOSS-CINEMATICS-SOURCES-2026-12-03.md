# World Boss cinematic tools research — 2026-12-03

Runtime tested: false. NarrativeCraft was not installed or launched; source behavior and documentation were inspected only. Branch URLs are mutable and should be pinned to a release/commit before implementation. No official export/converter from NarrativeCraft camera tracks to our own runtime was verified. Any converter would be new work.

Scope: primary-source assessment for the existing Fabric 1.21.1 / Cobblemon 1.8.2 community event, expected 30 and maximum 50 players. This is research, not an integration, performance approval or compatibility certification. No mod was installed and no gameplay code changed.

## Recommendation

Keep CobbleRaids authoritative for the shared event, outcome receipts and timing. Add a small client presentation runtime for camera, subtitles, audio and the existing Giratina/arena effects. Consider NarrativeCraft as a private camera/storyboarding tool or an optional isolated adapter after a compatibility spike. Do not run fifty independent story sessions as the initial implementation of the live shared event.

This is an engineering inference from the documented per-player architecture and the runtime behavior below. NarrativeCraft is a useful candidate with matching platform pins; the concern is its fit with our event ownership and active Cobblemon battle cameras, not its artistic capability.

## Verified platform and licensing

The published [NarrativeCraft 2.3.3 Fabric release](https://modrinth.com/mod/narrativecraft/version/2.3.3-fabric-1.21.1) targets Minecraft 1.21.1 and client/server environments. Its changelog reports a playback-start crash fix involving another mod; that does not establish compatibility with our particular mods. The Modrinth project’s top-level environment badge says singleplayer only, while its description explains a limited per-player multiplayer mode; read the detailed semantics rather than treating the badge as a co-op guarantee. [Project description](https://modrinth.com/mod/narrativecraft).

The [1.21.1 branch properties](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/gradle.properties) currently identify version 2.3.3, API 4.0.0, Java 21, Fabric API 0.116.6+1.21.1 and Fabric Loader 0.19.3. Those platform pins match the project’s pins. The [Fabric metadata](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/fabric/src/main/resources/fabric.mod.json) declares both main and client entrypoints and depends on Fabric Loader, Fabric API, Minecraft and Java. Matching metadata is necessary, not sufficient, for runtime compatibility.

The [Fabric build](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/fabric/build.gradle) bundles blade-ink, blade-ink-compiler and SnakeYAML and includes its API module. Branch properties pin the former libraries to 1.3.2 and SnakeYAML to 2.6. Exact released JAR contents/transitive duplication must still be inspected before adopting it.

NarrativeCraft’s [MIT license](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/LICENSE) permits modification and redistribution subject to retaining its copyright and permission notice in copies or substantial portions. New commissioned audio, models and art require their own usable rights; this source license does not grant those asset rights.

## What NarrativeCraft demonstrably provides

| Capability | Primary-source evidence | Fit for our event |
| --- | --- | --- |
| In-game cinematic authoring | [First cutscene](https://narrativecraft.loudo.dev/first-story/first-cutscene) documents a layered keyframe timeline, multiple camera paths, transitions and previews. | Useful to block out entrance and ending shots. No automatic export into our format has been verified. |
| Dialogue and presentation | [Dialog customization](https://narrativecraft.loudo.dev/dialog-and-text/dialog) supports background imagery, colors, opacity, text shadow, letter sounds and configurable text placement. | Authored presentation is feasible; our own themed UI and subtitle behavior still need coordination. |
| Sound playback | [Sound tag](https://narrativecraft.loudo.dev/tags/sound) documents client-side sounds/music, loops, pitch, volume and fades. | Can play authored voice recordings; it is not evidence of built-in voice generation or Pokémon lip-sync. |
| Recorded actors | [Making animations](https://narrativecraft.loudo.dev/first-story/making-animations) records player performances and combines animation recordings in subscenes. | Useful for NPC/staging experiments. It does not prove support for Giratina’s animated Cobblemon model or wing bones. |
| Camera focus | [Camera tag](https://narrativecraft.loudo.dev/tags/camera) selects preconfigured named views. | Good shot grammar; battle-camera ownership is a separate integration problem. |
| Extensibility | [API getting started](https://narrativecraft.loudo.dev/api/getting-started) supports story control, events, custom Ink actions, recording actions, text effects and cutscene layers. | An adapter is plausible. API/version initialization and physical-client boundaries must be respected. |

The documentation currently displays 2.3.0 while the release/source properties report 2.3.3. API examples default to the newer 26.2 Minecraft artifact; the docs also list a 1.21.1 API. Do not paste the 26.2 dependency into this 1.21.1 project. Resolve and inspect the actual pinned 1.21.1 API before implementation. [API docs](https://narrativecraft.loudo.dev/api/getting-started), [API changelog](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/API_CHANGELOG.md).

## Multiplayer semantics and runtime findings

Official docs explicitly frame multiplayer as running an individual story/cutscene for one player on a dedicated server, not a co-op narrative. They describe the mod as primarily designed for solo maps. This is not a documented synchronized 50-viewer event coordinator. [Official introduction](https://narrativecraft.loudo.dev/introduction/what-is-narrativecraft).

The [session API](https://narrativecraft.loudo.dev/api/sessions-and-stories) associates a session with one player and exposes that player’s current scene/story/gameplay state. Sessions may be absent. The source [PlayerSession](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/session/PlayerSession.java) owns a ServerPlayer and sends updates to that individual player.

**Real player state changes:** [CutsceneMakerEditorMaker](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/editors/cutscene/CutsceneMakerEditorMaker.java) changes the actual player to spectator in init() and teleports their server position to a playback/camera origin. Its close() restores game mode in the standalone/development branch; production non-standalone stops playbacks and relies on the surrounding story workflow. This path is also used by [CutsceneInkAction](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/narrative/inkTag/actions/CutsceneInkAction.java), which creates the production editor, starts its playback and disables story gameplay. These are observed source behaviors, not a claim that restoration always fails. They require explicit validation around our arena bubble, admission and battle state. A camera-only visual presentation should not move the real player or grant spectator privileges.

The spectator/game-mode and real-position changes above occur during cutscene initialization, not once per tick.

**Timing:** the same server editor sends a playhead integer to its player each server tick. [CutsceneEditorPlayback](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/client/editors/cutscene/CutsceneEditorPlayback.java) advances local playback using client game-time delta and does not advance while Minecraft is paused. In [ClientPacketHandler.updatePlayHeadCutscene](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/network/handlers/ClientPacketHandler.java), incoming server playheads pause at the end; the reviewed method does not continuously reconcile client playhead drift. This does not establish synchronized audio/camera starts across network delays or stalls. Our event would need its own shared start timestamp, late-join/catch-up policy and drift tests.

**Skip and cleanup:** [ServerPacketHandler](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/network/handlers/ServerPacketHandler.java) supports a per-player stop-story packet and cutscene QUIT handling. That proves stop routes exist, not a finished accessible hold-to-skip community-event flow. [ClientCutsceneMakerEditorMaker.close](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/client/editors/cutscene/ClientCutsceneMakerEditorMaker.java) pauses playback, resets cutscene camera/FOV state, clears hideGui and stops layers. [ClientPlayerSession.clear](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/client/session/ClientPlayerSession.java) resets its camera/session/dialogue state. Disconnect, resource reload, dimension change, battle-camera handoff and pre-existing F1/HUD preferences still require end-to-end tests.

**Actor scaling:** [StoryHandler.tick](https://github.com/NarrativeCraft/NarrativeCraft/blob/1.21.1/common/src/main/java/fr/loudo/narrativecraft/narrative/story/StoryHandler.java) hides a story’s character entities from other players by sending removal packets. Running one separate actor-heavy story for every viewer therefore has a different cost and visibility model from presenting our one shared Giratina showpiece. The cost at 30–50 viewers is unmeasured; do not label it fast or slow without profiling. Prefer the existing shared showpiece plus local visual effects.

## Alternatives and intended roles

| Approach | Advantages | Limits / decision |
| --- | --- | --- |
| Existing event authority plus compact custom client tracks | Can preserve our exact event identity, outcome receipts, late-viewer policy, accessible skip and battle-camera rules; reuse existing HUD/effects/audio. | Recommended live architecture, an engineering proposal. Camera/interpolation and authored tracks still require implementation and measured visual QA. |
| NarrativeCraft runtime adapter | Existing timeline, story/locale/editor tooling, MIT source and matching Fabric pins. | Evaluate privately for pre/post-fight scenes only. Needs real-position/game-mode isolation and synchronization proof; keep it optional until proven. |
| Flashback for storyboards, trailers and reviews | Author’s [repository](https://github.com/Moulberry/Flashback) describes recording gameplay, playback and cinematic shots; its [Modrinth listing](https://modrinth.com/mod/flashback) provides Fabric builds including 1.21–1.21.1. | Suitable offline capture/editing tool. Reviewed sources do not provide a live server-wide cinematic scheduler or our event authority. It has a custom license; the author explicitly prohibits reupload/redistribution in its README, so do not bundle it into our mod distribution without confirming permission. |

## Required proof before choosing a NarrativeCraft adapter

1. Pin and inspect the 2.3.3 Fabric 1.21.1 JAR and API, then load it with our exact Cobblemon, AscensionLib, visual companion and SnobbleGUIOverhaul 2.26 mod set in a disposable rig.
2. Prove a purely visual scene leaves server position, dimension, game mode, bubble admission and party/battle state unchanged. If the stock path cannot, design a documented adapter or choose our own runtime.
3. Play one shared trigger for two viewers with different latency, skip one viewer, and join a third midway. Measure camera, voice and subtitle skew; no global wait on a single viewer’s acknowledgement.
4. Run battle start, phase cue, victory, timeout escape, staff cancellation, disconnect/reconnect, resource reload and failure/cancel paths. Assert prompt release of camera/FOV/HUD/audio/input ownership and no duplicate legacy/rewards.
5. Validate 30 and 50 actual viewers, server ticks, packet/actor counts and client frame times at low/medium/high effect settings. Previously passing headless combat timings do not approve cinematics.

Unknowns: no reviewed primary source establishes ready-made Cobblemon bone animation integration, 50-player synchronized starts, correct handoff with the Cobblemon battle camera, seamless late joining, reduced-motion/prefiltered flash options, resource-pack failure behavior or crash-safe coupling to our event receipts. These are open tests, not assumed missing features or proven defects.
