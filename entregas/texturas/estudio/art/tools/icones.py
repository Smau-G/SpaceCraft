"""icones.py: the 106 materials creatures drop. Each icon is a small stack of hand-placed shapes; the shader only turns a silhouette into
5-7 tones (light from top-left, dark rim like vanilla items). python3 icones.py -> textures/item, models/item, /tmp/ic.png"""
from mundo import *
import colorsys
H=rgb
def tones(c,sp=1.0):
    """7 tones round a colour: shadows drift to blue/violet and saturate, lights drift to warm yellow"""
    r,g,b=[v/255 for v in rgb(c)[:3]]; h,s,v=colorsys.rgb_to_hsv(r,g,b); o=[]
    for i,dv in enumerate((-.52,-.36,-.2,-.06,.08,.22,.38)):
        dv*=sp; V=max(.07,min(1,v+dv*(.55+.6*v if dv<0 else 1.15-.35*v))); over=max(0,v+dv-1)
        S=max(0,min(1,s*(1.22 if dv<0 else 1-.9*dv)+(.07 if dv<-.3 else 0)-over*.9)); d=(.67-h); d-=round(d); hh=(h+(d*.13 if dv<0 else 0)*min(1,-dv*2)+((.14-h) if abs(.14-h)<.3 and dv>0 else 0)*dv*.35)%1
        o.append('#%02X%02X%02X'%tuple(round(q*255) for q in colorsys.hsv_to_rgb(hh,S,V)))
    return o
SS=5
def poly(*p):
    def f(x,y):
        c=False; n=len(p)
        for i in range(n):
            (a,b),(d,e)=p[i],p[i-1]
            if (b>y)!=(e>y) and x<(d-a)*(y-b)/(e-b)+a: c=not c
        return c
    return f
def blob(cx,cy,rx,ry=None,rot=0):
    ry=ry or rx; a=math.radians(rot); co,si=math.cos(a),math.sin(a); return lambda x,y:(((x-cx)*co+(y-cy)*si)/rx)**2+((-(x-cx)*si+(y-cy)*co)/ry)**2<=1
def st(pts,w0=1.6,w1=None):
    """tapering stroke through a smooth curve"""
    w1=w0 if w1 is None else w1; q=[]; P=[pts[0]]+list(pts)+[pts[-1]]
    for i in range(1,len(P)-2):
        for k in range(12):
            t=k/12; q.append(tuple(.5*((2*P[i][j])+(-P[i-1][j]+P[i+1][j])*t+(2*P[i-1][j]-5*P[i][j]+4*P[i+1][j]-P[i+2][j])*t*t+(-P[i-1][j]+3*P[i][j]-3*P[i+1][j]+P[i+2][j])*t**3) for j in(0,1)))
    q.append(pts[-1]); n=len(q); return lambda x,y:any((x-a)**2+(y-b)**2<=((w0+(w1-w0)*i/n)/2)**2 for i,(a,b) in enumerate(q))
def U(*f): return lambda x,y:any(g(x,y) for g in f)
def D(a,*f): return lambda x,y:a(x,y) and not any(g(x,y) for g in f)
def m_(f): return {(x,y) for x in range(16) for y in range(16) if sum(f(x+(i+.5)/SS,y+(j+.5)/SS) for i in range(SS) for j in range(SS))>=SS*SS*.5}
class I:
    def __init__(s): s.im=Image.new('RGBA',(16,16))
    def add(s,c,f,mode='round',sd=1,rim=True,sp=1.0,lift=0,a=255):
        R=tones(c,sp); M=m_(f); r=random.Random(sd); n=N(sd,8,8)
        def dep(x,y):
            for k in range(1,6):
                if any((x+i,y+j) not in M for i in range(-k,k+1) for j in(-k,k)) or any((x+i,y+j) not in M for j in range(-k,k+1) for i in(-k,k)): return k
            return 6
        for x,y in M:
            gx=sum((x+i,y+j) in M for i in(1,2) for j in(-1,0,1))-sum((x-i,y+j) in M for i in(1,2) for j in(-1,0,1)); gy=sum((x+j,y+i) in M for i in(1,2) for j in(-1,0,1))-sum((x+j,y-i) in M for i in(1,2) for j in(-1,0,1))
            l=(gx*.55+gy*.8)/6; d=dep(x,y); edge=any(q not in M for q in((x+1,y),(x-1,y),(x,y+1),(x,y-1)))
            t=3.3+l*1.5+lift
            if mode=='fur': t+=(1.4 if (x*2+y+int(n(x,y)*3))%4==0 else -.9 if (x*2+y+int(n(x,y)*3))%4==2 else 0)
            elif mode=='rough': t+=(n(x,y)-.5)*3.2
            elif mode=='facet': t=3.2+[1.9,.4,-1.3,-.3,1.0][int((x*1.3+y*.8+sd*2)//3.1)%5]
            elif mode=='plate': t+=[1.1,.1,-1.1][(y+x//5)%3]
            elif mode=='glass': t+=(1.9 if (x+y+sd)%7 in(0,1) else -.3)
            elif mode=='cloth': t+=math.sin((x*.9-y*.35+sd)*1.35)*1.5
            elif mode=='leather': t+=(n(x,y)-.5)*1.4
            elif mode=='glow': t=6.4-(3-min(d,3))*1.5
            elif mode=='flat': t=3.3+lift
            if rim and edge: t=min(t,1.0 if l<.1 else 1.9) if mode!='glow' else 3
            c_=rgb(R[max(0,min(6,round(t)))]); s.im.putpixel((x,y),c_[:3]+(a,))
        s.M=M; return s
    def px(s,c,*p):
        for q in p: s.im.putpixel(q,rgb(c))
        return s
    def ln(s,c,*p,only=True):
        """detail line in one tone, only over what is already drawn"""
        for (a,b),(d,e) in zip(p,p[1:]):
            n=max(abs(d-a),abs(e-b),1)
            for i in range(n+1):
                x,y=round(a+(d-a)*i/n),round(b+(e-b)*i/n)
                if 0<=x<16 and 0<=y<16 and (not only or s.im.getpixel((x,y))[3]): s.im.putpixel((x,y),rgb(c))
        return s
    def dots(s,c,*p): return s.px(c,*[q for q in p if s.im.getpixel(q)[3]])
SPEC=json.load(open('/mnt/project-files/spacecraft/entregas/bichos/icones-que-faltam.json')); COL={i['id']:i['cor'] for i in SPEC}; IC={}
def ic(f): IC[f.__name__]=f; return f
t=lambda c,i:tones(c)[i]
def curl(a,b,c,w=2): return st([a,b,c],w,w*.5)
HIDE=poly((3,1),(6,3),(10,3),(13,1),(15,4),(12.6,6.5),(13,10),(15,13),(12,15),(9.5,12.6),(6.5,12.6),(4,15),(1,13),(3,10),(3.4,6.5),(1,4))
@ic
def living_gravel(c): return I().add(c,blob(5,10.5,4.2,3.4),'rough',3).add('#A09488',blob(10.6,10,3.8,3.3),'rough',5).add('#767080',blob(8,5.4,3.6,3.0),'rough',8).dots('#E8D070',(7,5),(10,5)).dots('#3A3430',(7,6),(10,6)).dots('#E8D070',(4,10),(12,9))
@ic
def gland_glow(c): return I().add('#8C5060',U(st([(8,1),(7,3),(8,5)],2.2,3),st([(12,2),(10,4),(9,6)],1.6)),'leather').add(c,blob(8,9.6,5,5),'glow').ln('#5C9C50',(4,8),(6,6),(8,6)).ln('#5C9C50',(11,12),(12,10)).px('#FFFFFF',(6,8),(7,8),(6,9))
@ic
def core_mote(c): return I().add(c,poly((8,0),(9.6,5.4),(15.5,8),(9.8,9.8),(8,16),(6.2,9.8),(.5,8),(6.4,5.4)),'glow').add('#FFF0B0',blob(8,8,2.4),'glow').px('#FFFFFF',(7,7),(8,7),(7,8)).px(t(c,4),(3,3),(12,12),(12,4),(3,12))
@ic
def bio_metal_scale(c): return I().add(c,poly((8,.6),(13,3),(14,8),(11.5,12.5),(8,15.4),(4.5,12.5),(2,8),(3,3)),'round').ln(t(c,1),(8,3),(8,13)).ln(t(c,6),(7,3),(7,10)).ln(t(c,1),(8,8),(12,5)).ln(t(c,1),(8,8),(4,5)).ln(t(c,2),(8,12),(11,9)).ln(t(c,2),(8,12),(5,9)).px('#6CB0B8',(11,7),(10,10),(5,7))
@ic
def ancient_ice(c): return I().add(c,poly((3,4),(9,1),(14,4),(13.6,11),(8,15),(2.4,12)),'facet',2).ln(t(c,6),(3,4),(8,6),(13,4)).ln(t(c,5),(8,6),(8,13)).dots('#4A3C34',(5,9),(6,9),(5,10),(10,10),(11,9)).dots('#E8FFFF',(4,6),(10,3))
@ic
def echo_scale(c): return I().add(c,poly((8,1),(14.6,6),(12.5,13),(8,15),(3.5,13),(1.4,6)),'round').ln(t(c,1),(4,6),(8,4),(12,6)).ln(t(c,6),(4,7),(8,5),(12,7)).ln(t(c,1),(4,9),(8,7),(12,9)).ln(t(c,5),(4,10),(8,8),(12,10)).ln(t(c,1),(6,12),(8,10),(10,12))
@ic
def never_ice_chip(c): return I().add(c,poly((10.5,.5),(13,5),(8.5,15.5),(5,11),(6.4,4)),'facet',1).add(c,poly((3.5,8),(5,10),(4,15),(1.6,13)),'facet',3).ln('#FFFFFF',(10,2),(8,6),(8,10)).px('#FFFFFF',(13,2),(14,3),(13,4),(12,3))
@ic
def hum_crystal(c): return I().add(c,poly((8,.6),(11,4),(10.6,11),(8,14),(5.4,11),(5,4)),'facet',4).add(c,poly((12.6,6),(14.4,8.5),(13.4,13.5),(11,14),(10.6,9.5)),'facet',2).add(c,poly((3.4,7),(5.4,10),(5,14),(2.6,13.5),(1.6,9.5)),'facet',3).ln('#F0FFFF',(7,3),(7,10)).px(t(c,5),(1,4),(2,3),(2,5),(14,3),(13,2),(13,4))
@ic
def brine_gland(c): return I().add('#A87C78',st([(10,1),(9,3),(7,5)],2.2,3.4),'leather').add(c,poly((7,4),(11,6),(13,10),(11,14),(6.5,15),(3,12.5),(3,8)),'round').ln(t(c,6),(5,8),(5,11)).px('#FFFFFF',(5,8),(6,7),(9,13),(11,11)).dots('#7CA8A0',(8,9),(9,10),(7,11))
@ic
def chitin_plate(c): return I().add(c,poly((2,4),(8,1),(14,4),(13.4,8),(14,12),(8,15),(2,12),(2.6,8)),'round').ln(t(c,0),(3,6),(8,4),(13,6)).ln(t(c,5),(3,7),(8,5),(13,7)).ln(t(c,0),(3,10),(8,8),(13,10)).ln(t(c,5),(3,11),(8,9),(13,11)).px(t(c,6),(7,2),(6,3))
@ic
def elastic_hide(c): return I().add(c,HIDE,'leather',4).ln(t(c,5),(5,5),(7,7),(9,7),(11,5)).ln(t(c,2),(5,10),(7,9),(9,9),(11,10)).px(t(c,6),(4,4),(5,4))
@ic
def pilgrim_light(c): return I().add('#5A4A44',U(st([(8,1),(8,3)],1.6),poly((5,3),(11,3),(12,5),(4,5)),poly((5,13),(11,13),(12,15),(4,15))),'round').add(c,blob(8,9,3.6,4),'glow').px('#FFF4D8',(7,8),(8,8),(7,9)).ln('#5A4A44',(4,5),(4,13),only=False).ln('#5A4A44',(12,5),(12,13),only=False)
@ic
def oar_beak(c): return I().add(c,poly((1,3),(6,1),(10,4),(15,12),(14,15),(10,14),(5,10),(2,8)),'round').ln(t(c,0),(2,6),(6,7),(13,14)).ln(t(c,5),(3,3),(6,3),(11,8)).px('#1C1014',(5,4),(6,4))
@ic
def red_tholin(c): return I().add(c,poly((4,3),(8,2),(9,5),(7,8),(2.6,8),(2,5)),'rough',2).add(c,poly((9,5),(13,4),(14.6,8),(12,11),(8,10)),'rough',5).add(c,poly((5,9),(9,10),(10,14),(5,15),(2,13)),'rough',7).px('#F0A080',(4,4),(10,6),(5,11)).px(t(c,2),(12,13),(13,14),(1,10))
@ic
def dust_wool(c): return I().add(c,U(blob(5,6,3.6),blob(10,5,3.8),blob(12,10,3),blob(4.4,11,3.2),blob(8.6,11.4,3.8)),'fur',3).ln(t(c,2),(6,6),(8,8),(11,7)).ln(t(c,2),(5,10),(8,10),(9,13))
@ic
def prowler_fang(c): return I().add(c,st([(11,2),(9,6),(5.6,10),(3,14.6)],5.4,.7),'round').add('#A05848',poly((8,.4),(14.6,2),(14,5.6),(8,4)),'leather').ln(t(c,6),(9,4),(7,8),(5,11))
@ic
def woven_fur(c): 
    s=I().add(c,poly((2,2),(14,2),(14,14),(2,14)),'flat')
    for y in range(3,13):
        for x in range(3,13): s.px(t(c,(5 if (x%4<2) else 3) if ((x//2+y//2)%2) else (2 if y%2 else 4)),(x,y))
    return s.ln(t(c,3),(3,15),(3,15),only=False).px(t(c,3),(5,14),(7,15),(9,14),(11,15),(13,14),(5,15),(9,15),(1,4),(1,8),(15,6),(15,11))
@ic
def kitling_fluff(c): return I().add(c,U(blob(8,9,5),blob(4,7,2),blob(12,7,2.2),blob(8,4.4,2.4),st([(12,12),(14,13),(15,11)],2,.8)),'fur',6).px(t(c,6),(6,6),(7,6),(6,7))
@ic
def hollow_visor(c): return I().add(c,poly((1.5,5),(5,2),(11,2),(14.5,5),(14,11),(10.5,13.6),(5.5,13.6),(2,11)),'round').add('#18202C',poly((3.6,6),(6,4.4),(10,4.4),(12.4,6),(12,9.6),(9.6,11.4),(6.4,11.4),(4,9.6)),'flat',rim=False).ln('#54708C',(5,8),(8,5)).ln('#8CB0C8',(5,6),(6,5)).ln(t(c,0),(9,2),(10,4)).ln('#3A4C60',(9,10),(11,8))
@ic
def pale_wick(c): return I().add('#807468',st([(8,15),(7,11),(9,8),(8,6)],2,1.6),'round').add(c,poly((8,.6),(11,5),(10,8.4),(8,9.4),(5.8,8.2),(5.4,5)),'glow').px('#FFFFFF',(8,5),(8,6),(7,6)).px(t(c,4),(3,3),(13,8),(4,11),(12,2))
def rawm(c,sd): return I().add(c,poly((4,3),(9,1),(13,4),(14.6,9),(11,14),(5,14.6),(1.6,10),(2,6)),'rough',sd).ln(t(c,6),(4,5),(6,4),(9,3)).ln(t(c,1),(9,3),(8,7),(12,9)).ln(t(c,1),(8,7),(4,9),(5,13)).ln(t(c,5),(9,8),(9,11)).px('#FFFFFF',(5,4),(10,9))
@ic
def raw_osmium(c): return rawm(c,3)
@ic
def steam_pouch(c): return I().add(c,poly((6,4),(10,4),(13.6,8),(13,13),(8,15.4),(3,13),(2.4,8)),'round').add('#A87850',poly((5,3),(11,3),(10.4,5),(5.6,5)),'round').add('#E8F4F8',U(blob(7,1.6,1.4),blob(10,1.2,1)),'round',rim=False,lift=1).ln(t(c,6),(4,8),(5,7)).ln(t(c,2),(8,6),(9,10),(8,14))
def feather(c,mid=6,b=((13.6,1),(8,6),(2,14.6)),w=5.6):
    s=I().add(c,st(list(b),w*.55,.8) if 0 else U(st([(13,2),(9.4,6),(5.6,10.4)],w,w*.6),st([(6,10),(2,14.6)],1.4)),'round'); s.ln(t(c,mid),(13,2),(9,6),(2,14)); 
    for a in((12,5),(10,8),(8,10)): s.ln(t(c,1),(a[0]-1,a[1]-1),a)
    for a in((9,3),(7,5),(5,8)): s.ln(t(c,2),(a[0]+1,a[1]+1),a)
    return s
@ic
def ribbon_feather(c): return I().add(c,st([(13,1.4),(9,3),(11,7),(6,8),(7,12),(2,14.6)],4,1),'round').ln('#7CA8C0',(12,2),(9,4),(10,7),(6,9),(6,12),(3,14)).px('#FFFFFF',(11,2),(9,6),(6,8))
@ic
def silica_pearl(c): return I().add('#8AA0B0',poly((1,9),(4,7),(12,7),(15,9),(12,14),(4,14)),'plate').add(c,blob(8,7.6,4.8),'round',lift=.6).px('#FFFFFF',(6,5),(7,5),(6,6)).dots('#B8D0F0',(10,9),(9,10)).dots('#F0D0D8',(5,9),(6,10))
@ic
def clear_membrane(c): return I().add(c,poly((2,3),(7,1),(13,2),(15,8),(12,14),(5,15),(1,10)),'glass',2,a=175).ln('#B0A8D8',(3,4),(7,7),(12,4)).ln('#B0A8D8',(7,7),(8,13)).ln('#B0A8D8',(7,7),(3,11)).ln('#D8C8F0',(8,10),(12,11)).px('#FFFFFF',(5,3),(4,4),(11,6))
def coil(c,sd=0,core='#6A4A34'):
    s=I().add(core,U(poly((4,1),(12,1),(12,3.4),(4,3.4)),poly((4,12.6),(12,12.6),(12,15),(4,15))),'round').add(c,poly((4.6,3),(11.4,3),(12.4,8),(11.4,13),(4.6,13),(3.6,8)),'round')
    for y in range(4,13): 
        for x in range(4,12):
            if (y+x//4+sd)%3==0: s.dots(t(c,1),(x,y))
            elif (y+x//4+sd)%3==1 and x<8: s.dots(t(c,6),(x,y))
    return s
@ic
def light_thread(c): return coil(c).ln('#FFFFFF',(12,9),(14,11),(13,14),only=False).px('#FFFFFF',(1,3),(14,5),(2,12))
@ic
def kintsugi_plate(c): return I().add(c,poly((3,2),(12,1),(15,7),(12,14.6),(4,14),(1,8)),'round').ln('#E8A828',(4,2),(7,6),(5,10),(6,14)).ln('#E8A828',(7,6),(11,7),(14,5)).ln('#FFE088',(7,6),(8,6)).ln('#E8A828',(11,7),(10,11),(12,13)).px('#FFE088',(5,3),(6,10),(10,9))
@ic
def golden_leaf(c): return I().add(c,poly((13.6,1.4),(14,6),(12,10.6),(7.6,13),(4,12),(3.4,8),(6,4)),'round').add('#A06820',st([(5,11),(2,14.6)],1.4),'flat').ln(t(c,1),(13,2),(4,12)).ln(t(c,2),(9,6),(8,4)).ln(t(c,2),(7,8),(5,7)).ln(t(c,2),(9,7),(12,7)).ln(t(c,2),(7,9),(9,11)).px('#FFF4C0',(11,3),(9,4),(6,6))
@ic
def blue_wick(c): return I().add('#54505C',st([(5,15),(7,12),(8,9)],2.6,1.8),'round').add('#54505C',st([(11,15),(10,12),(8,9)],2.2,1.6),'round').add(c,poly((9,.4),(12,5),(10.6,9.6),(8,10.6),(5,8.6),(5,5),(7,5.6)),'glow').px('#FFFFFF',(8,6),(8,7),(9,7)).px('#D0E8FF',(8,5),(9,6))
@ic
def polar_antler(c): return I().add(c,U(st([(7,15),(7,10),(4,6),(3,1)],3,1.2),st([(7,10),(11,7),(13,2)],2.4,1.1),st([(5,7),(1.6,6)],1.8,1),st([(11,7),(14.6,7)],1.8,1)),'round').px('#80F0C0',(3,1),(13,2),(1,6),(14,7)).ln(t(c,6),(6,13),(6,10),(4,7))
@ic
def natural_magnet(c): 
    s=I().add(c,D(U(blob(8,7.4,6.4,6.6),poly((1.6,7),(14.4,7),(14.4,14.6),(1.6,14.6))),blob(8,7.8,2.5,2.9),poly((5.5,8),(10.5,8),(10.5,16),(5.5,16))),'rough',4); 
    return s.ln('#E86AB8',(2,13),(4,13)).ln('#A03C80',(2,14),(4,14)).ln('#4FE0A0',(11,13),(13,13)).ln('#289868',(11,14),(13,14)).px('#C0C8E0',(1,11),(0,13),(15,11),(6,15),(9,15))
def pile(c,sd=1,sp=(),e=None):
    s=I().add(c,poly((8,4),(11,7),(13,10),(15.4,13.6),(12,15),(4,15),(.6,13.6),(3,10),(5,7)),'rough',sd); 
    for x,y in sp: s.px(e or t(c,6),(x,y))
    return s
@ic
def event_dust(c): return pile('#141014',2,((8,3),(5,6),(12,7),(3,9),(14,11)),c).dots(c,(7,6),(8,9),(5,10),(10,11),(7,13),(12,13),(3,13)).dots('#FFF0C0',(8,7),(10,10),(5,12))
@ic
def cloud_fur(c): return I().add(c,U(blob(4.4,9,3.4),blob(8,6.4,4),blob(12,9,3.2),blob(8,11,4)),'round',lift=.7).ln('#A8BCCC',(5,8),(7,9),(6,11)).ln('#A8BCCC',(9,6),(11,8),(10,11)).px('#FFFFFF',(6,4),(7,4),(3,7))
@ic
def echo_horn(c): return I().add(c,st([(13,13),(8,13),(4,9),(5,4),(9,2)],5.2,1),'round').ln(t(c,1),(11,11),(11,14)).ln(t(c,1),(8,11),(7,14)).ln(t(c,1),(6,9),(3,11)).ln(t(c,1),(6,7),(3,7)).px('#34404C',(13,12),(13,13),(12,13),(14,13))
@ic
def ammonia_ice(c): return I().add(c,poly((2,6),(5,2),(8,5),(12,1),(14.6,7),(13,13),(7,15),(2.6,12)),'facet',5).ln('#D89850',(5,4),(7,8),(6,12)).ln('#F8D098',(11,4),(10,8),(12,12)).px('#FFFFFF',(5,5),(12,3))
def drape(c,sd,mode='cloth',a=255): return I().add(c,poly((2,2),(8,3.2),(14,1.6),(13,7),(14.6,13),(11,12),(8.6,15),(6,12.4),(2,14.4),(3,8)),mode,sd,a=a)
@ic
def mantle_film(c): return drape(c,2,a=215).ln(t(c,6),(3,3),(8,4),(13,3)).px('#C8E0FF',(5,7),(10,6),(9,10))
@ic
def rain_glass(c): return I().add(c,poly((12,.6),(14,3),(5,12),(3.6,10.6)),'facet',2).add(c,poly((14,7),(15,9),(9,15),(8,13.4)),'facet',4).add(c,poly((5,2),(7,3),(2,8),(1,6.6)),'facet',1).ln('#FFFFFF',(12,2),(5,10)).px('#FFFFFF',(13,8),(5,3))
@ic
def flex_glass(c): return I().add(c,st([(3,13.4),(3,5),(8,3),(10,8),(13,8),(13.4,2)],3.6),'glass',3,a=225).ln('#FFFFFF',(2,11),(2,6),(5,2)).px('#FFFFFF',(12,3),(12,4))
@ic
def two_tone_pelt(c):
    s=I().add('#E4E0D8',HIDE,'fur',2)
    for x in range(16):
        for y in range(16):
            p=s.im.getpixel((x,y))
            if p[3] and x+(y%3)*.6>8: k=(p[0]+p[1]+p[2])/3/255; s.im.putpixel((x,y),rgb(t('#4A4650',max(0,min(6,int(k*6.4))))))
    return s
@ic
def right_angle_horn(c): return I().add(c,poly((2,1),(6,1),(6,10),(15,11.6),(15,13.4),(2,14.6)),'round').ln(t(c,1),(3,4),(5,4)).ln(t(c,1),(3,7),(5,7)).ln(t(c,1),(8,11),(8,13)).ln(t(c,1),(11,12),(11,13)).ln(t(c,6),(3,2),(3,11))
@ic
def dark_dust(c): return pile('#1E1812',5,((8,2),(4,7),(12,8)),'#4C4034').dots('#6C5C4C',(8,6),(6,9),(10,10),(4,12))
@ic
def ferry_scute(c): return I().add(c,poly((5,1),(11,1),(15,6),(14,11),(10,15),(6,15),(2,11),(1,6)),'round').ln(t(c,1),(5,4),(11,4),(12,8),(8,12),(4,8),(5,4)).ln(t(c,1),(5,4),(4,2)).ln(t(c,1),(11,4),(12,2)).ln(t(c,1),(12,8),(14,9)).ln(t(c,1),(4,8),(2,9)).ln(t(c,1),(8,12),(8,14)).ln(t(c,6),(6,5),(10,5)).ln(t(c,5),(5,7),(6,8))
@ic
def brimstone_quill(c): return I().add(c,st([(14,1.4),(9,6),(3,14)],1,3.4),'round').add('#8C3A1C',st([(4,12),(2.4,14.6)],3.6,2.6),'round').ln('#C87C20',(11,5),(12,6)).ln('#C87C20',(8,8),(9,9)).ln('#C87C20',(6,10),(7,11)).px('#FFFFE0',(13,2),(12,3))
@ic
def ionite(c): return I().add('#4C3C38',poly((3,10),(8,8),(14,10),(13,15),(3,15)),'rough',3).add(c,poly((7,.6),(10,4),(9,12),(6,12),(4.6,4)),'facet',2).add(c,poly((12,5),(14,8),(12,13),(9.6,12),(10.4,7)),'facet',4).add(c,poly((3,7),(5,9),(5,13),(2.4,12)),'facet',1).ln('#FFF8D0',(6,3),(7,9)).px('#B080FF',(12,2),(13,3),(2,4))
@ic
def facet_shell(c): return I().add(c,poly((8,1),(14,5),(14.6,11),(8,15),(1.4,11),(2,5)),'facet',3).ln(t(c,6),(8,1),(8,8),(2,11)).ln(t(c,6),(8,8),(14,11)).ln(t(c,1),(3,5),(8,8)).ln(t(c,1),(13,5),(8,8)).ln(t(c,1),(8,9),(8,14)).px('#FFFFFF',(8,8),(7,3))
@ic
def ceramic_limb(c): return I().add(c,U(st([(12.4,2),(8,6)],4,3),st([(7,8),(4,14)],3.4,1.2)),'round').add('#5C6470',blob(7.4,7,2.2),'round').ln('#6C90B8',(10,3),(12,5)).ln('#6C90B8',(5,10),(7,11)).px('#FFFFFF',(11,2),(6,8))
@ic
def pure_graphite(c): return I().add(c,poly((2,6),(9,2),(15,5),(8,9.4)),'flat',lift=1.6).add(c,poly((2,6),(8,9.4),(8,14.6),(2,11)),'plate',2,lift=-.4).add(c,poly((8,9.4),(15,5),(15,10),(8,14.6)),'plate',3,lift=-1.4).ln('#B8BCC8',(4,6),(9,3)).ln('#8C90A0',(7,7),(11,5))
@ic
def lift_bladder(c): return I().add(c,poly((8,.6),(13,3),(14,8),(10,12),(9,14),(7,14),(6,12),(2,8),(3,3)),'round').ln(t(c,1),(8,2),(8,12)).ln(t(c,2),(5,3),(5,9),(7,12)).ln(t(c,2),(11,3),(11,9),(9,12)).ln('#8C5C38',(7,14),(9,14)).ln('#8C5C38',(8,15),(9,15),only=False).px('#FFFFFF',(4,4),(4,5))
def wing(c,k=0): 
    s=I().add(c,poly((1,12),(3,6),(8,2),(15,1),(13.4,5),(14,8),(11,9),(11,12),(8,12),(6,15),(4.4,12.6)),'round'); return s.ln(t(c,1),(3,11),(6,6),(14,2)).ln(t(c,1),(6,7),(13,7)).ln(t(c,1),(5,9),(10,11)).ln(t(c,6),(3,8),(7,4),(12,2))
@ic
def gale_wing(c): return wing(c).px('#F8E0B0',(13,2),(12,7),(9,11))
@ic
def charged_down(c): return I().add(c,U(blob(8,8,4.6),st([(8,8),(4,2)],2.6,1),st([(8,8),(13,3)],2.6,1),st([(8,8),(2,11)],2.6,1),st([(8,8),(13,13)],2.6,1),st([(8,8),(7,15)],2.2,1)),'fur',2).ln('#60A0F0',(11,1),(13,3),(12,4),(15,6),only=False).ln('#60A0F0',(1,4),(3,6),(1,7),only=False)
@ic
def comet_veil(c): return I().add(c,poly((13,1),(15,3),(14,7),(9,10),(7,15),(5,12),(1,14.6),(3,10),(2,6),(7,5)),'cloth',5,a=220).add('#F0FFFC',blob(12.6,3.6,1.8),'glow',rim=False).px('#FFFFFF',(5,9),(7,7),(4,12))
@ic
def sleeper_wool(c): return I().add(c,U(blob(8,8.4,6,5),blob(4,5,2.2),blob(12,5,2.2)),'fur',5).ln(t(c,1),(5,8),(6,9),(7,8)).ln(t(c,1),(9,8),(10,9),(11,8)).px('#D8E4F0',(12,1),(13,1),(12,2),(14,3))
@ic
def comet_ice(c): return I().add(c,poly((9,2),(14,4),(14.6,9),(10,12),(5.6,10),(6,5)),'facet',2).add('#D8FFF4',U(st([(6,10),(3,12),(1,15)],2.4,.8),st([(6,7),(2,9)],1.8,.8),st([(9,12),(7,15)],1.8,.8)),'round',rim=False,lift=1).px('#FFFFFF',(9,4),(10,4),(12,6)).dots('#3C5058',(11,8),(8,8))
@ic
def mirror_scale(c): return I().add(c,poly((8,1),(14.4,5),(13,12),(8,15.2),(3,12),(1.6,5)),'glass',2).ln('#7890B0',(4,11),(12,4)).ln('#FFFFFF',(4,9),(10,4)).ln('#5C789C',(8,13),(12,9))
@ic
def focus_lens_shell(c): return I().add('#8C6428',blob(8,8,7),'round').add(c,blob(8,8,4.8),'round',rim=False,lift=.8).add('#FFF8DC',blob(8,8,2.2),'glow',rim=False).px('#FFFFFF',(6,5),(5,6)).ln('#C89030',(9,12),(11,10))
@ic
def carbon_dust(c): return pile('#2C2C32',7,((7,2),(11,6),(3,8)),'#54545C').dots('#8C8C98',(8,6),(6,9),(10,9),(8,12),(4,13),(12,12))
@ic
def frost_thread(c): return coil(c,1,'#7088A0').ln('#E8F8FF',(11,10),(14,12),(12,15),only=False).px('#FFFFFF',(2,5),(1,6),(3,6),(2,7),(14,3))
@ic
def fractured_quartz(c): return I().add('#D8D0E4',poly((7,.6),(10,3),(10,7),(4.4,8.6),(4,4)),'facet',3).add('#D8D0E4',poly((6,10.4),(12,8.4),(12.6,12),(9.4,15.4),(6.4,13.6)),'facet',1).ln('#B79AD8',(5,8),(9,7)).ln('#B79AD8',(7,10),(11,9)).px('#FFFFFF',(6,2),(6,3),(8,11)).px('#B79AD8',(12,6),(3,10),(13,7))
@ic
def jet_feather(c): return feather(c).ln('#C0E0FF',(13,1),(14,2)).px('#F0F8FF',(11,3),(10,4))
@ic
def bone_hook(c): return I().add(c,st([(12,2),(12,9),(8,13.4),(4,11),(4,7.4)],3,1),'round').add(c,U(blob(10.8,2.2,1.8),blob(13.4,2.6,1.8)),'round').ln(t(c,6),(11,4),(11,9))
@ic
def storm_scale(c): return I().add(c,poly((8,1),(14,4),(14,10),(8,15.4),(2,10),(2,4)),'round').ln('#F8E878',(9,3),(6,8),(9,8),(6,13)).ln('#FFFFE0',(8,5),(7,7)).ln(t(c,1),(4,5),(4,9)).ln(t(c,1),(12,5),(12,9))
@ic
def roller_plate(c): return I().add(c,poly((1,9),(3,4),(8,1.6),(13,4),(15,9),(12,11),(8,7.6),(4,11)),'round').ln(t(c,0),(5,3),(6,7)).ln(t(c,0),(11,3),(10,7)).ln(t(c,0),(3,6),(4,9)).ln(t(c,0),(13,6),(12,9)).ln(t(c,6),(4,5),(7,3),(8,3)).add(c,poly((4,12.4),(8,10.4),(12,12.4),(10,15),(6,15)),'round')
@ic
def starless_hide(c): return I().add('#1A1E30',HIDE,'leather',4).ln('#3C4460',(5,4),(7,5),(10,4)).ln('#0A0C16',(6,8),(9,9),(10,12)).px('#58648C',(4,3),(11,3))
@ic
def dark_ice(c): return I().add('#1A2640',poly((3,4),(8,1),(13,3),(14.4,10),(9,15),(3,12.4)),'facet',4).ln('#4A6498',(4,5),(8,6),(13,4)).ln('#4A6498',(8,6),(8,13)).px('#A8C8F0',(5,3),(6,3),(10,8))
@ic
def warm_leather(c): return I().add(c,HIDE,'leather',7).ln('#F08C40',(5,5),(8,8),(7,11)).ln('#F08C40',(8,8),(11,6)).px('#FFD890',(8,8),(6,6),(10,7))
@ic
def echo_glass(c): return I().add(c,poly((2,5),(6,1),(13,3),(15,9),(10,15),(4,13)),'glass',4).ln('#C8E0E8',(5,9),(6,6),(9,5)).ln('#C8E0E8',(6,11),(8,8),(11,7)).ln('#405868',(8,12),(10,10),(12,9))
@ic
def cream_fur(c): return I().add(c,HIDE,'fur',8).ln('#C89868',(8,3),(8,12)).px('#FFFFF0',(4,4),(5,5),(12,4))
@ic
def haze_wisp(c): return I().add(c,st([(3,14),(9,13),(12,9),(8,7),(5,8),(5,4),(10,2)],3.4,1.2),'round',rim=False,lift=.8,a=225).px('#FFFFFF',(8,12),(10,10),(5,6),(8,3)).px(t(c,5),(13,4),(2,8),(14,13))
@ic
def tholin(c): return I().add(c,U(blob(5.4,10,4.2,4),blob(10.6,11,4,3.6),blob(8.4,5.6,3.6,3.8)),'round').px('#FFD8A8',(7,4),(8,4),(7,5),(4,9),(10,10)).ln(t(c,1),(11,13),(13,11)).ln(t(c,1),(6,13),(8,12)).px(t(c,3),(13,4),(2,4))
@ic
def restless_thread(c): return I().add(c,st([(2,3),(8,2),(12,5),(6,8),(3,11),(9,14),(14,10),(11,8),(7,12)],1.9),'round').px('#FFFFFF',(8,2),(5,8),(12,11)).px(t(c,5),(14,2),(1,7),(15,13))
@ic
def static_dust(c): return pile(c,4,((8,2),(3,7),(13,8))).ln('#FFF870',(10,1),(8,4),(10,4),(8,7),only=False).px('#FFFFD0',(6,10),(11,12),(4,13))
@ic
def raw_gadolinium(c): return I().add(c,poly((2,7),(5,2),(10,3),(14,1.6),(14.6,8),(11,10),(12,14.6),(5,15),(3,11)),'rough',9).ln(t(c,6),(5,4),(9,5),(13,3)).ln(t(c,1),(9,5),(8,10),(11,13)).ln(t(c,1),(8,10),(4,11)).px('#FFFFFF',(6,4),(12,4),(7,12))
@ic
def parasol_leather(c): return I().add(c,poly((8,1),(13,3.4),(15.4,9),(12,8),(10.4,10),(8,8.4),(5.6,10),(4,8),(.6,9),(3,3.4)),'leather').ln(t(c,0),(8,2),(5,9)).ln(t(c,0),(8,2),(11,9)).ln(t(c,5),(8,2),(8,8)).ln(t(c,5),(4,4),(6,3)).add('#E0C8B0',st([(8,9),(8,13),(6,14.6)],1.5),'flat')
@ic
def flare_resin(c): return I().add(c,poly((8,.6),(11,5),(13.4,10),(11,14.6),(5,14.6),(2.6,10),(5,5)),'round').add('#FFB850',blob(8,11,2.6),'glow',rim=False).px('#FFE8C0',(6,6),(6,7),(5,8)).px('#FFF8D8',(8,10),(7,11))
@ic
def lurker_bark(c): return I().add(c,poly((4,1),(8,2),(11,.8),(12,6),(11,10),(13,15),(8,14),(4,15.4),(3,9)),'plate',3).ln(t(c,0),(7,2),(6,8),(8,13)).ln(t(c,5),(5,3),(5,8)).ln(t(c,5),(9,4),(9,9)).px('#E05068',(9,7),(10,7),(5,10))
@ic
def ring_ice(c): return I().add(c,D(blob(8,8,7,5,-24),blob(8,8,3.8,2,-24)),'facet',3).px('#FFFFFF',(3,8),(5,5),(10,3)).px('#8CC8E0',(8,13),(11,11),(4,12))
@ic
def skipper_spring(c):
    s=I(); 
    for i,y in enumerate((2.4,6,9.6,13.2)): s.add(c,D(blob(8,y,5.4,2.4),blob(8,y-.3,3.2,.8)),'round')
    return s.px('#FFFFFF',(4,2),(4,6),(4,9),(4,13))
@ic
def hex_petal(c): return I().add(c,poly((8,.8),(14.2,4.4),(14.2,11.6),(8,15.2),(1.8,11.6),(1.8,4.4)),'round').add('#FFF0B8',poly((8,4.6),(11,6.4),(11,9.8),(8,11.6),(5,9.8),(5,6.4)),'round',rim=False).ln(t(c,1),(8,1),(8,4)).ln(t(c,1),(2,5),(5,6)).ln(t(c,1),(13,5),(11,6)).ln(t(c,1),(2,11),(5,10)).ln(t(c,1),(13,11),(11,10)).ln(t(c,1),(8,12),(8,14))
@ic
def crest_fin(c): return I().add(c,poly((1,14),(2,8),(4,9),(5,4),(7.4,6),(9,1.4),(11,5),(14,2),(13.6,8),(15,14)),'round').ln(t(c,6),(4,13),(5,6)).ln(t(c,6),(7,13),(9,3)).ln(t(c,6),(10,13),(13,4)).ln(t(c,1),(5,13),(7,7)).ln(t(c,1),(9,13),(11,6)).ln('#E8A070',(1,14),(14,14))
@ic
def matte_hide(c): return I().add(c,poly((2,3),(6,1.6),(8,3),(10,1.6),(14,3),(13,8),(14,13),(10,14),(8,12.6),(6,14),(2,13),(3,8)),'leather',11).ln(t(c,1),(5,4),(6,8),(5,12)).ln(t(c,1),(11,4),(10,8),(11,12))
@ic
def glint_scale(c): return I().add('#D8E0E8',poly((8,3),(12.6,6),(12,12),(8,15),(4,12),(3.4,6)),'round',lift=.6).px('#FFFFFF',(12,1),(12,2),(12,3),(11,2),(13,2),(12,0),(10,2),(14,2),(12,4)).ln('#90A4B8',(8,5),(8,13)).ln('#FFFFFF',(6,6),(6,10))
@ic
def solar_plasma(c): return I().add('#6C7480',U(poly((5,.6),(11,.6),(11,3),(5,3)),poly((5,13),(11,13),(11,15.4),(5,15.4))),'round').add('#B8D8E0',poly((4,3),(12,3),(12,13),(4,13)),'flat',a=130).add(c,st([(8,3.6),(6,6),(10,9),(7,12.6)],3,2.2),'glow',rim=False).px('#FFFFFF',(7,5),(7,6),(9,8),(9,9),(8,11)).ln('#F0FCFF',(4,4),(4,11))
@ic
def resonant_copper(c): return rawm(c,12).ln('#C88A4A',(5,6),(7,5),(8,7),(6,9),(5,8)).ln('#E8B070',(10,10),(12,11),(11,13))
@ic
def felt_dust(c): return I().add(c,U(blob(8,11,6.6,3.6),blob(6,8,3.4),blob(10.4,8.4,3)),'fur',4).px(t(c,5),(3,4),(9,2),(12,4),(6,3))
@ic
def hush_silver(c): return I().add(c,poly((3,5),(8,1.4),(12,3),(14.6,8),(12,13),(7,14.6),(2,11)),'rough',17).ln('#3A3448',(3,8),(7,9),(12,6)).ln(t(c,6),(4,6),(8,3)).ln('#3A3448',(7,9),(8,13)).px('#5C5470',(5,11),(11,10),(10,4))
@ic
def haze_silk(c): return drape(c,4,a=235).ln('#FFE8B8',(3,3),(8,4),(13,2)).px('#FFE8B8',(6,9),(10,8))
@ic
def strider_pad(c): return I().add(c,poly((4,6),(8,4.6),(12,6),(13,11),(10,15),(6,15),(3,11)),'leather',3).add(c,blob(3.4,4,1.9,2.3),'round').add(c,blob(8,2.6,1.9,2.2),'round').add(c,blob(12.6,4,1.9,2.3),'round').ln(t(c,1),(5,9),(8,8),(11,9)).ln(t(c,1),(5,12),(8,11),(11,12))
def flask(c,g='#C8DCE4',cork='#8C6440'): return I().add(cork,poly((6,.6),(10,.6),(10,3),(6,3)),'round').add(g,U(poly((6.4,3),(9.6,3),(9.6,6),(6.4,6)),blob(8,10,5.4,5.4)),'round',a=200).add(c,D(blob(8,10.2,4.2,4.2),poly((0,0),(16,0),(16,8),(0,8))),'round',rim=False,lift=.5).px('#FFFFFF',(5,8),(5,9),(6,7)).px(t(c,6),(9,11),(10,9))
@ic
def leviathan_oil(c): return flask(c).ln('#7C4408',(6,12),(8,13),(10,12))
@ic
def wind_ribbon(c): return I().add(c,U(st([(1,5),(6,3),(10,6),(15,3)],2.8,1.6),st([(1,9.4),(6,8),(10,11),(14.6,8.6)],2.6,1.4),st([(4,14),(8,12.6),(12,14.6)],2,1)),'round').px('#FFFFFF',(3,4),(5,3),(4,8),(12,4))
@ic
def terrace_shell(c): return I().add(c,poly((1,14.6),(1,12),(15,12),(15,14.6)),'round').add(c,poly((2.6,12),(2.6,9),(13.4,9),(13.4,12)),'round').add(c,poly((4.4,9),(4.4,6),(11.6,6),(11.6,9)),'round').add(c,poly((6,6),(6.6,3),(9.6,3),(10,6)),'round').ln('#E8DCA8',(3,9),(7,9)).ln('#E8DCA8',(2,12),(8,12)).ln('#E8DCA8',(5,6),(7,6))
@ic
def heron_quill(c): return I().add(c,st([(14,1),(10,3),(6.4,7.4),(5,10)],3.2,2.4),'round').add('#F0E4D8',st([(6,9),(2,14.8)],1.5,1),'flat').ln('#F8B8C0',(13,2),(9,5),(6,9)).px('#20141C',(2,14),(1,15),(2,15))
@ic
def otter_oil(c): return flask(c,'#DCE4D8','#5C7C54').px('#FFFFFF',(9,13))
@ic
def stilt_leg(c): return I().add(c,U(st([(11,1),(12.4,6),(7,9)],2.2,1.8),st([(7,9),(6,15)],1.8,1.4),st([(6,14.4),(2.4,14.8)],1.4,1),st([(6,14.4),(10,15)],1.4,1)),'round').add(t(c,2),blob(7,9,1.7),'round').px('#FFE0D0',(11,2),(12,4))
@ic
def snare_silk(c): 
    s=I()
    for a in(0,45,90,135): x,y=7*math.cos(math.radians(a)),7*math.sin(math.radians(a)); s.ln(t(c,4),(round(7.5-x),round(7.5-y)),(round(7.5+x),round(7.5+y)),only=False)
    for r in(3,6):
        p=[(round(7.5+r*math.cos(k*math.pi/4)),round(7.5+r*math.sin(k*math.pi/4))) for k in range(9)]; s.ln(t(c,3 if r==6 else 5),*p,only=False)
    return s.px('#FFFFFF',(7,7),(8,7),(7,8),(8,8),(3,4),(11,3)).px(t(c,1),(9,9),(13,12),(4,12))
@ic
def net_shell(c): 
    s=I().add(c,poly((8,1),(13.6,4),(15,9),(12,14),(4,14),(1,9),(2.4,4)),'round')
    for x,y in((5,4),(9,4),(3,7),(7,7),(11,7),(5,10),(9,10)): s.px('#00000000' if 0 else t(c,0),(x,y),(x+1,y),(x,y+1),(x+1,y+1)).px(t(c,6),(x,y+2))
    return s
@ic
def soot_silk(c): return drape(c,7).ln('#7C7478',(3,3),(8,4),(13,3)).px('#A8A0A4',(5,8),(11,6))
@ic
def nitrogen_ice(c): return I().add(c,poly((2,5),(8,2),(14,5),(14,11),(8,14.6),(2,11)),'facet',6).ln('#FFFFFF',(2,5),(8,8),(13,5)).ln(t(c,1),(8,8),(8,14)).px('#FFFFFF',(3,1),(12,1),(5,2)).dots('#C890A0',(5,9),(10,10),(11,8))
@ic
def gulper_bladder(c): return I().add(c,poly((2,3),(6,5),(12,4),(15,9),(12,14),(5,14.6),(1,10),(3,7)),'round').ln(t(c,1),(6,6),(5,10),(7,13)).ln(t(c,1),(10,5),(10,9),(11,12)).ln(t(c,1),(1,3),(3,5),only=False).px('#FFF0F4',(8,6),(8,7),(12,6))
@ic
def plume_tail(c): return I().add(c,U(st([(2,14),(6,10),(5,4),(9,1)],3,2),st([(3,14),(8,9),(10,5),(14,3)],3,2),st([(3,14),(9,12),(14,10)],3,1.6)),'fur',3).px('#FFF0C8',(9,1),(8,2),(14,3),(13,4),(14,10)).add('#8C4428',st([(1.4,15),(4,12.6)],2),'flat')
@ic
def salt_hide(c): return I().add(c,HIDE,'leather',9).px('#FFFFFF',(4,3),(5,4),(6,5),(9,7),(10,7),(9,8),(11,11),(5,11),(6,10),(12,4),(7,8)).px('#C09C88',(6,6),(10,8),(6,11))
@ic
def shadow_cloth(c): return drape(c,9).ln('#6C589C',(3,3),(8,4),(13,3)).px('#9C84D0',(4,6),(10,10),(12,6))
@ic
def twin_salt(c): return I().add('#F0944C',poly((2,5),(6,3),(9,5),(9,11),(5,13),(2,11)),'facet',2).add('#C83A5A',poly((8,6),(11,3.4),(14.4,6),(14.4,12),(11,14.6),(8,12)),'facet',4).ln('#FFE0C0',(2,5),(5,7),(8,5)).ln('#F8A0B4',(8,6),(11,8),(14,6))
@ic
def chime_thread(c): 
    s=coil(c,2,'#A87C40'); return s.ln(t(c,5),(12,5),(14,7),(14,10),only=False).add('#E8C050',poly((13,9.6),(15,9.6),(15.8,13),(12.2,13)),'round').px('#6C4818',(14,14))
@ic
def pressed_diamond(c): return I().add(c,poly((.6,8),(4.4,3.4),(11.6,3.4),(15.4,8),(11.6,13),(4.4,13)),'facet',3).ln('#FFFFFF',(1,7),(5,7),(8,4)).ln(t(c,1),(5,9),(11,9),(14,8)).ln(t(c,1),(5,9),(7,12)).ln(t(c,1),(11,9),(9,12)).px('#FFFFFF',(6,6),(12,3),(3,12))
@ic
def lamprey_tooth(c): return I().add('#A86878',D(blob(8,8,7),blob(8,8,3.6)),'leather',3).add(c,U(poly((8,1.4),(9.6,5.8),(6.4,5.8)),poly((14.6,8),(10.2,9.6),(10.2,6.4)),poly((8,14.6),(6.4,10.2),(9.6,10.2)),poly((1.4,8),(5.8,6.4),(5.8,9.6))),'round',lift=2.2,rim=False).px('#FFFFFF',(8,5),(5,8),(10,8),(8,10))
@ic
def hard_wax(c): return I().add(c,poly((3,4),(13,3),(14.4,8),(13,14),(3,14.6),(1.6,9)),'round').ln(t(c,6),(4,5),(11,4)).ln(t(c,1),(4,11),(7,9),(10,10),(12,8)).ln('#FFF8D8',(5,7),(6,7)).add(t(c,4),st([(11,3),(11,6)],2,1.6),'round',rim=False).px('#A07C38',(6,12),(7,12))
@ic
def alien_meat(c='#B85C7C'): return I().add('#B85C7C',poly((3,3),(9,1.4),(14,5),(14.4,10),(10,14),(4,13),(1.6,8)),'leather',3).add('#F0E0D0',blob(6,6.4,2.2,1.8,20),'round').ln('#F0B0C0',(9,4),(12,7),(12,10)).ln('#F0B0C0',(5,11),(9,12)).px('#7CE0B0',(10,8),(8,10)).px('#5C2840',(6,6))
if __name__=='__main__':
    miss=[i for i in COL if i not in IC]; print('faltam',miss); d=ROOT+'textures/item/'; ids=[k for k in IC if k in COL or not os.path.exists(d+k+'.png')]; old=[k for k in COL if os.path.exists(d+k+'.png') and '--tudo' not in sys.argv]; print(len(ids))
    S=Image.new('RGBA',(18*15,18*((len(ids)+14)//15)),(139,139,139,255))
    for i,k in enumerate(ids):
        im=IC[k](COL.get(k,'#B85C7C')).im; im.save(d+k+'.png'); json.dump({'parent':'minecraft:item/generated','textures':{'layer0':'spacecraft:item/'+k}},open(ROOT+f'models/item/{k}.json','w')); S.alpha_composite(im,(i%15*18+1,i//15*18+1))
    S.resize((S.width*7,S.height*7),0).save('/tmp/ic.png'); json.dump(ids,open('/tmp/icids.json','w'))
