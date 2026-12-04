"""v05 monumental sanctuary: grand gate, ruined cathedral and a layered broken skyline."""
import gzip,hashlib,json,math
import numpy as np
import build_sanctuary as base
import finish_sanctuary as detailed
import finish_architecture as architecture
from native_import import cuboids

def build(omit_cloisters=()):
    d,_=detailed.build(omit_cloisters);before=d.a.copy();C=base.C;Y=base.FEET;b=base.kit.b
    def cell(x,y,z,state):
        assert -C<=x<=C and -Y<=y<base.HEIGHT-Y and -C<=z<=C,(x,y,z)
        d.set(C+x,Y+y,C+z,state if state.startswith('minecraft:') else b(state))
    def fill(x1,y1,z1,x2,y2,z2,state):
        assert -C<=x1<=x2<=C and -Y<=y1<=y2<base.HEIGHT-Y and -C<=z1<=z2<=C
        d.fill(C+x1,Y+y1,C+z1,C+x2,Y+y2,C+z2,b(state))
    def local(a,r,u,y,state):cell(round(r*math.cos(a)-u*math.sin(a)),y,round(r*math.sin(a)+u*math.cos(a)),state)
    def spire(cx,cz,h,width=4):
        for y in range(-9,h):
            w=width+1 if y<2 else width if y<h-10 else max(1,width-(y-(h-10))//3)
            for x in range(cx-w,cx+w+1):
                for z in range(cz-w,cz+w+1):
                    if abs(x-cx)==w and abs(z-cz)==w and y>2:continue
                    state='deepslate_tiles' if y>=h-10 else 'deepslate_bricks'
                    if y<0:state='cobbled_deepslate' if (x+z+y)%3 else 'basalt'
                    if y in [1,12,25,h-13]:state='polished_blackstone_bricks'
                    cell(x,y,z,state)
            if 3<y<h-12:
                for dx in [-width,width]:
                    for dz in [-width,width]:cell(cx+dx,y,cz+dz,'chiseled_deepslate' if y%7==0 else 'polished_deepslate')
            if y in [13,26,h-12]:
                for u in range(-width,width+1):
                    cell(cx+u,y,cz+width+1,'polished_blackstone_brick_slab')
                    cell(cx+u,y,cz-width-1,'polished_blackstone_brick_slab')
        # Tall inset windows are backed with permanent vanilla light.
        for y0 in [8,22,h-23]:
            for yy in range(6):
                w=1 if yy<5 else 0
                for dx in range(-w,w+1):
                    cell(cx+dx,y0+yy,cz+width-1,'ochre_froglight')
                    cell(cx+dx,y0+yy,cz+width,'yellow_stained_glass')
                for dx in [-2,2]:cell(cx+dx,y0+yy,cz+width,'stone_bricks')
        cell(cx,h,cz,'gold_block');cell(cx,h+1,cz,'polished_blackstone_wall')
    # Cathedral foundation: a broken raised skyline behind the boss, never inside the court.
    for y in range(-13,0):
        inset=max(0,(-y-2)//3)
        fill(-32+inset,y,-120+inset,32-inset,y,-101-inset,'cobbled_deepslate' if y%3 else 'basalt')
    for x in range(-22,23):
        roof=47-abs(x)//3
        for y in range(roof):
            # Layered structural wall, followed by real carved window apertures.
            for z in range(-114,-108):
                material='stone_bricks' if z==-109 else 'deepslate_bricks'
                if x%7==0:material='chiseled_deepslate' if y%6==0 else 'polished_deepslate'
                if y in [1,2,20,39,roof-1]:material='polished_blackstone_bricks'
                cell(x,y,z,material)
        if x%5==0:
            cell(x,roof,-109,'polished_blackstone_brick_slab')
    # Four tall lower lancets: clear reveal, warm backing, stone arch shoulder.
    for cx in [-15,-6,6,15]:
        for y in range(4,19):
            w=2 if y<15 else max(0,18-y)
            for dx in range(-w,w+1):
                fill(cx+dx,y,-111,cx+dx,y,-108,'air')
                cell(cx+dx,y,-112,'ochre_froglight')
                cell(cx+dx,y,-111,'yellow_stained_glass')
            for dx in [-w-1,w+1]:
                cell(cx+dx,y,-108,'chiseled_stone_bricks' if y in [4,14] else 'stone_bricks')
                cell(cx+dx,y,-107,base.kit.stair('stone_brick','east' if dx<0 else 'west',top=True))
        fill(cx-3,3,-108,cx+3,3,-106,'polished_blackstone_brick_slab')
    # Great rose window: concentric masonry reveal, gold tracery and actual glass/light depth.
    for y in range(17,40):
        for x in range(-11,12):
            radius=math.hypot(x,y-28)
            if radius>11:continue
            if radius<=8:
                fill(x,y,-111,x,y,-106,'air')
                cell(x,y,-112,'ochre_froglight')
                state='purple_stained_glass' if radius>6 else 'yellow_stained_glass'
                if abs(x)<1 or abs(y-28)<1 or abs(abs(x)-abs(y-28))<.6:state='gilded_blackstone'
                if radius<1.5:state='gold_block'
                cell(x,y,-110,state)
            else:
                cell(x,y,-108,'stone_bricks' if radius<10 else 'polished_blackstone_bricks')
                if radius<9.2:cell(x,y,-107,'chiseled_stone_bricks')
    for x in [-21,-11,11,21]:
        fill(x-1,0,-107,x+1,41,-106,'polished_deepslate')
        for y in [3,19,40]:fill(x-2,y,-108,x+2,y,-105,'polished_blackstone_brick_slab')
        cell(x,42,-106,'gold_block')
    for x in range(-22,23):
        yy=48-abs(x)//2
        fill(x,yy,-114,x,yy+2,-108,'deepslate_tiles')
        cell(x,yy+2,-107,'polished_blackstone_brick_slab')
        if abs(x)<=2:cell(x,yy+3,-110,'gilded_blackstone')
    spire(-27,-111,65);spire(27,-111,65)
    # Secondary bell towers frame, rather than replace, the six rib silhouettes.
    for degrees,h in [(-137,53),(-43,55),(-170,43),(10,45)]:
        a=math.radians(degrees);cx=round(109*math.cos(a));cz=round(109*math.sin(a))
        spire(cx,cz,h,3)
    # Grand entrance: massive flanking towers, two depths of pointed archivolts, open approach.
    for x in [-18,18]:
        spire(x,89,56,4)
        for y in range(-11,3):fill(x-6,y,83,x+6,y,95,'cobbled_deepslate' if y<0 else 'chiseled_deepslate')
        for z in [83,95]:
            fill(x-2,3,z,x+2,35,z,'polished_deepslate')
            for y in [5,18,33]:fill(x-3,y,z,x+3,y,z,'polished_blackstone_brick_slab')
    # Remove the old low roof while leaving its two carved piers as an inner reveal.
    fill(-10,21,86,10,31,90,'air')
    for x in range(-17,18):
        y=42-round(abs(x)*.68)
        for z in range(86,93):fill(x,y,z,x,y+2,z,'polished_blackstone_bricks')
        cell(x,y,94,'stone_bricks');cell(x,y+1,94,'chiseled_stone_bricks' if x%4==0 else 'stone_bricks')
        cell(x,y+3,88,'polished_blackstone_brick_slab')
        if abs(x)<=2:cell(x,y+3,90,'gold_block')
    # Central heraldic crest and swept stone wings above the vault.
    for y in range(44,50):
        half=max(0,3-abs(y-47))
        for x in range(-half,half+1):cell(x,y,91,'gold_block' if abs(x)+abs(y-47)<=2 else 'polished_blackstone')
    for side in [-1,1]:
        for t in range(1,11):
            x=side*(3+t);y=47+round(math.sin(t*.2)*3)
            fill(min(x,x+side),y,89,max(x,x+side),y+1,91,'deepslate_tiles')
            if t%3==0:cell(x,y-1,92,'gilded_blackstone')
    # The court remains quiet; grandeur is carried by the frame and border, not collision props.
    for z in range(-70,71):
        for x in range(-70,71):
            r=math.hypot(x,z)
            if not 62<r<=70:continue
            angle=math.atan2(z,x);petal=abs(math.sin(angle*12))
            if 64<r<66 and petal<.15:cell(x,-1,z,'chiseled_stone_bricks')
            if 68<r<69 and petal<.08:cell(x,-1,z,'gilded_blackstone')
    # Projecting corbels and a richer cap turn the causeway into architecture, not a flat strip.
    for z in [78,90,102,114]:
        for side in [-1,1]:
            for t in range(6):
                x=side*(7+t//2)
                cell(x,-1-t,z,'chiseled_deepslate' if t<2 else 'polished_blackstone_bricks')
            for dx in [-1,1]:cell(side*7+dx,2,z,'gold_block')
            cell(side*7,4,z,'polished_blackstone_brick_slab')
    # Longer curved rib crowns with a fine gilded knuckle; keep the center open above Giratina.
    for degrees,h in zip(architecture.ANGLES,architecture.HEIGHTS):
        a=math.radians(degrees)
        for t in range(17):
            r=65-t*.8;y=h-3+round(3*math.sin(t*.13));w=max(0,2-t//7)
            for u in range(-w,w+1):
                local(a,r,u,y,'deepslate_tiles');local(a,r,u,y+1,'polished_blackstone_brick_slab')
                if t in [2,3]:local(a,r,u,y-1,'gilded_blackstone')
            if t==5:local(a,r,0,y,'gold_block')
    # Preserve the 54 lights even where border marquetry crosses their coordinates.
    for radius,count in [(31,12),(50,18),(70,24)]:
        for i in range(count):
            a=math.tau*(i+.5)/count;cell(round(radius*math.cos(a)),-1,round(radius*math.sin(a)),'ochre_froglight')
    for s in architecture.sockets():
        cell(s['backingX'],s['y'],s['backingZ'],'ochre_froglight')
        cell(s['x'],s['y'],s['z'],'yellow_stained_glass')
    detailed.validate(d)
    return d,before

def main():
    d,before=build()
    path=base.OUT/'sundering-sanctuary-grand-v05.schem';d.id='sundering_sanctuary_v05';d.write_schem(str(path))
    path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-detailed-v04.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()}
    ids=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[ids]),'v04 baseline drift'
    changed=d.a!=before;air_token=len(d.pal);delta=np.where(changed,np.where(d.a==0,air_token,d.a),0)
    restored=np.zeros_like(delta);commands=[]
    for x1,y1,z1,x2,y2,z2,pid in cuboids(delta):
        assert (x2-x1+1)*(y2-y1+1)*(z2-z1+1)<=32768
        restored[y1:y2+1,z1:z2+1,x1:x2+1]=pid
        state='minecraft:air' if pid==air_token else d.pal[pid]
        commands.append(f'fill {900+x1} {111+y1} {900+z1} {900+x2} {111+y2} {900+z2} {state}')
    assert np.array_equal(restored,delta)
    locations=np.argwhere(changed);samples=[]
    for i in np.linspace(0,len(locations)-1,64,dtype=int):
        y,z,x=map(int,locations[i]);samples.append(dict(x=900+x,y=111+y,z=900+z,state=d.pal[int(before[y,z,x])]))
    (base.OUT/'grand-v05-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'grand-v05-baseline.json').write_text(json.dumps(samples,indent=2)+'\n')
    report=dict(version='v05',baseline='detailed-v04',changed_blocks=int(changed.sum()),commands=len(commands),
                court_clear_height=8,observer_stands=25,phase_panes=126,exact_delta_reconstruction=True,
                schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),production_deployed=False,capacity_approval=False)
    (base.OUT/'grand-v05-validation.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2),flush=True)

if __name__=='__main__':main()
