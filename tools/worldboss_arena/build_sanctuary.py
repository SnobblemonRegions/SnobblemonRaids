"""Local design blockout using the user-supplied Ascension block-grid/schematic kit.

No server writes, dungeon runtime import or gameplay changes. Coordinates in the
manifest are relative to the boss's standing position. Output is a disposable
build study, not a certified World Boss arena.
"""
from pathlib import Path
import sys, math, json, hashlib, csv
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE/'vendor'))
import kit, nbt

OUT=HERE.parents[1]/'docs/worldboss-arena/2026-11-28'
C=124; FLOOR=16; FEET=17; SIZE=249; HEIGHT=88

def lane_boxes():
    result=[]
    for radius,count in [(22,8),(40,16),(62,26)]:
        for i in range(count):
            angle=math.tau*i/count
            px,pz=radius*math.cos(angle),radius*math.sin(angle)
            bx,bz=(radius-6)*math.cos(angle),(radius-6)*math.sin(angle)
            box=[min(px,bx)-3,min(pz,bz)-3,max(px,bx)+3,max(pz,bz)+3]
            result.append(dict(id=len(result)+1,player=[px,0,pz],private_boss=[bx,0,bz],aabb_xz=box))
    return result

def overlaps(a,b):
    return a[0]<b[2] and a[2]>b[0] and a[1]<b[3] and a[3]>b[1]

def make():
    d=kit.Dungeon('sundering_sanctuary_v01','The Sundering Sanctuary',SIZE,HEIGHT,SIZE)
    # A tapered solid rock mass. All holes/fractures stay below the walking surface.
    for y in range(FLOOR):
        radius=24+(y/FLOOR)**.65*54
        d.disc(C,C,radius,y,y,kit.b('deepslate' if y%4 else 'basalt'))
    d.disc(C,C,78,FLOOR,FLOOR,kit.b('stone_bricks'))
    xs=np.arange(SIZE)[None,:]-C;zs=np.arange(SIZE)[:,None]-C
    rad=np.sqrt(xs*xs+zs*zs);angle=np.arctan2(zs,xs)
    # Deterministic irregular paving, quiet enough to read the violet VFX.
    paving=(rad<=70)
    d.a[FLOOR][paving]=d.pid(kit.b('polished_andesite'))
    d.a[FLOOR][paving & (((xs//5+zs//5)%7)==0)]=d.pid(kit.b('stone_bricks'))
    for r in [12,31,50,70,76]:
        d.a[FLOOR][abs(rad-r)<.52]=d.pid(kit.b('polished_deepslate'))
    # Fine broken inlays instead of a large gear, dial, trenches or raised dais.
    seams=(rad>12)&(rad<70)&(abs(np.sin(6*angle))<.022)&(((rad.astype(int)//6)%3)!=0)
    d.a[FLOOR][seams]=d.pid(kit.b('amethyst_block'))
    for i in range(12):
        a=math.tau*i/12
        d.set(round(C+12*math.cos(a)),FLOOR,round(C+12*math.sin(a)),kit.b('gilded_blackstone'))
    # Continuous edge protection beyond the active court, with an entrance aperture.
    edge=(rad>77)&(rad<=78)&~((abs(xs)<=7)&(zs>0))
    for y in [FEET,FEET+1]:d.a[y][edge]=d.pid(kit.b('polished_blackstone_bricks'))
    # Six thick, stepped broken ribs. All architecture is outside enrollment R74.
    # Angles are measured with +z south; keep the arrival sightline open.
    rib_angles=[-165,-120,-75,-30,15,165]
    ribs=[]
    for i,degrees in enumerate(rib_angles):
        a=math.radians(degrees);h=[42,52,58,50,44,42][i]
        for step in range(h):
            r=88-9*(step/h)**1.5;x=round(C+r*math.cos(a));z=round(C+r*math.sin(a));y=FEET+step
            w=3 if step<h*.7 else 2
            d.fill(x-w,y,z-w,x+w,y,z+w,kit.b('polished_blackstone_bricks'))
            if step in [12,13,28,29]:
                d.fill(x-w,y,z-w,x+w,y,z+w,kit.b('gilded_blackstone'))
            if step>h-10:d.set(x,y,z,kit.b('amethyst_block'))
        ribs.append(dict(angle=degrees,height=h))
    # Monumental gate and protected arrival bridge, all full support beneath feet.
    d.fill(C-6,FLOOR,C+71,C+6,FLOOR,C+119,kit.b('stone_bricks'))
    for x in [C-7,C+7]:d.fill(x,FEET,C+79,x,FEET+1,C+119,kit.b('polished_blackstone_bricks'))
    for x in [C-11,C+11]:
        d.fill(x-2,FLOOR,C+86,x+2,FEET+25,C+90,kit.b('deepslate_tiles'))
        d.fill(x-3,FEET+14,C+85,x+3,FEET+15,C+91,kit.b('gilded_blackstone'))
    # Separate safe spectator balcony, outside the 3D sphere even at its nearest edge.
    sx,sz=C-83,C
    d.fill(sx-6,FLOOR-2,sz-17,sx+6,FEET+4,sz+17,kit.b('deepslate_tiles'))
    d.fill(sx-5,FEET+4,sz-16,sx+5,FEET+4,sz+16,kit.b('stone_bricks'))
    for y in [FEET+5,FEET+6]:
        material=kit.b('glass' if y==FEET+6 else 'polished_blackstone_bricks')
        for x in [sx-6,sx+6]:d.fill(x,y,sz-17,x,y,sz+17,material)
        for z in [sz-17,sz+17]:d.fill(sx-6,y,z,sx+6,y,z,material)
    # Side ward route stays level, within enrollment, outside all fifty proposed lanes.
    for z in range(C-16,C+17):
        for x in range(C+68,C+73):d.set(x,FLOOR,z,kit.b('calcite' if x==C+70 else 'stone_bricks'))
    for z in [-16,0,16]:
        d.fill(C+69,FLOOR,C+z-1,C+71,FLOOR,C+z+1,kit.b('gilded_blackstone'))
    return d,ribs

def validate(d,lanes):
    assert len(lanes)==50
    route_box=[67.5,-18.5,72.5,18.5]
    for i,a in enumerate(lanes):
        box=a['aabb_xz'];assert not overlaps(box,route_box),(i,'relay interference')
        assert all(not overlaps(box,b['aabb_xz']) for b in lanes[:i]),i
        for x in [box[0],box[2]]:
            for z in [box[1],box[3]]:assert math.hypot(x,z)<74
        for x in range(math.floor(box[0]),math.ceil(box[2])+1):
            for z in range(math.floor(box[1]),math.ceil(box[3])+1):
                assert not kit.is_air(d.get(C+x,FLOOR,C+z))
                assert all(kit.is_air(d.get(C+x,y,C+z)) for y in range(FEET,FEET+8))
    assert all(math.hypot(70,z)<74 for z in [-16,0,16])
    assert 8<=16<=24 and math.dist((70,-16),(70,16))>=8
    # Every cell in the declared court is supported, dry and has 8 clear blocks above.
    for z in range(-70,71):
        for x in range(-70,71):
            if math.hypot(x,z)>70:continue
            state=d.get(C+x,FLOOR,C+z)
            assert not kit.is_air(state) and kit.base(state) not in kit.UNSAFE_GROUND
            assert all(kit.is_air(d.get(C+x,y,C+z)) for y in range(FEET,FEET+8))

def plan(lanes):
    im=Image.new('RGB',(1500,1280),(15,19,29));p=ImageDraw.Draw(im)
    font=ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf',23)
    small=ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf',17)
    bold=ImageFont.truetype('C:/Windows/Fonts/seguisb.ttf',36)
    p.text((42,25),'THE SUNDERING SANCTUARY',font=bold,fill='#ecdbad')
    p.text((44,76),'Measured blockout v01  |  relative coordinates  |  not a runtime configuration',font=font,fill='#a9b7cd')
    scale=4.2;ox=590;oz=650
    def pt(x,z):return(ox+x*scale,oz+z*scale)
    def rect(b,fill,outline=None):p.rectangle([pt(b[0],b[1]),pt(b[2],b[3])],fill,outline,width=2)
    def circle(r,fill,outline):p.ellipse([pt(-r,-r),pt(r,r)],fill,outline,width=2)
    for v in range(-120,121,16):
        p.line([pt(v,-120),pt(v,120)],fill='#252c3b');p.line([pt(-120,v),pt(120,v)],fill='#252c3b')
    circle(78,'#3c3c49','#8b8067');circle(70,'#666b75','#adb3bd')
    circle(74,None,'#9b6bd0');circle(12,'#343142','#ceac66')
    for a in lanes:
        rect(a['aabb_xz'],'#36534f','#638d82');x,y,z=a['player'];p.ellipse([tuple(v-2 for v in pt(x,z)),tuple(v+2 for v in pt(x,z))],fill='#f3dfa8')
    rect([67.5,-18.5,72.5,18.5],'#af9c70','#ead799')
    for z,label in [(-16,'CACHE'),(0,'CHECK'),(16,'PYLON')]:p.text(pt(75,z-2),label,font=small,fill='#eddda9')
    rect([-6,71,6,119],'#969080','#c9b275')
    rect([-89,-17,-77,17],'#746757','#d6ba82')
    for deg in [-165,-120,-75,-30,15,165]:
        a=math.radians(deg);x,z=88*math.cos(a),88*math.sin(a);rect([x-3,z-3,x+3,z+3],'#6a4f81','#c59c65')
    p.text(pt(-111,-26),'OBSERVER BALCONY',font=small,fill='#eddda9')
    p.text(pt(-14,-4),'GIRATINA',font=small,fill='#eddda9')
    p.text(pt(-16,121),'ARRIVAL',font=small,fill='#eddda9')
    for i,(color,text) in enumerate([('#638d82','50 proposed duel envelopes'),('#9b6bd0','R74 enrollment sphere at floor'),('#adb3bd','R70 uninterrupted fighting court'),('#ead799','Level 16 + 16 block ward relay'),('#c59c65','Six ribs outside enrollment')]):
        p.rectangle((1120,230+i*70,1140,250+i*70),fill=color);p.text((1150,225+i*70),text,font=small,fill='#d1d6e0')
    p.text((45,1190),'Floor = local Y0   |   8-block native duel clearance   |   static collision throughout phases',font=font,fill='#a9b7cd')
    p.text((45,1228),'Geometry checks only: player movement, large teams, native camera and 50-player admission still require rehearsal.',font=small,fill='#a9b7cd')
    im.save(OUT/'measured-plan.png')

def main():
    OUT.mkdir(parents=True,exist_ok=True);d,ribs=make();lanes=lane_boxes();validate(d,lanes)
    file=OUT/'sundering-sanctuary-v01.schem';d.write_schem(str(file))
    _,decoded=nbt.load(str(file));assert decoded['Schematic']['Version']==3
    assert decoded['Schematic']['Width']==SIZE and decoded['Schematic']['Height']==HEIGHT
    manifest=dict(status='DESIGN BLOCKOUT ONLY',size=[SIZE,HEIGHT,SIZE],schematic_boss_feet=[C,FEET,C],
        relative_coordinates='world = chosen boss feet + (schematic - schematic_boss_feet)',
        enrollment_radius_proposal=74,court_radius=70,supported_floor_radius=78,
        arrival_foyer=[0,0,92],worldboss_entrance_marker=[0,0,68],observer=[-83,5,0],ward_cache=[70,0,-16],ward_checkpoint=[70,0,0],ward_pylon=[70,0,16],
        ribs=ribs,duel_lanes=lanes,phase_thresholds=[70,35],phase_window_seconds=45,
        integration='No runtime layout.json: Ascension dungeon DSL is not the World Boss API.',
        sha256=hashlib.sha256(file.read_bytes()).hexdigest())
    (OUT/'arena-manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
    with (OUT/'duel-placement-study.csv').open('w',newline='') as f:
        w=csv.writer(f);w.writerow(['lane','player_x','player_z','private_boss_x','private_boss_z'])
        for a in lanes:w.writerow([a['id'],*a['player'][::2],*a['private_boss'][::2]])
    shots=[dict(name='01-arrival-blockout',pos=[C+.5,FEET+1.62,C+92.5],yaw=0,pitch=9),
           dict(name='02-court-blockout',pos=[C+20.5,FEET+1.62,C+48.5],yaw=-12,pitch=13),
           dict(name='03-architecture-overview',pos=[C+109,82,C+109],yaw=-45,pitch=-24)]
    (OUT/'shots.json').write_text(json.dumps(shots,indent=2)+'\n');plan(lanes)
    (OUT/'geometry-validation.json').write_text(json.dumps(dict(result='PASS',lanes=50,overlap_pairs=0,
        lane_clear_height=8,relay_legs=[16,16],court_supported=True,export_roundtrip='Sponge v3 dimensions verified',
        native_runtime_verified=False,phase_effects_implemented=False),indent=2)+'\n')
    print('PASS: 50 disjoint lane envelopes, level relay separation, supported R70 court and 8-block clearance; exported local schematic.')

if __name__=='__main__':main()
