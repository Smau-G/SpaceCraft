"""tone rings and the 16px tiles the mothership is laid with"""
from tarv import *
P={k:rgb(v) for k,v in PAL.items()}; A=(0,0,0,0)
im=Image.new('RGBA',(64,16),A)
for i,r in enumerate((7.4,5.4,3.4)):
    for y in range(16):
        for x in range(16):
            d=math.hypot(x-7.5,y-7.5)
            if r-1.05<d<=r: im.putpixel((i*16+x,y),P['t' if x+y<13 else 's' if x+y<20 else 'r'])
            elif i==0 and r-2<d<=r-1.05 and (x+y)%3==0: im.putpixel((x,y),P['q'])
im.save(ROOT+'textures/entity/tone_bolt.png')
W=Image.new('RGBA',(64,64)); G=Image.new('RGBA',(64,64))
def put(t,x,y,c,glow=None):
    W.putpixel((t%4*16+x%16,t//4*16+y%16),P[c])
    if glow: G.putpixel((t%4*16+x%16,t//4*16+y%16),rgb(GL[glow]))
def scales(t,ramp,seed,copper=False):
    """overlapping shell scales, 8 px wide, two rows offset; lit crown, dark seam below; no scale is the same"""
    r=random.Random(seed)
    tone={(a,b):r.choice((0,0,1)) for a in range(2) for b in range(2)}
    for y in range(16):
        for x in range(16):
            row=y//8; X=(x+(4 if row else 0))%16; col=X//8; u=X%8-3.5; v=y%8
            edge=7.2-(u*u)*.32          # rounded lower lip
            if v>edge: g=0 if v>edge+1 else 1; rr=1-row; 
            else: g=3 if v<1.2 and abs(u)<3 else 2+tone[(row,col)] if abs(u)<2.6 else 1+tone[(row,col)]
            if v<=edge and abs(u)<.6 and v>1: g+=1
            if edge-1<v<=edge: g=max(1,g-1)
            c=ramp[max(0,min(len(ramp)-1,g))]
            if copper and edge-1<v<=edge and (x*3+y)%5<2: c='m'
            put(t,x,y,c)
scales(0,VG,1); scales(1,VG,5,True)
for y in range(16):
    for x in range(16):
        b=y%8; put(2,x,y,'ghiijkih'[b] if (x+y//8*5)%11 else 'm')                     # rib courses
        put(3,x,y,('o' if y<2 else 'l' if y>13 else 'n' if (x//4+y//4)%2 else 'm') if x%8 else 'l')   # copper tip, riveted plates
        if x%8==4 and y in(4,11): put(3,x,y,'p')
        u=abs(x-7.5); put(4,x,y,FL[max(0,min(3,int(1.6+math.sin(x*math.pi/4)*1.1+(y%8==0)*-.7)))])  # ribbed flesh
        put(5,x,y,FL[max(0,min(3,int(2.6-u*.32+(y%4==0)*-.8)))])
        d=max(abs(x-7.5),abs(y-7.5)); e=math.hypot(x-7.5,y-7.5)
        c='l' if d>7 else 'n' if d>6 and x+y<16 else 'm' if d>6 else 'h' if e>5.5 else 'q' if e>4.4 else 'r' if e>3 else 's' if e>1.6 else 't'; put(6,x,y,c,c if c in 'qrst' else None)
        put(7,x,y,'g'); 
        c='n' if y in(0,15) else 'o' if y==1 else 'l' if y==14 else VG[1+((x//2+y//3)%2)+(x%8==0)]; put(8,x,y,c)
        q=(x//4+y//4)%2; c='t' if e<3 else 's' if (x+y)%8<5 else 'r'; put(9,x,y,c,c)
        c='g' if x%8==0 or y%8==0 else VG[0+1*(x%8 in(1,2) or y%8==1)+((x//8+y//8)%2)]; put(10,x,y,c)
        c='o' if x in(6,7) else 'n' if x in(5,8) else 'l' if x in(4,9) else VG[2-(y%4==0)+(y%4==1)]; put(11,x,y,c)
W.save(ROOT+'textures/entity/tarv_mothership.png'); G.save(ROOT+'textures/entity/tarv_mothership_glow.png')
W.resize((768,768),0).save('/tmp/bp/ship.png')
