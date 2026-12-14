# Exact voice release-bundle preflight — 2026-12-12

The new [read-only preflight](../../validation/audio/check_voice_release_bundle.py) compares the voice registry inside a built core jar with the generated Polymer ZIP and a matching runtime script catalogue. It produces a receipt bound to all three artifact hashes plus the manifest hash. This makes the remaining release-bundle check repeatable without approving or publishing the private Giratina recordings.

## What the check establishes

A nonempty registry must declare approved metadata with non-placeholder credit/license fields, an exact script ID/fingerprint, and a duration within the scene's one-second padding. Each expected core Ogg entry must match its declared hash/header and the generated pack's bytes. Both legacy and fingerprinted stream aliases must resolve to the exact file. Missing/stale aliases, unreferenced `.ogg` assets and duplicate ZIP/JSON entries are rejected. The pack must use the pinned Minecraft 1.21.1 format (34). Input core/pack hashes are compared before and after the run to reject observed archive changes; use completed, immutable artifacts.

This is archive consistency only. The report always records `release_approved: false` and `audio_decoded: false`. It cannot independently prove a supplied catalogue came from the core runtime, prove licensing rights, decode a performance, assess timing/quality or establish native delivery. Existing source decoding and Gradle script checks, documented rights review, listening and native acceptance of the exact future release hash remain required. An empty voice manifest is valid for text-only development, but explicitly fails this recorded-release preflight.

[Usage](../../validation/audio/README.md#exact-release-bundle-preflight) accepts core, generated ZIP and exact-runtime catalogue paths. Inputs are read only. An optional JSON report must be a new file; existing reports and input artifacts are never overwritten.

## Verification

| Case | Observed result |
| --- | --- |
| Actual synthetic core variant and its unmodified Polymer-generated ZIP from the prior native rehearsal | Consistency match; receipt identifies exact hashes, one tone and two aliases. Release approval stays false. |
| Actual unchanged shipping core with its empty voice manifest | Blocked explicitly as an empty recorded release. |
| Private copy of the synthetic core with its metadata approval set false | Blocked as unapproved. No real recording was copied or modified. |
| CLI report followed by a second write to the same path | First receipt created; second command exits 1 and preserves the existing bytes. |

[Artifact checks](evidence/release-preflight-2026-12-12/artifact-checks.txt), [technical receipt](evidence/release-preflight-2026-12-12/synthetic-bundle-match.json), [expected blocks](evidence/release-preflight-2026-12-12/expected-blocks.json) and [Python tests](evidence/release-preflight-2026-12-12/python-tests.txt) preserve the evidence. The prior [registry callback/native rehearsal](WORLD-BOSS-REGISTRY-CALLBACK-2026-12-12.md) remains the in-game proof; no native scene was rerun for this offline-only change.

Seven new [regression tests](../../validation/audio/test_voice_release_bundle.py) cover successful read-only receipts, empty releases, altered audio, missing/retargeted aliases, metadata/script/duration rejection, stale assets, duplicate entries and an archive changing during validation. The changing-archive test failed before the before/after hash binding was added. Numeric `stream` values initially compared equal to boolean true under Python dictionary equality; review reproduced this and failing regressions preceded type-sensitive JSON comparison. They run in both `validation/ci_local.sh` and the matching GitHub workflow without external audio dependencies. Combined with the three existing registry-fixture checks, ten Python tests passed without skips, including the fixture's real Vorbis encode/decode integration. The seven preflight tests themselves use deliberately non-decodable structural audio fixtures, consistent with the tool's scope.

No gameplay classes, dependencies, version pins, release manifest or runtime configuration changed. No real voice assets, generated jar or pack was added to Git. Actual recorded-release approval and publication remain open.

## Final gate and review

The full `bash validation/ci_local.sh` gate passed: 1,602 JUnit tests with zero failures/errors/skips, all existing validators, and seven newly automated preflight tests. The separate ten-test Python run includes those seven plus the three registry-fixture tests, with real Vorbis enabled and no skips. [Gate summary](evidence/release-preflight-2026-12-12/gate-summary.txt) records the results. The normal pre-push hook is also required without bypass.

### Spec

The numeric-stream finding was reproduced and resolved before commit. No remaining findings. The reviewer independently reran all seven preflight tests; native/full CI checks were not independently rerun.

### Standards

No documented violations or actionable baseline smells, including the type-sensitive follow-up. The reviewer independently reran all seven preflight tests; native/full CI checks were not independently rerun.
