"""v06 closed full-block guardrails for the playable court, arrival and observer terrace."""
import gzip,hashlib,json,math
from collections import deque
import numpy as np
import build_sanctuary as base
import grand_sanctuary as grand
import finish_sanctuary as detail
from native_import import cuboids

def footprint():
    z,x=np.indices((base.SIZE,base.SIZE));x=x-base.C;z=z-base.C
    return (x*x+z*z<=78**2) | ((abs(x)<=7)&(z>=71)&(z<=110)) | ((abs(x)<=13)&(z>=107)&(z<=123))

def boundary(mask):
    inner=mask.copy();padded=np.pad(mask,1,constant_values=False)
    for dz in [-1,0,1]:
        for dx in [-1,0,1]:inner &= padded[1+dz:1+dz+mask.shape[0],1+dx:1+dx+mask.shape[1]]
    return mask & ~inner

def validate(d,allowed=None):
    allowed=allowed or {'minecraft:glass','minecraft:polished_blackstone_bricks','minecraft:chiseled_deepslate'}
    mask=footprint();edge=boundary(mask)
    for z,x in np.argwhere(edge):
        assert d.get(x,base.FLOOR,z) not in [None,'minecraft:air'],('unsupported edge',int(x)-base.C,int(z)-base.C)
        for y in range(3):
            assert d.get(x,base.FEET+y,z) in allowed,('escape at edge',int(x)-base.C,y,int(z)-base.C)
    for x in range(-89,-76):
        for z in range(-17,18):
            if x not in [-89,-77] and z not in [-17,17]:continue
            for y in range(5,8):
                assert d.get(base.C+x,base.FEET+y,base.C+z) in allowed,('observer escape',x,y,z)

def build(omit_cloisters=()):
    d,_=grand.build(omit_cloisters);before=d.a.copy();mask=footprint();edge=boundary(mask)
    # Widen the closed arrival end into a real supported turnaround landing.
    for z,x in np.argwhere(mask):
        if d.get(x,base.FLOOR,z)=='minecraft:air':d.set(x,base.FLOOR,z,'minecraft:stone_bricks')
    # The old bridge rails/posts now sit inside the wider landing; remove those internal obstructions.
    for z in range(108,123):
        for x in [-7,7]:
            for y in range(5):d.set(base.C+x,base.FEET+y,base.C+z,'minecraft:air')
    for x in [-8,-6,6,8]:d.set(base.C+x,base.FEET+2,base.C+114,'minecraft:air')
    for z,x in np.argwhere(edge):
        for y in range(3):d.set(x,base.FEET+y,z,'minecraft:polished_blackstone_bricks' if y==0 else 'minecraft:glass')
    # Actual full cubes throughout: no low slab caps, climbable fence connections or hidden barriers.
    ring_points=np.argwhere(edge & (np.indices(edge.shape)[0]<base.C+76))
    for i in range(24):
        a=math.tau*i/24;target=np.array([base.C+78*math.sin(a),base.C+78*math.cos(a)])
        z,x=ring_points[np.argmin(((ring_points-target)**2).sum(axis=1))]
        for y in [1,2]:d.set(x,base.FEET+y,z,'minecraft:chiseled_deepslate')
    for x,z in [(x,z) for x in [-13,13] for z in [107,115,123]]+[(x,z) for x in [-7,7] for z in [80,96,104]]:
        if edge[base.C+z,base.C+x]:
            for y in [1,2]:d.set(base.C+x,base.FEET+y,base.C+z,'minecraft:chiseled_deepslate')
    # Observer floor is five blocks above court level; give it the same three-block guard height.
    for x in range(-89,-76):
        for z in range(-17,18):
            if x not in [-89,-77] and z not in [-17,17]:continue
            for y in range(5,8):d.set(base.C+x,base.FEET+y,base.C+z,'minecraft:polished_blackstone_bricks' if y==5 else 'minecraft:glass')
    detail.validate(d);validate(d)
    return d,before

def walk_reachable(d):
    air=d.idx['minecraft:air'];free=(d.a[base.FEET]==air)&(d.a[base.FEET+1]==air)&(d.a[base.FLOOR]!=air)
    seen=np.zeros_like(free);queue=deque([(base.C,base.C)]);seen[base.C,base.C]=True
    while queue:
        z,x=queue.popleft()
        for dz in [-1,0,1]:
            for dx in [-1,0,1]:
                nz,nx=z+dz,x+dx
                if 0<=nz<base.SIZE and 0<=nx<base.SIZE and free[nz,nx] and not seen[nz,nx]:
                    seen[nz,nx]=True;queue.append((nz,nx))
    return seen

def main():
    d,before=build();path=base.OUT/'sundering-sanctuary-guarded-v06.schem';d.id='sundering_sanctuary_v06';d.write_schem(str(path))
    path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-grand-v05.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()};ids=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[ids]),'v05 baseline drift'
    changed=d.a!=before;token=len(d.pal);delta=np.where(changed,np.where(d.a==0,token,d.a),0);restored=np.zeros_like(delta);commands=[]
    for x1,y1,z1,x2,y2,z2,pid in cuboids(delta):
        assert (x2-x1+1)*(y2-y1+1)*(z2-z1+1)<=32768
        restored[y1:y2+1,z1:z2+1,x1:x2+1]=pid
        state='minecraft:air' if pid==token else d.pal[pid]
        commands.append(f'fill {900+x1} {111+y1} {900+z1} {900+x2} {111+y2} {900+z2} {state}')
    assert np.array_equal(restored,delta)
    points=np.argwhere(changed);samples=[]
    for i in np.linspace(0,len(points)-1,64,dtype=int):
        y,z,x=map(int,points[i]);samples.append(dict(x=900+x,y=111+y,z=900+z,state=d.pal[int(before[y,z,x])]))
    (base.OUT/'guarded-v06-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'guarded-v06-baseline.json').write_text(json.dumps(samples,indent=2)+'\n')
    report=dict(version='v06',baseline='grand-v05',changed_blocks=int(changed.sum()),commands=len(commands),guard_height=3,
                edge_columns=int(boundary(footprint()).sum()),exact_delta_reconstruction=True,
                schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),production_deployed=False)
    (base.OUT/'guarded-v06-validation.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2))

if __name__=='__main__':main()
