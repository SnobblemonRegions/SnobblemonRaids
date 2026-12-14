# World boss recorded-scene production

[The private real-voice candidate now passes exact generated-pack native acceptance](worldboss-review/WORLD-BOSS-REAL-VOICE-CANDIDATE-2026-12-12.md): nine entries, six recordings, selected performer credit and scoped use metadata. Real audio remains outside public Git; the public base manifest remains empty.

[Exact core/generated-pack preflight is implemented and verified](worldboss-review/WORLD-BOSS-RELEASE-PREFLIGHT-2026-12-12.md). Empty or unapproved recorded releases are blocked; technical receipts do not grant release approval.

[Actual registry callback and exact generated-pack delivery passed with an original synthetic QA tone](worldboss-review/WORLD-BOSS-REGISTRY-CALLBACK-2026-12-12.md). Real recorded-performance release approval remains open.

Follow-up verification: [native activation/reload failures and private Polymer composition passed](worldboss-review/WORLD-BOSS-ACTIVATION-POLYMER-2026-12-12.md), including automatic updates during an active cinematic. An actual approved-registry release build and native acceptance of that exact final bundle remain open.

Subsequent verification: [native optional server-pack delivery passed four outcomes and interrupted-prompt recovery](worldboss-review/WORLD-BOSS-SERVER-PACK-2026-12-12.md). Final Polymer bundle activation, remote delivery and release approval remain open.

Subsequent verification: [eight two-viewer loopback cases passed](worldboss-review/WORLD-BOSS-TWO-VIEWER-VOICE-2026-12-12.md), including late admission, real reconnect and independent dismissal. Remote clients and server-delivered pack acceptance remain open.

Follow-up: [storage diagnosis and complete ten-case native acceptance](worldboss-review/WORLD-BOSS-STORAGE-ACCEPTANCE-2026-12-11.md) closes the earlier entrance-camera/slider test gap on the isolated rig. Production storage and multi-client acceptance remain open.

The scene engine is implemented with subtitles and quiet vanilla cue fallbacks. No recorded performances are bundled in the public base build. Approved-direction auditions and timing studies are staged privately; see [native voice integration](worldboss-review/WORLD-BOSS-NATIVE-VOICE-2026-12-11.md) and [the original production progress](worldboss-review/WORLD-BOSS-SOUND-SCORE-2026-12-11.md). The empty voice manifest is intentional; it is not a voiced-release signoff. No external performer has been contacted or commissioned. Paid audio generation and voice-reference processing have occurred for private auditions; no recorded pack has been published.

## Performance brief

The first character theme is Distortion. Use a controlled, ancient, telepathic English delivery. The adversary becomes unsettled by the trainers' cooperation; avoid a comic villain shout. Dialogue never speaks player names. The title carries the exact character name and awakening number, so reusable lines remain accurate beyond the bespoke chapters.

The authoritative text, subtitle offsets and script revisions are in [WorldBossSceneScript.java](../src/main/java/com/cobbleraids/worldboss/WorldBossSceneScript.java). Record these exact lines. An operator can obtain each script's exact hash and maximum recording length with `/cr worldboss scene catalogue` (permission level 2).

Once a recorded performance is used, its content hash is pinned in the scene receipt. Keep that version available; replacing its bytes under the same ID makes old playback use the text fallback. A chapter originally recorded as text-only may use its first approved performance later if the exact frozen script still matches. New performances or changed text should receive a deliberate new version, with earlier referenced versions retained.

| Script ID | Dialogue | Maximum recording |
| --- | --- | --- |
| `distortion_entrance_first_v2` | You built your sanctuary upon my prison. / Did you believe I would never wake? / Step forward. Let your bonds face the dark. | 13 seconds |
| `distortion_entrance_third_v2` | Twice you have sealed this gate. / Twice you have mistaken survival for victory. / Show me what your sanctuary is worth. | 13 seconds |
| `distortion_entrance_return_v2` | Your sanctuary endures. So do I. / Gather your courage. Stand beside one another. / Let this place remember our battle. | 13 seconds |
| `distortion_victory_first_v2` | Remember this victory, little trainers. / I will remember every wound. / I will return stronger. | 10 seconds |
| `distortion_victory_respect_v1` | That bond... I had forgotten its strength. / Guard this sanctuary. I will return stronger. | 9 seconds |
| `distortion_escape_v1` | Your wards are failing. / Next time, bring more than courage. | 7 seconds |

The generic entrance, victory and escape scripts use the reusable return, respectful victory and escape text respectively. Their IDs are `entrance_generic_v2`, `victory_generic_v1`, and `escape_generic_v1`. They need their own explicit manifest entries if recorded. The third-awakening line is used only for awakening III; other later appearances never claim exactly two earlier seals.

Place phrases at the authored subtitle offsets. Preserve a one-second tail between the maximum recording length and the scene boundary. Leave room for a natural performance rather than speeding audio to force it into the budget. A script edit requires a deliberate new version; retain versions referenced by scene history.

Current entrance subtitles begin at **0 / 4,500 / 8,500 ms**, and first-victory subtitles at **0 / 4,000 / 7,400 ms**. Respectful victory and escape retain their v1 timing. The catalogue retains all nine historical versions alongside five new v2 versions; saved receipts keep their original script and recording identity.

The optional native cinematic adapter is connected for **TEST rehearsals**. It starts one exact-script stream per cue, honors the Voice slider, and stops only its owned sound instance. Late viewers, missing assets, stale presentation, and excessive clock correction fall back to captions. Chapters with a pinned recording hash use the existing verified legacy route; this adapter must not substitute another recording with the same script fingerprint. This is deliberately separate from publishing the approved release pack or enabling live visual dispatch.

## Recording and packaging

Use recorded performances with documented permission for server/resource-pack redistribution. Retain the performer agreement and rights evidence with the release records. The manifest's approval flag records that review; it cannot establish licensing rights by itself. There is no generated runtime speech.

Deliver a single Ogg/Vorbis audio stream, mono or stereo, 22.05-48 kHz, no clipping, maximum 4 MiB/file. Human review must verify wording, timing, intelligibility, loudness and performance quality against subtitles. The technical decoder check does not replace listening.

Stage approved files in a **private external** `worldboss_voice/worldboss/v1/` tree with an adjacent `worldboss_voice/manifest.json`, using the schema below. Apply these resources only to a private voiced core build or copy, following the private candidate handoff. The public [default manifest](../src/main/resources/worldboss_voice/manifest.json) stays empty; real recordings are not committed under the repository’s MIT licence. A private source-tree build uses the equivalent `src/main/resources/worldboss_voice/` classpath layout:

```json
{
  "script": "distortion_entrance_first_v2",
  "script_sha256": "<exact value from the catalogue command>",
  "file": "worldboss/v1/distortion_entrance_first_v2.ogg",
  "sha256": "<lowercase SHA-256 of the audio file>",
  "duration_ms": 12000,
  "performer": "<credited performer>",
  "license": "<agreement/evidence identifier granting redistribution rights>",
  "redistribution_approved": true
}
```

The example duration is illustrative; measure the actual take. Use `Get-FileHash -Algorithm SHA256 <file>` to obtain the content hash. Keep the manifest's declared duration within 100 ms of the decoded duration. The build tests verify metadata, exact script hashes, file checksums, path/size/header bounds and one-second padding. The runtime also checks those values before publishing optional audio; a rejected registry falls back to text.

In a private source-tree build with the recordings staged there, run `python validation/validate_worldboss_voice.py` with ffprobe installed to verify actual Ogg/Vorbis decoding, channel/sample format and duration, then run `gradlew.bat --offline test build --console=plain`. With no files, the validator explicitly reports that recorded-performance release readiness is open. It does not manufacture a passing voice signoff. This source-root validator does not inspect an external resource variant; that path needs per-file decode/hash checks, actual registry loading, and exact-core/generated-pack acceptance as recorded in the private-candidate report.

After generating a release candidate, run the [exact release-bundle preflight](../validation/audio/README.md#exact-release-bundle-preflight) against its built core jar, generated Polymer ZIP and matching runtime catalogue. It rejects an empty release registry and drift between audio/aliases, and produces a hash-bound technical receipt. Decoding, rights/listening and native release acceptance remain separate requirements.

Validated recordings are included in the Polymer pack under the dedicated `cobbleraids_worldboss` namespace, avoiding other modules' sound manifests. Clients must accept the resulting pack for custom voice. Readable subtitles and vanilla cues remain available when a recording is absent. There is no verified client pack-status probe, so do not claim the server knows that a given client heard a recording.

## Required live rehearsal

Test ordinary and late entrance timing, free/battling finale audiences, all preferences, skip during a spoken line, late join, reconnect, pack accept/decline/failure, Music/Voice slider behavior, exact event-owned music stop/restart, configuration replacement, new-event/season cancellation, and local replay inside/outside the viewing area. Verify that no scene changes camera, battle timing, admission, Merit, currency, blessing, awakening or mastery. Replays are presentation only.

For an isolated local preview without a live victory, staff can use `/cr worldboss scene preview <entrance|victory|escape> [awakening]` after preparing and stopping an arena test. It requires permission level 2, a saved arena, no active event, presence in the viewing sphere and no battle. It plays only to the requesting player, uses a rehearsal label and changes no campaign, transcript journal or reward. The same fifteen-second replay cooldown applies.

Audio playback is best effort. Durable scene intent prevents automatic replay after restart, but a crash after commit and before packet delivery can mean a player misses a scene; transcript and manual replay cover that case. Do not promise exactly-once client audio delivery. Keep deployment and recorded-voice quality signoff separate from unit/build success.
