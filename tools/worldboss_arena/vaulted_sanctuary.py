"""v09: complete pointed galleries, recessed cathedral tracery and feather-cut floor inlays."""
import gzip,hashlib,json,math
import numpy as np
import build_sanctuary as base
import ceremonial_sanctuary as previous
import finish_sanctuary as detail
import fall_safe_sanctuary as safe
import ornate_balustrades as ornate
from native_import import cuboids

GALLERIES=(-158,-122,-66,-26,22,158)

def build():
    d,_=previous.build();before=d.a.copy();C,Y=base.C,base.FEET
    def cell(x,y,z,state):
        assert -C<=x<=C and -Y<=y<base.HEIGHT-Y and -C<=z<=C,(x,y,z)
        d.set(C+x,Y+y,C+z,base.kit.b(state))
    for degrees in GALLERIES:
        a=math.radians(degrees);co,si=math.cos(a),math.sin(a)
        # Rasterize the entire plane instead of sampling local columns, which leaves diagonal gaps.
        for z in range(-115,116):
            for x in range(-115,116):
                radial=x*co+z*si;u=-x*si+z*co;t=radial-110
                # Older curved walls have several offset surfaces. Clear the complete reveal,
                # not only the new front plane, or old pilasters hang inside the opening.
                if abs(u)<8.5 and 104<=radial<=116:
                    for y in range(3,14):
                        if y<14-.7*abs(u):cell(x,y,z,'air')
                if abs(u)>11 or abs(t)>1.5:continue
                assert math.hypot(x,z)>106
                assert not (abs(x)<34 and z<-100),'Gallery must not cut into the cathedral'
                roof=18-int(abs(u)*.3);arch=14-.7*abs(u)
                for y in range(-5,22):
                    if y<0:
                        state='cobbled_deepslate' if y<-2 else 'polished_blackstone_bricks'
                    elif y>roof+1:state='air'
                    elif y==roof+1:state=base.kit.slab('polished_blackstone_brick')
                    elif y>=3 and abs(u)<8.5 and y<arch:state='air'
                    else:
                        state='deepslate_bricks'
                        if y in [0,1,roof]:state='polished_blackstone_bricks'
                        if abs(u)>9:state='polished_deepslate' if y%6 else 'chiseled_deepslate'
                        if t<-.5 and (abs(y-arch)<1.3 or (7.5<abs(u)<9.5 and 3<=y<10)):
                            state='stone_bricks' if y%4 else 'chiseled_stone_bricks'
                    # A small lit spandrel accent, backed within the wall rather than hanging in air.
                    if abs(u)<1 and y==16:
                        state='purple_stained_glass' if t<-.5 else 'ochre_froglight'
                    cell(x,y,z,state)
                # Projected front cornice gives the pointed silhouette a readable shadow line.
                if t<-.5:
                    cell(x,roof,z,'polished_deepslate')
                    cell(x-round(co),roof-1,z-round(si),base.kit.slab('polished_blackstone_brick'))
    # Four tall windows get actual mullions and restrained amber/violet panels, in the existing recess.
    for cx in [-15,-6,6,15]:
        for y in range(5,15):
            for dx in range(-2,3):
                old=d.get(C+cx+dx,Y+y,C-111)
                if 'stained_glass' not in old:continue
                state='gilded_blackstone' if dx==0 or y==10 else 'purple_stained_glass' if abs(dx)==2 else 'yellow_stained_glass'
                cell(cx+dx,y,-111,state)
    # Small relief above the rose window. It stays on the facade rather than becoming a new monument.
    for y in range(41,47):
        for x in range(-3,4):
            distance=abs(x)+abs(y-44)
            if distance<=3:cell(x,y,-107,'polished_blackstone' if distance==3 else 'gilded_blackstone' if distance==2 else 'amethyst_block')
    # Tonal feather cuts inside the existing lancets; quiet open fields remain available to the Veil.
    for z in range(-62,63):
        for x in range(-62,63):
            a=math.atan2(z,x);axis=math.pi/6+round((a-math.pi/6)/(math.pi/3))*math.pi/3
            u=x*math.cos(axis)+z*math.sin(axis);v=-x*math.sin(axis)+z*math.cos(axis)
            if not 28<u<56 or not 1<abs(v)<5:continue
            old=d.get(C+x,Y-1,C+z)
            if old!='minecraft:polished_tuff':continue
            cut=(u-27-abs(v)*1.25)%8
            if cut<.85:cell(x,-1,z,'polished_andesite')
            elif cut<1.7:cell(x,-1,z,'tuff_bricks')
    detail.validate(d);safe.validate(d,ornate.FULL)
    assert not (safe.walk_reachable(d)&~safe.footprint()).any()
    return d,before

def main():
    d,before=build();path=base.OUT/'sundering-sanctuary-vaulted-v09.schem';d.id='sundering_sanctuary_v09'
    d.write_schem(str(path));path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-ceremonial-v08.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()}
    old=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[old]),'v08 baseline drift'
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
        (base.OUT/f'vaulted-v09-{suffix}.json').write_text(json.dumps(value,indent=2)+'\n')
    report=dict(version='v09',baseline='ceremonial-v08',commands=len(commands),changed_blocks=int(changed.sum()),
        schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),exact_delta_reconstruction=True,
        galleries=GALLERIES,production_deployed=False)
    (base.OUT/'vaulted-v09-validation.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps(report,indent=2))

if __name__=='__main__':main()
