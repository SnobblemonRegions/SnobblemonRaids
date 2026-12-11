# World Boss sound production score - 2026-12-11

Historical snapshot at `7ef38ed`: the timing/native-adapter limitations below describe that commit. See [the native voice follow-up](WORLD-BOSS-NATIVE-VOICE-2026-12-11.md) for the later versioned scripts and in-game verification.

## Direction

Giratina has a demonic feminine voice: an ancient female deity with restrained, cold telepathy. Preserve a clear feminine lead, supported by a quiet spectral undertone rather than a male bass replacement. Effects support the native Minecraft/Cobblemon world: crystal, restrained metal, low portal pressure and wing movement. Keep the voice range readable. No global music-volume changes, player movement or gameplay timing changes belong to this score.

This is the implementation/production brief, not recorded-voice approval. The existing nine versioned scripts and their exact subtitle offsets remain authoritative in WorldBossSceneScript and WORLD-BOSS-VOICE-PRODUCTION.md. Generate original voice takes with consistent character direction, then check wording, phrase offsets, duration, clipping, intelligibility and redistribution terms before populating the manifest.

## Effects score

| Track | Beats in milliseconds | Purpose |
| --- | --- | --- |
| Entrance, 14s | 0, 900, 2600, 4200, 6800, 10500, 13000 | Low intake, crystal wake, architectural resonance, portal opening, wing release, restrained return pulse, final latch. Dialogue begins at 0/5000/10000. |
| Ward open, 3s | 0, 850, 1800 | Readable rune signal, pressure pulse, wing tension. Ward II lowers the resonance slightly. |
| Ward secured, 3s | 0, 900, 2100 | Crystal lock, restrained metal confirmation, warm resolution. |
| Ward broken, 3s | 0, 800, 1900 | Brittle fracture, falling resonance, retreating pressure. |
| Victory, 11s | 0, 1250, 3800, 8600, 10200 | Containment strike, gold links, bowed-wing movement, retreat, quiet resolution. Leave the vow at 8000 readable. |
| Escape, 8s | 0, 1100, 2600, 5600, 7300 | Gathering pressure, outward break, wing flare, withdrawal, fading seam. Leave dialogue at 0/4000 readable. |

Initial effects use a fixed authored palette of existing vanilla sounds; no Mojang audio files are copied into the repository or player artifact. Original generated/recorded effects can replace palette entries only after quality and usage review. This pass must not present native palette references as custom voice recordings.

## Runtime contract

Use the accepted visual cue UUID/event and one sampled elapsed time. Finale has foreground priority, then entrance, then ward. Play a beat at most once. Late arrivals skip missed beats; stalled frames never cause a backlog burst. An interrupted cue cannot resume its sound after reload, death, skip, context change or return to the same scene. Keep retirement history and owned sound handles bounded.

Own sound instances individually so cancellation never stops another mod using the same vanilla sound. Stop only owned instances on replacement, expiry, skip, resource reload, player/world/connection replacement or disconnect. Effects use Minecraft Ambient volume; recorded dialogue retains the existing independent Voice settings. Native music and other sounds remain under their original owners. Sound must not rely on optional directed camera ownership or a surviving boss entity.

Test scheduler behavior at its public update boundary: duplicate packets/frames, late arrival, stalls, rewind, replacement, dismissal and bounded history. Verify adapter playback/stop ownership in the private client harness, including the same native death/respawn path already measured. Quality acceptance includes listening; metadata and passing tests alone do not establish sound or voice quality.

## Production progress

The user supplied their own recorded performance and approved the direct signal-processing direction: demonic feminine lead, layered lower growl and spectral undertones. A new entrance line made with a MiniMax reference-conditioned source and the same preset received explicit continuity approval on 2026-12-11. The clearer feminine preset is the primary dialogue direction. The heavier preset remains an alternative audition balance.

The initial Adam/Rachel stock auditions were superseded. Both Charlotte and Matilda speech-to-speech attempts failed an independent wording check while the original source passed. They were rejected as references. Thirteen new reference-conditioned phrases passed word-level transcription checks against the authored text; the original supplied recording supplies the three first-victory phrases. Speech recognition is a diction screen, not proof of artistic quality or exact acoustic timing.

The reusable offline processor is `validation/audio/render_worldboss_voice.py`, with frozen chains in `worldboss_voice_presets.json`. It exports staged WAV/MP3/Ogg, checks encoded true-peak headroom, rejects duration overflow, records hashes and never edits the shipping manifest. Its WAV export regression and overlong rejection are covered by a real FFmpeg integration test. Tooling requires a supplied Rubber Band-enabled FFmpeg binary; no game dependency was added.

## Timing findings and review studies

The first entrance final sentence contains approximately 3.46 seconds of natural speech, exceeding the three-second recording budget after the v1 subtitle at 10000ms. The supplied first-victory final phrase also exceeds its two-second v1 budget once a natural ending is retained. Do not speed those performances or silently replace versioned script bytes.

Six complete listening studies are staged privately under `build/worldboss-voice/2026-12-11/scenes`. Entrance studies propose offsets 0/4500/8500 while keeping the 14000ms scene; first victory proposes 0/4000/7400 while keeping the 11000ms scene. Respectful victory and escape retain their existing v1 offsets. Assembly retains natural words and leaves at least 200ms from the recognized final word to the recording boundary; fades affect the trailing effects. Recognition boundaries remain approximate and require listening/native verification. The one-second scene padding remains outside the candidate recording.

These are timing proposals, not changed shipping scripts. Any accepted timing revision must receive a new script ID/hash while retaining historic v1 scripts, then synchronize server subtitles, actors, client presentation and voice receipts. No first-victory/entrance v1 recording is approved by these studies. Generic catalogue entries still need explicit validated packaging rows rather than relying on a shared filename.

## Implementation and verification status

The Minecraft-free scheduler covers duplicate snapshots, late arrival, stalled ticks, interruption, rewind, expiry, stale replacement, immutable identity and connection reset. Retirement remembers the latest 64 cue UUIDs. Native source clocks must continue rejecting obsolete cues; this bounded cache is not an unlimited exactly-once delivery guarantee.

Native sound playback, priority arbitration and owned-handle cleanup are not wired yet. This change cannot establish audible cancellation on death/reload/disconnect. The existing voice manifest remains empty; no recording was enabled on a live server. Final listening, exact phrase alignment, redistribution evidence, native client rehearsal and packaging remain open.

All 1591 project unit tests and the Windows CI-equivalent gate passed on 2026-12-11. Both FFmpeg export integration checks also passed after reproducing/fixing the WAV temporary filename collision. These results do not constitute native sound or recorded-release approval.

[Machine-readable verification and review limits](sound-score-2026-12-11/validation.json).
