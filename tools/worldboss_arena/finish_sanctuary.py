"""Sanctuary v04: architectural detailing over the exact v03 study, no live writes."""
import gzip,hashlib,json,math,sys
import numpy as np
import build_sanctuary as base
import finish_architecture as previous
from native_import import cuboids

def build(omit_cloisters=()):
    d=previous.build(omit_cloisters);before=d.a.copy();C=base.C;Y=base.FEET;b=base.kit.b
    def cell(x,y,z,state):
        assert -C<=x<=C and -Y<=y<base.HEIGHT-Y and -C<=z<=C,(x,y,z)
        d.set(C+x,Y+y,C+z,b(state))
    def fill(x1,y1,z1,x2,y2,z2,state):
        assert -C<=x1<=x2<=C and -Y<=y1<=y2<base.HEIGHT-Y and -C<=z1<=z2<=C
        d.fill(C+x1,Y+y1,C+z1,C+x2,Y+y2,C+z2,b(state))
    def local(angle,r,u,y,state):
        cell(round(r*math.cos(angle)-u*math.sin(angle)),y,round(r*math.sin(angle)+u*math.cos(angle)),state)
    # Large, calm flagstone fields. Wear occurs in patches rather than salt-and-pepper noise.
    for z in range(-70,71):
        for x in range(-70,71):
            r=math.hypot(x,z)
            if r>70:continue
            patch=((x//5)*31+(z//7)*17)%23
            material='smooth_stone'
            if patch in [1,3,9,17]:material='stone_bricks'
            elif patch in [5,14]:material='polished_andesite'
            elif patch==7:material='cracked_stone_bricks'
            elif patch==20:material='tuff_bricks'
            if (x%16==0 and z%16 in range(2,14)) or (z%16==0 and x%16 in range(2,14)):
                material='polished_andesite'
            if 66<r<=70:
                material='stone_bricks' if int(math.atan2(z,x)*24/math.tau)%2 else 'polished_tuff'
                if 68<r<69 and (x+z)%7==0:material='chiseled_stone_bricks'
            if abs(r-12)<.45:material='polished_deepslate'
            # A sparse, broken fracture traces the sanctuary; not a mechanical dial.
            if 16<r<64 and abs(z-.38*x-5*math.sin(x*.08))<.45 and (x//6)%3!=0:
                material='amethyst_block'
            cell(x,-1,z,material)
    # Retain all permanent floor lights from v03.
    for radius,count in [(31,12),(50,18),(70,24)]:
        for i in range(count):
            a=math.tau*(i+.5)/count;cell(round(radius*math.cos(a)),-1,round(radius*math.sin(a)),'ochre_froglight')
    # Curved ribs: layered plinths, narrow pilasters, deep reveals and splintered inward crowns.
    for index,(degrees,h) in enumerate(zip(previous.ANGLES,previous.HEIGHTS)):
        a=math.radians(degrees)
        for r in range(83,99):
            for u in range(-6,7):
                for y in [-3,-2,-1]:local(a,r,u,y,'cobbled_deepslate' if y==-3 else 'polished_blackstone_bricks')
                if 85<=r<=95 and abs(u)<=5:local(a,r,u,0,'chiseled_deepslate')
        for y in range(1,h-6):
            r=90-14*(y/h)**1.65;w=4 if y<10 else (3 if y<h-8 else 2)
            for u in [-w,w]:
                local(a,r-w-.8,u,y,'polished_deepslate' if y%9 else 'chiseled_deepslate')
            if y%11 in [0,1]:
                for u in range(-w-1,w+2):local(a,r-w-1,u,y,'polished_blackstone_bricks')
            if y in [10,11,24,25]:
                for u in [-w-1,w+1]:local(a,r-w-1,u,y,'gilded_blackstone')
            if y>8 and y%7 not in [0,1]:local(a,r-w-.8,0,y,'polished_blackstone')
        # Exterior flying buttresses give the lower silhouette depth without entering the court.
        for y in range(1,20):
            r=100-y*.56
            for u in [-5,5]:
                for v in [0,1]:local(a,r+v,u,y,'deepslate_bricks' if y%5 else 'chiseled_deepslate')
        for t in range(15):
            r=77-t*.95;y=h-8+round(t*.33)
            for u in range(-max(0,3-t//5),max(0,3-t//5)+1):
                for yy in range(y,y+max(1,4-t//4)):
                    local(a,r,u,yy,'gilded_blackstone' if t in [1,2,3] else 'deepslate_tiles')
            if t in [9,13]:local(a,r,0,y,'amethyst_block')
    # Broken arcades form a background layer, leaving the south reveal and observer view open.
    # Rasterize every voxel: sampling at integer degrees leaves gaps at this radius.
    for z in range(-114,115):
        for x in range(-114,115):
            r=math.hypot(x,z)
            if not 106<=r<=114:continue
            degrees=math.degrees(math.atan2(z,x))
            if not (-172<=degrees<30 or 143<=degrees<172):continue
            bay=(degrees+180)%18;roof=10+(int(degrees)//18)%4
            for y in range(-7,0):
                if 109-(y+7)*.4<=r<=111+(y+7)*.4:
                    cell(x,y,z,'cobbled_deepslate' if (x+z+y)%5 else 'basalt')
            if not 108<=r<=111:continue
            for y in range(roof):
                opening=4<=bay<=13 and 3<=y<=7 and abs(bay-8.5)+max(0,y-5)<=5
                if opening:continue
                state='cobbled_deepslate' if (x+z+3*y)%13==0 else 'deepslate_bricks'
                if y in [0,1,roof-1]:state='polished_blackstone_bricks'
                cell(x,y,z,state)
            if bay<2 or bay>16:
                for y in range(roof+2):cell(x,y,z,'chiseled_deepslate' if y%4==0 else 'polished_deepslate')
    for degrees in range(-162,25,18):
        a=math.radians(degrees)
        local(a,107,0,2,'ochre_froglight');local(a,107,0,3,'polished_blackstone_slab')
    # Cloister windows acquire deep stone reveals, stepped cornices and flanking turrets.
    for index,degrees in enumerate([-145,-100,-55,-10,145]):
        if degrees in omit_cloisters:continue
        a=math.radians(degrees);h=[16,21,24,18,16][index]
        for u in [-8,8]:
            for y in range(h+3):
                for r in [100,101,102]:
                    local(a,r,u,y,'chiseled_stone_bricks' if y in [2,10,h-2] else 'polished_deepslate')
            for r in range(99,104):
                for v in range(u-1,u+2):local(a,r,v,h+3,'polished_blackstone_slab')
        for y in range(3,16):
            u=5 if y<=10 else max(1,15-y)
            for side in [-u,u]:local(a,101,side,y,'stone_bricks')
        for u in range(-9,10):
            local(a,102,u,h-2,'polished_blackstone_brick_slab')
            if u%4==0:local(a,101,u,h-1,'gilded_blackstone')
        for side in [-6,6]:
            local(a,100,side,5,'ochre_froglight');local(a,99,side,6,'polished_blackstone_slab')
    # Six suspended fragments add depth behind the ribs; no entities, sand or falling blocks.
    fragments=[(-160,116,28),(-124,117,42),(-83,116,48),(-43,117,36),(12,117,30),(152,116,35)]
    for i,(degrees,r,h) in enumerate(fragments):
        a=math.radians(degrees);cx=round(r*math.cos(a));cz=round(r*math.sin(a))
        for yy in range(-8,1):
            radius=1+(yy+8)*.48
            for dx in range(-5,6):
                for dz in range(-5,6):
                    if math.hypot(dx,dz)<=radius:cell(cx+dx,h+yy,cz+dz,'basalt' if (dx+dz+yy)%3 else 'cobbled_deepslate')
        for dx in range(-3,4):
            cell(cx+dx,h+1,cz,'polished_blackstone_bricks')
        for side in [-3,3]:
            for yy in range(1,8-i%3):cell(cx+side,h+yy,cz,'deepslate_bricks')
        cell(cx,h+2,cz,'ochre_froglight');cell(cx,h+3,cz,'polished_blackstone_slab')
        for dx in range(-2,3):cell(cx+dx,h+7-abs(dx),cz,'polished_blackstone_brick_slab')
    # Bridge and gate are detailed at eye level as well as against the skyline.
    for z in range(74,120):
        for x in range(-6,7):
            cell(x,-1,z,'polished_tuff' if abs(x)>=5 else 'smooth_stone' if (x+z//5)%7 else 'stone_bricks')
        for x in [-7,7]:
            cell(x,0,z,'polished_blackstone_bricks')
            cell(x,1,z,'chiseled_stone_bricks' if z%6==0 else 'deepslate_bricks')
            cell(x,2,z,'polished_blackstone_brick_slab')
    for z in [78,90,102,114]:
        for x in [-7,7]:
            for yy in range(3):cell(x,yy,z,'chiseled_deepslate')
            cell(x,3,z,'ochre_froglight');cell(x,4,z,'polished_blackstone_slab')
            for dx in [-1,1]:cell(x+dx,2,z,'gilded_blackstone')
    for side in [-1,1]:
        x=11*side
        for y in range(2,24):
            cell(x-2*side,y,85,'polished_deepslate' if y%6 else 'chiseled_deepslate')
        for y in [3,14,23]:
            for dx in range(-3,4):cell(x+dx,y,84,'polished_blackstone_brick_slab')
        # Hanging stone-and-amethyst heraldic panels outside the safe causeway.
        for yy in range(7,18):
            for dx in range(-1,2):
                cell(side*16+dx,yy,88,'purple_terracotta' if yy>7+abs(dx) else 'polished_blackstone')
        for yy in range(10,15):
            for dx in range(-1,2):
                if abs(yy-12)+abs(dx)==2:cell(side*16+dx,yy,89,'gilded_blackstone')
        for dx in range(-2,3):cell(side*16+dx,18,88,'polished_blackstone_brick_slab')
    # The single eastern shrine remains the only visual ward destination.
    for z in [10,22]:
        fill(74,0,z,78,1,z,'chiseled_deepslate')
        fill(73,2,z,74,10,z,'polished_deepslate')
        for yy in [2,10]:fill(73,yy,z,75,yy,z,'gilded_blackstone')
        cell(73,5,z,'ochre_froglight');cell(73,6,z,'polished_blackstone_slab')
    for z in range(-18,19):
        for x in range(68,73):cell(x,-1,z,'polished_tuff' if x in [68,72] else 'smooth_stone')
        if z%8==0:cell(72,-1,z,'gilded_blackstone')
    for z in [-16,0,16]:
        cell(70,-1,z,'amethyst_block' if z==16 else 'chiseled_stone_bricks')
    # Observer floor and rear fittings; preserve glass and all 25 tested standing positions.
    for x in range(-88,-77):
        for z in range(-16,17):cell(x,4,z,'polished_tuff' if (z//4+x)%5==0 else 'stone_bricks')
    for z in [-15,-5,5,15]:
        fill(-90,4,z,-90,8,z,'chiseled_deepslate')
        cell(-90,9,z,'ochre_froglight');cell(-90,10,z,'polished_blackstone_slab')
    # Fixture ownership depends on these exact locations/materials, not on nearby decoration.
    for s in previous.sockets():
        cell(s['backingX'],s['y'],s['backingZ'],'ochre_froglight')
        cell(s['x'],s['y'],s['z'],'yellow_stained_glass')
    validate(d)
    return d,before

def validate(d):
    base.validate(d,base.lane_boxes())
    for x in range(68,73):
        for z in range(-18,19):
            assert all(base.kit.is_air(d.get(base.C+x,base.FEET+y,base.C+z)) for y in range(8)),('ward clearance',x,z)
    for x in [-87,-85,-83,-81,-79]:
        for z in [-12,-6,0,6,12]:
            assert not base.kit.is_air(d.get(base.C+x,base.FEET+4,base.C+z))
            assert all(base.kit.is_air(d.get(base.C+x,base.FEET+y,base.C+z)) for y in [5,6])
    for s in previous.sockets():
        assert d.get(base.C+s['x'],base.FEET+s['y'],base.C+s['z'])=='minecraft:yellow_stained_glass'
        assert d.get(base.C+s['backingX'],base.FEET+s['y'],base.C+s['backingZ'])=='minecraft:ochre_froglight'

def main():
    d,before=build();base.OUT.mkdir(parents=True,exist_ok=True)
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-authored-v03.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()}
    ids=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))])
    assert np.array_equal(before,remap[ids]),'v03 baseline drift; do not produce a patch for a different world'
    d.id='sundering_sanctuary_v04'
    path=base.OUT/'sundering-sanctuary-detailed-v04.schem';d.write_schem(str(path))
    # Strip gzip's filename/clock metadata so identical voxel exports have identical hashes.
    path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    baseline_name='authored-v03'
    if '--patch-from' in sys.argv:
        patch_path=base.OUT/sys.argv[sys.argv.index('--patch-from')+1]
        assert patch_path.parent.resolve()==base.OUT.resolve() and patch_path.suffix=='.schem'
        _,patch=base.nbt.load(str(patch_path));patch=patch['Schematic']
        patch_states={v:k for k,v in patch['Blocks']['Palette'].items()}
        patch_ids=np.array(base.nbt.varints(patch['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
        patch_remap=np.array([d.pid(patch_states[i]) for i in range(len(patch_states))])
        before=patch_remap[patch_ids];baseline_name=patch_path.name
    changed=d.a!=before;air_token=len(d.pal)
    delta=np.where(changed,np.where(d.a==0,air_token,d.a),0)
    commands=[];restored=np.zeros_like(delta)
    for x1,y1,z1,x2,y2,z2,pid in cuboids(delta):
        assert (x2-x1+1)*(y2-y1+1)*(z2-z1+1)<=32768
        restored[y1:y2+1,z1:z2+1,x1:x2+1]=pid
        state='minecraft:air' if pid==air_token else d.pal[pid]
        commands.append(f'fill {900+x1} {111+y1} {900+z1} {900+x2} {111+y2} {900+z2} {state}')
    assert np.array_equal(restored,delta),'delta must reconstruct exactly, including removals'
    # Samples distributed across the entire patch, used as a native pre-apply baseline check.
    samples=[];locations=np.argwhere(changed)
    for i in np.linspace(0,len(locations)-1,64,dtype=int):
        y,z,x=map(int,locations[i]);samples.append(dict(x=900+x,y=111+y,z=900+z,state=d.pal[int(before[y,z,x])]))
    (base.OUT/'detailed-v04-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'detailed-v04-baseline.json').write_text(json.dumps(samples,indent=2)+'\n')
    report=dict(version='v04',baseline=baseline_name,changed_blocks=int(changed.sum()),commands=len(commands),
                court_clear_height=8,ward_route_clear_height=8,observer_stands=25,phase_panes=126,
                exact_delta_reconstruction=True,schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),
                production_deployed=False,capacity_approval=False)
    (base.OUT/'detailed-v04-validation.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps(report,indent=2),flush=True)

if __name__=='__main__':main()
