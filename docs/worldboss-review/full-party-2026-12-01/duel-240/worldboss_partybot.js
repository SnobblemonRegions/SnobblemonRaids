// Private PP-aware full-party driver for Cobblemon 1.8.2; not a player mod.
// A mineflayer player that can actually FIGHT in a Cobblemon raid battle, for the live scenarios in
// java_layer_test.py. bot.js only connects and idles; this one answers battle prompts.
//
// Commands arrive one per line on stdin; events leave one per line on stdout, prefixed "[name] ".
//   FIGHT            answer every battle_make_choice prompt from now on (arm this BEFORE the battle starts:
//                    the bot answers a prompt only if it arrives after FIGHT, and never re-prompts itself)
//   STOP             stop answering
//   MOVE a,b,c       move ids to use, cycled one per prompt, when the Pokemon knows them (else its first
//                    known move; a move the server rejects is never sent again)
//   DROP             tear the TCP connection down without a goodbye, like a crash or a cable pull
//   QUIT             a clean disconnect
//   SAY <text>       chat / run a command as this player
//   SHOPBUY <id>     send a raid-shop purchase for that entry id, as the shop screen does
//
// Events: READY, KICKED <why>, END <why>, MSG <chat>, BATTLE_INIT, BATTLE_END, REQUEST moves=.., PROMPT,
//         SENT <move>, PAYLOAD <channel>
//
// The wire format was read out of Cobblemon 1.7.3's bytecode (see the project memory on live testing):
//   cobblemon:battle_select_actions = battleId UUID (16 bytes) + u8 count + per response:
//     u8 type ordinal (SWITCH=0, MOVE=1, DEFAULT=2) then, for MOVE, MC-string moveName, a nullable
//     string targetPnx and a nullable string gimmickID (each: bool present [+ string]).
//   The battle id is the first 16 bytes of the clientbound cobblemon:battle_initialize payload.
// DEFAULT (2) was seen to be silently ignored by the server, so this only ever sends MOVE.

const mineflayer = require('mineflayer');
const { parseRequest, chooseAction } = require('./worldboss_party_protocol');
const SKIP_RECIPES = { '1.21': { play: { toClient: { types: { packet_declare_recipes: 'restBuffer' } } } } };
const readline = require('readline');

const [, , username, host, port, ...options] = process.argv;
const stationary = options.includes('--stationary');
if (options.some(option => option !== '--stationary')) throw new Error('Unknown duelbot option');
if (!username) {
  console.error('usage: node raidbot.js <username> [host] [port]');
  process.exit(1);
}

const tag = `[${username}]`;
const emit = (text) => console.log(`${tag} ${text}`);

const bot = mineflayer.createBot({
  host: host || '127.0.0.1',
  port: Number(port || 25565),
  username,
  version: '1.21.1',
  auth: 'offline',
  // Optional stationary-fixture comparison: retain vanilla movement updates and
  // teleport acknowledgements, but do not simulate local gravity/collisions.
  physicsEnabled: !stationary,
  checkTimeoutInterval: 120 * 1000, customPackets: SKIP_RECIPES, hideErrors: true, viewDistance: 2,
});

let battleId = null;
let fighting = false;
let preferred = [];          // move ids to use, in order, whenever the bot actually knows them
let preferredCursor = 0;
let request = null;
let known = [];              // the move ids the active Pokemon really has, from the last battle_queue_request
const refused = new Set();   // moves the server rejected this battle; never picked again

const varint = (value) => {
  const out = [];
  let n = value >>> 0;
  while (n > 0x7f) { out.push((n & 0x7f) | 0x80); n >>>= 7; }
  out.push(n);
  return Buffer.from(out);
};
const mcString = (text) => {
  const body = Buffer.from(text, 'utf8');
  return Buffer.concat([varint(body.length), body]);
};

function sendMove(moveName) {
  if (!battleId) { emit('NO_BATTLE_ID'); return; }
  const payload = Buffer.concat([
    battleId,
    Buffer.from([1]),            // one response
    Buffer.from([1]),            // type ordinal: MOVE
    mcString(moveName),
    Buffer.from([0]),            // targetPnx: absent
    Buffer.from([0]),            // gimmickID: absent
  ]);
  bot._client.write('custom_payload', {channel: 'cobblemon:battle_select_actions', data: payload});
  emit(`SENT ${moveName}`);
}

// A response with no payload after its type ordinal: FORFEIT=7, FLEE_ATTEMPT=8 (ShowdownActionResponseType
// declaration order on Cobblemon 1.8.1). FLEE_ATTEMPT is what the 1.8 client's Run button sends in a
// singles battle against a wild actor; the 1.7.3 client opened a forfeit confirmation instead.
function sendBare(ordinal, label) {
  if (!battleId) { emit('NO_BATTLE_ID'); return; }
  const payload = Buffer.concat([battleId, Buffer.from([1]), Buffer.from([ordinal])]);
  bot._client.write('custom_payload', {channel: 'cobblemon:battle_select_actions', data: payload});
  emit(`SENT ${label}`);
}

// Full pinned request replaces the previous request, including forced switches and PP.
function act() {
  if (!battleId || !request) return;
  const current = request; request = null;
  const choice = chooseAction(current, preferred);
  if (!choice) { emit('NO_VALID_ACTION'); return; }
  if (choice.kind === 'move') { sendMove(choice.id); return; }
  const uuid = Buffer.from(choice.uuid.replaceAll('-', ''), 'hex');
  bot._client.write('custom_payload', {channel:'cobblemon:battle_select_actions',
    data:Buffer.concat([battleId,Buffer.from([1,0]),uuid])});
  emit('SENT_SWITCH '+choice.uuid);
}

bot._client.on('add_resource_pack', (d) => { for (const r of [3, 4, 0]) bot._client.write('resource_pack_receive', {uuid: d.uuid, result: r}); });
bot.once('spawn', () => emit('READY'));
bot.on('message', (message) => {
  const text = message.toString().split('\n').join(' ');
  emit(`MSG ${text}`);
  // "Invalid action choice for X's Y: MoveActionResponse(moveName=foo, ..." -- stop re-sending it.
  const rejected = /Invalid action choice.*moveName=([a-z0-9]+)/.exec(text);
  if (rejected) refused.add(rejected[1]);
});
bot.on('kicked', (reason) => emit(`KICKED ${typeof reason === 'string' ? reason : JSON.stringify(reason)}`));
bot.on('end', (reason) => { emit(`END ${reason}`); process.exit(0); });
bot.on('error', (err) => emit(`ERROR ${err.message}`));
// Cobblemon's custom entity metadata makes the vanilla protocol parser noisy; it is not fatal here.
process.on('uncaughtException', (err) => emit(`UNCAUGHT ${String(err.message).split('\n')[0]}`));

bot._client.on('custom_payload', (packet) => {
  const channel = packet.channel;
  if (!channel || !channel.startsWith('cobblemon:')) return;
  const data = Buffer.from(packet.data || []);
  // Anything that is not a battle packet is logged by name only, so a timeline of one move can show
  // its animation packet next to the health change without spamming entity traffic.
  if (!channel.startsWith('cobblemon:battle')) {
    return;
  }
  if (channel === 'cobblemon:battle_health_change' && data.length >= 6) {
    // string pnx, float newHealth, nullable float newMaxHealth. Which Pokemon moved is what a timing
    // check needs: the player's own Pokemon take damage through this packet too.
    const n = data[0];
  }
  if (channel === 'cobblemon:battle_message') {
  }
  if (channel === 'cobblemon:battle_initialize' && data.length >= 16) {
    battleId = Buffer.from(data.subarray(0, 16)); request = null;
    emit('BATTLE_INIT');
  } else if (channel === 'cobblemon:battle_queue_request') {
    request = null;
    try {
      request = parseRequest(data);
      known = request.active[0]?.moves.map(m => m.id) || [];
      emit('REQUEST moves='+known.join(','));
      emit('REQUEST_STATE '+JSON.stringify(request));
      emit('REQUEST_BYTES '+data.toString('base64'));
    } catch (failure) { emit('PROTOCOL_ERROR '+failure.message); }
  } else if (channel === 'cobblemon:battle_make_choice') {
    emit('PROMPT');
    if (fighting) act();
  } else if (channel === 'cobblemon:battle_end') {
    emit('BATTLE_END');
    battleId = null; request = null;
    refused.clear();
  }
});

// Is the packet stream still alive? A throw while parsing one of Cobblemon's custom entities can
// leave the client deaf, which looks exactly like "the server never sent the prompt".
let packetCount = 0;
let lastPacket = '';
bot._client.on('packet', (data, meta) => { packetCount++; lastPacket = meta.name; });
bot._client.on('error', (err) => emit(`CLIENT_ERROR ${String(err.message).split('\n')[0].slice(0, 160)}`));
//heartbeat off

readline.createInterface({input: process.stdin}).on('line', (line) => {
  const [command, ...rest] = line.trim().split(' ');
  const argument = rest.join(' ');
  switch (command.toUpperCase()) {
    case 'FIGHT': fighting = true; emit('AUTOFIGHT on'); break;
    case 'STOP': fighting = false; emit('AUTOFIGHT off'); break;
    case 'FLEE': sendBare(8, 'FLEE_ATTEMPT'); break;
    case 'FORFEIT': sendBare(7, 'FORFEIT'); break;
    case 'MOVE': preferred = argument.split(',').map((m) => m.trim()).filter(Boolean); preferredCursor = 0; emit(`MOVES ${preferred.join(',')}`); break;
    case 'DROP': emit('DROPPING'); bot._client.socket.destroy(); break;
    case 'QUIT': bot.quit(); break;
    case 'POSITION': emit('POSITION '+JSON.stringify(bot.entity.position));break;
    case 'EDGE': {
      const [x,z,seconds]=argument.split(' ').map(Number);
      if(!Number.isFinite(x)||!Number.isFinite(z)||seconds<1||seconds>5)throw new Error('Invalid edge probe');
      const Vec=bot.entity.position.constructor;let minY=bot.entity.position.y;
      const sample=()=>{minY=Math.min(minY,bot.entity.position.y);};
      bot.on('physicsTick',sample);
      bot.lookAt(new Vec(x,bot.entity.position.y+bot.entity.height,z),true);
      bot.setControlState('forward',true);bot.setControlState('sprint',true);bot.setControlState('jump',true);
      setTimeout(()=>{bot.clearControlStates();bot.removeListener('physicsTick',sample);emit('EDGE_DONE '+JSON.stringify({position:bot.entity.position,minY}));},seconds*1000);
      break;
    }
    case 'GO': {fighting=true;act();break;}
    case 'WALK': {
      const [x,z]=argument.split(' ').map(Number);
      const Vec=bot.entity.position.constructor;
      bot.lookAt(new Vec(x,bot.entity.position.y+bot.entity.height,z),true);
      bot.setControlState('forward',true);
      const tick=()=>{
        if(Math.hypot(bot.entity.position.x-x,bot.entity.position.z-z)<.3){
          bot.setControlState('forward',false);bot.removeListener('physicsTick',tick);
          emit('WALK_DONE '+JSON.stringify(bot.entity.position));
        }
      };
      bot.on('physicsTick',tick);break;
    }
    case 'SAY': bot.chat(argument); break;
    case 'SHOPBUY': {
      // cobbleraids:shop_action_v1 = VAR_INT page index + string entry id; the server answers in chat.
      bot._client.write('custom_payload', {
        channel: 'cobbleraids:shop_action_v1',
        data: Buffer.concat([varint(0), mcString(argument)]),
      });
      emit(`SHOPBUY ${argument}`);
      break;
    }
    default: emit(`UNKNOWN_COMMAND ${command}`);
  }
});
