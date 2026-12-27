from bicho import *
# paper-pale shell on wet dark flesh; the inside of the frill is the only colour, and you only see it when it is too late
P=dict(a='#1B1A24',b='#3C3A48',c='#66626B',d='#918A8A',e='#B9B0A6',f='#DAD1C1',g='#F2EBDB',
 i='#1A0D16',j='#341626',k='#56203A',l='#84304A',m='#B9505A',n='#E58A74',
 S='#C8FFE0',Q='#5FD8A8',R='#1F6B5C')
m=Model('wreck_stowaway',128,64,P,['abcdefg','ijklmn'])
m.g=dict(S='#C8FFE0',Q='#3FA880',R='#0C3A30',n='#3A1810')
SH='abcdefg';FL='ijklmn'
def shell(c,lv,seed,creases=True):
    """folded paper: flat planes split by one straight crease, bright on the fold, dark behind it"""
    r=random.Random(seed)
    for k,f in c.faces.items():
        b=lv+(1 if k=='T' else -2 if k=='D' else 0); o=r.randint(0,f.w); s=r.choice((-1,1))
        for y in range(f.h):
            for x in range(f.w):
                v=b-(1 if (x*2+s*y+o)%(2*max(4,f.w))<max(4,f.w)*.8 else 0)
                if creases and f.w>3 and (x*2+s*y+o)%(2*max(4,f.w)) in (0,1): v=b+1
                if f.h>4 and y>=f.h-1: v-=1
                f.set(x,y,SH[max(1,min(6,v))])
    return c
m.bone('body',(0,6,0),(18,0,0))
c=m.cube('body',(-3,-2,-2),(6,13,4)); c.fill(FL,2,3,dens=.2)
for y in range(1,13,2):
    for k in 'LR': c.faces[k].rect(0,y,4,1,'j')
    c.F.rect(0,y,6,1,'l'); c.F.rect(1,y,4,1,'e'); c.F.set(1,y,'d'); c.F.set(4,y,'d')
for i,(y,w,h,rx) in enumerate(((-3,10,6,10),(2,9,5,8),(6,7,5,6)),1):
    b=f'back_{i}'; m.bone(b,(0,y,1.5),(rx,0,0),'body'); shell(m.cube(b,(-w/2,0,0),(w,h,2)),4,i)
m.bone('hip',(0,11,0),(-10,0,0),'body'); m.cube('hip',(-2.5,0,-2),(5,3,4)).fill(FL,1,9)
# head: a long closed bud. five petals; the face only exists once they part
m.bone('neck',(0,-2,-1),(22,0,0),'body'); c=m.cube('neck',(-1.5,-5,-1.5),(3,6,3)); c.fill(FL,2,12)
for y in range(0,6,2): 
    for k in 'FBLR': c.faces[k].rect(0,y,3,1,'j')
m.bone('head',(0,-5,-.5),(28,0,0),'neck')
c=m.cube('head',(-2.5,-6,-2.5),(5,6,5)); c.fill(FL,1,13)
for k in 'FBLR': c.faces[k].stamp(0,0,'jkkkj\nkmnmk\nknSnk\nkmSmk\njkmkj\nijkji')
c.T.stamp(0,0,'jkljk\nkmnmk\nlnQnl\nkmnmk\njklkj')
PT=None
for i in range(5):
    p=f'petal_{i+1}'; m.bone(p,(0,-1,0),(0,i*72,0),'head'); q=p+'_b'; m.bone(q,(0,0,-3),(5,0,0),p)
    c=m.cube(q,(-2.5,-11,-1),(5,12,1),share=PT)
    if not PT:
        PT=c; c.F.stamp(0,0,'..g..\n..g..\n.fge.\n.fge.\n.ffe.\nefged\nefged\nefged\ndfged\ndffed\ncefdc\nbcdcb')
        c.B.stamp(0,0,'..n..\n..n..\n.nmn.\n.mQm.\n.mlm.\nnmQmn\nmlQlm\nmlRlm\nlkRkl\nlkRkl\nkjjjk\njiiij')
        c.R.stamp(0,0,'.\n.\n.\n.\n.\ne\ne\nd\nd\nc\nc\nb'); c.L.stamp(0,0,'.\n.\n.\n.\n.\nd\nd\nd\nc\nc\nb\nb'); c.T.rect(0,0,5,1,'.'); c.D.rect(0,0,5,1,'j')
# frill: ribs with skin between, folded flat along the back; opens like an umbrella
def fr():
    W,H=9,18; g=[['.']*W for _ in range(H)]
    for y in range(H):
        t=1-y/(H-1); w=1.2+t*3.6
        for x in range(W):
            d=abs(x-4)
            if d<=w and not (y<2 and d in(1,3)) and not (y<1 and d==2):
                g[y][x]='m' if y<4 else 'l' if y<9 else 'k' if y<14 else 'j'
                if d==0: g[y][x]='f' if y<11 else 'e'
                elif d==1 and y%4==1: g[y][x]='k' if y>4 else 'n'
                if y==2+(x%2) and d>1: g[y][x]='n'
                if y in(5,6) and d==3: g[y][x]='Q' if y==5 else 'R'
    return '\n'.join(''.join(r) for r in g)
FR=fr(); FS=None
for i,a in enumerate((-68,-41,-14,14,41,68)):
    b=f'frill_{i+1}'; m.bone(b,(0,-1,2),(0,0,a),'body'); q=b+'_s'; m.bone(q,(0,0,.2*i),(-14,0,0),b)
    c=m.cube(q,(-4.5,-18,0),(9,18,0),share=FS)
    if not FS: FS=c; c.F.stamp(0,0,FR)
# arms: two long folding blades like a carpenter's rule, and two small hands kept close to the chest
UA=LA=BL=HA=HB=UL=LL=FT=None
for s,sx in (('right',-1),('left',1)):
    a='arm_'+s; m.bone(a,(sx*4,-1,0),(-38,0,sx*-22),'body'); c=m.cube(a,(-1,-1,-1),(2,12,2),share=UA)
    if not UA:
        UA=c; shell(c,4,21)
        for k in 'FBLR': c.faces[k].rect(0,0,2,2,'k'); c.faces[k].rect(0,10,2,2,'l')
    b=a+'_fore'; m.bone(b,(0,10.5,0),(-74,0,sx*8),a); c=m.cube(b,(-1,-.5,-1),(2,13,2),share=LA)
    if not LA:
        LA=c; shell(c,5,22)
        for k in 'FBLR': c.faces[k].rect(0,0,2,2,'k')
    q=b+'_blade'; m.bone(q,(0,12,0),(78,0,0),b); c=m.cube(q,(-.5,-1,-1),(1,14,3),share=BL)
    if not BL:
        BL=c; t='def\ndfg\ndfg\nefg\nefg\nefg\nefg\n.fg\n.fg\n.fg\n.eg\n..g\n..g\n..f'
        c.L.stamp(0,0,t); c.R.stamp(0,0,'\n'.join(r[::-1] for r in t.split('\n'))); c.B.stamp(0,0,'\n'.join('fgggggggggggff')); c.F.stamp(0,0,'\n'.join('dddeeee.......')); c.T.rect(0,0,1,3,'d')
    h='hand_'+s; m.bone(h,(sx*2,3,-2),(-62,0,sx*14),'body'); c=m.cube(h,(-.5,0,-.5),(1,6,1),share=HA)
    if not HA: HA=c; c.fill(FL,3,31,top=0)
    h2=h+'_fingers'; m.bone(h2,(0,6,0),(-50,0,sx*-10),h); c=m.cube(h2,(-1.5,0,0),(3,5,0),share=HB)
    if not HB: HB=c; c.F.stamp(0,0,'mlm\nm.m\nl.l\nd.d\nf.f')
    # legs: thin, knees far too high
    l='leg_'+s; m.bone(l,(sx*2,2,0),(-66,sx*-14,0),'hip'); c=m.cube(l,(-1,-1,-1),(2,11,2),share=UL)
    if not UL: UL=c; shell(c,4,23); [c.faces[k].rect(0,0,2,2,'k') for k in 'FBLR']
    k_=l+'_lower'; m.bone(k_,(0,9.5,0),(104,0,0),l); c=m.cube(k_,(-1,0,-1),(2,12,2),share=LL)
    if not LL: LL=c; shell(c,5,24); [c.faces[k].rect(0,0,2,1,'k') for k in 'FBLR']
    f_=l+'_foot'; m.bone(f_,(0,11.5,0),(-46,0,0),k_); c=m.cube(f_,(-1.5,0,-5),(3,1,6),share=FT)
    if not FT: FT=c; c.T.stamp(0,0,'def\n.e.\neef\nf.f\ng.g\ng.g'[0:23]); [c.faces[k].rect(0,0,c.faces[k].w,1,'d') for k in 'LR']; c.D.stamp(0,0,'ccc\nccc\nddd\nd.d\ne.e\ne.e')
if __name__=='__main__': m.build().sheet(span=52,cy=2,ground=(60,58,62),views=((0,6),(38,14),(90,4),(215,24)),night=True)
