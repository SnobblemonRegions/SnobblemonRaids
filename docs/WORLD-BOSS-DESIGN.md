# World Boss (event system): design

Status: **proposal, 2026-10-25, nothing built.** Branch `world-boss`. First use: the Halloween event, 2026-10-31 to 2026-11-02 (see AscensionLib `docs/HALLOWEEN-EVENT-DESIGN.md`).

## 1. What it is

A **World Boss** is a server-wide event boss with **one shared health pool**. Every player fights their own **solo duel** (a 1-player raid against a private copy of the boss), and the damage
each duel deals is subtracted from the world pool as it happens. The pool empties, the World Boss is defeated, and everyone who contributed is rewarded.

It lives inside CobbleRaids but is a **separate system** from ordinary raids. Ordinary raids (natural spawns, lobby, 1-4 players, `RaidRewardService`) are unchanged and stay the default.
World Boss is off unless an operator or an event definition turns it on.

## 2. Language (to add to `CONTEXT.md` when built)

- **World Boss**: the event boss and its shared pool. Not a raid.
- **World Pool**: the shared health pool. Owned by the World Boss, not by any one battle.
- **Duel**: one player's solo battle against a private copy of the boss. A duel is an ordinary owned raid session (`RaidSession` with an `Ownership`), so the Showdown patches, boss AI and
  finalization guard are all reused unchanged.
- **Duel boss**: the private copy. Has its own small pool (the **duel pool**), separate from the World Pool.
- **Strike**: damage a duel dealt to its duel boss, as reported live; a Strike is what moves the World Pool.

## 3. How it fits what exists

| Existing piece | Use |
|---|---|
| `EncounterService.start(...)` | Starts every duel (1 player, caller-owned, no raid side effects). Already refuses a player already in a raid. |
| `RaidSession` / `RaidProgress` | The duel's own pool, contribution and terminal states. Unchanged. |
| `RaidDamageInstruction.applyToPool` | The **hook point (option B)**: right after `raid.damage(...)` the applied amount is reported once. This is the only edit to the battle path. |
| `EncounterListener` | Gets a new `default void onDamage(UUID encounterId, UUID playerId, float applied)` (no-op by default), so the public API stays version 1 and other owners are unaffected. |
| `RaidSpawnPositionFinder`, `RaidSpawnAnnouncementService` | Pick and announce the World Boss location, as for raids. |
| `PendingRewardStore` / `RaidRewardGrantEngine` | Persist and pay Raid Points and loot. The World Boss reward is a pending reward, so it survives a restart and a claim reuses the existing screen. |
| `SavedData` + `SavedDataFlush` | Persist the World Pool and contributions. |
| `RaidStats` | Optional: count World Boss wins separately, so ordinary leaderboards are not distorted. |

## 4. New pieces (package `com.cobbleraids.worldboss`)

1. **`WorldBossPool`** (pure, no Minecraft types, like `RaidProgress`): `max`, `current`, `contributions: Map<UUID, Float>`, `strike(player, amount) -> applied` (clamped to what is left),
   `isDefeated()`, and a one-way `defeated` flag. This is the unit-tested core.
2. **`WorldBossDefinition`** (datapack JSON in `data/cobbleraids/world_bosses/`): the raid definition it is built from (so `darkrai.json`, or a new `gengar.json`), event window
   (start and end instants, one configured time zone), pool formula, duel settings, reward, spawn rules, announcement text.
3. **`WorldBossState`** (`SavedData`, file `cobbleraids_world_boss`): active boss id, pool, contributions, status, the reward-paid flag.
4. **`WorldBossService`**: lifecycle (`start`, `end`, `tick` for the window), `joinDuel(player)`, and the `EncounterListener` that turns `onDamage` into `pool.strike` and `onEnded` into
   "duel finished, player may start another". It is the only caller of `EncounterService` for World Boss.
5. **`WorldBossPresentation`**: one shared boss bar (vanilla `ServerBossEvent`) for everyone who has joined or is within range, showing the World Pool and the top contributors.
6. **Commands** (under the existing `/cr` tree, operator-only for control): `worldboss start <definition>`, `stop`, `status`, `reset`; player: `worldboss join`.
7. **Public event for other mods**: `WorldBossEvents.DEFEATED(bossId, Map<UUID, Float> contributions)`, fired once, so AscensionLib can pay `spooky_essence` without Raids knowing about it.
   Same style as the existing encounter API: only `java.*`, `net.minecraft.*` and the API package in signatures.

## 5. Flow

1. **Start** (command, or scheduler when the window opens). The service picks a location, spawns a **showpiece** boss (an unbattled, unrecruitable, invulnerable entity marked as a world
   boss) and announces coordinates. The World Pool is created.
2. **Join.** A player right-clicks the showpiece or runs `worldboss join`. The service checks: event active, pool not empty, player not already in a duel or raid, per-duel cooldown elapsed.
3. **Duel.** `EncounterService.start` with one player, the world boss definition, `catchable=false`, `raidRewards=false`, `raidHistory=false`, a **duel pool** and a **time limit** from the
   definition. The duel plays as a normal raid (one player, one boss).
4. **Strike.** Each time the duel boss takes damage the new `onDamage` callback fires with the applied amount; the service calls `pool.strike(player, applied)` and updates the bar.
5. **Duel ends** (win, lose, time out, leave). The player may join again after the cooldown while the World Pool is not empty. Win or lose, damage already dealt stays counted.
6. **Pool reaches zero.** `defeated` flips once. In-flight duels are allowed to finish; their remaining Strikes are ignored (the pool is already zero) but still credited for rewards up
   to that instant. The showpiece is removed with an announcement.
7. **Rewards.** For each player at or above the contribution threshold: a pending reward (Raid Points, loot from the definition) plus the `DEFEATED` event for other mods. The
   `reward-paid` flag is saved before rewards are queued, and each player's pending reward is keyed by `(worldBossId, playerId)` so a retry cannot pay twice.
8. **Expiry.** If the window closes first, the boss leaves, nobody is paid the defeat reward, and a smaller consolation tier (optional) is paid by contribution.

## 6. Tuning knobs (all in the definition, none hard-coded)

- **World Pool size**: `base + per_active_player * players_in_event` where players_in_event is a count of distinct players who joined a duel in the last 15 minutes, re-evaluated when
  a duel starts and only ever allowed to move up (a pool never un-damages itself).
- **Duel pool and time limit**: small and short, so a duel is easy and fun.
- **Max Strike per duel**: `damage a duel can add to the World Pool` is capped by the duel pool itself (a duel boss at 0 HP ends the duel), so no cap logic is needed beyond the duel pool.
- **Cooldown between duels** (seconds), **contribution threshold** for the main reward (percent of the pool), **window start/end**, **spawn interval**.

## 7. Failure and restart behaviour

- **Server stops mid-event:** the pool is flushed on stop and periodically (every 5 seconds while dirty), so a restart resumes at most a few seconds of damage behind. Active duels do not
  survive a restart: the existing orphan-boss sweep removes their bosses (`EncounterService.onEntityLoaded`), and `onEnded` is not called, so the service starts clean from saved state.
- **Listener exceptions** cannot stop a duel (the API already contains them), and `WorldBossService` guards its own handlers with `RaidFaultBarrier`.
- **A player disconnects mid-duel:** handled by the existing reconnect grace; if they leave, the duel ends and the Strikes already made stay.
- **Time zone and clock:** one server clock, one configured zone.

## 8. Testing

- **Unit** (`src/test`, no Minecraft): `WorldBossPool` (clamp, ordering of strikes, defeated flag once, contributions sum to damage), window logic, reward eligibility threshold.
- **Showdown fuzz** (`validation/showdown_fuzz.js`): unaffected, because the battle path is unchanged except for a call after a pool change.
- **Bot test** (`validation/smoke/raidbot.js`): N bots (start with 12, then 30) all duelling, to measure server tick cost and confirm the pool reaches zero exactly once; then a restart mid-event.
- **Source validators** (`validation/ci_local.sh`): the new package must pass the API-boundary, callback-guard and logging checks that already run.

## 9. What the change to existing code is (so the review is small)

1. `EncounterListener`: one new default method.
2. `RaidDamageInstruction.applyToPool`: one call to report the applied Strike to the owner, when the session is owned.
3. `RaidSession.Ownership`: nothing new (the listener is already there).
4. Registration in `CobbleRaids.java` (commands, tick, `SERVER_STARTED` and `SERVER_STOPPED` hooks, as the other services do).
5. Everything else is new files.

## 10. Owner decisions, 2026-10-25

1. Spawn: **random announced location**, like raids.
2. Pool: **scales** with distinct active players.
3. Rewards: **flat above a small contribution threshold**.
4. **One World Boss at a time.** Joining and continuing duels works from anywhere **within a large radius** of the boss (radius is a definition setting; proposed 128 blocks, so a
   player can wander off to heal and come back).
5. Duels: damage counts whether the duel is won or lost. Re-entry: see section 11.

## 11. Re-entry: continuing to duel until the pool is empty

A player does not have to run a command per duel. Proposed behaviour, **Chain mode (on by default)**:

- After a duel ends, a short **breather** starts (default 10 seconds, so they can heal, swap Pokemon or drink a potion). A chat/HUD line shows the countdown and the pool.
- When it ends, the next duel starts **automatically** if the pool is not empty, the player is still within the radius, online, not in another battle or raid, and their party has a
  Pokemon able to fight. Otherwise the chain pauses with a message, and `worldboss join` resumes it.
- The player can stop chaining at any time (`worldboss leave`, or walking out of the radius). Leaving never loses damage already dealt.
- Chain mode ends for everybody when the pool hits zero or the event window closes.

Why a breather and not instant re-queue: it keeps a duel from feeling like one endless forced battle, gives a safe moment to switch Pokemon, and it bounds how fast one player can
hit the pool, which keeps tuning predictable. Provisional alternatives: manual re-join every time (least intrusive), or no breather (fastest, risks locking out players whose
Pokemon are fainted).

## 12. Final owner answers and implementation status (2026-10-25)

Answers: chain mode on with a 30 second breather, 45 seconds when every Pokemon has fainted; radius 128; pool lasts about one minute per player involved, capped at 20 minutes.

**Built on branch `world-boss` (uncommitted), all tests green (660, 40 of them new), all CI source validators pass:**

- `worldboss/WorldBossPool`, `WorldBossScaling`, `WorldBossRules`, `WorldBossConfig` (pure, tested).
- `worldboss/WorldBossState` (saved to `cobbleraids_world_boss.dat`), `WorldBossConfigManager`, `WorldBossService`, `WorldBossCommand`.
- `api/worldboss/CobbleRaidsWorldBoss` + `WorldBossListener` (public API for other mods).
- Edits to existing code: `EncounterListener.onDamage` (default method), `EncounterService.notifyDamage`, one call in `RaidDamageInstruction`, the right-click branch in `RaidBossInteractionListener`, registration in `CobbleRaids.java` and `RaidCommands`, and the command-gating test (four new player commands, operator commands stay hidden).

**Where the build differs from the sections above:**

- Settings are `config/cobbleraids/world_boss.json` (created on first run, **`enabled: false`**), not a datapack folder. `/cr worldboss reload` and `/reload` re-read it.
- Added `spawn.interval_minutes` (gap between bosses in the window) and `spawn.lifetime_minutes` (how long one boss stays), so the event can recur through the weekend.
- Duels keep health and PP (`withCarryover(true, true)`): fainted Pokemon stay fainted, which is what makes the 45 second breather meaningful.
- A duel is one long battle (14 Dec): its health mirrors the World Pool, it has no time limit and no `duel.boss_health`, leaving the zone ends
  it, and its copy is always invisible. So that Toxic cannot snowball, the boss burns it off after 4 hurts and cannot be poisoned for 3 turns.
  This replaces the small, short duel pool of the sections above.
- Rewards: Raid Points are paid at most once (flag saved first); `WorldBossListener.onDefeated` is at least once (flag saved after), so other mods key on the boss id.
- After a defeat, duels already running are allowed to finish; their hits no longer count (the pool is empty).

**Not done yet:**

1. A live run: nothing has been started on a real server. The 12-then-30 bot test, a restart mid-event, and a look at the boss bar and chat are all still to do.
2. ~~Ghost raid definitions~~ Done 2026-10-25: `gengar.json` and `chandelure.json` added (event-only: `spawn.enabled=false`, so they never appear as natural raids); Marshadow, Giratina and Darkrai already existed. More Ghosts (for example Mimikyu) are one JSON file each.
3. AscensionLib side: `spooky_essence`, the Haunting rolls, and a listener that pays essence from `onDefeated`.
4. Measuring "damage per player-minute" with bots and setting `pool.damage_per_player_minute`; the shipped 6000 is a guess.

## 12b. Starting a boss from another mod (0.8.191)

`CobbleRaidsWorldBoss.start(MinecraftServer, ServerPlayer near)` (server thread) starts a World Boss exactly like `/cr worldboss start`: the window and
night-only are not asked, the system must be `enabled`, and only one boss runs at a time. It returns `null` on success or a short reason.
`CobbleRaidsWorldBoss.isEnabled()` says whether the system is on. Both are compatible additions to API version 1.

`spawn.auto_start` (default `true`, unchanged behaviour) turns the schedule off when `false`: the boss then appears only by command or from another
mod. The Spooky Surge uses this: its top tier summons the boss around its top contributor, and a server that wants the boss only through the
surge sets `"auto_start": false`. Verified live with the Spooky Surge: tier 4 started a boss; with the system disabled the call was refused with
the reason; the boss bar shows only to players within `radius` of the boss (or in a duel), as before.

## 12c. The arena: spawn markers, warp and return (0.8.191)

A built arena (for example a pasted schematic in its own world) can host the boss instead of a random surface spot.

- **Markers.** Two blocks, `cobbleraids:world_boss_spawn` (where the boss stands) and `cobbleraids:world_boss_entrance` (where warping players arrive). They exist only on
  the server: clients see a structure void (invisible, no collision), so no resource pack is needed. They cannot be broken in survival. Give one with
  `/give @s cobbleraids:world_boss_spawn` and place it; breaking it (creative) unregisters it. Positions are saved in `cobbleraids_world_boss_arena.dat`.
  Markers that arrive without being placed (a pasted schematic that contains them) are found with `/cobbleraids worldboss arena scan [radius]` (loaded chunks only,
  default 64, at most 128). `arena list` shows them, `arena clear` forgets them (the blocks stay).
- **Starting.** With `arena.enabled` (default true) and at least one spawn marker, every start (schedule, command, or `CobbleRaidsWorldBoss.start`) puts the boss at a
  random spawn marker, in that marker's dimension, whether or not anyone is nearby. With no spawn marker, behaviour is unchanged.
- **Zone.** A boss at a marker uses `arena.radius` (default 96, enough for the corners of a 128 x 128 arena) for the wall, dome, bar, music and duel range, instead of `radius`.
  The flag is saved, so a restart keeps it.
- **Warp.** The spawn announcement carries a `[Click to warp]` link, and `/cobbleraids worldboss warp` does the same: the player's position is remembered and they arrive at a random
  entrance marker (or, with none placed, the first standable spot on a ring 10 to 22 blocks from the boss) facing the boss. Refused while in a battle or duel, when already in the
  arena, or when the boss has fallen. `/cobbleraids worldboss return` goes back (to the world spawn if the origin is unknown, for example after a restart). Operators only: `arena ...`.
- Verified live with a Fabric 1.21.1 client and the Spooky Surge: markers registered by `setblock`, the boss started at the marker in the Nether, warp arrived at the entrance
  facing the boss with the boss bar showing, breaking the entrance unregistered it and warp then used the ring, return went back to the overworld. Not verified: a real pasted
  schematic, `arena scan` on one, or a dedicated custom dimension.

## 12d. The Daily Boss: renowned bosses move to a daily World Boss (2026-11-25, uncommitted)

Renowned bosses are no longer a rare wild raid. Once a day a renowned World Boss appears for up to 25 players to fight together, so the
server has something everyone can do daily. A weekly boss with more phases and lore is planned as a third kind.

**Owner decisions (2026-11-25):**

1. **Fight shape:** solo duels on one shared World Pool, as for the event boss. A battle stays capped at 4 (ADR 0003); "together" is the
   shared pool, bar and zone.
2. **Daily only:** while the Daily Boss runs, wild raids are never renowned. Operators can still force a renowned raid for testing.
3. **Who catches:** everyone who dealt damage gets a capture attempt.
4. **When:** 19:00 Eastern every day.

**How it works:**

- `world_boss.json` has a `daily` section:

  | Key | Default | Meaning |
  |---|---|---|
  | `enabled` | `true` | Also needs the system's own `enabled`. |
  | `time` / `zone` | `19:00` / `America/New_York` | Daylight saving is followed: 23:00 UTC in summer, 00:00 UTC in winter. |
  | `late_start_minutes` | 60 | How late it may still start if the server was down or an event boss was running. Past it, the day is skipped. |
  | `warning_minutes` | `[15, 5]` | Broadcast warnings before the slot. A server that comes up late says the real time left. |
  | `max_players` | 25 | The most players who may take part. A place is taken at the first join and kept, so leaving to heal never loses it. 0 = no cap. |
  | `raid_definitions` / `tiers` | `[]` / `["legendary"]` | Which bosses it is drawn from. An empty list means every loaded definition of those tiers that spawns in the wild. |
  | `duel_level` | 0 | Each duel copy's level before renown's +10. 0 = the boss's own raid level, so a legendary duel is level 100. |
  | `duel_health` | 5000 | Each duel copy's HP, and the most one duel takes off the World Pool. A solo renowned legendary raid is about 4,550. |
  | `wins_per_player` | 6 | Duel wins' worth of health each player adds to the pool. The pool grows in a straight line, so 5 or 25 players each need about 6 wins (15–20 minutes). |
  | `min_players` | 3 | The pool is never smaller than for this many players: 90,000 (×1.3 renowned) at the defaults. |
  | `grace_seconds` | 180 | How long a player who left the zone or disconnected still counts. After it the pool shrinks to the players still present, keeping its percentage; it grows back by their full share when they return. |

  **Strength (owner, 2026-11-25: "somewhat strong").** The event boss's duel settings (level 70, 3,000 HP, a pool capped at 5 players) made
  each daily duel weaker than a renowned legendary raid, and let 25 players finish it in about 10 minutes. The daily boss now uses the four
  keys above instead. The event boss is unchanged.

- **One renown per boss.** The standing boss draws its renown (name, epithet, boon, affix) on its first spawn. The state saves it, so every
  duel copy (through `RaidBossSpawner.withRenown`) and a restart carry the same one.
  - The World Pool grows by the same shares a renowned raid pool gets: `renown.base_health_bonus`, plus `renown.health_bonus` for an
    `hp_pool` epithet. The share is applied after `pool.max`.
  - Stat-focus boons apply to each duel copy.
  - HP-pool affixes (Last Stand, Second Wind, Unbroken, Regrowth) act on each duel's own pool, not on the World Pool.
- **Pay.** Everyone who dealt damage gets that definition's raid reward through the normal claim screen. It is renowned, so the renown payout
  multiplier applies. The capture choice appears when they claim it.
  - A catch replaces that reward's Raid Points, as after a raid. Legendary's flawless ceiling is about 7%, so a full daily yields about 1–2
    catches.
  - A caught Pokémon keeps the affix.
  - The event boss's flat Raid Points and daily payout cap do not apply.
- **Duels end at the defeat.** Duels still running are ended before rewards are queued, so no reward screen opens over a battle.
- **Commands.** `/cobbleraids worldboss start daily` starts one now, for testing, without using up the day. `status` shows the kind,
  renown, affix, players against the cap, and the last day it ran.

**Threat model:**

| Exploit considered | Mitigation |
|---|---|
| Two daily bosses in one day (restart, crash during start) | The day is saved before the boss spawns. A day that already ran is never due again. |
| Paid twice after a crash | The paid flag is saved before anything is queued (at most once). A crash mid-pay can lose that payout; it cannot double it. |
| Affix from a duel copy | Duels run under `EncounterPolicy.none()`: no capture, no buy-back snapshot. The standing boss is uncatchable and invulnerable. |
| Leave to shrink the boss, still get paid | Accepted with the reward rule (owner, 2026-11-25: keep "everyone who dealt damage"). Leaving only makes the fight fairer for those who stay; the leaver gets nothing they did not already have from one hit. |
| Leave and rejoin to weaken it | A shrink keeps the percentage, but a return adds the full share to what is left, so each cycle makes the boss harder. |
| A shrink kills the boss | It keeps the fraction left and never goes below a sliver; only a duel's hit can defeat the boss. |
| A 26th player | Refused at join. Someone already counted may always come back. |
| Leech: one hit for a full reward and a catch | Accepted, the owner's call ("everyone who participates"). The cap means a leecher takes a real player's place. Raise it with the owner if it shows up in live data. |
| Operator start farms affixes | Operator-only command. |

**Verified:** unit tests for the schedule (daylight saving, a late start past midnight, once a day, warnings), the cap, the renowned pool, the
`daily` config round trip and the saved state across a restart.

**Not verified:** anything in game. To check on rig 2:
- `start daily` announces a title and an affix.
- Duel copies show the title and their affix fires.
- `win` gives each fighter the claim screen and then the capture choice.
- A catch keeps the affix.
- A natural raid is never renowned.

## 13. Decisions still needed

1. Which Ghost bosses to add as raid definitions (Gengar, Mimikyu, Gholdengo, others)?
2. Event window: the shipped example is empty (command-only). For Halloween set `window.start` to `2026-10-31T00:00:00Z` and `window.end` to `2026-11-03T00:00:00Z` (or your server time zone), plus `enabled: true`.

## Live bot test (2026-10-25, throwaway server on 25601, Cobblemon 1.8.2, never the owner's server)

Rig: `L:\claude-cobbleraids-work\testserver-integration` with the new CobbleRaids jar (0.8.189 + World Boss) and AscensionLib jar, natural raids off, `world_boss.json` enabled with test-scale numbers (pool scaled to 0.25 minute per player, duel boss 1500 HP, breathers 8/12 s). Bots are `raidbot.js` players, each with one level-100 Glaceon, healed by `pokeheal` every 10 s to stand in for a Pokemon Center. The stock bot never answers the server's Polymer resource pack, so it hangs in the configuration phase; a patched copy answers it (kept outside the repo).

| Run | Result |
|---|---|
| **12 bots** | All 12 in. 12 duels ran at once. Boss (Gengar, then Darkrai on a later start) **defeated once**, in 460 s with 50 battles and 1132 moves sent. 12 players paid 50 Raid Points (config value) and **2 Spooky Essence** each, once. Tick time 19.6 ms average (18.5 ms with the same 12 bots idle, 0.4 ms with nobody). |
| **20 bots** (30 requested; the test server's `max-players` is 20, the rest were refused) | 20 duels at once, 183 battles, defeated in 762 s, 20 players paid, **no errors**. Tick time 23.5 ms average, 39.8 ms worst. Every bot had a Haunting rolled first; the Showdown module logged 248 "Applied ascension effects" lines (50 for two Pokemon) in the duels, three Rare announcements fired, no errors. |
| **Restart mid-event** | 6 bots, boss at 2148/10800 with 6 duels running, graceful `stop` with only bots online. On restart the log said `Resuming World Boss ... pool 2148/10800`, `/cr worldboss status` showed the **same pool and the same 6 damage records**, the showpiece boss was recreated (1 entity), and 4 bots finished it: 6 players paid, 4 online told. |

**What the first runs showed.** With one Pokemon each, the bots lost most duels (12 of 15 in the first run) and fainted Pokemon stay fainted (health carries over), so the chain correctly paused with "none of your Pokemon can fight" and the pool stalled at 66% until the test healed them. That is the designed behaviour; it means players need a second Pokemon or a heal between duels. The breather messages were not checked from the player's side.

**Noise in the log, not from this code.** Cobblemon's own `BattleSelectActionsHandler` throws a `NullPointerException` when a bot answers a battle prompt just after its duel ended (12 of them in the 12-bot run). The stack has no CobbleRaids or AscensionLib frames. A real client would not answer a finished battle.

**Still not checked.** Numbers at event scale (a real player's damage per minute, so `pool.damage_per_player_minute` is still a guess; the 6000 default was not used in these runs), more than 20 bots (raise `max-players`), a real client (right-click on the showpiece, the boss bar, the action-bar countdown, chat text), the Spooky Essence item in an inventory, and whether the Haunting effects feel right to a player.

## Zone wall (2026-10-25, uncommitted)

The zone a duel needs (`radius`, default 128 blocks round the boss) is drawn as a **wall of soul particles** so players can see where it starts and walk in. Only a player within `visual.view_distance` blocks (default 40, 16 to 96) of the wall is sent it, and only the stretch within that distance: soul fire flames and rising souls on alternating passes every 8 ticks, one packet per column, columns 4 blocks apart on a fixed angle grid (so the wall does not shimmer as someone walks along it), at most 48 columns per player per pass. The height follows the player (about 5 blocks below to 13 above), so it is visible on hills and in caves. Crossing the wall shows an action-bar line once, "You entered the World Boss zone" or "You left the World Boss zone". `visual.border_particles: false` turns it off. The wall is exactly the duel range test, so it is walking in that makes a duel possible.

Pure geometry in `WorldBossBorder` (11 tests); the drawing is `WorldBossService.drawBorder`. **Not yet seen in a client**: the particle choice, density and height are a first guess to be judged by eye. A live check can count the `world_particles` packets a bot receives at the wall (many) against one at the centre (none).

## Load test at 40 players (2026-10-28)

`validation/smoke/worldboss_duel_load.js N` drives N mineflayer bots (`worldboss_duelbot.js`) through real duels against one World Boss on a throwaway server and samples `/tick query`. See the header of the script for setup. A battle itself is capped at 4 players (`VALIDATED_MAX_HUMAN_PLAYERS`, `EncounterRequest.MAX_PLAYERS`, ADR 0003), so 40 players means 40 simultaneous solo duels on the shared pool, which needs no change.

Rig: Fabric 1.21.1, Cobblemon 1.8.2, CobbleRaids 0.8.191, 4 cores shared with the bots (their load is in the numbers; 40 idle bots alone cost about 9 ms per tick). Test pool: `damage_per_player_minute` 1500, `max_minutes` 4. Each bot has one level 100 Garchomp, healed in each breather.

| Bots | Duels at once | Tick avg / p95 | Worst tick avg | Result |
|---|---|---|---|---|
| 12 | 12 | 5.0 / 7.0 ms | 6.1 ms | 70 duels started; run capped at 420 s with the pool nearly empty |
| 20 | 20 | 6.0 / 8.3 ms | 7.4 ms | defeated once, 20 paid |
| 40 | 40 | 10.3 / 14.0 ms | 13.2 ms | defeated once, 40 paid |

No CobbleRaids errors in any run; the only server errors were Cobblemon's `BattleSelectActionsHandler` NPE for a bot answering after its duel ended. Server RSS about 2.9 GB.

Not covered: real clients, real damage per player-minute (bots deal about 800 per minute, so `pool.damage_per_player_minute` is still a guess), multi-Pokemon parties (a forced switch stalls a bot until the duel time limit), a real arena sized for 40 duel boss copies, and a restart at 40 players.

## 12e. Meteors: a celestial boss in a crater (2026-12-11, wipe build)

Code: `com.cobbleraids.celestialboss` (`CelestialBoss` is the entry point). It calls `WorldBossService` for the pool, duels, zone and save;
the `meteor` config block and saved fields stay with the World Boss.

**Look and level (2026-12-12, owner).** A meteor draws none of the event boss's Halloween look: no glass dome, no soul wall, no event
music, and a purple bar with a starlight name instead of the event's. Its own effects are the meteor's sprites (`tools/meteor_art.py`, served in this mod's pack) shown as
full-bright item displays that are never added to the world, with vanilla particles for trails, sparks and dust (`MeteorSky` places
both, `MeteorEffects` sends them): a molten rock falls for 2.5 s and strikes with a shockwave (the boss stands up only then), a
seven-star constellation and three comets turn over the crater, stars shimmer along the zone's edge (`border_particles` turns that
off), and a burst marks the defeat. The floor under it is its own too (2026-12-13, owner): a galaxy in
place of the daily boss's gold seal (`tools/meteor_floor_art.py`, 2048 px), in moonlight while players gather, starlight once the fight
opens and nova pink when the boss burns low; the daily boss keeps the gold. Duel copies fight at `meteor.duel_level` (100; 0 for
the boss's own raid level, which is 25 for a starter).

Owner direction, 11 Dec 2026 (Season 1, "Fallen Star"): during a season, meteors fall at random times and a **celestial boss** stands in each
crater; its cores are the season's crafting material for stars (AscensionLib `docs/STARS-DESIGN.md`). Built as a third World Boss kind,
`WorldBossKind.METEOR`, so it reuses the spawn finder, dome, seal, shared pool, duel spots, bar and payout machinery.

- **Fights like the daily boss**: shared World Pool sized by the players present (`meteor.duel_health` x `wins_per_player` x players, never under
  `meteor.min_players`), a cap (`meteor.max_players`), the same presence grace. `WorldBossKind.pooled()` is the shared predicate.
- **Three sizes** (`meteor.sizes`: small, medium, large), drawn by `weight`. Each has its own `wins_per_player`, `lifetime_minutes` and the rarity
  `tiers` its boss is drawn from. The boss is named "Celestial <Species>"; it is never renowned and carries no affix or capture.
- **Schedule** (`MeteorSchedule`, pure): off by default (`meteor.enabled`). The wait is drawn between `min_minutes` and `max_minutes`, counted
  from the end of the last boss. A meteor never starts within `quiet_before_daily_minutes` of the daily slot or while that day's daily boss is
  still due; a running boss is never interrupted. It waits quietly while nobody is online.
- **Pay**: the World Boss raid reward to everyone who dealt damage, plus AscensionLib's `AscensionRewards.settleMeteor` (reached by reflection):
  Star Cores by size and share, and now and then Voidglass (`MeteorRewards`). With an older library, or none, only the raid reward is paid.
- **Admin**: `/cobbleraids worldboss start meteor [small|medium|large]` drops one now without using up the schedule.
- **State**: `meteor_size` and `meteor_next_at` saved with the World Boss state; the next wait is drawn again after each meteor.

Not built: the sky streak and crater, a larger dome for large meteors, a celestial look beyond the name, per-size loot tables.

When a hit comes off the shared health, everyone else mid-duel is sent `cobbleraids:boss_hit` (name, damage, a spot over the boss). The
Snobblemon client mod draws it over the boss, or above the hotbar with an arrow when the boss is off screen. Players without that client
see nothing extra.
