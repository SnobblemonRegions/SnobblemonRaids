"""Authored sanctuary architecture v03; stable court, real lights and fourteen phase fixtures."""
import math,json
import numpy as np
import build_sanctuary as base
import finish_sample
from native_import import cuboids

ANGLES=[-155,-115,-75,-35,5,155]
HEIGHTS=[42,50,58,52,44,42]

def sockets():
    result=[]
    for degrees,h in zip(ANGLES,HEIGHTS):
        a=math.radians(degrees)
        for t in [12,28]:
            r=90-14*(t/h)**1.65;x=round(r*math.cos(a));z=round(r*math.sin(a))
            dx=int(math.copysign(1,math.cos(a))) if abs(math.cos(a))>=abs(math.sin(a)) else 0
            dz=int(math.copysign(1,math.sin(a))) if not dx else 0
            result.append(dict(x=x-4*dx,y=t+2,z=z-4*dz,backingX=x-3*dx,backingZ=z-3*dz))
    result.extend([dict(x=75,y=4,z=12,backingX=76,backingZ=12),dict(x=75,y=4,z=20,backingX=76,backingZ=20)])
    faces=[]
    for s in result:
        dx=s['x']-s['backingX'];dz=s['z']-s['backingZ']
        for u in [-1,0,1]:
            for v in [-1,0,1]:faces.append(dict(x=s['x']-u*dz,y=s['y']+v,z=s['z']+u*dx,backingX=s['backingX']-u*dz,backingZ=s['backingZ']+u*dx))
    return faces

def build(omit_cloisters=()):
    d,_=base.make();C=base.C;Y=base.FEET;b=base.kit.b
    def cell(x,y,z,block):d.set(C+x,Y+y,C+z,b(block))
    def fill(x1,y1,z1,x2,y2,z2,block):d.fill(C+x1,Y+y1,C+z1,C+x2,Y+y2,C+z2,b(block))
    # Remove the primitive rib masses without disturbing balcony, gate, shrine or court.
    xs=np.arange(base.SIZE)[None,:]-C;zs=np.arange(base.SIZE)[:,None]-C;r=np.hypot(xs,zs)
    keep=((xs>=-89)&(xs<=-77)&(abs(zs)<=17)) | ((abs(xs)<=15)&(zs>=80)) | ((xs>=73)&(xs<=78)&(zs>=10)&(zs<=22))
    erase=(r>74)&(r<103)&~keep
    for y in range(Y,base.HEIGHT):d.a[y][erase]=0
    # Quiet worn stone paving; all full cubes, no raised pattern or fissure collision.
    court=r<=70;patch=((xs//4)*31+(zs//4)*17)%19
    d.a[Y-1][court & (patch==2)]=d.pid(b('tuff_bricks'))
    d.a[Y-1][court & (patch==7)]=d.pid(b('cracked_stone_bricks'))
    for radius,count in [(31,12),(50,18),(70,24)]:
        for i in range(count):
            a=math.tau*(i+.5)/count;cell(round(radius*math.cos(a)),-1,round(radius*math.sin(a)),'ochre_froglight')
    # Six distinct buttresses with curved broken heads, fluted flanks and carved collars.
    for i,(degrees,h) in enumerate(zip(ANGLES,HEIGHTS)):
        a=math.radians(degrees);bx=round(90*math.cos(a));bz=round(90*math.sin(a))
        for y in range(-13,0):
            radius=4+(y+13)*.43
            d.disc(C+bx,C+bz,radius,Y+y,Y+y,b('basalt' if y%3 else 'cobbled_deepslate'))
        for rr in range(77,91):
            x=round(rr*math.cos(a));z=round(rr*math.sin(a))
            fill(x-2,-3,z-2,x+2,-1,z+2,'polished_blackstone_bricks')
        for t in range(h):
            rr=90-14*(t/h)**1.65;x=round(rr*math.cos(a));z=round(rr*math.sin(a));w=4 if t<10 else (3 if t<h-8 else 2)
            fill(x-w,t,z-w,x+w,t,z+w,'deepslate_tiles')
            for dx in [-w,w]:fill(x+dx,t,z-w,x+dx,t,z+w,'cobbled_deepslate')
            if t%11 in [0,1]:fill(x-w-1,t,z-w-1,x+w+1,t,z+w+1,'polished_blackstone_bricks')
            if t in [12,28]:
                fill(x-w-1,t,z-w-1,x+w+1,t+1,z+w+1,'polished_blackstone_bricks')
                for dx in [-w-1,w+1]:fill(x+dx,t,z-w-1,x+dx,t+1,z+w+1,'gilded_blackstone')
            if t>h-6 and (t+i)%3==0:cell(x,t,z,'amethyst_block')
        # Gold knuckle rather than an unbroken bright gold column.
        rr=90-14*((h-7)/h)**1.65;x=round(rr*math.cos(a));z=round(rr*math.sin(a))
        fill(x-3,h-7,z-3,x+3,h-6,z+3,'gilded_blackstone')
    # Broken cloister bays behind the court. A pointed window faces the center of each.
    for index,degrees in enumerate([-145,-100,-55,-10,145]):
        if degrees in omit_cloisters:continue
        a=math.radians(degrees);cx=round(105*math.cos(a));cz=round(105*math.sin(a));h=[16,21,24,18,16][index]
        for yy in range(-11,0):d.disc(C+cx,C+cz,4+(yy+11)*.7,Y+yy,Y+yy,b('deepslate'))
        for u in range(-9,10):
            for v in range(-3,4):
                x=round(cx-u*math.sin(a)+v*math.cos(a));z=round(cz+u*math.cos(a)+v*math.sin(a))
                for yy in range(h):
                    window=abs(u)<=4 and yy>=3 and yy<=14 and abs(u)+max(0,yy-9)<=5
                    if window:
                        if v<=1:continue
                        material='ochre_froglight' if v==3 else ('gilded_blackstone' if u in [-2,2] or yy==8 else 'yellow_stained_glass')
                        cell(x,yy,z,material);continue
                    material='cobbled_deepslate' if (u+yy)%7==0 else 'stone_bricks'
                    if yy in [1,2,h-3]:material='polished_blackstone_bricks'
                    if yy==h-4 and abs(u)>6:material='gilded_blackstone'
                    cell(x,yy,z,material)
                if v==-2 and u in [-6,6]:cell(x,6,z,'ochre_froglight')
        # Stepped broken crown avoids a flat rectangular wall silhouette.
        for u in range(-7,8):
            x=round(cx-u*math.sin(a));z=round(cz+u*math.cos(a))
            for yy in range(h,h+max(0,4-abs(u)//2)):cell(x,yy,z,'polished_blackstone_bricks')
    # Arrival gate: a pointed roof, stepped buttresses and warm light at human height.
    for x in [-11,11]:
        fill(x-3,-6,85,x+3,-1,91,'cobbled_deepslate')
        fill(x-2,0,86,x+2,25,90,'deepslate_tiles')
        for y in [3,14,23]:fill(x-3,y,85,x+3,y+1,91,'gilded_blackstone')
        fill(x-1,5,85,x+1,7,85,'ochre_froglight')
    for x in range(-11,12):
        roof=26-abs(x)//2
        fill(x,roof,86,x,roof+2,90,'polished_blackstone_bricks')
        if abs(x)<3:fill(x,roof+3,87,x,roof+3,89,'gilded_blackstone')
    # Rail lamps and flush causeway guide lights; no entities or redstone clocks.
    for z in [78,90,102,114]:
        for x in [-7,7]:
            fill(x,0,z,x,2,z,'polished_blackstone_bricks');cell(x,3,z,'ochre_froglight')
            cell(x,4,z,'polished_blackstone_slab')
    # The shrine keeps the sampled route and marker area entirely clear.
    fill(74,-1,10,78,0,22,'polished_blackstone_bricks');fill(76,1,11,78,12,21,'deepslate_tiles')
    for z in [11,21]:
        fill(74,0,z,75,10,z,'chiseled_deepslate')
        for y in [1,9]:fill(73,y,z,75,y+1,z,'gilded_blackstone')
    for u in range(-5,6):fill(74,12-abs(u)//2,16+u,76,13-abs(u)//2,16+u,'polished_blackstone_bricks')
    fill(74,3,13,75,9,19,'crying_obsidian')
    for yy in range(3,10):
        for z in range(13,20):
            distance=abs(yy-6)+abs(z-16)
            if distance==3:cell(74,yy,z,'amethyst_block')
            elif distance==1:cell(74,yy,z,'gilded_blackstone')
    cell(74,6,16,'pearlescent_froglight')
    # Fourteen identical full-cube pane sockets; permanently lit backing never changes.
    for s in sockets():
        cell(s['backingX'],s['y'],s['backingZ'],'ochre_froglight')
        cell(s['x'],s['y'],s['z'],'yellow_stained_glass')
    # Balcony gains framing and light while retaining its tested eye-level glass rail.
    for z in [-17,17]:
        fill(-89,5,z,-77,5,z,'gilded_blackstone')
        for x in [-89,-77]:cell(x,7,z,'ochre_froglight');cell(x,8,z,'polished_blackstone_slab')
    base.validate(d,base.lane_boxes())
    return d

def main():
    d=build();base.OUT.mkdir(exist_ok=True)
    d.write_schem(str(base.OUT/'sundering-sanctuary-authored-v03.schem'))
    # The current private arena already contains v02; include removals by comparing decoded states.
    _,old=base.nbt.load(str(base.OUT/'sundering-sanctuary-finish-study-v02.schem'));old=old['Schematic']
    old_states={v:k for k,v in old['Blocks']['Palette'].items()}
    old_ids=np.array(base.nbt.varints(old['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(old_states[i]) for i in range(len(old_states))]);before=remap[old_ids]
    changed=d.a!=before
    # Reserve a temporary palette index for changed air so cuboid merging does not omit removals.
    air_token=len(d.pal);delta=np.where(changed,np.where(d.a==0,air_token,d.a),0)
    commands=[]
    for x1,y1,z1,x2,y2,z2,pid in cuboids(delta):
        state='minecraft:air' if pid==air_token else d.pal[pid]
        commands.append(f'fill {900+x1} {111+y1} {900+z1} {900+x2} {111+y2} {900+z2} {state}')
    (base.OUT/'authored-v03-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'phase-light-sockets.json').write_text(json.dumps(sockets(),indent=2)+'\n')
    print(f'PASS: authored architecture, court clearance and fourteen 3x3 light windows; {len(commands)} delta commands.')

if __name__=='__main__':main()
