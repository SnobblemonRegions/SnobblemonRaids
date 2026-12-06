# CobbleRaids changelog

## 0.8.212 (2026-12-05)

### New
- Developer player stats (Snobble Stats) are back in the release build, with raid battles recorded correctly, read with `/cobbleraids devstats`. Players never see them.

## 0.8.211 (2026-12-04)

### Fixed
- Raid and tower bosses keep their own species when a player nearby wears a Cobblemon Cards Binder. The Binder could turn a boss into a random Pokémon of its type, such as a Klink on Rootvale floor 1.

## 0.8.210 (2026-11-29)

### Fixed
- The Daily Boss stays for its whole fight instead of leaving the moment it should begin, announces itself by name when it goes, and no longer plays the Halloween music.
- The Coin Album has its own tile on the raid hub, and the Renown Vendor is the raid shop's last page. Needs Snobblemon Client 2.26.0.

## 0.8.209 (2026-11-27)

### New
- Daily Boss: every day at 7 pm Eastern a renowned World Boss appears for up to 25 players. Everyone who deals it damage earns the raid reward and a chance to catch it.
- Renowned bosses carry one of 30 renown affixes and have a dark bronze look. Catch one and your Pokémon keeps its affix.
- The Daily Boss has its own arena: a glowing gold seal turns on the ground beneath it and an amber veil marks the edge. The seal burns red when the boss is nearly beaten.
- Renown Coins: every Daily Boss you help beat gives you a coin struck with that boss, two if you are in the top three. Coins of the same boss stack and can be traded.
- The Coin Album (/cobbleraids album): press your coins in to collect one of every Daily Boss, page by page, and earn titles like Numismatist and Renowned along the way.
- The Renown Vendor, the last page of the raid shop, takes Renown Coins: a Legendary Voucher that lets you choose any legendary at level 1 (one a month), a Master Ball, an Ability Patch and more.
- The Daily Boss and the seasonal World Boss now have loot of their own, with better odds on the rarest items.
- The Raidio: the Raid Radar is now a pocket radio you tune by ear. Each tier plays its own tune that speeds up as you get closer. Craft it from iron, redstone, a note block, amethyst and a Cobblemon upgrade.
- After a win you can keep the boss in your personal boss shop, up to 5 at a time for 7 days each.

### Changed
- Every raid is now a duel raid: up to 8 players each fight their own copy of the boss, all wearing down one shared health pool. A raid lasts 10 minutes and each duel up to 4.
- Joining a raid spends one raid charge, given back if the raid never starts.
- Raid Points have daily caps: 300 a day from raids and 150 from towers, resetting at 00:00 UTC.
- Raid screens now open as Snobblemon screens and fill your whole window. You no longer need the WebGUI mod; update to Snobblemon Client 2.25.0.
- Wild raids spawn on natural ground near your height, never inside land claims, and announcements name the biome instead of coordinates.

### Fixed
- Draining moves, Leech Seed, recoil, Counter, Mirror Coat and similar moves now work properly against raid bosses.
- Big raid bosses no longer spawn stuck inside trees or under low ceilings.

## 0.8.204-mew-model-fix (2026-11-01)

### Fixed
- The Halloween Mew skin loads correctly.

## 0.8.203 (2026-11-01)

### Changed
- World Boss health is capped at 150,000, and the duel boss no longer uses self-healing moves.

## 0.8.202 (2026-11-01)

### Changed
- When a World Boss falls, the damage left over is shared across everyone taking part.

## 0.8.201 (2026-11-01)

### Changed
- Halloween skins are delivered through the server resource pack.

## 0.8.200 (2026-11-01)

### Fixed
- The World Boss bar shows the Pokémon's name.

## 0.8.199 (2026-11-01)

### New
- The World Boss has a join countdown.

## 0.8.198 (2026-11-01)

### New
- Halloween 2026 World Boss skins.

## 0.8.197 (2026-10-30)

### New
- World Boss duels get AscensionLib's battle effects.

## 0.8.196 (2026-10-30)

### Fixed
- Teleporting out of an active raid is blocked in every way, not just by command.

## 0.8.195 (2026-10-30)

### New
- You cannot teleport while you are in an active raid.
