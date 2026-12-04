'use strict';

/** Layout verified against Cobblemon 1.8.2 saveToBuffer methods; unsupported layouts fail closed. */
function parseRequest(buffer) {
  if (!Buffer.isBuffer(buffer) || buffer.length > 1048576) throw Error('Invalid request buffer');
  let at=0;
  const byte=()=>{if(at>=buffer.length)throw Error('Truncated request');return buffer[at++];};
  const bool=()=>{const b=byte();if(b>1)throw Error('Invalid boolean');return !!b;};
  const integer=()=>{let n=0;for(let i=0;i<5;i++){const b=byte();n+=(b&127)*2**(7*i);if(!(b&128))return n;}throw Error('Invalid VarInt');};
  const string=()=>{const n=integer();if(n>32767||at+n>buffer.length)throw Error('Invalid string');const s=buffer.toString('utf8',at,at+n);at+=n;return s;};
  const skip=n=>{for(let i=0;i<n;i++)byte();};
  const list=(limit,read)=>{const n=byte();if(n>limit)throw Error('Unsupported list size');return Array.from({length:n},read);};
  const gimmick=()=>{if(bool()){string();skip(4);bool();}};
  const moveset=()=>{
    const moves=list(4,()=>{const id=string();string();const pp=byte(),maxpp=byte();skip(4);return {id,pp,maxpp,disabled:bool()};});
    const trapped=bool();bool();bool();
    if(bool())for(let i=0;i<moves.length;i++)gimmick();
    bool();if(bool())for(let i=0;i<moves.length;i++)gimmick();
    if(bool())string();
    return {moves,trapped};
  };
  const wait=bool(),active=list(1,moveset),forceSwitch=list(1,bool);bool();
  const party=[];
  if(bool()) {
    skip(16);string();
    list(6,()=>{
      const ident=string(),details=string(),condition=string();
      const active=bool(),reviving=bool(),commanding=bool();list(4,string);
      string();string();string();list(8,string);list(8,string);
      const uuid=details.split(',')[1]?.trim();
      if(!/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(uuid||''))throw Error('Invalid party UUID');
      party.push({ident,uuid,condition,active,reviving,commanding});
    });
  }
  if(at!==buffer.length)throw Error('Unexpected request tail');
  return {wait,active,forceSwitch,party};
}

/** Singles-only private rehearsal controller; never guesses an action from a stale request. */
function chooseAction(request, preferred = []) {
  if (!request || request.wait) return null;
  const bench = request.party.find(p => !p.active && !p.reviving && !p.commanding && Number.parseFloat(p.condition) > 0);
  if (request.forceSwitch.some(Boolean)) return bench ? {kind:'switch',uuid:bench.uuid} : null;
  if (request.active.length !== 1) return null;
  const moves = request.active[0]?.moves.filter(m => m.pp > 0 && !m.disabled) || [];
  const id = preferred.find(id => moves.some(m => m.id === id)) || moves[0]?.id;
  if (id) return {kind:'move',id};
  return bench && !request.active[0]?.trapped ? {kind:'switch',uuid:bench.uuid} : null;
}
module.exports = { chooseAction, parseRequest };
