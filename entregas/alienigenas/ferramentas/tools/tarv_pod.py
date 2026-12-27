from tarv import *
m=new('tarv_pod',256,128)
# a seed of six tall blades round an ember; pivot of each blade at its foot, so it can fall open like a flower
m.bone('body',(0,24,0))
B=shell(m.cube('body',(-9,-6,-9),(18,6,18)),3,(.5,0),lv=1,step=4); B.T.rect(1,1,16,16,'u'); B.T.rect(3,3,12,12,'v'); B.T.rect(6,6,6,6,'q'); B.T.rect(7,7,4,4,'r')
for k in 'FBRL': [B.faces[k].stamp(x,2,'rs\nqr') for x in (2,8,14)]
for dx,dz,w,d in ((-4,-12,8,24),(-12,-4,24,8)): shell(m.cube('body',(dx,-4,dz),(w,4,d)),5,(.5,0),lv=2)
S=[None]*4
for i in range(6):
    a=i*60; n=f'petal_{i+1}'; r=math.radians(a); m.bone(n,(-8.2*math.sin(r),-5,-8.2*math.cos(r)),(0,a,0),'body')
    b=n+'_blade'; m.bone(b,(0,0,0),(-6,0,0),n)
    for j,(w,y,l,z) in enumerate(((9,0,12,-1),(11,12,16,-1),(9,28,10,0),(5,38,7,1))):
        c=m.cube(b,(-w/2,-y-l,z),(w,l,2),share=S[j])
        if S[j]: continue
        S[j]=c
        for y_ in range(l):
            for x in range(w):
                X=x-(w-1)/2; D_=y+l-1-y_; R=int(math.hypot(X*1.1,D_*.8)); g=2+(R%4==0)-(R%4==1); 
                if abs(X)<.6: g+=1
                ch=VG[max(0,min(4,g))]
                if x in(0,w-1): ch='n' if (y_+j)%5 else 'o'
                if y_==0 and j==3: ch='o'
                if abs(X)<1.1 and D_%9 in(4,5): ch='s' if abs(X)<.6 else 'r'
                c.F.set(x,y_,ch)
                f=1+(abs(X)<.6)+(abs(X)>2.4 and abs(X)<3.6)-(D_<5); c.B.set(w-1-x,y_,'s' if abs(X)<.6 and D_%7==3 else FL[max(0,min(3,f+(D_>26)))])
        for q in 'RL': c.faces[q].rect(0,0,2,l,'n'); c.faces[q].rect(1,0,1,l,'m')
        c.T.rect(0,0,w,2,'o'); c.D.rect(0,0,w,2,'l')
m.bone('core',(0,-13,0),(0,0,0),'body'); c=m.cube('core',(-3,-6,-3),(6,12,6)); c.each(lambda X,Y,Z,k:'t' if (X in(2,3) or Z in(2,3)) and 2<Y<9 else 's' if 1<Y<10 else 'r' if (X+Y+Z)%3 else 'q')
for dy in (-7,6): bar(m,'core',(-4,dy,-4),(8,1,8))
if __name__=='__main__': m.build().sheet(80,-6,ground=(122,74,92))
