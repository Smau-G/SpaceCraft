"""Naves de combate: cascos facetados como os dos cacas e das naves de verdade. python3 tools/jatos.py [id...]"""
from naves import *
def facet(b,secs,mat='casco',step=(1,1,2),only=None):
    """casco em facetas. secs: (z, meia largura na quina, y de baixo, y da quina, y de cima, meia largura embaixo, meia largura em cima)"""
    X,Y,Z=b.grid(step); q=np.array(secs,float); z=Z.ravel(); w,y0,yc,y1,wb,wt=(np.interp(z,q[:,0],q[:,i])[None,None,:] for i in range(1,7))
    up=wt+(w-wt)*np.clip((y1-Y)/np.maximum(y1-yc,.01),0,1); dn=wb+(w-wb)*np.clip((Y-y0)/np.maximum(yc-y0,.01),0,1)
    m=(A(X)<=np.where(Y>=yc,up,dn))&(Y>=y0)&(Y<=y1)&(Z>=q[0,0])&(Z<=q[-1,0]); m=np.broadcast_to(m,b.g.shape); b.g[m]=ID[mat]; return m
def slab(s,name,pts,y,th,mat='casco',parent=None,piv=None,rot=(0,0,0),axis='y',tip=.35,edge=None,under=None,pad=2,step=1):
    """chapa de asa ou leme pelo contorno. pts: [(vao, z)...] poligono; axis y = asa deitada, x = leme em pe. A espessura cai da raiz para a ponta e nos bordos."""
    P=np.array(pts,float); u0,u1=P[:,0].min(),P[:,0].max(); z0,z1=P[:,1].min(),P[:,1].max(); t=int(math.ceil(th))+pad
    lo,hi=((int(u0)-1,y-t,int(z0)-1),(int(math.ceil(u1))+1,y+t,int(math.ceil(z1))+1)) if axis=='y' else ((y-t,int(u0)-1,int(z0)-1),(y+t,int(math.ceil(u1))+1,int(math.ceil(z1))+1))
    b=s.bone(name,lo,hi,parent,piv or((u0,y,(z0+z1)/2) if axis=='y' else (y,u0,(z0+z1)/2)),rot); X,Y,Z=b.grid(step); U,V=(X,Y) if axis=='y' else (Y,X); inside=np.zeros(np.broadcast(U,Z).shape,bool); d=np.full(inside.shape,1e9)
    for i in range(len(P)):
        (a0,b0),(a1,b1)=P[i],P[(i+1)%len(P)]
        if b0!=b1: c=((Z>=min(b0,b1))&(Z<max(b0,b1))); inside^=np.broadcast_to(c&(U<a0+(Z-b0)*(a1-a0)/(b1-b0)),inside.shape)
        L=math.hypot(a1-a0,b1-b0) or 1; k=np.clip(((U-a0)*(a1-a0)+(Z-b0)*(b1-b0))/L**2,0,1); dd=np.hypot(U-a0-k*(a1-a0),Z-b0-k*(b1-b0)); d=np.minimum(d,dd) if not (abs(a0-u0)<.5 and abs(a1-u0)<.5) else d
    h=np.maximum(1,np.minimum(th*(1-(1-tip)*np.clip((U-u0)/(u1-u0),0,1)),1+d*.35)); m=np.broadcast_to(inside&(A(V-y)<h),b.g.shape); b.g[m]=ID[mat]
    if under and axis=='y': b.where(lambda X,Y,Z:Y<y,under,only=mat)
    if edge: b.g[m&np.broadcast_to(d<edge[1],b.g.shape)]=ID[edge[0]]
    return b
def bubble(s,z0,z1,w,y0,y1,peak=.42,parent='body',name='canopy',open_=42,frame=(),mat='escuro',tint=None):
    """bolha de vidro de caca: sobe depressa na frente e cai longa para tras; casca de 1 px"""
    c=s.bone(name,(-w-2,y0-2,z0-2),(w+2,y1+3,z1+3),parent,(0,y0,z1)); X,Y,Z=c.grid((2,2,4)); t=np.clip((Z-z0)/(z1-z0),0,1); p=np.where(t<peak,np.sin(np.pi/2*np.clip(t/peak,0,1))**.7,np.cos(np.pi/2*np.clip((t-peak)/(1-peak),0,1))**.75); H=(y1-y0)*p; W=w*np.maximum(.25,np.minimum(1,p*1.25))
    e=lambda g:((A(X)/np.maximum(W-g,.1))**2.3+(np.maximum(Y-y0,0)/np.maximum(H-g,.1))**2.3<=1)&(Y>=y0)&(H>g); sh=c.g.shape
    c.g[np.broadcast_to(e(0)&~e(2.2),sh)]=ID['vidro']; base=(A(X)<=W+1)&(A(X)>W-2)&(Y>=y0-2)&(Y<y0+1)&(Z>z0)&(Z<z1); c.g[np.broadcast_to(base,sh)]=ID[mat]
    for z in frame: c.g[np.broadcast_to(e(-.6)&~e(1.5)&(Z>=z)&(Z<z+3),sh)]=ID[mat]
    add(s,name,'xRot','open',open_); return c
def petals(s,name,c,r,z0,L=22,parent=None,vec=7,glow='brasa',roll=0,yaw=0):
    """bocal de caca: petalas que fecham para tras e apontam com o manche"""
    x,y=c; b=s.bone(name,(int(x-r-3),int(y-r-3),z0-1),(int(x+r+3),int(y+r+3),z0+L+1),parent,(x,y,z0)); X,Y,Z=b.grid(1); rr=np.hypot(X-x,Y-y); ang=np.degrees(np.arctan2(Y-y,X-x))%24; t=(Z-z0)/L; o=r*(1-.22*np.clip(t,0,1)); sh=b.g.shape
    m=np.broadcast_to((rr<=o)&(rr>o-2)&(Z>=z0)&(Z<=z0+L),sh); b.g[m]=ID['metal']; b.g[m&np.broadcast_to((ang<5)&(t>.15),sh)]=ID['escuro']; b.g[m&np.broadcast_to((t<.14)|((t>.5)&(t<.56)),sh)]=ID['escuro']
    b.g[np.broadcast_to((rr<=o-2)&(Z>=z0)&(Z<z0+3),sh)]=ID['borracha']; b.g[np.broadcast_to((rr<=o-3)&(Z>=z0+2)&(Z<z0+4),sh)]=ID[glow]; b.g[np.broadcast_to((rr<=o*.35)&(Z>=z0+3)&(Z<z0+5),sh)]=ID['luz']
    add(s,name,'xRot','pitch',vec); 
    if roll: add(s,name,'xRot','roll',roll)
    if yaw: add(s,name,'yRot','yaw',yaw)
    return [x,y,z0+L*.55,r*.72,name]
def strut(s,n,x,z,h,r=6,w=3,twin=False,fold=-95,parent='body',door=True,side=0):
    """trem de aviao: amortecedor, tesoura, roda com cubo e porta"""
    g=s.bone('gear_'+n,(x-w-9,0,z-r-8),(x+w+9,h+4,z+r+10),parent,(x,h,z),flat=1); g.box(x-2,x+2,r+6,h+2,z-2,z+2,'branco'); g.box(x-1,x+1,r,r+7,z-1,z+1,'metal'); g.box(x-3,x+3,h-10,h-6,z-3,z+3,'metal')
    for i in range(8): y=int(r+4+i*(h-r-8)/8); g.box(x-1,x+1,y,y+3,z+3+i,z+5+i,'metal')
    for e in ((1,-1) if twin else (0,)):
        q=x+e*(w+1); g.cyl('x',(r,z),r,q-w,q+w,'borracha'); g.cyl('x',(r,z),r-2.6,q-w-(e<=0),q+w+(e>=0),'branco'); g.cyl('x',(r,z),1.6,q-w-1,q+w+1,'escuro')
    if n=='f': g.box(x-2,x+2,h-15,h-11,z-4,z-2,'luz')
    add(s,'gear_'+n,'zRot' if side else 'xRot','up',side or fold); add(s,'gear_'+n,'y','squash',3); add(s,'gear_'+n,'hide','up',.96)
    if door:
        for e in(1,-1):
            nm='door_%s%s'%(n,'r' if e>0 else 'l'); d=s.bone(nm,(min(x+e*5,x+e*7)-1,h-11,z-r-8),(max(x+e*5,x+e*7)+1,h+1,z+r+8),parent,(x+e*6,h,z),flat=1); d.box(min(x+e*5,x+e*6),max(x+e*5,x+e*6),h-10,h,z-r-6,z+r+6,'casco'); d.box(min(x+e*4,x+e*5),max(x+e*4,x+e*5),h-9,h-1,z-r-5,z+r+5,'branco') if False else None
            add(s,nm,'zRot','up',-e*88,de=.55,ate=1); add(s,nm,'hide','up',.99)
def mirror(s,names): wing_pair(s,[(n,p) for n,p in names],an(s))
DIG={'0':'### #.# #.# #.# ###','1':'.#. ##. .#. .#. ###','2':'### ..# ### #.. ###','3':'### ..# .## ..# ###','4':'#.# #.# ### ..# ..#','5':'### #.. ### ..# ###','6':'### #.. ### #.# ###','7':'### ..# ..# .#. .#.','8':'### #.# ### #.# ###','9':'### #.# ### ..# ###','-':'... ... ### ... ...'}
def num(t,k=1):
    """numero de cauda; k = pixels por ponto"""
    rows=['.'.join(DIG[c].split()[i] for c in t) for i in range(5)]; return '\n'.join(''.join(ch*k for ch in r) for r in rows for _ in range(k))
LOW={'#':(None,3)}
# ------------------------------------------------------------------ Florete: caca de superioridade
def florete():
    s=Ship('carcara',plates=((22,40),(10,18)),wear=.35); s.soft=True; s.meta['patterns']=True
    b=s.bone('body',(-46,16,-132),(46,66,104))
    facet(b,[(-126,1,36,37,38,.5,.5),(-112,5,33,37,41,2.5,2),(-92,10,30,37,46,6,4),(-70,14,27,37,50,9,6),(-46,17,25,37,52,12,7),(-20,20,24,38,53,15,8),(30,24,24,38,53,20,10),(74,26,26,38,50,20,12),(92,24,28,38,46,18,12)])
    # nariz de radar e ponta do sensor
    b.where(lambda X,Y,Z:Z<-104-(Y-37)*.4,'escuro',only='casco'); b.box(-1,1,36,38,-131,-125,'metal')
    # extensao da asa colada na quina do casco
    X,Y,Z=b.grid((1,1,1)); w=np.interp(Z,[-78,-40,-12,20],[12,19,31,34]); b.g[np.broadcast_to((A(X)<w)&(A(Y-38)<1.2)&(Z>-78)&(Z<90)&(b.g==0),b.g.shape)]=ID['casco']
    # tomadas de ar em cunha, separadas do casco por uma fenda
    for sx in(1,-1):
        XX=X*sx; t=np.clip((Z+36)/50,0,1); out=33-1.5*(Y<30); m=(XX>20)&(XX<out)&(Y>23+(1-t)*1)&(Y<38)&(Z>-34+(37-Y)*.9)&(Z<92); b.g[np.broadcast_to(m,b.g.shape)&(b.g==0)]=ID['casco']
        mouth=(XX>21)&(XX<out-1)&(Y>25)&(Y<37)&(Z<-34+(37-Y)*.9+16); b.g[np.broadcast_to(mouth&(XX>21),b.g.shape)]=0
        b.g[np.broadcast_to((XX>20)&(XX<out)&(Y>23)&(Y<38)&(Z>-34+(37-Y)*.9)&(Z<-31+(37-Y)*.9),b.g.shape)&(b.g>0)]=ID['escuro']; b.g[np.broadcast_to((XX>21)&(XX<out-1)&(Y>25)&(Y<37)&(Z>-34+(37-Y)*.9+14)&(Z<-34+(37-Y)*.9+16),b.g.shape)]=ID['borracha']
    # dorso: sai da cabine e afina ate os motores
    for z in range(-26,84,2): t=(z+26)/110; w=max(3,7-4*t); y=round(57-6*t); b.box(-round(w),round(w),50,y,z,z+2,'casco')
    b.box(-2,2,54,56,20,40,'escuro'); b.box(-1,1,56,57,-14,-10,'vermelha')
    # barriga em outro tom, com as portas do compartimento de misseis
    b.where(lambda X,Y,Z:(Y<30)&(Z>-104),'faixa',only='casco')
    for x in(0,): b.stamp('-y',-14,-20,'\n'.join('#'*28 if i in(0,57) else '#'+'.'*12+'##'+'.'*12+'#' for i in range(58)),LOW)
    # traseira: dois motores lado a lado com viga no meio
    b.box(-27,27,27,47,88,94,'escuro'); b.box(-4,4,32,44,92,100,'casco'); b.box(-2,2,36,40,100,103,'metal')
    # bicos de manobra para o espaco, faixas de formacao, avisos
    for z in(-100,): b.mbox(8,10,38,41,z,z+4,'borracha')
    for y in(40,): b.mbox(24,27,43,46,78,84,'borracha')
    for sg in('+x','-x'):
        b.stamp(sg,-90,41,'ooooooooooooooo\nooooooooooooooo',{'o':('luz',2)},depth=8); b.stamp(sg,-66,47,num('07',2),LOW,depth=8); b.stamp(sg,-28,34,'>..\n>>.\n>>>\n>>.\n>..'.replace('>','#'),{'#':('vermelha',4)},depth=20)
        b.stamp(sg,34,35,'##.##.##.##.##\n#.##.##.##.##.',{'#':('escuro',5),'.':('ouro',2)},depth=20)
    cockpit(b,-62,34,((0,0),),w=7,L=32); 
    bubble(s,-74,-12,9,48,65,frame=(-26,)); ladder(s,-16,-44,46,sg=-1)
    # asas em trapezio com ponta cortada, bordo de ataque movel e dois flapes
    w=slab(s,'wing_r',[(26,-22),(92,28),(98,36),(98,56),(90,60),(26,78)],38,3.4,rot=(0,0,-1.5),edge=('escuro',3),under='faixa',piv=(26,38,28)); w.box(96,99,36,40,30,64,'escuro'); w.box(96,99,37,39,27,30,'luz')
    w.stamp('+y',34,2,'\n'.join('.'*i+'##'+'.'*(50-i) for i in range(0,40)),{'#':(None,1)}); w.stamp('+y',74,36,num('07',2),LOW)
    f=slab(s,'flap_r',[(30,76),(60,68),(60,80),(30,88)],38,2,parent='wing_r',piv=(44,38,74),under='faixa'); a=slab(s,'ail_r',[(62,67),(88,60),(88,71),(62,79)],38,2,parent='wing_r',piv=(74,38,66),under='faixa')
    add(s,'flap_r','xRot','gear',24); add(s,'flap_r','xRot','pitch',-14); add(s,'ail_r','xRot','roll',26); add(s,'ail_r','xRot','gear',10)
    # misseis: ponta da asa e cabide do meio
    for i,(x,z) in enumerate(((66,34),(84,42))):
        y=29; q=s.bone('mis%d_r'%i,(x-7,22,z-36),(x+7,39,z+30),'wing_r',(x,y+2,z)); q.box(x-1,x+1,32,37,z-10,z+14,'casco'); q.box(x-2,x+2,31,33,z-14,z+16,'escuro'); q.cyl('z',(x,y),2.6,z-24,z+22,'branco'); q.cyl('z',(x,y),1.8,z-30,z-24,'escuro',r2=2.4); q.cyl('z',(x,y),2.7,z-16,z-14,'ouro'); q.cyl('z',(x,y),2.7,z+2,z+4,'faixa'); q.cyl('z',(x,y),1.6,z+22,z+24,'borracha')
        for zz,l in((z-10,5),(z+16,6)): 
            for k in range(6): r=min(l,2+k); q.box(x-r,x+r,y,y+1,zz+k,zz+k+1,'branco'); q.box(x,x+1,y-r,y+r,zz+k,zz+k+1,'branco')
    # lemes gemeos inclinados para fora
    t=slab(s,'tail_r',[(46,46),(86,72),(88,78),(88,92),(46,96)],24,2.6,axis='x',rot=(0,0,-27),edge=('escuro',2),piv=(24,46,72)); t.stamp('+x',68,78,num('07',2),LOW); t.box(23,25,88,89,80,90,'luz')
    r=slab(s,'rud_r',[(50,94),(82,90),(82,101),(50,107)],24,1.6,axis='x',parent='tail_r',piv=(24,50,94)); r.where(lambda X,Y,Z:True,'faixa',only='casco'); add(s,'rud_r','yRot','yaw',26)
    e=slab(s,'elev_r',[(28,82),(60,106),(62,112),(60,122),(28,116)],35,2.2,edge=('escuro',2),piv=(28,35,98),under='faixa'); add(s,'elev_r','xRot','pitch',-26); add(s,'elev_r','xRot','roll',16)
    j=petals(s,'noz_r',(14,37),12,92,22,roll=5,yaw=4); 
    mirror(s,[('wing',None),('flap','wing'),('ail','wing'),('mis0','wing'),('mis1','wing'),('tail',None),('rud','tail'),('elev',None),('noz',None)])
    strut(s,'f',0,-70,28,5,2,twin=False,fold=-100); strut(s,'r',24,26,26,7,3,side=88); strut(s,'l',-24,26,26,7,3,side=-88)
    s.meta['jets']=[j,[-j[0]]+j[1:4]+['noz_l']]; s.meta['head']=[0,55,-42]; return s
PLATE=dict(carcara=('body',-18,30,30))
ALL=dict(carcara=florete)
if __name__=='__main__':
    for n in (sys.argv[1:] or ALL): q=ALL[n](); plate(q,*PLATE[n]); q.build(1024)
