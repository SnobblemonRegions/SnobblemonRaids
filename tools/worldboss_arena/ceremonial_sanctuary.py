"""v08: deliberate ceremonial paving, a clear cathedral and finished arcade terminations."""
import gzip,hashlib,json,math
import numpy as np
from PIL import Image
import build_sanctuary as base
import ornate_balustrades as ornate
import fall_safe_sanctuary as safe
import finish_sanctuary as detail
from native_import import cuboids

def lights():
    return [(round(r*math.cos(a)),round(r*math.sin(a))) for r in [29,48,67]
            for a in [math.pi/6+i*math.pi/3 for i in range(6)]]

def build():
    baseline,_=ornate.build();d,_=ornate.build(omit_cloisters=(-100,));before=baseline.a.copy()
    C,Y=base.C,base.FEET
    def cell(x,y,z,state):d.set(C+x,Y+y,C+z,base.kit.b(state))
    # A six-lobed rift rose and six lancet inlays share the cathedral's stone vocabulary.
    # Every detail is flush: there are no trenches, raised ornaments or new collision props.
    for z in range(-70,71):
        for x in range(-70,71):
            r=math.hypot(x,z)
            if r>70:continue
            a=math.atan2(z,x);state='smooth_stone'
            gap_axis=round(a/(math.pi/3))*math.pi/3
            gu=x*math.cos(gap_axis)+z*math.sin(gap_axis);gv=-x*math.sin(gap_axis)+z*math.cos(gap_axis)
            # Paired vault curves bridge the empty fields between the primary lancets.
            if 10<gu<62:
                vault=14*math.sin(math.pi*(gu-10)/52)
                if abs(abs(gv)-vault)<.6:state='polished_andesite'
                if abs(abs(gv)-vault-2.5)<.6:state='polished_tuff'
            sector=round((a-math.pi/6)/(math.pi/3));axis=math.pi/6+sector*math.pi/3
            u=x*math.cos(axis)+z*math.sin(axis);v=-x*math.sin(axis)+z*math.cos(axis)
            if 21<u<62:
                width=8*math.sin(math.pi*(u-21)/41)
                if abs(v)<width:state='polished_tuff'
                if abs(abs(v)-width)<.65:state='polished_deepslate'
                if width>3 and abs(abs(v)-width+2)<.5:state='smooth_stone'
                if abs(v)<.5 and 27<u<55:state='stone_bricks'
            rose=14+4*math.cos(6*(a-math.pi/6))
            if r<rose:state='polished_tuff'
            if abs(r-rose)<.7:state='polished_deepslate'
            if abs(r-rose+2.8)<.55:state='smooth_stone'
            if r<10 and abs(v)<.55:state='chiseled_stone_bricks'
            if 2<r<4.5:state='gilded_blackstone'
            if r<=2:state='amethyst_block'
            if 63<r<65 or 68<r<=70:state='polished_tuff'
            if 65<=r<=66:state='polished_deepslate'
            # Quiet processional axis links the entrance, boss and cathedral.
            if abs(x)<=2 and r>20:state='stone_bricks'
            if abs(x)==3 and r>20:state='chiseled_stone_bricks'
            cell(x,-1,z,state)
    # Recessed, tinted light diamonds replace the scattered exposed white squares.
    for x,z in lights():
        for dx,dz in [(0,0),(-1,0),(1,0),(0,-1),(0,1)]:
            cell(x+dx,-1,z+dz,'gilded_blackstone' if dx or dz else 'gray_stained_glass')
        cell(x,-2,z,'ochre_froglight')
    # Terminate each open arcade with a substantial pier and a capped, inward-stepped return.
    # These sit behind the playable shell and cannot become climbable court-side footholds.
    for degrees in [-172,30,143,172]:
        a=math.radians(degrees);cx,cz=round(110*math.cos(a)),round(110*math.sin(a))
        for y in range(-7,19):
            width=3 if y<2 else 2 if y<16 else 3
            for dx in range(-width,width+1):
                for dz in range(-width,width+1):
                    state='cobbled_deepslate' if y<0 else 'polished_blackstone_bricks' if y in [0,1,15,16,18] else 'deepslate_bricks'
                    if y>1 and y<15 and (abs(dx)==width and abs(dz)==width):state='polished_deepslate'
                    cell(cx+dx,y,cz+dz,state)
        cell(cx,19,cz,'gilded_blackstone');cell(cx,20,cz,base.kit.slab('polished_blackstone_brick'))
        for y in range(3,15):
            for side in [-1,1]:
                for u in [-1,0,1]:
                    state='polished_blackstone' if abs(u)==1 else 'chiseled_deepslate'
                    if u==0 and 7<=y<=11:state='purple_stained_glass'
                    cell(cx+side*2,y,cz+u,state);cell(cx+u,y,cz+side*2,state)
            if 7<=y<=11:cell(cx,y,cz,'ochre_froglight')
        for y,width in [(19,2),(20,1),(21,0)]:
            for dx in range(-width,width+1):
                for dz in range(-width,width+1):cell(cx+dx,y,cz+dz,'polished_deepslate')
        cell(cx,22,cz,base.kit.lantern())
    detail.validate(d);safe.validate(d,ornate.FULL)
    assert not (safe.walk_reachable(d)&~safe.footprint()).any()
    return d,before

def main():
    d,before=build();path=base.OUT/'sundering-sanctuary-ceremonial-v08.schem';d.id='sundering_sanctuary_v08'
    d.write_schem(str(path));path.write_bytes(gzip.compress(gzip.decompress(path.read_bytes()),mtime=0))
    _,saved=base.nbt.load(str(base.OUT/'sundering-sanctuary-balustrades-v07.schem'));saved=saved['Schematic']
    states={v:k for k,v in saved['Blocks']['Palette'].items()}
    old=np.array(base.nbt.varints(saved['Blocks']['Data']),dtype=np.int32).reshape(d.a.shape)
    remap=np.array([d.pid(states[i]) for i in range(len(states))]);assert np.array_equal(before,remap[old]),'v07 baseline drift'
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
    (base.OUT/'ceremonial-v08-commands.json').write_text(json.dumps(commands,indent=2)+'\n')
    (base.OUT/'ceremonial-v08-baseline.json').write_text(json.dumps(samples,indent=2)+'\n')
    report=dict(version='v08',baseline='balustrades-v07',commands=len(commands),changed_blocks=int(changed.sum()),
        schematic_sha256=hashlib.sha256(path.read_bytes()).hexdigest(),exact_delta_reconstruction=True,
        removed_cloisters=[-100],production_deployed=False)
    (base.OUT/'ceremonial-v08-validation.json').write_text(json.dumps(report,indent=2)+'\n')
    colors={'smooth_stone':(160,160,160),'polished_tuff':(110,116,107),'polished_deepslate':(52,53,57),
        'stone_bricks':(126,125,123),'chiseled_stone_bricks':(110,109,107),'gilded_blackstone':(91,77,49),'gray_stained_glass':(166,148,113)}
    image=Image.new('RGB',(141,141),(15,12,22))
    for z in range(-70,71):
        for x in range(-70,71):
            if x*x+z*z<=70**2:image.putpixel((x+70,z+70),colors.get(base.kit.base(d.get(base.C+x,base.FLOOR,base.C+z)).split(':')[-1],(99,99,99)))
    image.resize((1128,1128),Image.Resampling.NEAREST).save(base.OUT/'ceremonial-v08-floor-plan.png')
    print(json.dumps(report,indent=2))

if __name__=='__main__':main()
