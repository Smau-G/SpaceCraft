from bicho import *
from ruido import noise
P=dict(a='#1C1816',b='#302A27',c='#463E39',d='#5F554D',e='#7B6F63',f='#9A8C7B',g='#BBAC96',o='#1E3A12',p='#3E7420',q='#7CBC34',r='#BCEE6A',s='#F2FFC8',k='#0C0908',t='#5A2018',u='#8E3A28')
m=Model('rock_mimic',512,256,P,['abcdefg','opqrs']); m.g=dict(o='#0C1C06',p='#224810',q='#5C9A20',r='#A4DC54',s='#ECFFC0')
R='abcdefg'
CR=[(-20,-52,-12,13),(14,-46,-34,9),(33,-30,6,12),(-36,-24,14,11),(6,-58,16,10),(-10,-30,40,14),(-38,-6,-14,9),(22,-6,34,11),(38,-2,-16,8),(-14,2,40,9),(8,14,20,13)]
def rock(c,ox,oy,oz,seed=0,inner=None):
    """chondrite: big facets, craters with a lit rim, small pale inclusions. inner face gets flesh and crystal"""
    def fn(X,Y,Z,k):
        x,y,z=X+ox,Y+oy,Z+oz
        if inner==k:
            n=noise(x/5,3,z/5); d=max(abs(x),abs(z)); 
            if d>31: return 'b' if n>.4 else 'c'
            return 'u' if n>.62 else 't' if n>.36 else 'k'
        n=noise(x/12+seed,y/10,z/12)*.6+noise(x/4.5,y/4+seed,z/4.5)*.4
        v=3.1+(1 if k=='T' else -1.5 if k=='D' else 0)+(n>.60)*1-(n<.42)*1-(n<.30)*.8
        for a,b,e,rr in CR:
            d=math.sqrt((x-a)**2+(y-b)**2+(z-e)**2)/rr
            if d<.78: v-=1.3+(y<b)*.6
            elif d<1: v+=1.4 if y>b-2 else .6
        q=(int(x)*73856093^int(y)*19349663^int(z)*83492791)%211
        if q==0 : return 'g'
        if q==1: return 'q' if n>.5 else 'f'
        return R[max(0,min(6,int(round(v))))]
    return c.each(fn)
Y=-16
m.bone('body',(0,Y,0))
def bx(bone,p,size,piv,inner=None,seed=0): return rock(m.cube(bone,tuple(a-b for a,b in zip(p,piv)),size),p[0],p[1],p[2],seed,inner)
U=(0,Y,30); m.bone('jaw_upper',(0,0,30),(-9,0,0),'body')
for i,(p,s,inn) in enumerate((((-34,-40,-34),(68,24,68),'D'),((-26,-50,-28),(52,10,54),None),((-14,-55,-16),(34,5,30),None),((-39,-34,-20),(5,16,44),None),((34,-36,-24),(6,17,40),None),((-22,-36,-40),(46,17,6),None),((-20,-38,34),(44,18,5),None))): bx('jaw_upper',p,s,U,inn,i)
m.bone('jaw_lower',(0,0,30),(9,0,0),'body')
for i,(p,s,inn) in enumerate((((-33,-16,-33),(66,20,66),'T'),((-25,4,-26),(50,9,50),None),((-12,13,-12),(28,5,26),None),((-38,-12,-22),(5,14,38),None),((33,-14,-16),(6,16,36),None),((-24,-14,-39),(44,15,6),None))): bx('jaw_lower',p,s,U,inn,i+9)
# crystals: teeth on both rims, glowing from the root
SH={}
def crystal(bone,x,y,z,w,h,up,rot=(0,0,0),n=''):
    m.bone(n,(x,y,z),rot,bone); key=(w,h,up)
    if key in SH: m.cube(n,(-w/2,-h if up else 0,-w/2),(w,h,w),share=SH[key]); m.cube(n,(-w/2+1,-h-3 if up else h,-w/2+1),(w-2,3,w-2),share=SH[key+(1,)]); return
    c=m.cube(n,(-w/2,-h if up else 0,-w/2),(w,h,w)); t=m.cube(n,(-w/2+1,-h-3 if up else h,-w/2+1),(w-2,3,w-2)); SH[key]=c; SH[key+(1,)]=t
    for k in 'FBRL':
        f=c.faces[k]
        for yy in range(h):
            g=(yy if up else h-1-yy)/h       # 0 tip, 1 root
            for xx in range(w):
                b=3.2-g*2.2+(xx<w*.35)*1-(xx>=w*.75)*1; f.set(xx,yy,'opqrs'[max(0,min(4,int(round(b))))])
        t.faces[k].rect(0,0,w-2,3,'r'); t.faces[k].rect(0,0,1,3,'s')
    for q in (c,t):
        for k in 'TD': q.faces[k].rect(0,0,q.faces[k].w,q.faces[k].h,'r')
i=0
for x,h,w in ((-27,13,6),(-17,18,7),(-6,11,5),(5,16,7),(16,12,5),(26,17,6)):
    i+=1; crystal('jaw_upper',x,0,-60,w,h,False,(8,0,(-x)*.25),f'tooth_upper_{i}')
i=0
for x,h,w in ((-22,14,6),(-11,10,5),(0,17,7),(11,12,5),(21,15,6)):
    i+=1; crystal('jaw_lower',x,0,-59,w,h,True,(-6,0,x*.2),f'tooth_lower_{i}')
for i,(sx,z,h,w,j) in enumerate(((-1,-44,12,5,'jaw_upper'),(1,-42,14,6,'jaw_upper'),(-1,-24,10,5,'jaw_upper'),(1,-22,11,5,'jaw_upper'),(-1,-34,12,5,'jaw_lower'),(1,-32,11,5,'jaw_lower')),1):
    crystal(j,sx*29,0,z,w,h,j=='jaw_lower',(0,0,sx*(6 if j=='jaw_upper' else -6)),f'tooth_side_{i}')
# a geode on its back, the only clue in plain sight
for i,(x,z,h,w,r1,r3) in enumerate(((8,-22,9,5,10,14),(14,-16,12,6,-6,20),(3,-14,7,4,4,-12)),1): crystal('jaw_upper',x,-38,z-10,w,h,True,(r1,0,r3),f'crystal_{i}')
# throat light
m.bone('throat',(0,0,4),(0,0,0),'body'); t=m.cube('throat',(-13,-6,-10),(26,12,20))
t.each(lambda X,Y_,Z,k:'opqrs'[min(4,int(noise(X/4,Y_/3,Z/4)*5.4))])
if __name__=='__main__': m.build().sheet(140,-14,ground=(60,56,54),night=True)
