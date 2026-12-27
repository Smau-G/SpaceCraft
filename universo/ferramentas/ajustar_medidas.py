"""Encaixa os mundos nas medidas do código: y -64..320, raio de chão 20..320 u, sistema de 190 mil u. Já aplicado em 26/12."""
import json,sys
from pathlib import Path
D=Path(__file__).resolve().parent.parent/'mundos'
SUB={
'mars':[("topo no y 340","topo no y 310")],
'jupiter':[("(y 330 a 420)","(y 250 a 320)"),("(y 200 a 330)","(y 140 a 250)"),("(y 60 a 200)","(y 30 a 140)"),("(y 60 a -64)","(y 30 a -64)"),("abaixo do y 200","abaixo do y 140"),("Abaixo do y 120","Abaixo do y 90"),("até o y 40, nível 5 até o y -40","até o y 20, nível 5 até o y -45"),("no y 260","no y 200")],
'saturn':[("(acima do y 400)","(acima do y 270)"),("no y 440","no y 290"),("montes de até 60 nas bordas","montes de até 25 nas bordas"),("entre y 400 e 260","entre y 270 e 200"),("(y 40 a 260)","(y 20 a 200)"),("abaixo do y 80","abaixo do y 50"),("acima do y 400","acima do y 270"),("Uma crista de 20 a 60 blocos","Uma crista de 10 a 25 blocos")],
'iapetus':[("260 a 340 de altura","200 a 260 de altura")],
'enceladus':[("y 512","y 310")],
}
def ore(w,b,y):
    for o in w['ores']:
        if o['block']==b:o['y']=y
for f in sorted(D.glob('*.json')):
    s=f.read_text()
    for a,b in SUB.get(f.stem,[]):
        if a not in s: print('sem texto',f.stem,a)
        s=s.replace(a,b)
    w=json.loads(s);t=w['terrain'];o=w['orbit'];n=w['id'];y=t.get('y')
    if y:t['y']=[max(-64,y[0]),min(320,y[1])]
    if n=='jupiter':t.update(base_y=190,amplitude=100);ore(w,'jupiter_deuterium_pocket',[140,250]);ore(w,'jupiter_helium_drizzle',[-30,60])
    if n=='saturn':t.update(base_y=290);ore(w,'saturn_ring_ice_ore',[278,318]);ore(w,'saturn_ring_iron_ore',[278,318]);ore(w,'saturn_helium_rain',[20,90])
    if n=='iapetus':t.update(base_y=45,amplitude=26);ore(w,'iapetus_dark_dust_ore',[30,95]);ore(w,'iapetus_clear_ice_ore',[-30,65]);ore(w,'iapetus_ridge_quartz_ore',[30,300])
    if n=='miranda':t.update(base_y=250,amplitude=45);ore(w,'miranda_ice_vein',[60,290])
    if n=='europa':
        t['recipe']="Gelo quase plano com linhas longas (cristas duplas de 3 a 6 de altura, vale vermelho no meio) que se cruzam. Áreas de caos: placas de 10 a 30 inclinadas. Casca de 40 a 60 blocos; oceano do y 80 ao y -40; fundo de rocha com chaminés quentes até o y -64."
    for x in w.get('ores',[]):
        if isinstance(x.get('y'),list):x['y']=[max(-64,x['y'][0]),min(320,x['y'][1])]
    o['radius_u']={'pluto':165000,'kuiper_belt':178000,'planet_nine':188000}.get(n,o['radius_u'])
    r=o['body_radius_u'];solid=w['kind'] in('planet','moon','dwarf','dwarf_planet')
    if solid and r:o['body_radius_u']=max(20,min(320,r))
    elif r>320:o['region_radius_u']=320   # tamanho do lugar jogável; body_radius_u é o tamanho visto do espaço
    f.write_text(json.dumps(w,ensure_ascii=False,indent=1)+'\n')
