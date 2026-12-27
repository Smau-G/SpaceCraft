"""Fichas de voo: escreve ships/ID.json. Medidas em blocos; massa, empuxo e giro relativos ao Pardal = 1; vel. em u/s (cruise) e blocos/s (low_speed)."""
import json,os
O=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../out/assets/spacecraft/ships/'); R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../out/resources/spacecraft/ships/'); os.makedirs(R,exist_ok=True)
#          larg  alt pivo tripulacao  porao massa empuxo cruise baixa giro  camera  casco tanque gasto combustivel
SPAN=dict(swallow=12.5,hawk=24.6,macaw=30.4,harpy=47.7,carcara=13.5,beija_flor=13,uirapuru=26)
L=dict(swallow=12,hawk=19,macaw=31,harpy=45,carcara=15,beija_flor=9,uirapuru=22)
S=dict(
 swallow   =dict(width=4.5,height=4.2,pivot=2.0,seats=2,cargo=36, weight=2.0,thrust=2.4,cruise=60, low_speed=54,turn=.95,camera=17,hull=120,tank=12,burn=1.0,fuel='rocket_fuel'),
 hawk      =dict(width=6.5,height=6.0,pivot=3.6,seats=4,cargo=81, weight=5.0,thrust=5.5,cruise=160,low_speed=48,turn=.7, camera=27,hull=260,tank=16,burn=1.0,fuel='deuterium_fuel',perks=['radiation']),
 macaw     =dict(width=9.0,height=9.0,pivot=5.0,seats=6,cargo=162,weight=14.,thrust=10.,cruise=600,low_speed=36,turn=.36,camera=42,hull=480,tank=32,burn=1.0,fuel='deuterium_fuel',perks=['garden']),
 harpy     =dict(width=12.,height=11.,pivot=6.6,seats=8,cargo=324,weight=26.,thrust=22.,cruise=800,low_speed=42,turn=.27,camera=62,hull=900,tank=32,burn=1.0,fuel='antimatter_fuel',perks=['jump','garden'],shield=120),
 carcara   =dict(width=4.5,height=4.6,pivot=2.3,seats=1,cargo=9,  weight=1.3,thrust=4.6,cruise=90, low_speed=110,turn=1.9,camera=21,hull=150,tank=8,burn=1.5,fuel='rocket_fuel',kind='aircraft',ceiling=900,perks=[]),
 beija_flor=dict(width=3.0,height=4.4,pivot=2.6,seats=1,cargo=9,  weight=.5, thrust=.9, cruise=4,  low_speed=30, turn=1.6,camera=13, hull=50, tank=3,burn=.4, fuel='rocket_fuel',kind='aircraft',ceiling=260,perks=['hover']),
 uirapuru  =dict(width=6.0,height=6.0,pivot=3.4,seats=3,cargo=54, weight=4.0,thrust=5.0,cruise=700,low_speed=56,turn=1.0,camera=31,hull=420,tank=24,burn=1.0,fuel='antimatter_fuel',perks=[]))
# fatores multiplicam a ficha; add soma; perks dao habilidades
P=dict(uirapuru=dict(
 bow=dict(lance=dict(x=dict(cruise=1.08),perks=['radar']),ram=dict(x=dict(weight=1.1,front=.25,turn=.95),perks=['ram']),drill=dict(x=dict(weight=1.08,front=.6),perks=['drill']),cannon=dict(x=dict(weight=1.05,burn=1.05),perks=['guns'])),
 wings=dict(feather=dict(x=dict(turn=1.25)),delta=dict(x=dict(low_speed=1.4,cruise=1.1,turn=.85)),cargo=dict(x=dict(cargo=3,weight=1.3,turn=.75,low_speed=.85)),sail=dict(x=dict(burn=.6,low_speed=.75,hull=.88),perks=['solar'])),
 engines=dict(twin=dict(x={}),trio=dict(x=dict(thrust=1.6,burn=1.4,low_speed=1.1)),nuclear=dict(x=dict(burn=.55,thrust=.85,weight=1.2),perks=['nuclear']),ring=dict(x=dict(cruise=1.7,thrust=.9,burn=1.15),perks=['jump'])),
 tail=dict(fan=dict(x=dict(turn=1.1)),fork=dict(x=dict(low_speed=1.12)),streamer=dict(x=dict(burn=.93,weight=.95))),
 spine=dict(crest=dict(x=dict(weight=.95),perks=['crest']),garden=dict(x=dict(air=3),perks=['garden']),shield=dict(x=dict(burn=1.08),add=dict(shield=220)),turret=dict(x=dict(weight=1.08),perks=['turret'])),
 belly=dict(none=dict(x={}),booster=dict(x=dict(thrust=1.5,weight=1.1),perks=['booster']))))
for n,d in S.items():
    m=json.load(open(O+n+'.mesh.json'))['meta']; pv=d['pivot']; h=m['head']
    b=lambda p:[round(p[0]/16,3),round(p[1]/16-pv,3),round(p[2]/16,3),round(p[3]/16,3)]
    o=dict(kind='ship'); o.update(d); o['fluid']=o.pop('fuel'); o['fuel']=o.pop('tank')*1000; o['mass']=1; o['length']=L[n]; o['span']=SPAN[n]; o['draft']=round(d['height']*.2,2); o['sound']='ship.sparrow'; o['eye']=[round(h[0]/16,3),round(h[1]/16-pv,3),round(h[2]/16,3)]
    m.get('board') and o.__setitem__('board',m['board'])   # fogo: desenhado pela malha, por isso a ficha nao tem nozzles
    if n in P: o['parts']=P[n]
    if not o.get('perks'): o.pop('perks',None)
    json.dump(o,open(R+n+'.json','w'),indent=1,ensure_ascii=False)
print(len(S),'fichas')
