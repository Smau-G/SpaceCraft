"""Exporta as maquinas, fluidos, receitas e textos para src/main/resources. Uso: python3 export.py <pasta resources>"""
import sys, itertools
from machines import *
OUT=sys.argv[1]
def w(p,d):
    p=f'{OUT}/{p}'; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(d,open(p,'w'),ensure_ascii=False,separators=(',',':') if '/models/' in p or 'blockstates' in p else None,indent=None if '/models/' in p or 'blockstates' in p else 1)
UNDER=[(1,0,1),(1,0,0),(0,0,1),(2,0,1),(1,0,2)]
AROUND=[(1,0,0),(0,0,1),(2,0,1),(1,0,2)]
# ctrl: celula do controlador; shaft: lado do eixo; in/out: [celula, face]; boxes: caixas de colisao em px; win: [face, cx, y, plano, h, tanque]; gauge: [face, plano, y, cx, tanque]
META={
 'pumpjack':dict(id='pumpjack',size=(3,4,5),empty=[],ctrl=(1,0,4),shaft='south',ins=[],outs=[((0,0,0),'west'),((2,0,0),'east')],
    boxes=[(6,0,16,42,8,48),(8,0,48,40,24,80),(16,0,0,32,24,16),(0,3,3,16,13,13),(32,3,3,48,13,13),(12,8,20,20,56,56),(28,8,20,36,56,56),(12,52,33,36,64,43),(4,8,55,8,46,69),(40,8,55,44,46,69)],win=[],gauge=[]),
 'distillation_tower':dict(fn=tower,size=(3,7,3),empty=UNDER,ctrl=(1,1,1),shaft=None,ins=[((1,1,0),'north')],outs=[((0,1,1),'west'),((2,1,1),'east'),((0,3,1),'west'),((1,3,2),'south')],
    boxes=[(0,0,0,10,14,10),(38,0,0,48,14,10),(0,0,38,10,14,48),(38,0,38,48,14,48),(0,14,0,48,20,48),(7,20,7,41,90,41),(1,54,1,47,56,7),(13,90,13,35,109,35),(38,20,38,48,100,48)],
    win=[('north',24,62,8,16,3),('south',24,30,40,16,1),('south',24,62,40,16,4),('west',24,34,8,16,1),('east',24,34,40,16,2),('east',24,62,40,16,3)],gauge=[('east',40,74,24,0),('west',8,74,24,0)]),
 'chemical_reactor':dict(fn=reactor,size=(3,4,3),empty=UNDER,ctrl=(1,3,1),shaft='up',ins=[((0,1,1),'west'),((2,1,1),'east')],outs=[((1,1,0),'north'),((1,1,2),'south')],
    boxes=[(0,0,0,10,14,10),(38,0,0,48,14,10),(0,0,38,10,14,48),(38,0,38,48,14,48),(0,14,0,48,20,48),(5,20,5,43,52,43),(7,52,7,41,56,41),(16,56,16,32,64,32),(37,20,37,46,64,46),(2,20,37,11,64,46)],
    win=[('north',24,31,24-19.3,16,0)],gauge=[('west',4.7,40,24,2),('east',43.3,40,24,3)]),
 'cryogenic_plant':dict(fn=cryo,size=(3,3,3),empty=[],ctrl=(1,0,2),shaft='south',ins=[((0,1,1),'west')],outs=[((2,1,1),'east'),((1,0,0),'north')],
    boxes=[(0,0,0,48,16,48),(26,16,26,46,48,46),(30,16,2,46,32,18),(2,16,26,24,46,46),(3,15,2,29,35,22),(9,35,8,17,48,40)],win=[],gauge=[('north',36,39,26,1)][:0]),
 'cryogenic_sphere':dict(fn=sphere,size=(3,4,3),empty=AROUND,ctrl=(1,0,1),shaft=None,ins=[((1,0,1),d) for d in('north','south','east','west')],outs=[],
    boxes=[(1,0,1,11,30,11),(37,0,1,47,30,11),(1,0,37,11,30,47),(37,0,37,47,30,47),(16,0,16,32,18,32),(10,18,10,38,24,38),(3,24,3,45,56,45),(0,32,0,48,48,48),(10,56,10,38,64,38)],win=[],gauge=[('north',0,40,24,0)]),
 'fuel_tower':dict(fn=fuel_tower,size=(3,7,3),empty=[],ctrl=(1,0,2),shaft='south',ins=[((0,0,1),'west'),((2,0,1),'east')],outs=[((1,0,0),'north')],
    boxes=[(0,0,0,48,16,48),(13,16,1,35,50,23),(13,16,25,35,112,47),(12,110,24,36,114,48)],win=[('north',24,24,2,16,2)],gauge=[('east',34,34,12,2),('west',14,34,12,2)]),
 'combustion_engine':dict(fn=engine,size=(3,3,3),empty=[],ctrl=(1,0,2),shaft='south',ins=[((0,0,1),'west'),((2,0,1),'east')],outs=[],
    boxes=[(0,0,0,48,4,48),(8,4,1,40,18,47),(1,14,2,47,34,46),(0,14,36,6,46,42),(42,14,36,48,46,42)],win=[],gauge=[]),
}
META['pumpjack']['fn']=pumpjack
FACE={'north':0,'east':90,'south':180,'west':270}
def fit(m,k,c):
    """encolhe o modelo inteiro para o item"""
    o=[]
    for e in m.e:
        g=lambda p:[(p[i]-c[i])*k+8 for i in range(3)]
        o.append(dict(a=g(e['a']),b=g(e['b']),f=e['f'],rot=(e['rot'][0],e['rot'][1],g(e['rot'][2])) if e['rot'] else None))
    return o
geo={}
for id,M in META.items():
    m=M['fn'](); X,Y,Z=M['size']; cells=[c for c in itertools.product(range(X),range(Y),range(Z)) if c not in M['empty']]
    cells.sort(key=lambda c:(c[1],c[2],c[0])); idx={c:i for i,c in enumerate(cells)}
    sp=split(m,None,cells); mp=[]
    for c in cells:
        if c in sp:
            n=f'{id}/part_{idx[c]}'; w(f'assets/spacecraft/models/block/{n}.json',js(sp[c],[v*16 for v in c]))
            for f,y in FACE.items(): mp.append({'when':{'facing':f,'part':str(idx[c])},'apply':{'model':'spacecraft:block/'+n,**({'y':y} if y else {})}})
    w(f'assets/spacecraft/blockstates/{id}.json',{'multipart':mp})
    for n,p in m.parts.items():
        els=[dict(a=[(e['a'][i]-p.pivot[i])/4 for i in range(3)],b=[(e['b'][i]-p.pivot[i])/4 for i in range(3)],f=e['f'],rot=None) for e in p.e]
        w(f'assets/spacecraft/models/block/{id}/{n}.json',js(els,(0,0,0)))
    al=Model(); al.e=list(m.e)
    for n,p in m.parts.items():
        if n=='valve': continue
        al.e+=p.e
    lo=[min(e['a'][i] for e in al.e) for i in range(3)];hi=[max(e['b'][i] for e in al.e) for i in range(3)]
    k=16/max(hi[1]-lo[1],(hi[0]-lo[0])*1.15,(hi[2]-lo[2])*1.15); c=[(lo[i]+hi[i])/2 for i in range(3)]
    D=lambda r,t,s:{'rotation':r,'translation':t,'scale':[s]*3}
    w(f'assets/spacecraft/models/item/{id}.json',js(fit(al,k,c),(0,0,0),{'gui_light':'side','display':{'gui':D([30,225,0],[0,0,0],.8),'ground':D([0,0,0],[0,3,0],.4),'fixed':D([0,180,0],[0,0,0],.8),'thirdperson_righthand':D([75,45,0],[0,2.5,0],.5),'firstperson_righthand':D([0,45,0],[0,1,0],.35),'firstperson_lefthand':D([0,225,0],[0,1,0],.35)}}))
    geo[id]=dict(size=M['size'],cells=cells,controller=idx[M['ctrl']],shaft=M['shaft'] or '',inputs=[dict(part=idx[c],face=f) for c,f in M['ins']],outputs=[dict(part=idx[c],face=f) for c,f in M['outs']],
        boxes=M['boxes'],windows=[dict(face=a,x=b,y=c,plane=d,height=e,tank=f) for a,b,c,d,e,f in M['win']],gauges=[dict(face=a,plane=b,y=c,x=d,tank=e) for a,b,c,d,e in M['gauge']],parts={n:p.pivot for n,p in m.parts.items()})
    w(f'data/spacecraft/loot_table/blocks/{id}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'spacecraft:'+id}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    print(id,len(cells),'partes',sum(len(v) for v in sp.values()),'elementos')
p=f'{OUT}/spacecraft/fuel_machines.json'; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(geo,open(p,'w'),separators=(',',':'))
import data; data.run(w,OUT,list(META),geo)
