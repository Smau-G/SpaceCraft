from bicho import *
P=dict(a='#1B1715',b='#2E2825',c='#463E39',d='#625750',e='#85776B',f='#AD9D8B',g='#D8CBB6',o='#6A3A22',p='#A8623A',q='#DE9A68',r='#FFD2A4',k='#0C0A0A',w='#F4F0E4')
m=Model('ore_tick',64,32,P,['abcdefg','opqr']); m.g=dict(o='#1A0C06',p='#54301A',q='#A86E44',r='#E8B484')
R='abcdefg'
m.bone('body',(0,19,0))
sh=m.cube('body',(-4,-3,-4),(8,3,9)); sh.fill(R,3,3,dens=.10)
sh.T.stamp(0,0,'.eggffe.\neffeedde\nfeedcddd\nggfeddfe\nfeeddccd\nfedcccdc\nggffeefe\nfeddccdd\n.dccccb.'); sh.F.stamp(0,0,'fgffffge\ndeedddec\nbccbbccb')
for f in (sh.L,sh.R): f.stamp(0,0,'gffgffgfe\nddcddcddc\ncbbcbbcbb')
top=m.cube('body',(-2,-4,-2),(4,1,6)); top.fill(R,4,2); top.T.stamp(0,0,'fggf\nfeee\nggff\nfeed\ngfff\n.ed.'.replace('.','d'))
# swollen belly, stained by the metal it ate
m.bone('belly',(0,0,1),(0,0,0),'body'); B=m.cube('belly',(-3.5,-1.5,-2),(7,4,9)); 
r=random.Random(2)
for k,f in B.faces.items():
    for y in range(f.h):
        for x in range(f.w): f.set(x,y,'pqqpqrpq'[(x*3+y*5)%8] if r.random()<.75 else 'q')
    if k in 'FBRL': f.rect(0,f.h-1,f.w,1,'o'); [f.rect(x,1,1,2,'o') for x in range(1,f.w,3)]
m.bone('head',(0,0,-4),(0,0,0),'body'); h=m.cube('head',(-2,-2,-3),(4,3,3)); h.fill(R,2,5); h.F.stamp(0,0,'edde\nwkkw\ncbbc'); h.F.set(0,1,'r'); h.F.set(3,1,'r')
for n,sx in (('right',-1),('left',1)):
    m.bone('fang_'+n,(sx*1.5,1,-2.5),(-20,0,sx*-10),'head'); c=m.cube('fang_'+n,(-.5,-1,-2),(1,1,3)); c.fill(R,5,1)
    for i,(z,yw) in enumerate(((-3,30),(-1,10),(1.5,-10),(4,-32)),1):
        ln=f'leg_{n}_{i}'; m.bone(ln,(sx*3.5,0,z),(0,sx*yw,sx*-30),'body'); m.bone(ln+'_lower',(sx*4,0,0),(0,0,sx*85),ln)
        if sx<0 and i==1:
            U=m.cube(ln,(-4,-.5,-.5),(4,1,1)); U.fill(R,3,1); L=m.cube(ln+'_lower',(-6,-.5,-.5),(6,1,1)); L.fill(R,4,2)
            for k in 'FTDB': 
                f=L.faces[k]; x=0 if k!='B' else 4; f.rect(x,0,2,1,'g')
        else: m.cube(ln,(-4 if sx<0 else 0,-.5,-.5),(4,1,1),mirror=sx>0,share=U); m.cube(ln+'_lower',(-6 if sx<0 else 0,-.5,-.5),(6,1,1),mirror=sx>0,share=L)
if __name__=='__main__':
    m.build().sheet(20,18,ground=(80,72,66),night=False)
    # belly colours: what it ate tells what ore is near
    B0=[rgb(P[c]) for c in 'opqr']; G0=[rgb(m.g[c]) for c in 'opqr']
    for v,cs,gs in (('nickel',('#4A4A2E','#84845A','#BCBC8C','#F0F0C8'),('#0E0E08','#34341E','#74744C','#B8B88C')),('platinum',('#3E4C58','#74889A','#B0C4D2','#F0FAFF'),('#0C1014','#2C3A44','#70828E','#C0D0D8')),('iridium',('#2A2A78','#4A54C8','#7C94F4','#D0E0FF'),('#0C0C30','#242C80','#5468C8','#A0B8F0')),('gold',('#7A4A10','#C88A20','#F4C444','#FFF0A0'),('#1E1204','#6A4410','#B88C2C','#E8D070'))):
        for suf,im,A,C in (('',m.im,B0,cs),('_glow',m.gl,G0,gs)):
            t=dict(zip(A,[rgb(c) for c in C])); q=im.copy(); q.putdata([t.get(p,p) if p[3] else p for p in im.getdata()]); q.save(ROOT+f'textures/entity/ore_tick_{v}{suf}.png')
