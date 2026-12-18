'use strict';

// The venom limit of a long raid battle, on the REAL Showdown sim with this build's raid-patch.js and conditions applied.
// Java turns it on with `>raidvenom <ticks> <immuneTurns>`: once Toxic has hurt the boss <ticks> times the boss burns it
// off and cannot be poisoned for <immuneTurns> turns. A battle that was not told keeps stock Toxic.
//
// Invoked like showdown_raid_patch_test.js, with the extracted-Showdown directory as argv[2].

const path = require('path');

const fixtureDir = process.argv[2];
require(path.join(fixtureDir, 'raid-patch.js'));
const {Battle} = require(path.join(fixtureDir, 'sim/battle'));
const {BattleStream} = require(path.join(fixtureDir, 'sim/battle-stream'));
const {Dex} = require(path.join(fixtureDir, 'sim/dex'));
const {Format} = require(path.join(fixtureDir, 'sim/dex-formats'));

const RAID_FORMAT = new Format({name: '[Gen 9] Cobblemon Raid (venom)', mod: 'cobblemon', effectType: 'Format',
  ruleset: Dex.formats.get('gen9customgame').ruleset.slice()});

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
function mon(species, moves) {
  uuidCounter++;
  return {
    name: species, species, moves, movesInfo: moves.map(() => ({pp: 40, maxPp: 40})), gender: 'M', ability: 'noability', item: '',
    level: 100, evs: {hp: 0, atk: 0, def: 0, spa: 0, spd: 0, spe: 0}, ivs: {hp: 31, atk: 31, def: 31, spa: 31, spd: 31, spe: 31},
    nature: 'serious', uuid: `00000000-0000-0000-0000-${String(uuidCounter).padStart(12, '0')}`,
  };
}

/** One player with a Poison type (its Toxic never misses) against a boss that only splashes. */
function raid(venom) {
  const sim = new Battle({format: RAID_FORMAT, seed: [1, 2, 3, 4]});
  sim.sides.length = 2;
  sim.sides.fill(null);
  sim.gameType = 'raid';
  sim.setPlayer('p1', {name: 'P1', team: [mon('Muk', ['toxic', 'splash'])]});
  sim.setPlayer('p2', {name: 'Boss', team: [mon('Snorlax', ['splash'])]});
  if (!sim.started) sim.start();
  if (sim.requestState === 'teampreview') for (const side of sim.sides) sim.choose(side.id, 'team 1');
  const stream = new BattleStream();
  stream.battle = sim;
  if (venom) stream._writeLine('raidvenom', venom);
  return sim;
}
const boss = sim => sim.sides[1].active[0];
const hits = sim => sim.log.filter(line => line.startsWith('|-raiddamage|p2a')).map(line => Number(line.split('|')[3]));
const use = (sim, slot) => sim.choose('p1', `move ${slot}`);
const TOXIC = 1;
const SPLASH = 2;

{
  const sim = raid('4 3');
  const step = Math.floor(boss(sim).maxhp / 16);
  use(sim, TOXIC);
  for (let i = 0; i < 2; i++) use(sim, SPLASH);
  check('toxic builds as usual before the limit', boss(sim).status === 'tox', boss(sim).status);
  use(sim, SPLASH);
  check('the fourth tick is the last', hits(sim).join() === [1, 2, 3, 4].map(n => n * step).join(), hits(sim).join());
  check('the boss burns the venom off', !boss(sim).status, boss(sim).status);
  check('and says so', sim.log.some(line => line.startsWith('|-message|') && /venom/i.test(line)));
  for (let i = 0; i < 3; i++) {
    use(sim, TOXIC);
    check(`no new poison ${i + 1} turn(s) after`, !boss(sim).status, boss(sim).status);
  }
  check('nothing more was dealt while it was immune', hits(sim).length === 4, hits(sim).join());
  use(sim, TOXIC);
  check('then it can be poisoned again', boss(sim).status === 'tox', boss(sim).status);
  check('and it starts from the bottom', hits(sim)[4] === step, hits(sim).join());
}

{
  const sim = raid(null);
  use(sim, TOXIC);
  for (let i = 0; i < 5; i++) use(sim, SPLASH);
  const step = Math.floor(boss(sim).maxhp / 16);
  check('a battle that was not told keeps stock toxic', hits(sim).join() === [1, 2, 3, 4, 5, 6].map(n => n * step).join(), hits(sim).join());
}

if (failures) {
  console.error(`Showdown raid venom: ${failures} of ${checks} checks failed`);
  process.exit(1);
}
console.log(`Showdown raid venom: ${checks} checks passed`);
