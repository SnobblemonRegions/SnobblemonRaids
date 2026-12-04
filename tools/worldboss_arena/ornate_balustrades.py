"""v07: sculpted sanctuary balustrades over the tested v06 containment envelope."""
import gzip,hashlib,json,math,sys
import numpy as np
import build_sanctuary as base
import fall_safe_sanctuary as safe
import finish_sanctuary as detail
import finish_architecture as architecture
from native_import import cuboids

FULL={'minecraft:'+name for name in ['glass','purple_stained_glass','polished_blackstone_bricks',
      'chiseled_deepslate','polished_deepslate','polished_blackstone','gilded_blackstone','amethyst_block','gold_block']}

def build(omit_cloisters=()):
    d,_=safe.build(omit_cloisters);before=d.a.copy();mask=safe.footprint();edge=safe.boundary(mask);C=base.C;Y=base.FEET
    def cell(x,y,z,block):
        assert -C<=x<=C and -Y<=y<base.HEIGHT-Y and -C<=z<=C,(x,y,z)
        d.set(C+x,Y+y,C+z,block if block.startswith('minecraft:') else base.kit.b(block))
    for gz,gx in np.argwhere(edge):
        x,z=int(gx)-C,int(gz)-C
        if z>=107:
            coord=abs(x) if z==123 else z-107 if abs(x)==13 else abs(x)-7
            pier=coord%8 in [0,1] or (abs(x)>=12 and z in [107,123])
            ornament=coord%8==4;lamp=pier and coord%8==0
        elif z>=77 and abs(x)<=7:
            coord=z-80;pier=coord%8 in [0,1];ornament=coord%8==4;lamp=coord%16==0
        else:
            sector=(math.atan2(z,x)%math.tau)/math.tau*64
            fraction=sector%1;index=int(sector)
            pier=fraction<.14 or fraction>.86;ornament=.44<fraction<.56 and index%2==0
            lamp=pier and index%4==0 and fraction<.14
        cell(x,0,z,'polished_blackstone_bricks')
        cell(x,1,z,'chiseled_deepslate' if pier else 'amethyst_block' if ornament else 'purple_stained_glass')
        cell(x,2,z,'polished_deepslate' if pier else 'polished_blackstone')
        # Project only outward: no inner ledge from which a player could climb over the guard.
        if z>=107 and abs(x)>=12:dx,dz=(1 if x>0 else -1),0
        elif z==123:dx,dz=0,1
        elif z>=77 and abs(x)<=7:dx,dz=(1 if x>0 else -1),0
        elif abs(x)>abs(z):dx,dz=(1 if x>0 else -1),0
        else:dx,dz=0,(1 if z>0 else -1)
        ox,oz=x+dx,z+dz
        if -C<=ox<=C and -C<=oz<=C and not mask[C+oz,C+ox]:
            facing='east' if dx>0 else 'west' if dx<0 else 'south' if dz>0 else 'north'
            cell(ox,2,oz,base.kit.stair('polished_blackstone_brick',facing,top=True))
            if pier:
                cell(ox,-1,oz,'cobbled_deepslate');cell(ox,0,oz,'chiseled_deepslate')
        if pier:
            cell(x,3,z,'gilded_blackstone' if lamp else 'chiseled_deepslate')
            cell(x,4,z,base.kit.lantern() if lamp else base.kit.slab('polished_blackstone_brick'))
    # Framed observer loggia: taller sight windows, shouldered tracery and a raised cornice.
    for x in range(-89,-76):
        for z in range(-17,18):
            if x not in [-89,-77] and z not in [-17,17]:continue
            pier=(x in [-89,-77] and z in [-17,-12,-4,4,12,17]) or (z in [-17,17] and x in [-89,-83,-77])
            cell(x,5,z,'polished_blackstone_bricks')
            for y in [6,7,8]:cell(x,y,z,'chiseled_deepslate' if pier else 'glass')
            # The arch shoulders stay above the principal eye-level band.
            if not pier and x in [-89,-77] and min(abs(z-u) for u in [-17,-12,-4,4,12,17])==1:
                cell(x,8,z,'polished_deepslate')
            cell(x,9,z,'polished_blackstone_bricks' if pier else base.kit.slab('polished_blackstone_brick'))
            if pier and z in [-17,17]:cell(x,10,z,base.kit.lantern())
    # Grand fixture colors/ownership remain authoritative, even next to a decorated parapet.
    for s in architecture.sockets():
        cell(s['backingX'],s['y'],s['backingZ'],'ochre_froglight')
        cell(s['x'],s['y'],s['z'],'yellow_stained_glass')
    # The court-level parapet meets the raised terrace. Its caps must not replace that floor.
    d.a[Y+4,C-17:C+18,C-89:C-76]=before[Y+4,C-17:C+18,C-89:C-76]
    detail.validate(d);safe.validate(d,FULL)
    assert not (safe.walk_reachable(d)&~mask).any()
    return d,before

def main():
    d,before=build();path=base.OUT/'sundering-sanctuary-balustrades-v07.schem';d.id='sundering_sanctuary_v07';d.write_schem(str(path))
    path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-guarded-v06.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()};ids=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[ids]),'v06 baseline drift'
    baseline='guarded-v06'
    if '--patch-from' in sys.argv:
        old=base.OUT/sys.argv[sys.argv.index('--patch-from')+1]
        assert old.parent.resolve()==base.OUT.resolve() and old.suffix=='.schem'
        _,saved=base.nbt.load(str(old));saved=saved['Schematic'];states={v:k for k,v in saved['Blocks']['Palette'].items()}
        ids=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
        remap=np.array([d.pid(states[i]) for i in range(len(states))]);before=remap[ids];baseline=old.name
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
    (base.OUT/'balustrades-v07-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'balustrades-v07-baseline.json').write_text(json.dumps(samples,indent=2)+'\n')
    report=dict(version='v07',baseline=baseline,changed_blocks=int(changed.sum()),commands=len(commands),guard_height=3,
                edge_columns=int(edge_count()),exact_delta_reconstruction=True,
                schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),production_deployed=False)
    (base.OUT/'balustrades-v07-validation.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2))

def edge_count():return safe.boundary(safe.footprint()).sum()

if __name__=='__main__':main()
