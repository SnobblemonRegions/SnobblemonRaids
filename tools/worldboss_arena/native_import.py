"""Compile the local arena grid into disjoint vanilla fill commands. No network side effects."""
import json, hashlib
from pathlib import Path
import numpy as np
import build_sanctuary as design

def cuboids(grid):
    """Merge same-state x runs along z, then identical layer rectangles along y."""
    active={};result=[]
    for y,layer in enumerate(grid):
        rows={};rectangles=[]
        for z,row in enumerate(layer):
            edges=np.r_[0,np.nonzero(row[1:]!=row[:-1])[0]+1,len(row)]
            keys={(int(a),int(b-1),int(row[a])) for a,b in zip(edges[:-1],edges[1:]) if row[a]!=0}
            for key,start in list(rows.items()):
                if key not in keys:rectangles.append((*key[:2],start,z-1,key[2]));del rows[key]
            for key in keys:rows.setdefault(key,z)
        rectangles.extend((*key[:2],start,len(layer)-1,key[2]) for key,start in rows.items())
        keys=set(rectangles)
        for key,start in list(active.items()):
            if key not in keys:
                x1,x2,z1,z2,value=key;result.append((x1,start,z1,x2,y-1,z2,value));del active[key]
        for key in keys:active.setdefault(key,y)
    for (x1,x2,z1,z2,value),start in active.items():result.append((x1,start,z1,x2,len(grid)-1,z2,value))
    return sorted(result,key=lambda b:(b[1],b[2],b[0]))

def main():
    d,_=design.make();design.validate(d,design.lane_boxes());boxes=cuboids(d.a)
    restored=np.zeros_like(d.a)
    for x1,y1,z1,x2,y2,z2,pid in boxes:
        region=restored[y1:y2+1,z1:z2+1,x1:x2+1];assert not region.any();region[:]=pid
        assert (x2-x1+1)*(y2-y1+1)*(z2-z1+1)<=32768
    assert np.array_equal(restored,d.a)
    # Far from the existing preview. Standing Y128 keeps the entire R74 sphere in build height.
    anchor=(1024,128,1024);offset=(anchor[0]-design.C,anchor[1]-design.FEET,anchor[2]-design.C)
    def xyz(x,y,z):return f'{x+offset[0]} {y+offset[1]} {z+offset[2]}'
    fills=[f'fill {xyz(x1,y1,z1)} {xyz(x2,y2,z2)} {d.pal[pid]}' for x1,y1,z1,x2,y2,z2,pid in boxes]
    clear=[]
    for x in range(0,design.SIZE,16):
        for z in range(0,design.SIZE,16):
            clear.append(f'fill {xyz(x,0,z)} {xyz(min(x+15,design.SIZE-1),design.HEIGHT-1,min(z+15,design.SIZE-1))} minecraft:air')
    data=dict(anchor=anchor,offset=offset,bounds=[list(offset),[offset[0]+design.SIZE-1,offset[1]+design.HEIGHT-1,offset[2]+design.SIZE-1]],
              exact_reconstruction=True,solid_blocks=int(np.count_nonzero(d.a)),fill_commands=fills,clear_commands=clear)
    target=design.OUT/'native-import-plan.json';target.write_text(json.dumps(data,indent=2)+'\n')
    print(f'PASS: {len(fills)} disjoint fills reproduce {data["solid_blocks"]} solid blocks exactly; {len(clear)} bounded clear commands.')

if __name__=='__main__':main()
