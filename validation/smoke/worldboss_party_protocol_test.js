const test = require('node:test');
const assert = require('node:assert/strict');
const { chooseAction, parseRequest } = require('./worldboss_party_protocol');
const native = require('./fixtures/worldboss-party-1.8.2.json');
const {audit}=require('./worldboss_party_audit');
const str = s => Buffer.concat([Buffer.from([Buffer.byteLength(s)]),Buffer.from(s)]);
const move = (id,pp,disabled=false) => Buffer.concat([str(id),str(id),Buffer.from([pp,20,0,0,0,0,+disabled])]);
const uuidA='00000000-0000-0000-0000-000000000001',uuidB='00000000-0000-0000-0000-000000000002';
const pokemon=(uuid,condition,active)=>Buffer.concat([str('p1: test'),str('Glaceon, '+uuid+', L100'),str(condition),
  Buffer.from([+active,0,0,0]),str('pressure'),str('pokeball'),str('pressure'),Buffer.from([0,0])]);
const side=Buffer.concat([Buffer.alloc(16),str('p1'),Buffer.from([2]),pokemon(uuidA,'0 fnt',true),pokemon(uuidB,'100/100',false)]);

test('pinned native request layout preserves PP, disabled state, force switch and party identities', () => {
  const bytes=Buffer.concat([Buffer.from([0,1,2]),move('icebeam',0),move('shadowball',10,true),
    Buffer.from([0,0,0,0,0,0,0,1,1,0,1]),side]);
  const r=parseRequest(bytes);
  assert.equal(r.active[0].moves[0].pp,0);assert.equal(r.active[0].moves[1].disabled,true);
  assert.deepEqual(r.forceSwitch,[true]);assert.equal(r.party[1].uuid,uuidB);
  assert.deepEqual(chooseAction(r),{kind:'switch',uuid:uuidB});
  assert.throws(()=>parseRequest(bytes.subarray(0,bytes.length-1)));
  assert.throws(()=>parseRequest(Buffer.concat([bytes,Buffer.from([0])])));
});

test('current PP and disabled flags override preferred moves', () => {
  const request = { wait:false, forceSwitch:[], active:[{ moves:[
    { id:'icebeam',pp:0,disabled:false }, { id:'blizzard',pp:5,disabled:true },
    { id:'shadowball',pp:10,disabled:false }
  ]}], party:[] };
  assert.deepEqual(chooseAction(request,['icebeam','blizzard','shadowball']),{kind:'move',id:'shadowball'});
  assert.equal(chooseAction({...request,wait:true},['icebeam']),null);
});

test('forced switch uses only a living inactive party UUID from this request', () => {
  const party=[{uuid:'active',active:true,condition:'0 fnt'},
    {uuid:'fainted',active:false,condition:'0 fnt'},
    {uuid:'living',active:false,condition:'120/200 par'}];
  const request={wait:false,forceSwitch:[true],active:[],party};
  assert.deepEqual(chooseAction(request),{kind:'switch',uuid:'living'});
  assert.equal(chooseAction({...request,party:party.slice(0,2)}),null);
  assert.equal(chooseAction(null),null);
});

test('metadata-only requests cannot trigger a switch and trapped exhausted actors do not invent moves', () => {
  const party=[{uuid:uuidB,active:false,condition:'100/100'}];
  assert.equal(chooseAction({wait:false,active:[],forceSwitch:[],party}),null);
  assert.equal(chooseAction({wait:false,active:[{moves:[],trapped:true}],forceSwitch:[],party}),null);
  assert.deepEqual(chooseAction({wait:false,active:[{moves:[{id:'struggle',pp:1,disabled:false}]}],forceSwitch:[],party:[]}),{kind:'move',id:'struggle'});
});

test('actual native packets decode unchanged and exhausted preferred PP is skipped', () => {
  const first=parseRequest(Buffer.from(native.first.packet,'base64'));
  assert.equal(first.party.length,6);assert.equal(first.active[0].moves[0].id,'thunderbolt');
  assert.equal(first.active[0].moves[0].pp,15);
  const forced=parseRequest(Buffer.from(native.forced.packet,'base64'));
  assert.deepEqual(chooseAction(forced),{kind:'switch',uuid:native.forced.replacement});
  const empty=parseRequest(Buffer.from(native.empty_pp.packet,'base64'));
  assert.equal(empty.active[0].moves.find(m=>m.id==='icebeam').pp,0);
  assert.notEqual(chooseAction(empty,['icebeam']).id,'icebeam');
});

test('audit requires the native packet and rejects exhausted responses', () => {
  const state=parseRequest(Buffer.from(native.empty_pp.packet,'base64'));
  const metadata='[fixture] REQUEST_STATE '+JSON.stringify(state)+'\n';
  assert.throws(()=>audit(metadata+'[fixture] SENT shadowball'));
  const packet=metadata+'[fixture] REQUEST_BYTES '+native.empty_pp.packet+'\n';
  assert.throws(()=>audit(packet+'[fixture] SENT icebeam'));
  assert.deepEqual(audit(packet+'[fixture] SENT shadowball'),{
    packets:1,moves:1,switches:0,confirmed_switches:0,exhausted_pp_avoided:1});
});

test('transport and uncaught driver failures invalidate the sample', () => {
  for(const kind of ['UNCAUGHT','CLIENT_ERROR','ERROR','PROTOCOL_ERROR'])
    assert.throws(()=>audit('[fixture] '+kind+' failed'));
});
