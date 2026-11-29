"""First authored finish slice: one rib, one ward shrine, and integrated court lighting."""
import math,json
import numpy as np
import build_sanctuary as base
from native_import import cuboids

def make():
    d,_=base.make();original=d.a.copy();C=base.C;Y=base.FEET
    def fill(x1,y1,z1,x2,y2,z2,block):d.fill(C+x1,Y+y1,C+z1,C+x2,Y+y2,C+z2,base.kit.b(block))
    # Static floor lighting; no entities, redstone clocks, shader or particle dependency.
    for radius,count in [(31,12),(50,18),(70,24)]:
        for i in range(count):
            a=math.tau*(i+.5)/count;x=round(radius*math.cos(a));z=round(radius*math.sin(a))
            fill(x,-1,z,x,-1,z,'ochre_froglight')
    # Single eastern ward shrine. The straight walk and actual marker remain unobstructed.
    fill(74,-1,10,78,0,22,'polished_blackstone_bricks')
    fill(76,1,11,78,12,21,'deepslate_tiles')
    for z in [11,21]:
        fill(74,0,z,75,10,z,'chiseled_deepslate')
        fill(73,1,z,75,2,z,'gilded_blackstone')
        fill(73,9,z,75,10,z,'gilded_blackstone')
    fill(74,10,12,76,11,20,'polished_blackstone_bricks')
    fill(74,11,13,76,12,19,'polished_blackstone_bricks')
    fill(74,12,14,76,13,18,'gilded_blackstone')
    fill(75,3,13,75,8,19,'crying_obsidian')
    # A single readable diamond seal, rather than a bright vertical light strip.
    fill(74,3,13,74,9,19,'crying_obsidian')
    for y in range(3,10):
        for z in range(13,20):
            distance=abs(y-6)+abs(z-16)
            if distance==3:fill(74,y,z,74,y,z,'amethyst_block')
            elif distance==1:fill(74,y,z,74,y,z,'gilded_blackstone')
    fill(74,6,16,74,6,16,'pearlescent_froglight')
    # One north-rear rib: heavy footing, differentiated rough flank and fine gold collars.
    a=math.radians(-75);bx=round(88*math.cos(a));bz=round(88*math.sin(a))
    for y,r in [(-8,4),(-7,5),(-6,6),(-5,7),(-4,8),(-3,8),(-2,7),(-1,6)]:
        d.disc(C+bx,C+bz,r,Y+y,Y+y,base.kit.b('basalt' if y%2 else 'cobbled_deepslate'))
    for t in range(58):
        r=88-9*(t/58)**1.5;x=round(r*math.cos(a));z=round(r*math.sin(a));w=3 if t<40 else 2
        for dx in [-w,w]:fill(x+dx,t,z-w,x+dx,t,z+w,'cobbled_deepslate')
        if t%9 in [0,1]:fill(x-w-1,t,z-w-1,x+w+1,t,z+w+1,'polished_deepslate')
        if t in [12,28,40]:
            for dx in [-w-1,w+1]:fill(x+dx,t,z-w-1,x+dx,t+1,z+w+1,'gilded_blackstone')
        if t>45:fill(x,t,z-1,x,t,z,'amethyst_block')
    base.validate(d,base.lane_boxes())
    delta=np.where(d.a!=original,d.a,0);boxes=cuboids(delta)
    offset=[900,111,900]
    def xyz(x,y,z):return f'{x+offset[0]} {y+offset[1]} {z+offset[2]}'
    commands=[f'fill {xyz(x1,y1,z1)} {xyz(x2,y2,z2)} {d.pal[pid]}' for x1,y1,z1,x2,y2,z2,pid in boxes]
    (base.OUT/'finish-slice-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    d.write_schem(str(base.OUT/'sundering-sanctuary-finish-study-v02.schem'))
    print(f'PASS: finished slice preserves court/duel clearance; {len(commands)} local delta commands, {np.count_nonzero(delta)} changed blocks.')

if __name__=='__main__':make()
