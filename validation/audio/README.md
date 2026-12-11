# Giratina voice production

`worldboss_voice_presets.json` freezes the two source-based audition signal chains from 2026-12-11; the user approved the vocal direction and explicitly accepted a new line using the clearer feminine chain: a clear feminine lead and heavier monster layering. The earlier Charlotte and Matilda speech-to-speech conversions failed the wording check and are not defining references. Reference-conditioned new dialogue is audition material until its vocal continuity is reviewed.

Use `render_worldboss_voice.py --input TAKE --output AUDITION.ogg --preset feminine --ffmpeg PATH`. This is an offline producer utility, not runtime speech. Supply an existing FFmpeg build with the Rubber Band filter. The project gains no runtime audio dependency. Ogg, WAV and MP3 export are supported; only Ogg/Vorbis is a candidate for the Minecraft pack.

`--max-seconds` rejects an overlong take; it never truncates words or speeds a performance. The JSON receipt records source/preset/output hashes, decoded sample count and measured true peak. Technical success is not performance or redistribution approval. The tool never edits the release manifest. Keep raw user audio, private voice identifiers and service receipts in the ignored build directory, outside the public resource pack.

Do not assign arbitrary subtitle timing to an unsegmented take. Phrase editing and assembly must respect the versioned script offsets and its one-second end padding. A recording longer than its budget needs a deliberate edit, a new take or a versioned script revision; a guessed duration in manifest metadata does not fix it.
