'use strict';
const assert=require('node:assert/strict');
const {parseRequest}=require('./worldboss_party_protocol');

/** Audit real request/response order, independently of the driver's preferred-move policy. */
function audit(text) {
  let request=null,claimed=null,pendingSwitch=null;
  const result={packets:0,moves:0,switches:0,confirmed_switches:0,exhausted_pp_avoided:0};
  for(const line of text.split(/\r?\n/)) {
    assert(!/PROTOCOL_ERROR|Invalid action choice|NO_VALID_ACTION/.test(line),'Native driver failure: '+line);
    assert(!/\] (?:UNCAUGHT|CLIENT_ERROR|ERROR)\b/.test(line),'Native driver transport failure: '+line);
    if(line.endsWith(' BATTLE_INIT')||line.endsWith(' BATTLE_END')) {request=null;claimed=null;pendingSwitch=null;}
    let match=line.match(/ REQUEST_STATE (.*)$/);
    if(match) {
      claimed=JSON.parse(match[1]);request=null;
    }
    match=line.match(/ REQUEST_BYTES (.*)$/);
    if(match) {
      request=parseRequest(Buffer.from(match[1],'base64'));assert.deepEqual(request,claimed);result.packets++;
      if(pendingSwitch && request.party.some(p=>p.uuid===pendingSwitch && p.active)) {
        result.confirmed_switches++;pendingSwitch=null;
      }
    }
    match=line.match(/ SENT_SWITCH ([a-f0-9-]+)$/);
    if(match) {
      assert(request&&!request.wait,'Switch without current request');
      const target=request.party.find(p=>p.uuid===match[1]);
      assert(target&&!target.active&&!target.reviving&&!target.commanding&&Number.parseFloat(target.condition)>0,'Invalid replacement');
      assert(request.forceSwitch.some(Boolean)||!request.active[0]?.trapped,'Trapped voluntary switch');
      result.switches++;pendingSwitch=match[1];request=null;
    }
    match=line.match(/ SENT ([a-z0-9]+)$/);
    if(match) {
      assert(request&&!request.wait&&!request.forceSwitch.some(Boolean),'Move without current move request');
      const move=request.active[0]?.moves.find(m=>m.id===match[1]);
      assert(move&&move.pp>0&&!move.disabled,'Exhausted, unknown or disabled move sent');
      if(request.active[0].moves.some(m=>m.pp===0))result.exhausted_pp_avoided++;
      result.moves++;request=null;
    }
  }
  return result;
}
module.exports={audit};
if(require.main===module) {
  const fs=require('node:fs');
  for(const path of process.argv.slice(2))console.log(JSON.stringify({file:path,...audit(fs.readFileSync(path,'utf8'))}));
}
