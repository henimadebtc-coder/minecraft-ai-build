"""Finds open camera spots per level in one tile made by: MegaRun view /tmp/mw <seed> x0 z0 x0+335 z0+335 -2032 2032 1. Prints score, x, y, z, yaw, pitch."""
import numpy as np, math, random
m=np.memmap('/tmp/mw/volume.bin',dtype='<u2',mode='r',offset=24,shape=(336,336,4064))
L={'ground':64,'sky':560,'cloud':1080,'port':1600,'under':-400,'works':-860,'farms':-1320,'root':-1900}
random.seed(4)
def ray(x,y,z,yaw,pitch,mx=130):
    dx=-math.sin(yaw)*math.cos(pitch);dz=math.cos(yaw)*math.cos(pitch);dy=-math.sin(pitch);d=2
    while d<mx:
        a,b,c=int(x+dx*d),int(y+dy*d+2032),int(z+dz*d)
        if not(0<=a<336 and 0<=c<336 and 0<=b<4064): return mx,0
        if m[c,a,b]: return d,1
        d+=1.5
    return mx,0
for n,Y in L.items():
    best=[]
    for _ in range(500):
        x,z=random.randint(12,324),random.randint(12,324);h=random.choice([4,10,18,28,45])
        if m[z-3:z+4,x-3:x+4,Y+h+2032-2:Y+h+2032+4].any(): continue
        yaw=random.choice(range(-180,180,15)); p=8 if h>12 else -4
        ds=[ray(x+.5,Y+h+1.6,z+.5,math.radians(yaw+a),math.radians(p+b)) for a in range(-42,43,12) for b in (-20,-8,4,16)]
        near=sum(d<14 for d,_ in ds); hit=sum(1 for d,k in ds if k and 25<d<115); best.append((hit*1.0-near*3,x,Y+h,z,yaw,p))
    best.sort(reverse=True); print(n,best[:3])
