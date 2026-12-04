# Frozen cinematic identity and awakening chapters - 2026-12-03

Later continuation: [first cosmetic Giratina entrance actor performance](WORLD-BOSS-ENTRANCE-ACTOR-2026-12-03.md) begins the actor work listed below.

Continues the [finale interruption work](WORLD-BOSS-FINALE-INTERRUPTIONS-2026-12-03.md). Giratina/v10 presentation remains TEST-only. No active or staged season was created; no live deployment, commit, dependency change or version bump.

## Behavior

The visual layer now resolves the event's frozen campaign occurrence instead of reading the active season's next awakening. It uses that occurrence's name and ordinal and prefers its immutable recorded script when a receipt exists. A victory therefore continues to show Vaelrath I after settlement advances the season to awakening II. Missing live occurrence identity or a definition mismatch is refused; an untracked TEST event has an explicit first-awakening fixture identity instead of borrowing a configured season.

Stored dialogue and recording fingerprints were not rewritten. The existing third entrance and returning-victory scripts now reach the visual captions. Scene identity/script is captured once for playback, shared with followers and retained across finale late entry/reconnect. Per-viewer preferences and cleanup ownership are unchanged. This does not add a stat increase behind the stronger-return vow.

Entrance story text travels on the bounded, versioned `EntranceStoryPayload` (`entrance_preview_v3`), separate from the unchanged published v1 and v2 packet classes and constructors. Capability checks require the updated optional visual companion for this rehearsal; older clients retain their normal game view. Older-client runtime combinations were not launched. Names, lines, anchors and elapsed time remain bounded; the packet carries no executable track or economic instruction. The optional camera track and its safety policy are unchanged. Long labels are shortened only for rendering, preserving stored identity.

Staff-only TEST rehearsal commands:

- `cr worldboss scene camera story <name> <awakening>` during isolated preparation, from the processional entrance.
- `cr worldboss scene finale story <name> <awakening> victory|escape` in the closed isolated arena.

Both label the rendered presentation REHEARSAL. Quoted names with spaces are accepted. They do not stage a season, record a win, create a campaign receipt or mutate history.

## Verification

Full Windows CI-equivalent gate: **PASS**. JUnit: **1450 core + 67 companion = 1,517**, zero failures/errors/skips. Five new identity tests cover post-victory ordinal freezing, historical script preference, missing/mismatched identity, authored later chapters and name/ordinal bounds. A new protocol compatibility test accompanies the existing v1/v2 constructor checks. The source-side validator now verifies the new story capability guard while retaining all side/effect safety checks.

One actual graphical client passed:

| Native rehearsal | Evidence |
| --- | --- |
| Vaelrath III entrance | Optional camera active; all three authored third-awakening beats delivered in order; camera/world score cleaned up at 14 seconds. |
| Vaelrath I victory | First-victory dialogue, frozen I label, stronger-return vow and original cleanup. |
| Vaelrath II victory | Distinct returning/respect dialogue, II label, stronger-return vow and original cleanup. |
| Vaelrath III escape | III label and escape-specific text/kind. |
| Maximum name/ordinal | A 64-character name with Long.MAX_VALUE ordinal arrived intact in diagnostics while its displayed header stayed within the viewport. |

The first entrance trial deliberately reached the cue before Veil metadata: captions worked and the optional camera conservatively stayed released. The final camera proof waited for arena readiness first. The initial gate also caught the old packet-constructor contract, leading to the separate v3 class rather than changing v2. Failed attempts remain in local logs/evidence; the final proof uses matching artifacts.

![Named third-awakening entrance](cinematic-identity-2026-12-03/third-entrance.png)

![Returning victory and vow](cinematic-identity-2026-12-03/returning-vow.png)

[Hashes and verification](cinematic-identity-2026-12-03/verification.json), [native measurements](cinematic-identity-2026-12-03/report.json). Config hash matched the prior baseline exactly. The rig was left inactive with daily scheduling off, no active season, and the primary client at the entrance.

## Remaining release work

Actual staged/live seasonal dispatch was not activated or exercised; frozen campaign/receipt selection is model-tested, and the native later-awakening proof is explicitly a rehearsal. Recorded acting remains 0/9. Actor-visible body/wing performance, final sound and artistic approval, other seasonal bosses' authored assets, old-client runtime combinations, and live/capacity/WAN/GPU approval remain open. Previous timeout, audience and reload/battle evidence is dated in its original reports; those full suites were not repeated for this text/identity pass. Cold-login approval remains excluded as requested.
