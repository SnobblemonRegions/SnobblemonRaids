'use strict';

// The star of the finale (raids/star_finale_minior.json, finale/StarLook.java) on the REAL Showdown sim: it keeps the form it came in, whatever its
// health, and both forms have the same defences, so the show's shared bar does not run faster when the shell is gone.
//
// Invoked like showdown_raid_patch_test.js, with the extracted-Showdown directory as argv[2].

const fs = require('fs');
const path = require('path');

const fixtureDir = process.argv[2];
require(path.join(fixtureDir, 'raid-patch.js'));
const {Battle} = require(path.join(fixtureDir, 'sim/battle'));
const {BattleStream} = require(path.join(fixtureDir, 'sim/battle-stream'));
const {Dex} = require(path.join(fixtureDir, 'sim/dex'));
const {Format} = require(path.join(fixtureDir, 'sim/dex-formats'));

const FORMAT = new Format({name: '[Gen 9] Cobblemon Raid (star)', mod: 'cobblemon', effectType: 'Format',
  ruleset: Dex.formats.get('gen9customgame').ruleset.slice()});
const STAR = JSON.parse(fs.readFileSync(path.join(__dirname, '../src/main/resources/data/cobbleraids/raids/star_finale_minior.json'), 'utf8'));

let failures = 0;
let checks = 0;
function check(name, condition, detail = '') {
  checks++;
  if (!condition) {
    failures++;
    console.error(`FAIL ${name}${detail ? `: ${detail}` : ''}`);
  }
}

let uuidCounter = 0;
function mon(species, moves, ability, level, guardIv, guardEv, strikeIv) {
  uuidCounter++;
  return {
    name: species, species, moves, movesInfo: moves.map(() => ({pp: 40, maxPp: 40})), gender: 'N', ability, item: '', level,
    evs: {hp: 0, atk: 0, def: guardEv, spa: 0, spd: guardEv, spe: 0},
    ivs: {hp: 31, atk: strikeIv, def: guardIv, spa: strikeIv, spd: guardIv, spe: strikeIv},
    nature: STAR.traits.nature, uuid: `00000000-0000-0000-0000-${String(uuidCounter).padStart(12, '0')}`,
  };
}

function fight(species, level, guardIv, guardEv, strikeIv) {
  const sim = new Battle({format: FORMAT, seed: [1, 2, 3, 4]});
  sim.sides.length = 2;
  sim.sides.fill(null);
  sim.gameType = 'raid';
  sim.setPlayer('p1', {name: 'P1', team: [mon('Snorlax', ['splash'], 'noability', level, 31, 0, 31)]});
  sim.setPlayer('p2', {name: 'Star', team: [mon(species, STAR.moves, STAR.traits.ability, level, guardIv, guardEv, strikeIv)]});
  if (!sim.started) sim.start();
  if (sim.requestState === 'teampreview') for (const side of sim.sides) sim.choose(side.id, 'team 1');
  return sim;
}

for (const move of STAR.moves) check(`the move ${move} exists`, Dex.moves.get(move).exists);
for (const level of [25, 45, 55, 85, 100]) {
  // The numbers of StarLook.
  const shell = fight('miniormeteor', level, 14, 0, 14);
  const core = fight('minioryellow', level, 31, 252, 0);
  for (const [name, sim, form] of [['shell', shell, 'Minior-Meteor'], ['core', core, 'Minior-Yellow']]) {
    const star = sim.sides[1].active[0];
    check(`the ${name} comes in its form at level ${level}`, star.species.name === form, star.species.name);
    const player = sim.sides[0].active[0];
    for (let slot = 1; slot <= STAR.moves.length; slot++) {
      const before = player.hp;
      const stream = new BattleStream();
      stream.battle = sim;
      stream._writeLine('raidpool', slot % 2 ? '100 1000' : '900 1000');   // under and over half, where Shields Down would change it
      sim.choose('p1', 'move 1');
      sim.choose('p2', `move ${slot}`);
      check(`the ${name} takes under a third of a sturdy Pokemon with ${STAR.moves[slot - 1]} at level ${level}`,
        before - player.hp < player.maxhp / 3, `${before - player.hp} of ${player.maxhp}`);
      check(`the ${name} keeps its form at level ${level}`, star.species.name === form, star.species.name);
    }
    check(`the ${name} never changes form at level ${level}`, !sim.log.some(line => /formechange|detailschange/.test(line)));
  }
  const [a, b] = [shell, core].map(sim => sim.sides[1].active[0].storedStats);
  check(`the same defences at level ${level}`, a.def === b.def && a.spd === b.spd, `${JSON.stringify(a)} ${JSON.stringify(b)}`);
}

if (failures) {
  console.error(`${failures} of ${checks} finale star checks failed`);
  process.exit(1);
}
console.log(`Finale star: ${checks} checks passed`);
