"""plantas.py: plants of the Earth cousins. Every sprite is drawn stroke by stroke at 1:1; crosses, flat mats and small box models."""
from mundo3 import *
class Sp:
    def __init__(s,w=16,h=16): s.im=Image.new('RGBA',(w,h)); s.w,s.h=w,h
    def p(s,x,y,c):
        x,y=int(round(x)),int(round(y))
        if 0<=x<s.w and 0<=y<s.h: s.im.putpixel((x,y),rgb(c))
        return s
    def path(s,pts,R,th=1,tip=None):
        """tapering stroke through points, foot dark to tip light; left side lit, right side shaded"""
        L=[]
        for (a,b),(c,d) in zip(pts,pts[1:]):
            n=max(abs(c-a),abs(d-b),1); L+=[(a+(c-a)*i/n,b+(d-b)*i/n) for i in range(int(n))]
        L.append(pts[-1]); L2=[]
        for x,y in L:
            q=(round(x),round(y))
            if not L2 or L2[-1]!=q: L2.append(q)
        for i,(x,y) in enumerate(L2):
            t=i/max(1,len(L2)-1); v=(len(R)-1)*(.25+.6*t); s.p(x,y,pk(R,v))
            if th>1 and t<(.8 if th==2 else .9): s.p(x+1,y,pk(R,v-1.4))
            if th>2 and t<.6: s.p(x-1,y,pk(R,v+1))
        if tip: s.p(*L2[-1],tip)
        return s
    def art(s,x,y,txt,R):
        for j,l in enumerate(txt.strip('\n').split('\n')):
            for i,c in enumerate(l):
                if c in R: s.p(x+i,y+j,R[c])
        return s
r4=lambda *c:dict(zip('abcdefgh',c))
P={}
def plant(kind,**k):
    def d(f): P[f.__name__]=(kind,f,k); return f
    return d
G2=ramp('#33401C','#5A6C2C','#86984A','#B4C074',n=7)
@plant('box')
def k452_cushion_bush():
    a=foliage(11,ramp('#33421A','#56682A','#7A8E42','#A2B464',n=7),['.cd\nbcc\nab.','cd.\nbcb\n.a.'],60); im=new(lambda x,y:'#3A481E'); im.alpha_composite(a)
    return [put(im,3,['.d.\ndcd\n.d.','d.\ncd'],{'d':'#F4D248','c':'#C88A20'},4)]
@plant('cross',stages=4)
def k452_heavy_wheat():
    o=[]; Y=dict(a='#7A5A1E',b='#A8802C',c='#D0A844',d='#F0D47C')
    for st in range(4):
        s=Sp(); n=3
        for i in range(n):
            x=[3,8,13][i]; h=[3,5,6,6][st]+(i%2)*2; R=G2 if st<3 else ramp('#6A5A20','#9A8434','#C8B058',n=7); s.path([(x,15),(x-1,15-h/2),(x+(1 if i%2 else -1),15-h)],R,2); s.path([(x,15),(x+3,13),(x+4,14)],R)
            if st==2: s.art(x-1,8-(i%2)*2,'.cd\nbcc\nbbc\n.ab',dict(a='#4E5C22',b='#6E7E30',c='#94A448',d='#BCC870'))
            if st==3: s.art(x-2,7-(i%2)*3,'.d.c\ndccb\ncdcb\nbccb\ncbba\n.ba.',Y)
        o.append(s.im)
    return o
@plant('flat')
def k452_creeper_lily():
    s=Sp(); 
    for pts in([(1,3),(4,5),(7,8),(12,10),(15,13)],[(7,8),(5,12),(2,14)],[(8,8),(11,4),(14,2)]): s.path(pts,G2)
    for x,y in((2,6),(11,12),(4,10),(13,6),(9,1)): s.art(x,y,'.cd\nbcc\nab.',r4(*G2[1:6:1]))
    B=dict(a='#1E3C86',b='#3260BC',c='#5C90E4',d='#A4CCF8',y='#F8E07C',o='#D09A30')
    s.art(5,5,'..cd..\n.bcdc.\ncbyocd\ndcoycc\n.bccb.\n.a..a.',B); s.art(11,8,'.cd.\ncyoc\nbocb\n.a.a',B); s.art(1,11,'.c.\ncyd\nb.b',B); return [s.im]
@plant('cross')
def k452_prop_fern():
    s=Sp()
    def frond(pts,R):
        s.path(pts,R,1)
        L=[]
        for (a,b),(c,d) in zip(pts,pts[1:]):
            n=int(max(abs(c-a),abs(d-b),1)); L+=[(a+(c-a)*i/n,b+(d-b)*i/n) for i in range(n)]
        for i,(x,y) in enumerate(L[2:]):
            if i%2==0: 
                for k in range(1,3 if i<len(L)-5 else 2): s.p(x-k*.6,y+k,pk(R,4-k)); s.p(x+k*.6,y-k+0,pk(R,5-k*.6))
    frond([(8,15),(7,9),(4,5),(1,7),(0,14)],G2); frond([(8,15),(9,8),(12,4),(14,6),(15,14)],G2); frond([(8,15),(8,9),(9,4),(7,1)],G2); return [s.im]
@plant('cross',end=True)
def k442_honey_vine():
    R=ramp('#3E2414','#6A4224','#94643A','#BC8E58',n=7); H=dict(a='#B8640E',b='#E89420',c='#FCC64C',d='#FFF2B8'); o=[]
    for e in(0,1):
        s=Sp(); B=15 if not e else 9
        s.path([(7,0),(9,4),(6,8)]+([(9,12),(7,15)] if not e else [(8,11)]),R,3); s.path([(9,0),(6,4),(9,8)]+([(6,12),(9,15)] if not e else [(8,10)]),R,2)
        for x,y in((3,3),(11,6))+(((3,10),) if not e else ()): s.art(x,y,'.d.\ndcb\ncbb\n.a.',H)
        for x,y in((11,1),(2,7))+(((11,12),) if not e else ()): s.art(x,y,'.cde\nbcd.\nab..',r4(*G2[1:6]))
        if e: s.art(6,11,'.dc.\ndcbb\ncbba\n.ba.',H)
        o.append(s.im)
    return o
@plant('cross',light=9)
def k442_lamp_fungus():
    s=Sp(); C=dict(a='#4A1E1C',b='#7A3426',c='#A85434',d='#D88850',e='#F4B87C',y='#FFE8A0',o='#F8B040',z='#D07020',w='#E8D4B0',v='#B89A74',u='#86684C')
    s.art(6,8,'wvu\nwvu\nwvu\n.wvu\n.wvu\nwvvu\nwvuuu',{k:C[k] for k in'wvu'}); s.art(2,1,'...eddc....\n..eddcccb..\n.eddccccbb.\n.edcdcccbb.\neddcccccbba\nedccccbcbba\ndyoyyoyozoa\n.z.oyyo.z..',C); s.art(11,10,'.dc.\ndccb\nyoza\n.wu.\n.wu.\n.wu.',C); return [s.im]
@plant('cross')
def k442_bucket_flower():
    s=Sp(); C=dict(a='#5A1430',b='#8E2444',c='#C2445C',d='#E87C80',e='#FCC0B0',w='#58A8C8',x='#A8E0EC',v='#2E6E98')
    s.path([(8,15),(7,13)],G2,3); s.path([(6,15),(2,13),(0,14)],G2,2); s.path([(9,15),(13,12),(15,13)],G2,2)
    s.art(2,3,'d..........d\needddcccccbb\n.vwxxwwwwvb.\n.dvwwwwwvca.\n.edddccccbb.\n.eddcccccba.\n..edcccbbb..\n..dccccbba..\n..dcccbbba..\n...cccbba...\n....bbaa....',C); return [s.im]
@plant('cross',end=True)
def k442_red_cane():
    R=ramp('#3C0E1C','#6A1E30','#9A3A48','#CC7470',n=7); o=[]
    for e in(0,1):
        s=Sp(); t=0 if not e else 3
        for x,y0 in((3,t+1 if e else 0),(8,t-2 if e else 0),(12,t+3 if e else 0)):
            for y in range(max(0,y0),16): v=3+(1.4 if (y+x)%6==0 else -1.8 if (y+x)%6==5 else 0); s.p(x,y,pk(R,v+1.2)); s.p(x+1,y,pk(R,v-1))
        for a,b,d in((5,5,1),(10,10,1),(2,9,-1)) if not e else((5,9,1),(13,12,1),(2,11,-1)): s.path([(a,b),(a+d*2,b-2),(a+d*3,b-1)],G2)
        if e: 
            for x,y in((2,0),(7,0),(11,2)): s.art(x,y,'.d.\ndcb\ncba\ncba\n.b.',dict(a='#6E3420',b='#A05C34',c='#CC9054',d='#F0C488'))
        o.append(s.im)
    return o
@plant('cross',light=4)
def k186_ember_berry():
    s=Sp(); R=ramp('#120D18','#2A2036','#4C3C5E','#7C6890',n=7)
    for pts in([(8,15),(7,10),(4,6)],[(8,15),(9,9),(12,5)],[(7,12),(3,11),(1,9)],[(9,12),(13,11),(15,9)],[(8,10),(8,5)]): s.path(pts,R,2 if pts[0]==(8,15) else 1)
    for x,y in((2,4),(6,3),(11,3),(0,8),(12,8),(5,8),(9,7),(3,12),(10,12)): s.art(x,y,'.cd\nbcc\nab.',r4(*R[1:6]))
    for x,y in((5,5),(10,5),(2,9),(12,10),(7,9),(8,2)): s.art(x,y,'ed\ndb',dict(b='#B8401C',d='#F88C38',e='#FFE09C'))
    return [s.im]
@plant('cross')
def k186_snow_root():
    s=Sp(); R=ramp('#120D18','#261E32','#43364F','#75628A',n=7)
    s.art(5,6,'....d.\n...cd.\n..ccd.\n..bce.\n.bbcc.\n.bcc..\nabcb..\nabb...\n.ab...\n.b....',r4(*R[1:6])); s.path([(6,15),(9,13),(10,14)],R); s.art(3,14,'.ff.fff.g\nfgfgfffgf',dict(f='#F2D8D6',g='#D8B0B4')); return [s.im]
@plant('flat')
def k186_spring_mat(): 
    a=tuft(77,12,ramp('#6A1420','#A02C30','#CC5444','#F09070',n=7),1.1,vol=2.0); im=Image.new('RGBA',(16,16)); f=N(5,4,4)
    for x in range(16):
        for y in range(16):
            if math.hypot(x-7.5,y-7.5)+(f(x,y)-.5)*6<8.3: im.putpixel((x,y),a.getpixel((x,y)))
    return [put_in(im,['d','dc'],{'d':'#FFD8A0','c':'#F8A868'},5)]
def put_in(im,pat,R,n):
    q=put(im,9,pat,R,n); 
    for x in range(16):
        for y in range(16):
            if im.getpixel((x,y))[3]==0: q.putpixel((x,y),(0,0,0,0))
    return q
G7=ramp('#4A5820','#74843A','#A0AE5A','#D4DC98',n=7)
@plant('cross')
def t700_spinner():
    s=Sp(); s.path([(8,15),(7,11),(8,6)],G7,2); s.path([(7,14),(3,12),(1,13)],G7); s.path([(8,13),(12,11),(14,12)],G7)
    C=dict(a='#8C3A20',b='#C8602C',c='#F0944C',d='#FFD09A',y='#FFF0B0',k='#6A4418'); s.art(3,0,'....dc....\n...dcb....\n...dcb..dd\n....cb.dcc\n.bbbykccb.\nbccckybbb.\ncc..bc....\n....ccb...\n....cba...\n....ba....',C); return [s.im]
@plant('cross')
def t700_whistle_reed():
    s=Sp(); R=ramp('#5C5A28','#8C8A44','#B8B46A','#E8E2AC',n=7)
    for x,t,l in((2,5,1),(5,1,1),(9,3,1),(12,0,1)):
        for y in range(t,16):
            sh=max(0,(8-y)//3); s.p(x+sh,y,pk(R,4.6-(y%5==4)*2)); s.p(x+1+sh,y,pk(R,2.4-(y%5==4)*1.4))
            if y%5==1 and y>t+1: s.p(x+sh,y,'#3A3818'); s.p(x+1+sh,y,'#26240E')
        s.p(x+max(0,(8-t)//3),t,'#3A3818')
    s.path([(6,14),(9,10),(13,11)],G7); s.path([(3,15),(5,12),(8,13)],G7); return [s.im]
@plant('cross',stages=4)
def t700_drag_wheat():
    o=[]; Y=dict(a='#8A6420',b='#BC9234',c='#E4C05C',d='#FBE8A8')
    for st in range(4):
        s=Sp(); L=[4,7,9,9][st]; R=G7 if st<3 else ramp('#7A6424','#B09440','#DCC070',n=7)
        for i,(x,y) in enumerate(((5,15),(0,15)) if st>1 else ((0,15),(3,15),(6,15))): 
            s.path([(x,y),(x+L*.4,y-1-st-i%2),(x+L,y-2-st-(i%2)*(3 if st>1 else 1))],R,2)
            if st==2: s.art(int(x+L-3),y-4-st-(i%2)*3,'bccd\nabcc',r4(*G7[2:6]))
            if st==3: s.art(int(x+L-4),y-4-st-(i%2)*3,'.cdcd.\nbcbccd\nabab..',Y)
        o.append(s.im)
    return o
@plant('cross',light=8)
def tee_light_fruit():
    s=Sp(); R=ramp('#2A181A','#4E3432','#7A5850',n=6); s.path([(7,0),(8,3),(7,6)],R); s.art(5,0,'cd.cb\n.b.a.',r4('#1A262A','#2C3E44','#45606A','#6E929A'))
    s.art(4,6,'..eed..\n.eeddc.\needdccb\neddccbb\nddcccbb\n.ccbba.\n..bba..',dict(a='#145048',b='#209080',c='#38C4A4',d='#7CF0CC',e='#E4FFF0')); return [s.im]
@plant('cross',stages=4,light=5)
def tee_peat_rice():
    o=[]; R=ramp('#0E0A10','#251C28','#463848','#6C5A6C',n=7)
    for st in range(4):
        s=Sp(); h=[4,8,11,12][st]
        for i,x in enumerate((3,7,11)):
            k=(-1,1,1)[i]; H=h-(i%2)*2; s.path([(x+1,15),(x,15-H*.6),(x+k*(1 if st<3 else 2),15-H)],R,2)
            if st>0: s.path([(x+1,14),(x+k*3,11),(x+k*4,12)],R)
            if st>1:
                X,Y=x+k*(1 if st<3 else 2),15-H
                for q in range(4+st): s.p(X+k*(q%2)+(k if q>3 else 0),Y+q,('#2C8C78' if st==2 else '#58DCB4') if q%2 else ('#1C5C50' if st==2 else '#D4FFE8'))
        o.append(s.im)
    return o
@plant('flat3',light=3)
def tee_ember_lily():
    im=Image.new('RGBA',(48,48)); f=N(4,6,6); R=ramp('#1C2A2C','#2C4444','#42645E','#6A9488',n=8); rr=random.Random(3)
    for y in range(48):
        for x in range(48):
            dx,dy=x-23.5,y-23.5; d=math.hypot(dx,dy); a=math.atan2(dy,dx); 
            if d>23.2+math.sin(a*9)*.8 or (abs(a-.6)<.13 and d>5): continue
            k=(a+math.pi)/(2*math.pi)*14; v=math.sin(k*2*math.pi)*.9; rib=abs((k%1)-.5)*d*.45
            t=3.2+v+(f(x/3,y/3)-.5)*3+(dx*-.02-dy*.03)
            if rib<.55 and d>3: t=6.4
            if d>21.4: t+=1.6 if dx+dy<0 else -1.8
            im.putpixel((x,y),rgb(pk(R,t)))
    F=dict(a='#8C2A18',b='#D05424',c='#F88C40',d='#FFC880',e='#FFF4D0'); s=Sp(48,48); s.im=im
    s.art(20,19,'...cc....\n.c.dc.cb.\n.cddccbb.\n..ddecb..\nccdeeccbb\nbccddcbba\n..cdcbb..\n.bccbbab.\n.b.cb.a..\n...ba....',F); return [s.im]
@plant('cross',end=True,light=0)
def k62_giant_kelp():
    R=ramp('#2A3814','#4E6424','#7A903C','#B0C268',n=7); o=[]; A=dict(a='#6A6A1C',b='#A0A030',c='#D0CC58',d='#F4F0A8')
    for e in(0,1):
        s=Sp(); s.path([(8,15),(7,11),(8,7),(7,3),(8,3 if e else 0)],R,2)
        for (x,y,d) in((8,13,1),(7,9,-1),(9,5,1))+(((7,2,-1),) if not e else ((8,3,-1),)):
            s.art(x+(0 if d>0 else -1),y-1,'dc\ncb' ,A); s.path([(x+d*2,y),(x+d*4,y-2),(x+d*6,y-1),(x+d*7,y+1)],R,1); s.path([(x+d*2,y+1),(x+d*4,y-1),(x+d*6,y)],R[:-1])
        o.append(s.im)
    return o
@plant('cross')
def k62_island_moss():
    s=Sp(); R=ramp('#34461E','#5C7440','#88A264','#BCD49C',n=7); r=random.Random(4)
    for i in range(15):
        x=r.uniform(1,14); h=r.randint(8,14); s.path([(x,15),(x+r.uniform(-1,1),15-h*.5),(x+r.uniform(-2.5,2.5),15-h)],R,2,'#E0F0C4' if i%3==0 else None)
        for k in range(3): y=15-h*(.3+.2*k); s.p(x-1,y,pk(R,4)); s.p(x+1,y-1,pk(R,2))
    return [s.im]
@plant('cross',light=3)
def k62_vent_coral():
    s=Sp(); R=ramp('#6E2410','#B04A1E','#E8823C','#FFC48C',n=7)
    for pts,t in(([(8,15),(7,10),(4,7),(3,2)],3),([(8,13),(10,9),(12,7),(13,3)],3),([(7,10),(8,6),(8,1)],2),([(4,8),(1,7),(1,4)],1),([(12,8),(15,7),(15,5)],1),([(5,7),(6,4)],1),([(11,8),(10,5)],1)): s.path(pts,R,t,'#FFF0D8')
    return [s.im]
def out_p():
    J=lambda p,d:json.dump(d,open(ROOT+p+'.json','w')); B='spacecraft:block/'; reg=[]
    for k,(kind,f,o) in P.items():
        v=f(); n=[k]+([k+'_end'] if o.get('end') else [f'{k}_stage{i}' for i in range(3)] if o.get('stages') else [])
        if o.get('stages'): v=[v[3]]+v[:3]
        for a,im in zip(n,v): save(im,'block/'+a)
        for a in n:
            if kind=='cross': m={'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':B+a}}
            elif kind=='flat3' or kind=='flat':
                q=dict(flat=(0,16),flat3=(-16,32))[kind]; m={'parent':'minecraft:block/block','ambientocclusion':False,'render_type':'minecraft:cutout','textures':{'t':B+a,'particle':B+a},'elements':[{'from':[q[0],.25,q[0]],'to':[q[1],.25,q[1]],'faces':{'up':{'uv':[0,0,16,16],'texture':'#t'},'down':{'uv':[0,16,16,0],'texture':'#t'}}}]}
            else:
                E=lambda a,b:{'from':list(a),'to':list(b),'faces':{**{s:{'uv':[a[0],16-b[1],b[0],16-a[1]],'texture':'#t'} for s in('north','south','east','west')},'up':{'uv':[a[0],a[2],b[0],b[2]],'texture':'#t'},'down':{'uv':[a[0],a[2],b[0],b[2]],'texture':'#t'}}}
                m={'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'t':B+a,'particle':B+a},'elements':[E((1,0,3),(15,5,13)),E((3,0,1),(13,5,15)),E((3,5,3),(13,8,13)),E((5,8,5),(11,9.5,11))]}
            J('models/block/'+a,m)
        if o.get('end'): J('blockstates/'+k,{'variants':{'':{'model':B+k}}}); J('blockstates/'+k+'_end',{'variants':{'':{'model':B+k+'_end'}}})
        elif not o.get('stages'): J('blockstates/'+k,{'variants':{'':{'model':B+k}}})
        else: J('blockstates/'+k,{'variants':{f'age={a}':{'model':B+(k if a==7 else f'{k}_stage{[0,0,1,1,2,2,2][a]}')} for a in range(8)}})
        if kind=='box': J('models/item/'+k,{'parent':B+k})
        else: J('models/item/'+k,{'parent':'minecraft:item/generated','textures':{'layer0':B+(k+'_end' if o.get('end') else k)}})
        reg.append((k,kind,o,n))
    ims=[Image.open(ROOT+f'textures/block/{a}.png').convert('RGBA') for q in reg for a in q[3]]; S=Image.new('RGBA',(12*18,18*((len(ims)+11)//12+1)),(120,150,110,255))
    for i,m in enumerate(ims): S.alpha_composite(m.resize((16,16),0),(i%12*18+1,i//12*18+1))
    S.resize((S.width*8,S.height*8),0).save('/tmp/pl.png'); return reg
if __name__=='__main__': print(len(out_p()))
