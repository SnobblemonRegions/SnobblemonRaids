"""v10: a coherent arrival causeway, layered gate reveal and recessed rift window."""
import gzip,hashlib,json
import numpy as np
import build_sanctuary as base
import vaulted_sanctuary as previous
import finish_sanctuary as detail
import fall_safe_sanctuary as safe
import ornate_balustrades as ornate
from native_import import cuboids

def build():
    d,_=previous.build();before=d.a.copy();C,Y=base.C,base.FEET;mask=safe.footprint()
    def cell(x,y,z,state):
        assert -C<=x<=C and -Y<=y<base.HEIGHT-Y and -C<=z<=C,(x,y,z)
        d.set(C+x,Y+y,C+z,base.kit.b(state))
    for z in range(74,123):
        for x in range(-5,6):
            state='polished_tuff'
            if abs(x)==5:state='polished_deepslate'
            elif abs(x)==3:state='chiseled_stone_bricks'
            elif abs(x)<=1:state='smooth_stone'
            if x==0 and z%3==0:state='amethyst_block'
            for centre in [84,100,116]:
                diamond=abs(x)+abs(z-centre)
                if diamond==2:state='gilded_blackstone'
                elif diamond==1:state='polished_deepslate'
                elif diamond==0:state='amethyst_block'
            cell(x,-1,z,state)
    # Outward piers: every above-floor voxel stays outside the existing playable footprint.
    for z,offset in [(80,9),(100,9),(116,15)]:
        for sign in [-1,1]:
            cx=sign*offset
            for y in range(-3,7):
                for dx in [-1,0,1]:
                    for dz in [-1,0,1]:
                        x,zz=cx+dx,z+dz
                        assert not mask[C+zz,C+x],('pier intrudes on player route',x,zz)
                        state='polished_blackstone_bricks' if y in [-3,-1,0,5,6] else 'polished_deepslate'
                        if abs(dx)==1 and abs(dz)==1 and 1<=y<=4:state='chiseled_deepslate'
                        cell(x,y,zz,state)
            for y in [2,3,4]:
                cell(cx-sign,y,z,'purple_stained_glass');cell(cx,y,z,'ochre_froglight')
            cell(cx,7,z,base.kit.lantern())
    # Remove the old pixelated gold crest and swept wing slivers, leaving both tower masses intact.
    for y in range(45,54):
        for z in range(88,95):
            for x in range(-13,14):cell(x,y,z,'air')
    for sign in [-1,1]:
        for y in [50,51]:
            for z in [89,90,91]:cell(sign*14,y,z,'air')
    # Nested archivolts add depth to the existing tall opening, far above route headroom.
    for x in range(-17,18):
        profile=42-round(abs(x)*.68)
        for z,dy,state in [(94,0,'polished_deepslate'),(95,1,'stone_bricks'),(96,2,'polished_blackstone_bricks')]:
            cell(x,profile+dy,z,state)
            cell(x,profile+dy+1,z,base.kit.slab('polished_blackstone_brick'))
    # A continuous gabled spandrel ties the window into the vault rather than perching it on a stem.
    for x in range(-10,11):
        foot=44-round(abs(x)*.68);roof=55-abs(x)
        for y in range(foot,roof+1):
            for z in [96,97,98]:
                state='deepslate_bricks'
                if z==98 and (y==roof or abs(x)==10):state='stone_bricks'
                cell(x,y,z,state)
        for z in [96,97,98]:cell(x,roof+1,z,base.kit.slab('polished_blackstone_brick'))
    # The glazing is a block behind the face, with a permanent light backing.
    for y in range(45,54):
        half=4-abs(y-49)
        for x in range(-half,half+1):
            if abs(x)==half:
                for z in [96,97,98]:cell(x,y,z,'stone_bricks')
            else:
                cell(x,y,96,'ochre_froglight')
                cell(x,y,97,'gilded_blackstone' if y==49 else 'yellow_stained_glass' if x==0 else 'purple_stained_glass')
                cell(x,y,98,'air')
    detail.validate(d);safe.validate(d,ornate.FULL)
    assert not (safe.walk_reachable(d)&~mask).any()
    return d,before

def main():
    d,before=build();path=base.OUT/'sundering-sanctuary-processional-v10.schem';d.id='sundering_sanctuary_v10'
    d.write_schem(str(path));path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-vaulted-v09.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()}
    old=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[old]),'v09 baseline drift'
    changed=d.a!=before;token=len(d.pal);delta=np.where(changed,np.where(d.a==0,token,d.a),0)
    restored=np.zeros_like(delta);commands=[]
    for x1,y1,z1,x2,y2,z2,pid in cuboids(delta):
        assert (x2-x1+1)*(y2-y1+1)*(z2-z1+1)<=32768
        restored[y1:y2+1,z1:z2+1,x1:x2+1]=pid
        commands.append(f'fill {900+x1} {111+y1} {900+z1} {900+x2} {111+y2} {900+z2} '+('minecraft:air' if pid==token else d.pal[pid]))
    assert np.array_equal(delta,restored)
    samples=[];points=np.argwhere(changed)
    for i in np.linspace(0,len(points)-1,64,dtype=int):
        y,z,x=map(int,points[i]);samples.append(dict(x=900+x,y=111+y,z=900+z,state=d.pal[int(before[y,z,x])]))
    for suffix,value in [('commands',commands),('baseline',samples)]:
        (base.OUT/f'processional-v10-{suffix}.json').write_text(json.dumps(value,indent=2)+'\n')
    report=dict(version='v10',baseline='vaulted-v09',commands=len(commands),changed_blocks=int(changed.sum()),
        schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),exact_delta_reconstruction=True,production_deployed=False)
    (base.OUT/'processional-v10-validation.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps(report,indent=2))

if __name__=='__main__':main()
