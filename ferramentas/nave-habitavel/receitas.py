import json,os,sys
sys.path.insert(0,'/home/user/hab/arte')
from comum import *
P=R+'data/spacecraft/recipe/ship/'; os.makedirs(P,exist_ok=True)
S=lambda n: n if ':' in n else 'spacecraft:'+n
I=lambda n: {'tag':n[1:]} if n[0]=='#' else {'item':S(n)}
def w(n,o): json.dump(o,open(P+n+'.json','w'),indent=1)
def out(i,n=1): return {'id':S(i),'count':n}
def shaped(n,pat,key,r,c=1,mech=False):
    o={'type':'create:mechanical_crafting' if mech else 'minecraft:crafting_shaped','category':'misc','pattern':pat,'key':{k:I(v) for k,v in key.items()},'result':out(r,c)}
    if mech: o|={'accept_mirrored':True,'show_notification':True}
    w(n,o)
def less(n,ing,r,c): w(n,{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[I(i) for i in ing],'result':out(r,c)})
def cut(n,a,r,c): w(n,{'type':'minecraft:stonecutting','ingredient':I(a),'result':out(r,c)})
T='incomplete_ship_armor'
dep=lambda i:{'type':'create:deploying','ingredients':[I(T),I(i)],'results':[{'id':S(T)}]}
press={'type':'create:pressing','ingredients':[I(T)],'results':[{'id':S(T)}]}
# blindagem: chapa que recebe aco, aluminio e prensa, duas voltas na esteira
w('ship_armor',{'type':'create:sequenced_assembly','ingredient':I('hull_plating'),'transitional_item':{'id':S(T)},'loops':2,'results':[{'id':S('ship_armor'),'count':8}],
  'sequence':[dep('steel_plate'),dep('aluminum_plate'),press]})
less('ship_armor_white',['ship_armor']*8+['minecraft:white_dye'],'ship_armor_white',8)
for a in ('ship_armor','ship_armor_white'):
    cut(a+'_slope_cutting',a,a+'_slope',1); cut(a+'_slab_cutting',a,a+'_slab',2)
    shaped(a+'_slope',['A  ','AA ','AAA'],{'A':a},a+'_slope',4); shaped(a+'_slab',['AAA'],{'A':a},a+'_slab',6)
less('ship_hazard',['ship_armor']*4+['minecraft:yellow_dye','minecraft:black_dye'],'ship_hazard',4)
shaped('ship_ribs',['APA','PAP','APA'],{'A':'ship_armor','P':'create:fluid_pipe'},'ship_ribs',8)
shaped('ship_lights',['AAA','LWL','AAA'],{'A':'ship_armor','L':'led_lamp','W':'copper_wire'},'ship_lights',6)
shaped('ship_ramp',['APA','AGA','APA'],{'A':'ship_armor','P':'create:mechanical_piston','G':'create:gearbox'},'ship_ramp',4)
shaped('ship_engine',[' SSS ','SVCVS','SPBPS','SVCVS',' NNN '],{'S':'steel_plate','V':'pressure_valve','C':'combustion_chamber','P':'pump','B':'create:brass_casing','N':'rocket_nozzle'},'ship_engine',2,True)
shaped('ship_solar_wing',['SSSSS','SSSSS','AKMKA','SSSSS','SSSSS'],{'S':'solar_cell','A':'aluminum_plate','K':'create:encased_chain_drive','M':'electric_motor'},'ship_solar_wing',1,True)
shaped('ship_life_support',[' SGS ','SOFOS','PTBTP','SOFOS',' SSS '],{'S':'steel_plate','G':'create:display_board','O':'oxygen_canister','F':'oxygen_filter','P':'pump','T':'create:fluid_tank','B':'create:precision_mechanism'},'ship_life_support',1,True)
shaped('ship_helm',['GGGGG','NMFMN','ABRBA',' ABA ',' AAA '],{'G':'minecraft:glass_pane','N':'create:nixie_tube','M':'create:precision_mechanism','F':'flight_computer','A':'aluminum_plate','B':'create:brass_casing','R':'gyroscope'},'ship_helm',1,True)
# peca pela metade: chapa com a segunda camada ainda aberta
m=Im(16,16,(0,0,0,0)); plate(m,DARK,1,2,14,12,3,'r'); m.r(5,4,6,7,DARK[0]); m.r(6,5,4,5,WHITE[2]); m.r(6,5,4,1,WHITE[4]); m.r(3,6,2,3,OR[1]); m.p(3,6,OR[2]); m.r(11,6,1,3,YE[1])
m.i.save(A+'textures/item/incomplete_ship_armor.png')
json.dump({'parent':'item/generated','textures':{'layer0':'spacecraft:item/incomplete_ship_armor'}},open(A+'models/item/incomplete_ship_armor.json','w'))
for l,t in (('pt_br','Blindagem Incompleta'),('en_us','Incomplete Ship Armor')):
    p=A+f'lang/{l}.json'; s=open(p).read()
    if 'incomplete_ship_armor' not in s: s=s.rstrip()[:-1].rstrip()+',\n "item.spacecraft.incomplete_ship_armor": '+json.dumps(t,ensure_ascii=False)+'\n}\n'; json.loads(s); open(p,'w').write(s)
