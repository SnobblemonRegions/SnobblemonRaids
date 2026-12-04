# World Boss commit review - 2026-12-04

## Scope

Today's pending core work since `250b9691a5e86fdac0fb18514fb98270d05b4cd7`: Ward I/II opening and result acting, role-aware ward guidance, server-authoritative physical interactions, tests, private graphical probe support and dated native verification assets. Older pending CobbleTowers and SnobbleGUIOverhaul work dated November 2 and November 30 was excluded. No version/dependency change, live deployment, season activation or manual push is part of this commit.

## Standards

No actionable findings. The review checked CLAUDE.md, CONTEXT.md, ADR 0004 and the cobbleraids-dev workflow. Side separation, optional companion support, authority, Minecraft-free logic, fault barriers, exact pose restoration and documented TEST/production limits are preserved. No dependency drift or vendored Showdown changes were introduced.

## Spec

One P2 finding was corrected: after an interrupted relay and unavailable route, a retained relay preference could produce FOCUSED without a focus receipt. The policy now offers the available FOCUS/PYLON action to an unfocused participant, retaining FOCUSED only for an actual completed focus. The added regression first failed with expected FOCUS versus actual FOCUSED; it covers near/far fallback and a genuinely completed focus. Re-review confirmed the finding resolved. No remaining actionable spec findings or scope creep were reported. No credential-pattern matches were found in staged text evidence.

Review summary: Standards 0 findings; Spec 1 finding, corrected and re-reviewed. No unresolved finding remains on either axis.

## Final validation

Full Windows CI-equivalent gate: **1,572 JUnit tests (1,459 core + 113 companion), zero failures, errors or skips**. [Final CI output](commit-review-2026-12-04/ci.log), [failing review regression](commit-review-2026-12-04/guidance-red.log), and [artifact/test metadata](commit-review-2026-12-04/verification.json) are retained. Trailing whitespace was normalized in documentation log copies; original logs remain in the local build directory.

The dated actor/guidance reports retain the earlier native results and their original build counts/hashes. The final review correction is a pure server policy change, covered by the new regression and complete gate; it was not separately exercised in a running game. Rendering, interaction adapters, protocol and actor code were unchanged by that correction. The installed TEST server core predates this final policy correction; no new deployment was requested or performed. The companion artifact remains identical to the native-verified build.

[Ward guidance](WORLD-BOSS-WARD-GUIDANCE-2026-12-04.md) and [result acting](WORLD-BOSS-WARD-RESULT-ACTORS-2026-12-04.md) describe native scope and remaining production acceptance. Private cold backups and runtime config copies are excluded from source control.
