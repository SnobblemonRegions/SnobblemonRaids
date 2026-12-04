"""Private sanctuary fixture seats; actual native placement checks remain authoritative."""
import math

def seats(count):
    if type(count) is not int or count not in (10,30):raise ValueError('Supported fixture attendance is ten or thirty')
    rings=[(10,48)] if count==10 else [(20,55),(10,30)]
    result=[]
    for total,radius in rings:
        for index in range(total):
            angle=2*math.pi*index/total
            dx,dz=round(radius*math.cos(angle)),round(radius*math.sin(angle))
            result.append((1024.5+dx,1024.5+dz,math.degrees(math.atan2(dx,-dz))))
    return result
