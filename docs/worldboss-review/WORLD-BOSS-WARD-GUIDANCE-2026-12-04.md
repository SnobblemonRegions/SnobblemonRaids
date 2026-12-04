# Player guidance during World Boss wards - 2026-12-04

## Result

Players now receive an ongoing, role-aware objective instead of relying on the opening chat message. The native-pixel card shows the active ward, countdown, shared charge and required distinct helpers. Combatants are told to keep battling; participants between duels are directed to the pylon or the next relay destination. A personal compass and distance accompany travel instructions. A violet/gold beacon marks the pylon, and a mint beacon follows the cache/checkpoint route. Six-second interactions show remaining time and a progress ring. Short windows use a two-row card below the native party tutorial toast, with room for the movement hint above battle controls; normal windows keep the separate charge bar.

Players can use the visible pylon/cache architecture with the normal Use control. The card displays the actual rebound Use key. No custom input packet or client gameplay authority was introduced. Existing command/chat interaction remains available as a fallback.

![Native test frames](ward-guidance-2026-12-04/contact-sheet.jpg)

## Correctness

Instructions come from current authoritative admission, duel ownership, party readiness, marker availability, ward receipts and active channels. A fighter is never sent away to a world interaction. Each destination is loaded and validated. Participants with full ward charge can still complete unused support actions needed for Merit: ward charge and reward qualification are different quantities. Completed support retains its acknowledgement in the closing seconds. No new six-second channel is offered with six seconds or less left; an existing channel remains visible until the server confirms or rejects its completion.

Normal interaction still passes through the original server reach, eligibility, route and contribution checks. Main-hand interaction is scoped to the active arena markers; repeat input is debounced and does not replace an active channel. Movement interrupts focus; invalid relay traversal loses the spark and directs a retry. Teleporting cannot complete a relay. Contribution confirmation follows the existing acknowledged journal write. No save schema or payout rule changed.

The new bounded S2C snapshots expire after two seconds without refresh. Sequence checks reject stale frames, connection/world identity changes clear them, and pause/hold/stop/ward expiry remove guidance. Inactive packets immediately clear the card and beacon. The HUD yields to ordinary menus and never takes the camera or controls. Detail Off keeps essential card/compass information and draws no new beacon geometry; Minimal uses 15 quads and Full 36. The guide performs no entity spawning or particle streaming. A per-player immutable admission lookup avoids copying the entire roster for every guidance snapshot. These bounds do not constitute attendance/frame-time approval.

## Verification

Full Windows CI-equivalent checks passed for `0.8.211-worldboss-playtest`: **1,569 JUnit tests (1,458 core + 111 companion), zero failures, errors or skips**. This includes actual packet codec round trips, rejected malformed bounds, stale/stop/disconnect timing, role selection, unavailable routes, reward-action priority, rebinding, layout clearance, channel timing and Minecraft compass direction. A real native run exposed the closing-window acknowledgement bug; its regression first failed with expected COMPLETE versus actual ENDING before the policy fix. Visual inspection caught a native tutorial toast obscuring the first compact layout; its clearance regression also failed before the two-row adjustment and final native recheck.

On the owned throwaway TEST rig, legitimate duel damage opened both wards. The graphical participant used the actual vanilla interaction path to focus, retry after a deliberate half-block staff teleport interrupted the channel, collect a spark, walk through the checkpoint to the pylon, and deliver. Staff placed the participant near the pylon initially; spark transport used ordinary walking input, without teleporting. Both wards produced one saved focus and one saved relay for that participant: 2 x 20 + 2 x 30 = 100 Merit. Repeated Use during focus did not duplicate those receipts. No objective opening or outcome was injected.

A separate TEST event verified the guidance while the graphical participant was inside its actual World Boss BattleGUI, including a 320 x 240 GUI layout. Fighters retained the battle interface and received no destination beacon. Pause, stop and hold cleared guidance without replay. Full/Minimal/Off changes retained instructions while bounding beacon geometry. Temporary test pool/countdown settings were restored byte-for-byte; the event was stopped and normal viewport/effects restored. The earlier combined fixture passed both support wards but stalled its later fighter event by reusing a previous battle's prompt count and sending a move too early. The independent fighter check scopes prompt tracking to the current battle; the successful support receipts were preserved.

[Native telemetry and saved receipts](ward-guidance-2026-12-04/native-telemetry.json), [build/install hashes](ward-guidance-2026-12-04/verification.json), [CI output](ward-guidance-2026-12-04/ci.log), [failing completion regression](ward-guidance-2026-12-04/completion-regression-red.log), and [failing compact clearance regression](ward-guidance-2026-12-04/toast-regression-red.log) accompany the unchanged native stills. The contact sheet is labelled resized framebuffer imagery with notifications retained. Private cold world/config backups remain outside this documentation.

The Minecraft development MCP failed with a native Node ABI mismatch. Pinned Minecraft Mojmap bytecode and the pinned Fabric callback source JAR were used to verify the native interaction, keybinding, camera, font and codec APIs instead. No dependency or version bump was made. SnobblemonClient remains 2.26.0; test AscensionLib remains 1.1.1+fabric.

## Limits and release status

This proves a real support route and fighter guidance on an isolated local TEST event, not live reward payout, balance, 30-50-player capacity, WAN behavior, every controller binding/language, every display/GPU, or every battle action. The dedicated card requires at least 288 x 240 GUI space; ordinary actionbar/chat fallback remains below that. Existing small-window battle controls still require separate production acceptance. Missing arena marker data produces an unavailable message rather than an invented destination.

The new guidance is available to active wards with a compatible companion; actor cinematics retain their existing prototype scope. No live season/daily launch was enabled, and no commit, push or production deployment was performed. Existing cinematic, recorded audio, optional legacy Halloween adapter and broader release/performance work remain separate.
