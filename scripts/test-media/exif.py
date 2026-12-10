#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Insert a minimal EXIF APP1 (Make, Model, Orientation, DateTimeOriginal, optional GPS) into a JPEG."""
import struct,sys
p=sys.argv[1]; dt=sys.argv[2].encode()+b'\0'; ori=int(sys.argv[3]); gps=sys.argv[4:6]
def rat(v): return struct.pack('>II',int(v*1000000),1000000)
def dms(x):
    d=int(x); m=int((x-d)*60); s=(x-d-m/60)*3600
    return struct.pack('>IIIIII',d,1,m,1,int(s*100),100)
make=b'Nagisumi\0'; model=b'Test Camera\0'
ifd0=[(0x010F,2,len(make),make),(0x0110,2,len(model),model),(0x0112,3,1,struct.pack('>HH',ori,0))]
exif=[(0x9003,2,len(dt),dt)]
gpsl=[]
if gps:
    la,lo=float(gps[0]),float(gps[1])
    gpsl=[(1,2,2,b'N\0\0\0'),(2,5,3,dms(la)),(3,2,2,b'E\0\0\0'),(4,5,3,dms(lo))]
def build(entries,base,extra_ptrs):
    # entries + pointer tags; returns bytes
    allent=entries+extra_ptrs
    n=len(allent); hdr=struct.pack('>H',n); data=b''; body=b''
    off=base+2+n*12+4
    for tag,typ,cnt,val in sorted(allent):
        if len(val)<=4: body+=struct.pack('>HHI',tag,typ,cnt)+val.ljust(4,b'\0')
        else: body+=struct.pack('>HHII',tag,typ,cnt,off+len(data)); data+=val+(b'\0' if len(val)%2 else b'')
    return hdr+body+b'\0\0\0\0'+data
# layout: TIFF header(8) | IFD0 | ExifIFD | GPSIFD
def size(entries,ptrs): return len(build(entries,0,ptrs))
p0=[(0x8769,4,1,b'\0\0\0\0')]+([(0x8825,4,1,b'\0\0\0\0')] if gpsl else [])
s0=size(ifd0,p0); exif_off=8+s0; se=size(exif,[]); gps_off=exif_off+se
p0=[(0x8769,4,1,struct.pack('>I',exif_off))]+([(0x8825,4,1,struct.pack('>I',gps_off))] if gpsl else [])
tiff=b'MM\0*'+struct.pack('>I',8)+build(ifd0,8,p0)+build(exif,exif_off,[])+(build(gpsl,gps_off,[]) if gpsl else b'')
app1=b'Exif\0\0'+tiff
j=open(p,'rb').read(); assert j[:2]==b'\xff\xd8'
open(p,'wb').write(j[:2]+b'\xff\xe1'+struct.pack('>H',len(app1)+2)+app1+j[2:])
