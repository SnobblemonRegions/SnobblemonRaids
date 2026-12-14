# Giratina voice production

`worldboss_voice_presets.json` freezes the two source-based audition signal chains from 2026-12-11; the user approved the vocal direction and explicitly accepted a new line using the clearer feminine chain: a clear feminine lead and heavier monster layering. The earlier Charlotte and Matilda speech-to-speech conversions failed the wording check and are not defining references. Reference-conditioned new dialogue is audition material until its vocal continuity is reviewed.

Use `render_worldboss_voice.py --input TAKE --output AUDITION.ogg --preset feminine --ffmpeg PATH`. This is an offline producer utility, not runtime speech. Supply an existing FFmpeg build with the Rubber Band filter. The project gains no runtime audio dependency. Ogg, WAV and MP3 export are supported; only Ogg/Vorbis is a candidate for the Minecraft pack.

`--max-seconds` rejects an overlong take; it never truncates words or speeds a performance. The JSON receipt records source/preset/output hashes, decoded sample count and measured true peak. Technical success is not performance or redistribution approval. The tool never edits the release manifest. Keep raw user audio, private voice identifiers and service receipts in the ignored build directory, outside the public resource pack.

Do not assign arbitrary subtitle timing to an unsegmented take. Phrase editing and assembly must respect the versioned script offsets and its one-second end padding. A recording longer than its budget needs a deliberate edit, a new take or a versioned script revision; a guessed duration in manifest metadata does not fix it.

## Synthetic registry callback rehearsal

`build_voice_registry_fixture.py` creates a **private QA copy** of an empty-registry core jar. It generates a quiet three-second mathematical sine tone with FFmpeg, decodes it, and adds one clearly labeled synthetic manifest entry. No existing recording is accepted as input and no class or other nonvoice resource changes. It refuses a populated voice registry, signed/duplicate-entry jars, ambiguous scripts and an existing output directory. The shipping jar and release manifest remain unchanged.

```powershell
python validation/audio/build_voice_registry_fixture.py --core SHIPPING.jar --catalogue PRIVATE-CATALOGUE.json --output NEW-PRIVATE-DIRECTORY --ffmpeg PATH-TO-FFMPEG.exe
```

The catalogue must come from the exact source/runtime being tested; verify the selected ID/hash against `/cr worldboss scene catalogue`. The default is `distortion_entrance_first_v2`. The fixture's approval flag covers only the original generated tone. It grants no approval to any performer, script performance, Giratina recording or release bundle.

Install `core-registry-fixture.jar` under the original core filename **only in an owned disposable loopback rehearsal**, with Polymer auto-host disabled. Restart that JVM, run `polymer generate-pack`, and inspect the generated pack's actual tone bytes and both sound aliases. Native pack delivery/playback then tests the real registry callback rather than an overlay. Restore the original server jar/runtime and test client options afterward. Never deploy or publish the fixture jar or generated tone pack.

Run the three fixture checks, including actual Vorbis encoding/decoding, with:

```powershell
$env:VOICE_FFMPEG = 'PATH-TO-FFMPEG.exe'
python -m unittest discover -s validation/audio -p test_voice_registry_fixture.py
```

The decoder integration test explicitly skips without `VOICE_FFMPEG`; report that skip instead of treating it as native acceptance. The helper adds no runtime dependency.

## Exact release-bundle preflight

`check_voice_release_bundle.py` compares the voice resources in a built core jar with the generated Polymer ZIP and an exact-runtime script catalogue. It reads inputs only, rejects an empty voice registry, unapproved/placeholder metadata, mismatched script hashes/durations, changed audio, missing/stale aliases and unreferenced `.ogg` assets. Duplicate ZIP/JSON entries are rejected. Core/pack hashes are checked before and after validation to detect observed changes during the run; use completed, immutable artifacts.

```powershell
python validation/audio/check_voice_release_bundle.py --core BUILT-CORE.jar --pack GENERATED-POLYMER.zip --catalogue EXACT-RUNTIME-CATALOGUE.json --report NEW-PRIVATE-RECEIPT.json
python -m unittest discover -s validation/audio -p test_voice_release_bundle.py
```

The catalogue uses the same `id`, `sha256`, and scene `duration` fields as the synthetic fixture tool. Obtain it from the exact core runtime; this offline check cannot independently prove its provenance. The receipt binds core, pack, catalogue and manifest SHA-256 values. An optional report path must be new; an existing file is never overwritten.

A match is **technical archive consistency only**. The receipt always records `release_approved: false` and `audio_decoded: false`. Run the existing source audio decoder and Gradle script checks separately, review rights/credits, listen against subtitles, and verify native acceptance of this exact pack hash. A synthetic tone can pass consistency while remaining unfit for a recorded-performance release. No approval flag is changed, and no pack is installed or published.
