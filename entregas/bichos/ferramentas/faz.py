# fichas dos mundos -> creatures.json (bichos montados) + nomes
import json,glob,re,colorsys,random,os,sys
M='/home/user/mod3/src/main/resources/'
own=set("dust_hopper tube_stalker shade_wisp rust_strider canyon_ray dune_maw ember_crab cloud_whale pressure_golem crater_grazer glass_lark regolith_mole tide_mimic earthshine_moth vault_crawler ice_scarab dust_fox sail_crab cliff_goat frost_shrimp olympus_tusker lake_ghost opal_viper storm_crow ore_tick void_jelly rock_mimic lantern_shoal choir_ray under_ice_hunter sulfur_drake acid_petal galena_yak vent_crab ribbon_eel ice_skater tumble_crab hull_barnacle lode_whale".split())
mapa={l.split()[0]:l.split()[1:] for l in open('/home/user/gen/mapa.txt') if l.strip()}
KEY=dict(coal='2A282C',rose='E0A0A8',copper='B8683C',honey='E0A030',wine='7A2840',snow='F0F4F8',gold='E0B040',golden='E0B040',red='B03828',green='58904A',blue='4070B8',pink='F0A0B0',salt='F0F0EA',sulfur='F0D040',soot='28262A',ash='8A8488',ice='B8DCF0',frost='C0DCEC',rime='D0E4F0',hail='D8E8F4',moss='6A8A40',mud='7A5C40',lead='5A6070',silver='C0C6CC',mirror='C8D0D8',glass='A8D8E0',crystal='A0C0F0',amber='E09830',clay='B07850',brick='B0583C',peat='4A3828',spring='C09060',coin='C8A048',graphite='404048',diamond='C0F0F4',caramel='C88840',mint='80DCC0',melon='88B068',cobalt='3050B0',plume='E8E8F0',tar='3A2A24',tholin='B06030',iron='70747C',steel='808890',cinder='3A3030',ember='583028',resin='A05828',dune='D0A870',dust='C8A888',sand='D8B880',gem='70C0B8',yellow='E0C840',purple='7050A0',lamp='E8D8A0',candle='F0D8A0',spark='E8E090',cloud='EEF0F4',night='28304C',shade='3C3848',shadow='2C2838',white='F2F2EE',anvil='50545C',slate='586068',bone='DCD4BC',grave='6C6A64',beam='A8B0A8',fork='A0A4AC',living='6A5A70',aurora='58B8A0',compass='78889C',burr='808490',rift='5078A8',kelp='58803C',volcano='5C4844',keel='587088',whisker='8A8078',tide='58A0A0',slime='90B850',reef='E08070',seven='D06850',eclipse='38306C',arch='9A9060',wind='B0A890',nitrogen='D8E4F0',magma='402828',lava='4A2420',vitral='A050A8',prism='90B8F0',nickel='B8B4A4',impact='887868',prospector='A89058',chalk='ECEAE2',wall='8A8078',corona='A890B8',seam='9098B0',patch='A88870',deep='384868',sonic='6088C0',gust='6890C8',cold='88A8C8',spot='405080',hexagon='4858A0',spinning='D8D0C0',ring='D8E0E8',polished='D0D4D8',needle='A8ACB4',tessera='8A6048',soft='A87858',orange='E08038',olive='8A9048',bell='B88040',echo='A8A8C0',mute='808890',ear='B08888',tower='98A070',root='7A5C3C',bucket='58A070',sheet='D8E0C0',cart='A85830',shovel='7A4028',plate='8890A0',broad='68806C',press='C07050',mound='A05840',river='6890A0',ground='A08858',barrel='A07048',short='706860',roll='907858',range='808088',dish='D8D4D0',trunk='6C5848',erratic='7C7C80',moraine='706C68',crust='B0B4B8',prow='6A5038',kite='B87040',tumbler='B8A070',arrow='485870',lee='A8906C',staked='C08858',thread='D8C8A8',blown='B0B8C0',whistle='A07C50',log='5C5438',oar='50A0A8',bellows='B06050',under='2C3038',platform='A89070',ballast='606878',krill='F0A890',settler='B8C4D0',old='88847C',small='8A8078',heart='E0B0A0',blade='D0E0F0',haze='E0A060',geyser='E0ECF4',steam='E8ECF0',brine='70B0A8',harbor='90A8A8',dock='8C8478',quiet='38384C',moat='585058',mourning='403848',calm='585878',crater='7C7870',shard='A8C8E0',cable='586870',mat='90A060',well='58A050',mesa='A86848',bugle='C89850',pale='E0D8C8',fall='90A8C8')
JEWEL=['E0A030','58B0C0','C05848','70A850','9068B0','E8E0C8','5080C0','D88840']
hx=lambda s:tuple(int(s[i:i+2],16)/255 for i in(0,2,4)); th=lambda c:'%02X%02X%02X'%tuple(int(max(0,min(1,v))*255+.5) for v in c)
hsv=lambda s:colorsys.rgb_to_hsv(*hx(s)); rgb=lambda h,s,v:th(colorsys.hsv_to_rgb(h%1,max(0,min(1,s)),max(0,min(1,v))))
def dist(a,b): a,b=hx(a),hx(b); return sum(abs(x-y)*w for x,y,w in zip(a,b,(.9,1.2,.7)))
def colors(c,m,b,rnd,used):
    pal=[p.strip('#') for p in m['palette']][:6]; words=[w for w in c['id'].split('_')]
    main=next((KEY[w] for w in words if w in KEY),None)
    if not main:
        # acento para quem ataca, chao para quem se esconde, planta para os mansos
        role=b['main_tint']; order=sorted(pal,key=lambda p:hsv(p)[1]*hsv(p)[2]); main=order[-1] if role=='accent' else pal[len(pal)//2] if role=='ground' else order[-2]
        if any(dist(main,u)<.35 for u in used): main=max(pal+JEWEL,key=lambda p:min([dist(p,u) for u in used]+[9])+rnd.random()*.3)
    h,s,v=hsv(main); main=rgb(h+rnd.uniform(-.02,.02),s*rnd.uniform(.9,1.1),min(.93,max(.16,v)))
    if any(dist(main,u)<.22 for u in used): h,s,v=hsv(main); main=rgb(h+rnd.choice((-.06,.06)),s+.08,v*.82 if v>.5 else v+.18)
    # segunda cor: contraste de claro e escuro, tirada do proprio mundo
    second=max(pal+['F0E8D8','2A2630'],key=lambda p:min(1.3,dist(p,main))+rnd.random()*.5)
    h,s,v=hsv(max(pal+['FFB040','60E0FF','90FF90','FF80C0'],key=lambda p:hsv(p)[1]*hsv(p)[2]+rnd.random()*.45)); glow=rgb(h,min(.75,s),1)
    return main,second,glow
def horn(main,second,rnd): return rnd.choice(('E8E0C8','D8C8A8','C8C4C0','5A5058','F0E8D8'))
PAR=dict(neu='guardian',pac='grazer',hos='predator',ter='guardian')
out=[];pt={};en={}; miss=[]
for f in sorted(glob.glob('/mnt/project-files/universo/mundos/*.json')):
    m=json.load(open(f)); used=[]
    for c in m.get('creatures',[]):
        i=c['id']; 
        if i in own: continue
        rnd=random.Random(i); b=c.get('build')
        if i in mapa:
            r=mapa[i]; b=dict(body=r[0],head=r[1],back=r[2],skin=r[3],pattern=r[4],behavior=r[5],attack=r[6],medium={'floater':'air','glider':'air','bird':'air','leviathan':'air','shoal_fish':'water','long_fish':'water','sessile':'rooted','wisp':'hover'}.get(r[0],'ground'))
            b['niche']='giant' if r[5]=='gentle_drift' else 'swarm' if r[5] in('file_march','cloud_defend') else 'scavenger' if r[5] in('steal_run','trade_shiny','clean_wrecks') else 'ambusher' if r[5]=='wait_still' and c['temper'][:3]!='pac' else 'guardian' if r[5]=='hold_ground' else 'predator' if r[5] in('circle_hunt','sound_hunt') and c['temper'][:3]=='hos' else PAR[c['temper'][:3]]
            main,second,glow=r[7:10]
            for x in r[10:]:
                if x in('air','water','ground'): b['medium']=x
                if x=='biped': b['shape']='wader'
        elif b: main,second,glow=colors(c,m,b,rnd,used)
        else: miss.append(i); continue
        used.append(main)
        sp=c['spawn']; q=re.findall(r'(\d+) a (\d+)',sp); n=[int(v) for v in q[0]] if q else [int((re.findall(r', (\d+)',sp) or ['1'])[0])]*2
        low=sp.lower(); bio=[x['id'] for x in m.get('biomes',[]) if x['name'].lower() in low]
        o=dict(id=i,world=m['id'],body=b['body'],head=b['head'],back=b['back'],skin=b['skin'],pattern=b['pattern'],niche=b['niche'],medium=b['medium'],behavior=b['behavior'],attack=b['attack'] or 'none',
          width=c['size'][0],height=c['size'][1],hp=c['hp'],damage=c['damage'],min=n[0],max=min(n[1],14),gravity=m['gravity'],colors=[main,second,horn(main,second,rnd),glow],temper=c['temper'][:3],drops=[[d['item'],*d['count'],d['chance']] for d in c['drops']])
        if bio: o['biomes']=bio
        if 'shape' in b: o['shape']=b['shape']
        if 'noite' in low or 'escuro' in low: o['night']=True
        out.append(o); pt['creature.spacecraft.'+i]=c['name']; en['creature.spacecraft.'+i]=re.sub(r'^(k186|k442|k452|k62|tee|t700) ','',i.replace('_',' ')).title()
os.makedirs(M+'spacecraft',exist_ok=True)
open(M+'spacecraft/creatures.json','w').write('[\n'+',\n'.join(json.dumps(o,ensure_ascii=False,separators=(',',':')) for o in out)+'\n]\n')
for l,d in(('pt_br',pt),('en_us',en)):
    p=M+f'assets/spacecraft/lang/{l}.json'; a=json.load(open(p)); a={k:v for k,v in a.items() if not k.startswith('creature.spacecraft.')}; a.update(d); json.dump(a,open(p,'w'),ensure_ascii=False,indent=2)
import collections
print(len(out),'faltam',miss,'sem bioma',sum('biomes' not in o for o in out)); print(collections.Counter(o['body'] for o in out))
with open('/home/user/ver/todos.txt','w') as t:
    for o in out: t.write(' '.join(map(str,(o.get('shape',o['body']),o['head'],o['back'],o['skin'],o['pattern'],o['width'],o['height'],o['gravity'],*o['colors'],35,o['world'],o['id'])))+'\n')

# ---- os que tem modelo desenhado so para eles: id -> corpo do cerebro, nicho, meio, jeito, ataque, min, max, biomas, cores do ovo, velocidade
OWN='''ore_tick swarm_mite scavenger ground trade_shiny bite 2 5 belt_metal 6C7078 E0A060 0
void_jelly floater grazer air gentle_drift none 3 7 - 7A78D8 C0A0F0 0
rock_mimic golem ambusher ground wait_still ram 1 1 belt_carbon 6A6058 60E080 0.16
tumble_crab roller scavenger ground carry_seeds claw 2 5 belt_silicate C8BEA8 8A7E6C 0.1
lode_whale leviathan giant air gentle_drift none 1 1 - 6E665C 283858 0
lantern_shoal shoal_fish swarm water startle_wave none 8 14 europa_ocean A8D8E0 40E0F0 0
choir_ray leviathan giant water answer_song none 1 1 europa_ocean 303C58 60D0E8 0.1
under_ice_hunter long_fish predator water sound_hunt bite 1 1 europa_ocean E8ECF0 B0B8C8 0.2
vent_crab crab scavenger ground trade_shiny claw 4 8 europa_ocean F0ECE4 E89040 0
ribbon_eel serpent guardian water hold_ground bite 1 3 europa_ocean C8E0E8 E04048 0.12
ice_skater strider grazer ground startle_wave none 2 4 europa_lineae F0F4F8 90B0D0 0.4
sulfur_drake glider predator air circle_hunt shard_shot 1 3 venus_lava_plains E8C840 8A5A28 0.15
acid_petal floater grazer air gentle_drift none 4 9 - F0E4C0 C8A060 0
galena_yak quadruped guardian ground herd_graze ram 2 4 venus_metal_peaks A8B0BC 585E6C 0
hull_barnacle sessile guardian rooted false_calm none 1 1 none 8A8C90 C04040 0'''
import json
p=M+'spacecraft/creatures.json'; out=json.load(open(p)); fichas={}
for f in glob.glob('/mnt/project-files/universo/mundos/*.json'):
    m=json.load(open(f))
    for c in m.get('creatures',[]): fichas[c['id']]=(m,c)
for l in OWN.split('\n'):
    i,body,niche,med,beh,att,a,b,bio,c1,c2,v=l.split(); m,c=fichas[i]
    o=dict(id=i,world=m['id'],body=body,shape='own_'+i,head='bare',back='plain',skin='skin',pattern='plain',niche=niche,medium=med,behavior=beh,attack=att,width=c['size'][0],height=c['size'][1],hp=c['hp'],damage=c['damage'],min=int(a),max=int(b),gravity=m['gravity'],colors=[c1,c2,'E8E0C8','60E0FF'],temper=c['temper'][:3],drops=[[d['item'],*d['count'],d['chance']] for d in c['drops']])
    if bio!='-': o['biomes']=[bio]
    if float(v): o['speed']=float(v)
    out.append(o)
    for l2,n in(('pt_br',c['name']),('en_us',i.replace('_',' ').title())):
        q=M+f'assets/spacecraft/lang/{l2}.json'; d=json.load(open(q)); d['creature.spacecraft.'+i]=n; json.dump(d,open(q,'w'),ensure_ascii=False,indent=2)
open(p,'w').write('[\n'+',\n'.join(json.dumps(o,ensure_ascii=False,separators=(',',':')) for o in out)+'\n]\n'); print('com os proprios',len(out))
