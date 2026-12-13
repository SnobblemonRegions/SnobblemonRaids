# Actual voice registry callback rehearsal — 2026-12-12

The real core voice registry loaded one original generated tone and included it through Polymer's normal resource-pack creation callback. The resulting **unmodified generated ZIP** reached native `APPLIED`, registered its sound, and played through both the TEST cinematic adapter and the normal staff scene-preview route. This closes the callback/composition gap left by the [earlier post-build overlay](WORLD-BOSS-ACTIVATION-POLYMER-2026-12-12.md), using synthetic QA audio only.

## Fixture and boundaries

The new [fixture builder](../../validation/audio/build_voice_registry_fixture.py) accepts an empty-registry shipping core jar and the matching private runtime catalogue. It generates a quiet three-second mathematical tone, encodes Vorbis, decodes it and checks duration. It creates a new private jar copy with one synthetic manifest entry; every nonvoice entry remains byte-identical. The approval flag covers this original tone only. It does not approve the Giratina recordings, performer credit, redistribution evidence or release.

The original server was stopped gracefully and preserved. A complete separate rehearsal copy used the synthetic core resource variant; gameplay classes, client mods, version pins and dependencies remained unchanged. The selected script/hash was checked against the original runtime catalogue before stopping it. Polymer auto-host stayed disabled. No recording was supplied to the fixture builder, and no jar, Ogg or generated ZIP was added to Git.

Three [fixture tests](../../validation/audio/test_voice_registry_fixture.py) passed with real FFmpeg enabled and no skips. They cover unchanged source/bytecode, real encoding/decoding, existing-output preservation, rejection of populated input registries and ambiguous/unsafe script selection. A normal jar directory entry initially caused a fixture-only rejection; a failing regression test preceded its correction. The builder also rejects signed and duplicate-entry jars. [Usage and restoration procedure](../../validation/audio/README.md#synthetic-registry-callback-rehearsal) make the rehearsal reproducible.

## Native result

The actual `polymer generate-pack` command produced exactly one tone file and two aliases: legacy and full-script-fingerprint. The generated tone hash equals the registry manifest's audio hash; alias definitions reference the expected production namespace/path and stream the same tone. The native delivery helper preserved the generated archive bytes. Its downloaded/offered SHA-1 matches the generated ZIP, independently of the saved SHA-256 audit. No asset was overlaid after generation.

The candidate viewer had no local voice zip enabled, and its sound lookup was absent before delivery. The control viewer kept its independent local pack. After native acceptance, both normal TEST adapters were active with measurable process-specific audio. The candidate then played the normal staff `scene preview entrance 1` route, which uses the loaded server recording registry and legacy entity sound; its cinematic-adapter ownership stayed false. This distinguishes the two playback paths. The tone is not an intelligible performance and does not validate dialogue quality or full-scene timing.

[Generated bundle audit](evidence/registry-callback-2026-12-12/bundle-audit.json), [native matrix](evidence/registry-callback-2026-12-12/native-matrix.json), [generation output](evidence/registry-callback-2026-12-12/generation-run.txt), [native run](evidence/registry-callback-2026-12-12/native-run.txt) and [cleanup](evidence/registry-callback-2026-12-12/cleanup.json) preserve the results.

The first delivery attempt passed playback but its cleanup asserted that a local voice zip must be enabled, although the candidate's captured original selection was disabled after restart. That private attempt is not a complete passing run. The final repeat restored the captured original selection, policy and audio values and delivered the exact generated ZIP rather than the first helper's cache-busting archive comment.

The generated-tone server was stopped gracefully. The preserved original rehearsal was restarted and its original core hash verified. Both owned offline clients reconnected. [Restoration](evidence/registry-callback-2026-12-12/restoration.json) records no active event or season and an empty shipping manifest; [fixture test output](evidence/registry-callback-2026-12-12/fixture-tests.txt) records three passing tests with no skips.

## Release work

This is a synthetic integration proof of the registry load, callback, native pack application and both playback routes. An approved-registry build containing the real reviewed recordings, native acceptance of that exact release bundle, rights/credit documentation, final listening, remote delivery and production attendance/GPU/storage approval remain open. The shipping voice manifest is still empty; nothing was deployed or published.

## Verification and review

The full `bash validation/ci_local.sh` gate passed with 1,602 JUnit tests and zero failures/errors/skips; unchanged tests reused Gradle cached results. The three separate fixture tests passed with real FFmpeg and no skips. [Gate summary](evidence/registry-callback-2026-12-12/gate-summary.txt) records these boundaries. The normal pre-push gate is also required without bypass.

### Spec

No findings. A follow-up inspected the completed restoration evidence and resolved the completion note. Native checks were not independently rerun.

### Standards

No documented violations or actionable baseline smells. A follow-up inspected the completed restoration evidence. Tests and native checks were not independently rerun.
