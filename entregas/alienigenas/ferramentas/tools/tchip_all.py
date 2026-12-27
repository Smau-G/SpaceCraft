from tchip import *
def base(id,suit,hood,seed,body=(7,7,6),ears=True):
    m=new(id); m.bone('body',(0,17,0)); w,h,d=body
    canvas(m.cube('body',(-w/2,-h+1,-d/2),(w,h,d)),2,seed,suit); feet(m,'body',2,1,0,7,HUL,seed+1)
    m.bone('head',(0,-h+1,-.5),(0,0,0),'body'); H=fur(m.cube('head',(-4.5,-7,-4),(9,7,7)),3,seed+2); eyes(H)
    if ears:
        E_=None
        for s,sx in (('right',-1),('left',1)):
            m.bone('ear_'+s,(sx*4,-5.5,0),(10,sx*-18,sx*62),'head'); c=m.cube('ear_'+s,(-1.5,-7,-.5),(3,7,1),share=E_,mirror=sx>0)
            if sx<0: E_=c; fur(c,2,seed+3); c.F.stamp(0,0,'.e.\ndmd\ndmd\ndnd\ndmd\ncmc\nccc'); c.B.stamp(0,0,'.d.'); c.F.set(0,0,'.'); [c.faces[q].rect(0,0,1,1,'d') for q in 'RL']
    return m
def arms(m,x,y,seed,poses,glove=None,sleeve=None):
    Q=None
    for (s,sx),a in zip((('right',-1),('left',1)),poses):
        m.bone('arm_'+s,(sx*x,y,0),(a[0],0,sx*a[1]),'body'); u=m.cube('arm_'+s,(-1,-1,-1),(2,8,2),share=Q,mirror=sx>0)
        if sx<0: Q=u; canvas(u,2,seed,sleeve) if sleeve else fur(u,2,seed)
    hands(m,'arm_',seed+1,glove)
# --- scavenger: a sack bigger than itself
m=base('tchip_scavenger',CAN,None,10); arms(m,4.5,-4,20,((-24,-10),(-12,-10)))
plate(m.cube('head',(-5,-8.5,-4.5),(10,2,8)),ORG,2,11); lamp(m,'head',(0,-9.5,-5.5),3)
m.bone('pack',(0,-5,3),(8,0,0),'body'); S=canvas(m.cube('pack',(-5.5,-7,0),(11,13,8)),2,12); [S.faces[k].rect(0,4,11,1,'t') for k in 'FBRL']; S.B.stamp(2,6,'mmmm\nmnnm\nmmmm'); canvas(m.cube('pack',(-3.5,-10,2),(7,3,5)),1,13); 
pl=plate(m.cube('pack',(-7,-9,2),(2,12,4)),HUL,3,14,True); bar=plate(m.cube('pack',(3,-14,4),(1,8,1)),HUL,2,15); ds=plate(m.cube('pack',(1,-15,3),(5,1,3)),HUL,3,16); plate(m.cube('pack',(5.5,-3,2),(2,5,5)),TEA+'s',1,17)
m.build().sheet(40,10,ground=(96,92,90))
# --- mechanic: goggles, wrench as tall as itself, coil on the belt
m=base('tchip_mechanic',TEA+'s',None,30); arms(m,4.5,-4,40,((-52,-6),(-14,-10)),ORG,TEA+'s')
b=canvas(m.cube('head',(-5,-4.8,-4.4),(10,2,8)),0,31); 
for x in (-4.5,1): g=plate(m.cube('head',(x,-6,-5.6),(4,4,2)),HUL,2,32); g.F.stamp(0,0,'ihhg\nhsrg\nhrqg\nggff')
canvas(m.cube('body',(-4,-2,-3.5),(8,2,7)),0,33); [plate(m.cube('body',(x,-2.5,-4.5),(2,3,2)),r,2,34+x) for x,r in ((-3,ORG),(1,HUL))]; ap=canvas(m.cube('body',(-3,-5.6,-3.6),(6,5,1)),3,37)
m.bone('weapon',(0,3,-1),(66,0,0),'hand_right'); sh=plate(m.cube('weapon',(-1,-14,-1),(2,20,2)),HUL,2,38); plate(m.cube('weapon',(-3,-17,-1),(6,3,2)),HUL,3,39); [plate(m.cube('weapon',(x,-20,-1),(2,3,2)),HUL,3,40) for x in (-3,1)]; plate(m.cube('weapon',(-1.5,2.5,-1.5),(3,4,3)),ORG,2,41)
m.bone('pack',(0,-4,3),(0,0,0),'body'); plate(m.cube('pack',(-3,-3,0),(6,7,4)),ORG,2,42); [plate(m.cube('pack',(x,-5,1),(2,8,2)),TEA+'s',2,43) for x in (-5,3)]; an=plate(m.cube('pack',(2,-14,2),(1,11,1)),HUL,2,44); kn=m.cube('pack',(1.5,-16,1.5),(2,2,2)); kn.each(lambda X,Y,Z,k:'4' if k=='T' else '3')
m.build().sheet(40,10,ground=(96,92,90))
# --- thief: hood, mask, long grabbing arms, quick feet; loot bag on the hip
m=base('tchip_thief',FUR,None,50,(6,8,5)); arms(m,3.8,-5,60,((-30,-16),(-38,-16)),None,HUL)
c=canvas(m.cube('body',(-3.5,-7.5,-3),(7,8,6)),1,51,HUL); hd=canvas(m.cube('head',(-5,-7.5,-3.5),(10,8,7)),1,52,HUL)
F=hd.F; F.rect(0,0,10,8,'.'); F.rect(0,0,10,2,'h'); F.rect(0,1,1,7,'g'); F.rect(9,1,1,7,'f'); F.rect(0,7,10,1,'g')
mk=canvas(m.cube('head',(-4.5,-3,-4.5),(9,3,1)),1,53,ORG); mk.F.stamp(0,0,'lmmmmmmml\nlmlmnmlml\nkllllllkk')
m.bone('scarf',(2,-1,3.4),(30,0,-8),'head'); s=m.cube('scarf',(-2,0,0),(4,9,0)); s.F.stamp(0,0,'mnnm\nlmml\nmnnm\nlmml\nmnnm\nlmml\nmnml\nm.nm\n..m.')
m.bone('pack',(3.5,-1,1),(0,0,-8),'body'); canvas(m.cube('pack',(0,-1,-2),(3,5,4)),3,55); g=m.cube('pack',(1,-2.5,-1),(2,2,2)); g.each(lambda X,Y,Z,k:'s' if Y==0 else 'r')
m.build().sheet(40,10,ground=(96,92,90))
# --- boss: fat, sits in armour made of a rocket nose cone, crown of antennas, gold tooth
m=base('tchip_boss',ORG,None,70,(12,11,10)); 
for s in ('right','left'):
    b=next(x for x in m.bones if x['name']=='leg_'+s); b['pivot'][0]*=1.7
arms(m,7,-8,80,((-20,-14),(-34,-14)),HUL,ORG)
be=plate(m.cube('body',(-6.5,-3,-5.5),(13,3,11)),HUL,2,71); be.F.stamp(4,0,'YYYYY\nYzRzY\nYYYYY'); sh=plate(m.cube('body',(-7.5,-11,-5.5),(15,4,11)),HUL,3,72,True); fr=fur(m.cube('body',(-6.5,-11.5,-6),(13,2,12)),3,73)
c=plate(m.cube('head',(-5.5,-8.5,-4.5),(11,3,8)),HUL,3,74); c.F.stamp(4,0,'mnm\nn3n\nmnm')
for x,h in ((-4.5,5),(-2,8),(1,6),(3.5,4)): plate(m.cube('head',(x,-8-h,-.5),(1,h,1)),HUL,3,75); k=m.cube('head',(x-.5,-10-h,-1),(2,2,2)); k.each(lambda X,Y,Z,q,x=x:'4' if q=='T' else '3' if x in(-2,3.5) else 'R')
j=fur(m.cube('head',(-3.5,-1.5,-5),(7,3,3)),4,76); j.F.stamp(0,0,'zzzzzzz\n.YW.WW.'.replace('.','z'))
m.bone('pack',(0,-8,5),(0,0,0),'body'); [plate(m.cube('pack',(x,-6,0),(5,13,5)),r,2,77+x) for x,r in ((-5.5,TEA+'s'),(.5,ORG))]; [plate(m.cube('pack',(x,-8,1.5),(2,2,2)),HUL,3,78) for x in (-4,2)]
m.bone('weapon',(0,3,-1),(24,0,-8),'hand_right'); plate(m.cube('weapon',(-1,-18,-1),(2,25,2)),HUL,2,79); b=plate(m.cube('weapon',(-3,-24,-3),(6,6,6)),ORG,2,80); b.F.stamp(1,1,'s34s\n3443\ns33s')
m.build().sheet(56,6,ground=(96,92,90))
