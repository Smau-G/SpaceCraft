from tarv import *
m=new('tarv_commander',128,128)
# floats: no legs, a gown of overlapping shells tapering to a point
m.bone('body',(0,2,0))
G1=shell(m.cube('body',(-3.5,-2,-3),(7,4,6)),3,(.5,0),lv=2); G1.F.stamp(2,1,'nsn\n.m.')
par='body'
for t,(y,n,w,l,tilt) in enumerate(((1,6,5,8,20),(6,5,4,9,12),(11,4,3,8,6)),1):
    sh_=None
    for i in range(n):
        a=360/n*(i+.5*(t%2)); rad=(3.2,2.4,1.4)[t-1]; b=f'gown_{t}_{i+1}'
        m.bone(b,(-rad*math.sin(math.radians(a)),y,-rad*math.cos(math.radians(a))),(0,a,0),'body')
        b2=b+'_flap'; m.bone(b2,(0,0,0),(-tilt,0,0),b)
        c=m.cube(b2,(-w/2,0,-.5),(w,l,1),share=sh_); d=m.cube(b2,(-w/2+1,l,-.5),(w-2,2,1),share=sh__ if sh_ else None)
        if not sh_:
            sh_,sh__=c,d; shell(c,60+t,(.5,0),lv=(3,2,1)[t-1],edge=False); [c.F.set(x,0,'o') for x in range(w)]; c.F.rect(0,l-1,w,1,VG[2]); c.F.set(0,l-1,'n'); c.F.set(w-1,l-1,'n'); c.F.set(w//2,l-3,'s'); c.B.rect(0,0,w,l,'b')
            for q in 'FBRLTD': d.faces[q].rect(0,0,9,9,'n')
            d.F.rect(0,1,9,1,'o')
m.bone('tip',(0,14,0),(0,0,0),'body'); skin(m.cube('tip',(-1,0,-1),(2,8,2)),1,70); bar(m,'tip',(-.5,8,-.5),(1,3,1))
m.bone('waist',(0,-2,0),(3,0,0),'body'); W=skin(m.cube('waist',(-2,-6,-1.5),(4,6,3)),1,5); [W.F.rect(1,y,2,1,'e') for y in (1,3)]; W.F.rect(0,4,4,1,'n')
m.bone('chest',(0,-6,0),(5,0,0),'waist'); C=shell(m.cube('chest',(-4,-7,-2.5),(8,7,5)),7,(.5,0),lv=2)
C.F.stamp(1,1,'nnoonn\n.nsrn.\n.mrqm.\n..nn..\n..mm..'); C.B.stamp(2,1,'onno\nnmmn\n.nn.\n.mm.\n.nn.')
K=shell(m.cube('chest',(-3,-9,-2),(6,2,4)),11,(.5,1),lv=1,edge=False); [K.faces[q].rect(0,0,6,1,'o') for q in 'FBRL']; K.T.rect(0,0,6,4,'a')
m.bone('neck',(0,-8,0),(-8,0,0),'chest'); N=skin(m.cube('neck',(-1,-4,-1),(2,5,2)),2,3); [N.faces[q].rect(0,y,2,1,'n') for q in 'FBRL' for y in (1,3)]
m.bone('head',(0,-4,0),(0,0,0),'neck'); H=skin(m.cube('head',(-2.5,-8,-2.5),(5,8,5)),3,8,dens=.06); face(H)
mk=bar(m,'head',(-1.5,-9,-3),(3,3,1)); mk.F.stamp(0,0,'opo\nnsn\n.n.'); [mk.faces[q].set(0,2,'.') for q in 'RLB']
cr=shell(m.cube('head',(-1,-12,-1),(2,4,3)),4,(.5,1)); 
fans(m,'head',(1.4,-7,1.8),((14,-10,15),(40,-8,14),(68,-6,12),(98,-4,10),(128,-2,8)),5,3)
fans(m,'head',(1.2,-6,2.9),((27,-4,18),(54,-3,16),(84,-2,14)),4 if 0 else 3,13,'plume')
Q={}
for lv_,(y,L1,L2,tag) in enumerate(((-6,9,9,''),(-3,7,7,'low_'))):
    Q={}
    for s,sx in (('right',-1),('left',1)):
        k=dict(mirror=sx>0); a=((-20,-60) if sx<0 else (10,-30)) if not lv_ else (24,-104)
        b=f'arm_{tag}{s}'; m.bone(b,(sx*4.6,y,0),(a[0],0,sx*(-14 if not lv_ else -26)),'chest'); u=m.cube(b,(-1,-1,-1),(2,L1,2),share=Q.get('u'),**k)
        f_=f'forearm_{tag}{s}'; m.bone(f_,(0,L1-1.5,0),(a[1],0,sx*(20 if lv_ else 0)),b); f=m.cube(f_,(-1.5,0,-1.5),(3,L2-3,3),share=Q.get('f'),**k); g=m.cube(f_,(-1,L2-3,-1),(2,3,2),share=Q.get('g'),**k)
        h_=f'hand_{tag}{s}'; m.bone(h_,(0,L2,0),(0,0,0),f_); h=m.cube(h_,(-1,0,-1.5),(2,3,3),share=Q.get('h'),**k)
        if not lv_: p=m.cube(b,(-3 if sx<0 else -2,-3,-2.5),(5,3,5),share=Q.get('p'),**k)
        if sx<0:
            Q=dict(u=u,f=f,g=g,h=h); skin(u,2,21); shell(f,22,(.5,0),edge=False); skin(g,1,23,dens=0); skin(h,2,24,dens=0); h.F.stamp(0,0,'dd\nbd\ny.'); h.R.stamp(0,1,'d.d\ny.y'); h.L.stamp(0,1,'d.d\ny.y'); h.B.stamp(0,1,'d.\n.y'); h.D.rect(0,0,2,3,'_'); h.D.a=[['.']*2 for _ in range(3)]
            if not lv_: Q['p']=p; shell(p,25,(1,1),lv=3)
# staff: a hoop with a note hanging in the middle that touches nothing
m.bone('weapon',(0,1.5,0),(76,0,0),'hand_right'); S=m.cube('weapon',(-.5,-14,-.5),(1,34,1))
for q in 'FBRL': [S.faces[q].set(0,y,'o' if y%9==0 else 'e' if 12<y<20 else 'n' if q in 'FR' else 'm') for y in range(34)]
for fr,sz in (((-4.5,-15,-.5),(9,1,1)),((-5.5,-22,-.5),(1,7,1)),((4.5,-22,-.5),(1,7,1)),((-4.5,-23,-.5),(3,1,1)),((1.5,-23,-.5),(3,1,1))): bar(m,'weapon',fr,sz)
m.bone('note',(0,-19,0),(0,45,0),'weapon'); n=m.cube('note',(-1.5,-1.5,-1.5),(3,3,3)); n.each(lambda X,Y,Z,K:'t' if K=='T' or (X==1 and Y==1) else 's' if Y<2 else 'r')
m.bone('train',(0,-4,2.7),(10,0,0),'chest'); q=m.cube('train',(-3.5,0,0),(7,14,0)); q.F.stamp(0,0,'\n'.join(['nnnnnnn','bcdddcb','bcdndcb','bcncncb','bndddnb','bcncncb','bcdndcb','bcdddcb','bcdndcb','bcncncb','mndddnm','.mncnm.','..mnm..','...n...']))
m.bone('train_2',(0,14,0),(8,0,0),'train')
if __name__=='__main__': m.build().sheet(66,-8,ground=(122,74,92),night=True)
