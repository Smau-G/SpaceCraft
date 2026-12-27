"""Drawing kit for maq.py: hand-placed facets (hard-edged polygons at final size), pixel rows and single pixels."""
from px import *
from PIL import ImageDraw
class P:
    def __init__(s,pal,size=16,fill=None,im=None):
        s.pal=pal; s.im=im or Image.new('RGBA',(size,size),rgb(pal[fill]) if fill else (0,0,0,0)); s.d=ImageDraw.Draw(s.im); s.d.fontmode='1'
    def c(s,k): return (0,0,0,0) if k=='.' else rgb(s.pal[k])
    def pts(s,t): return [tuple(map(int,p.split(','))) for p in t.split()]
    def f(s,k,t): s.d.polygon(s.pts(t),fill=s.c(k)); return s               # facet
    def l(s,k,t): s.d.line(s.pts(t),fill=s.c(k)); return s                  # line
    def r(s,k,x0,y0,x1,y1): s.d.rectangle((x0,y0,x1,y1),fill=s.c(k)); return s
    def p(s,k,t):
        for q in s.pts(t):
            if 0<=q[0]<s.im.width and 0<=q[1]<s.im.height: s.im.putpixel(q,s.c(k))
        return s
    def g(s,x,y,t):                                                        # small ascii motif, space = keep
        for j,l in enumerate(t.strip('\n').split('\n')):
            for i,c in enumerate(l):
                if c!=' ' and 0<=x+i<s.im.width and 0<=y+j<s.im.height: s.im.putpixel((x+i,y+j),s.c(c))
        return s
    def w(s,x,y,t):                                                        # same, wrapping
        for j,l in enumerate(t.strip('\n').split('\n')):
            for i,c in enumerate(l):
                if c!=' ': s.im.putpixel(((x+i)%s.im.width,(y+j)%s.im.height),s.c(c))
        return s
    def out(s,k,k2=None):                                                  # outline outside the silhouette; k2 = lit side (top/left)
        a=s.im.copy(); W,H=a.size
        for y in range(H):
            for x in range(W):
                if a.getpixel((x,y))[3]: continue
                n=lambda i,j: 0<=x+i<W and 0<=y+j<H and a.getpixel((x+i,y+j))[3]
                if n(1,0) or n(-1,0) or n(0,1) or n(0,-1):
                    lit=k2 and (n(0,1) or n(1,0)) and not (n(0,-1) or n(-1,0))
                    s.im.putpixel((x,y),s.c(k2 if lit else k))
        return s
