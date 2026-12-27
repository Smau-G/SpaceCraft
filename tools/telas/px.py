"""Pixel-art helpers. Everything is placed pixel by pixel at final size: never resize, blur or antialias."""
from PIL import Image
import os, random
ROOT='/home/user/art/resources/assets/spacecraft/'
def rgb(h,a=255):
    h=h.lstrip('#'); return tuple(int(h[i:i+2],16) for i in (0,2,4))+(a if len(h)==6 else int(h[6:8],16),)
def grid(text,pal,base=None):
    """ASCII drawing -> image. pal maps char -> '#hex'; '.' = transparent (or keeps base)."""
    rows=[r for r in text.strip('\n').split('\n')]; w=max(map(len,rows)); h=len(rows)
    im=base.copy() if base else Image.new('RGBA',(w,h),(0,0,0,0))
    for y,r in enumerate(rows):
        assert len(r)==w,(y,r,len(r),w)
        for x,c in enumerate(r):
            if c!='.': im.putpixel((x,y),rgb(pal[c]))
    return im
def smear(seed,cols,weights,n=90,lmin=2,lmax=6,size=16,vertical=False):
    """vanilla-stone-like ground: short horizontal strokes, wraps around so it tiles."""
    r=random.Random(seed); im=Image.new('RGBA',(size,size),rgb(cols[0]))
    for _ in range(n):
        x,y,l=r.randrange(size),r.randrange(size),r.randint(lmin,lmax); c=rgb(r.choices(cols,weights)[0])
        for i in range(l): im.putpixel(((x,(y+i)%size) if vertical else ((x+i)%size,y)),c)
    return im
def grains(seed,cols,weights,size=16):
    """sand-like ground, single-pixel grain."""
    r=random.Random(seed); im=Image.new('RGBA',(size,size))
    for y in range(size):
        for x in range(size): im.putpixel((x,y),rgb(r.choices(cols,weights)[0]))
    return im
def stamp(im,text,pal,x,y):
    """paste an ASCII motif at x,y with wrap-around."""
    for j,r in enumerate(text.strip('\n').split('\n')):
        for i,c in enumerate(r):
            if c not in '. ': im.putpixel(((x+i)%im.width,(y+j)%im.height),rgb(pal[c]))
    return im
def save(im,path):
    """path like 'block/moon_rock' (under textures/)."""
    p=ROOT+'textures/'+path+'.png'; os.makedirs(os.path.dirname(p),exist_ok=True); im.save(p)
