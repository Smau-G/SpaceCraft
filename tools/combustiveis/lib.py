from kit import *
S=Skin
FT='fluid_tank_connected'; FTT='fluid_tank_top_connected'
CTT={'LRTB':(0,0),'LR-B':(1,0),'LRT-':(2,0),'LR--':(3,0),'-RTB':(0,1),'-R-B':(1,1),'-RT-':(2,1),'-R--':(3,1),'L-TB':(0,2),'L--B':(1,2),'L-T-':(2,2),'L---':(3,2),'--TB':(0,3),'---B':(1,3),'--T-':(2,3),'----':(3,3)}
def ct(name,i,j,ni,nj):
    """revestimento conectado (folha 8x8 do Create): escolhe canto, borda ou meio"""
    k=''.join(c if v else '-' for c,v in zip('LRTB',(i==0,i==ni-1,j==0,j==nj-1))); x,y=CTT[k]
    return S(name,16*x,16*y)
def casing(m,a,b,name,skip=()): m.tiled(a,b,lambda f,i,j,ni,nj:ct(name+'_connected',i,j,ni,nj),skip=skip)
def pipe(m,axis,c,lo,hi,w=8):
    """cano do Create, 8x8; c = centro dos outros dois eixos na ordem xyz"""
    k='xyz'.index(axis);o=[q for q in range(3) if q!=k];p=lo
    while p<hi-1e-6:
        n=min(16,hi-p);a=[0]*3;b=[0]*3;a[k]=p;b[k]=p+n
        for q,v in zip(o,c): a[q]=v-w/2;b[q]=v+w/2
        s=S('pipes',0,0); h=S('pipes',0,0,90)
        if axis=='y': m.box(a,b,{'side':s,'top':S('pipes',11*2-2,22-2) if False else S('copper_underside',4,4)})
        elif axis=='x': m.box(a,b,{'north':h,'south':h,'up':h,'down':h,'east':S('copper_underside',4,4),'west':S('copper_underside',4,4)})
        else: m.box(a,b,{'east':h,'west':h,'up':s,'down':s,'north':S('copper_underside',4,4),'south':S('copper_underside',4,4)})
        p+=n
def flange(m,axis,c,at,open_=True):
    """boca 10x10x2 do cano; at = inicio no eixo"""
    k='xyz'.index(axis);o=[q for q in range(3) if q!=k];a=[0]*3;b=[0]*3;a[k]=at;b[k]=at+2
    for q,v in zip(o,c): a[q]=v-5;b[q]=v+5
    hole=S('pipes',22,22);e=S('pipes',19,22);h=S('pipes',19,22,90)
    d={'x':dict(east=hole,west=hole,north=e,south=e,up=e,down=e),'y':dict(up=hole,down=hole,side=h),'z':dict(north=hole,south=hole,east=e,west=e,up=h,down=h)}[axis]
    m.box(a,b,d)
def elbow(m,c,w=9):
    a=[v-w/2 for v in c];b=[v+w/2 for v in c]; m.box(a,b,S('copper_underside',3,3))
def plate(m,a,b,t,skip=(),off=2,step=12):
    """chapa lisa: usa so o miolo da textura (sem a moldura do bloco)"""
    m.tiled(a,b,lambda f,i,j,ni,nj:S(t,off,off),skip=skip,step=step)
def brassring(m,x0,z0,x1,z1,y,h=2): plate(m,(x0,y,z0),(x1,y+h,z1),'brass_block')
def octring(m,c,w,y0,y1,skin,cap=None):
    """anel octogonal curto (altura ate 16), com tampa opcional em cima e embaixo"""
    x,z=c;t=w*.41421;T_=min(16,t)
    for ang in (0,45):
        r=('y',ang,(x,(y0+y1)/2,z)) if ang else None
        W=tex(skin.t).shape[1];U=W-2*skin.x if W==16 and skin.x else 16
        n=math.ceil(t/U-1e-3)
        for i in range(n):
            a=x-t/2+U*i;b=min(x+t/2,a+U);d=a-x+z;e=b-x+z
            m.box((a,y0,z-w/2),(b,y1,z+w/2),{'north':skin,'south':skin},rot=r)
            m.box((x-w/2,y0,d),(x+w/2,y1,e),{'east':skin,'west':skin},rot=r)
    if cap: octcap(m,c,y1,w,cap); octcap(m,c,y0,w,cap,True)
def shafthole(m,face,c,plane,t='gearbox'):
    """tampa 16x16 com furo de eixo do Create, colada na face"""
    x,y=c;e=.1
    a,b={'south':((x-8,y-8,plane),(x+8,y+8,plane+e)),'north':((x-8,y-8,plane-e),(x+8,y+8,plane)),'up':((x-8,plane,y-8),(x+8,plane+e,y+8))}[face]
    m.box(a,b,{face:S(t,0,0)})
def window(m,face,cx,y,plane,h=16,t='fluid_tank_window'):
    """visor de vidro 8 x h, 1 px para fora da parede"""
    w=S(t,8,0) if t=='fluid_tank_window' else S(t,0,0)
    fr=S(FT,34,20)
    d={'north':((cx-5,y-1,plane-1),(cx+5,y+h+1,plane)),'south':((cx-5,y-1,plane),(cx+5,y+h+1,plane+1)),
       'west':((plane-1,y-1,cx-5),(plane,y+h+1,cx+5)),'east':((plane,y-1,cx-5),(plane+1,y+h+1,cx+5))}[face]
    a,b=d
    ax=0 if face in('north','south') else 2
    # moldura: 4 ripas
    for lo,hi,ya,yb in ((0,1,0,h+2),(9,10,0,h+2),(1,9,0,1),(1,9,h+1,h+2)):
        p=list(a);q=list(b);p[ax]=a[ax]+lo;q[ax]=a[ax]+hi;p[1]=a[1]+ya;q[1]=a[1]+yb; m.box(p,q,S('brass_block',3,0) if yb-ya<=16 else S('flywheel',0,0) if False else S(FT,20,0))
    p=list(a);q=list(b);p[ax]+=1;q[ax]-=1;p[1]+=1;q[1]-=1;k=2-ax
    out=a[k] if face in('north','west') else b[k]; p[k]=q[k]=out+(0.05 if face in('north','west') else -0.05)
    m.box(p,q,{face:w})
def leg(m,x,z,y0,y1,w=8):
    y=y0
    while y<y1:
        h=min(16,y1-y); m.box((x,y,z),(x+w,y+h,z+w),S('girder_pole_side',4,16-h),top=S('girder_pole',8,0)); y+=h
def foot(m,x,z,w=10,h=2,y=0): m.box((x,y,z),(x+w,y+h,z+w),S('industrial_iron_block',3,0),top=S('industrial_iron_block',3,3))
def oct16(m,c,y0,y1,fn,cap=None,cap_y=None):
    """vaso de 8 lados com 16 px cada (39 de largura). fn(n,j)->Skin do trecho j a partir de cima"""
    w=38.63;t=16;x,z=c;H=y1-y0;n=math.ceil(H/16)
    for j in range(n):
        yb=y1-16*j;ya=max(y0,yb-16)
        for ang in (0,45):
            r=('y',ang,(x,(ya+yb)/2,z)) if ang else None; e=.01*(ang>0)
            m.box((x-8,ya,z-w/2),(x+8,yb,z+w/2),{'north':fn(0,j),'south':fn(1,j)},rot=r)
            m.box((x-w/2,ya,z-8),(x+w/2,yb,z+8),{'east':fn(2,j),'west':fn(3,j)},rot=r)
def octcap(m,c,y,w,skin,down=False,t=None):
    """tampa octogonal lisa de largura w (ate 48), feita de 4 tiras"""
    x,z=c;t=t or w*.41421
    f='down' if down else 'up'
    for i,ang in enumerate((0,45,-45,90)):
        a=(x-w/2,y,z-t/2);b=(x+w/2,y,z+t/2)
        if ang==90: a=(x-t/2,y,z-w/2);b=(x+t/2,y,z+w/2)
        e=i*.012*(-1 if down else 1)
        H,W=tex(skin.t).shape[:2];U=min(16,W-skin.x,W-2*skin.x if W==16 else 99);V=min(16,H-skin.y,H-2*skin.y if H==16 else 99);n=math.ceil((b[0]-a[0])/U-1e-6);k=math.ceil((b[2]-a[2])/V-1e-6)
        for p in range(n):
            for q in range(k):
                A=(a[0]+U*p,y-e,a[2]+V*q);B=(min(b[0],A[0]+U),y-e,min(b[2],A[2]+V))
                m.box(A,B,{f:skin},rot=('y',ang,(x,y,z)) if abs(ang)==45 else None)
def cog(m,c,y,axis='y'):
    """engrenagem pequena do Create, desenhada por referencia da textura"""
