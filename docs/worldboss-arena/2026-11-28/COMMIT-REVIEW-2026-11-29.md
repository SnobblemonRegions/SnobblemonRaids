# Sanctuary commit review

November 29, 2026. Review base: `c12f6d1991a579f9de10250dbaeba822c14c353d`. Scope: authored sanctuary geometry/evidence, TEST-only phase windows, optional-client movement-hint fix and regressions. This is a feature-branch source checkpoint, not production acceptance.

## Standards

The standards review delegate was unavailable due to its usage limit, so this axis was completed directly. Checked `CLAUDE.md`, `CONTEXT.md`, the project development skill and ADR 0004 against changed/new code. No remaining blocking standards finding. Client classes stay in the optional companion; the Cobblemon helper remains optional; versions/dependency pins stay unchanged; native APIs/overloads were inspected against pinned artifacts; pure ownership/layout logic has regressions and injection handlers contain runtime failures.

The supplied worldgen toolkit remains ignored and absent from the commit. Authored generators and exported schematics are included. Private worlds, RCON settings, dependency JARs, economic journals and source ZIP bundles are absent from the staged paths.

## Spec

The independent spec review found one P2: inactive reconciliation could reacquire a cleared lease and overwrite a known-palette pane edited by staff. This contradicted the promised per-event edit protection. Fixed before commit by remembering the invalidated event UUID across teardown, detecting edits first seen during restoration, and refusing reacquisition for that same occurrence. A new occurrence may acquire its own fixtures.

The added regression went red with `expected DIM but was GOLD`, then covers both active detection and teardown-only detection followed by repeated inactive ticks. The reviewer's follow-up confirmed the original finding resolved, with no remaining issue in the correction.

Summary: Standards 0 remaining blocking findings; Spec 1 finding corrected, 0 remaining findings.

## Verification boundary

Final counts and artifact hashes are in [commit verification](native/commit-verification.json). The stop/edit lifecycle correction is covered by automated regressions and the full Windows CI-equivalent gate. It has not been replayed on a newly upgraded native server; the running private rig and earlier native reports retain their recorded core artifact identity. The optional companion is unchanged from the successful native movement-hint replay.

The Radar harness was not reopened, following user feedback. Its earlier shader pass is historical and does not certify the current companion. Native screenshots verify the actual sanctuary/battle presentation; crowd load, switching/faint recovery, final supported-shader approval and production activation remain open as recorded in the preceding reviews.
