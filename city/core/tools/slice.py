"""Prints floor plans of the same volume: python3 slice.py x0 z0 x1 z1 y [y ...]"""
import numpy as np,sys
pal=open('/tmp/mw/palette.txt').read().split('\n'); m=np.memmap('/tmp/mw/volume.bin',dtype='<u2',mode='r',offset=24,shape=(336,336,4064))
x0,z0,x1,z1=map(int,sys.argv[1:5])
for y in map(int,sys.argv[5:]):
    print('y',y); leg={}; ch='#abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
    for z in range(z0,z1+1):
        r=''
        for x in range(x0,x1+1):
            i=int(m[z,x,y+2032]); r+='.' if i==0 else leg.setdefault(i,ch[len(leg)%62])
        print(f'{z:4d} '+r)
    print({v:pal[k][:46] for k,v in leg.items()})
