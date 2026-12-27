import json
X,Z=5000,600; c=[f'fill {X-12} -61 {Z-8} {X+12} -61 {Z+10} minecraft:smooth_stone',f'fill {X-12} -60 {Z+4} {X+12} -56 {Z+5} minecraft:deepslate_tiles','kill @e[type=!player]']
ids=[f'zz_v{s}_{k}' for s in (1,2,3) for k in ('electrolyzer','crusher')]
for i,n in enumerate(ids): c+= [f'setblock {X+6-i*2-(i//2)} -60 {Z+1} spacecraft:{n}']
c+=[f'setblock {X+9} -60 {Z+1} minecraft:blast_furnace[facing=north]',f'setblock {X-9} -60 {Z+1} minecraft:crafting_table']
sh=[dict(name='vap_all',commands=c,pos=[X+.5,-57.6,Z-6],look=[X+.5,-59.3,Z+1],fov=68,wait=60)]
for s in (1,2,3):
    cx=X+6-(s-1)*5-1+.5
    sh+=[dict(name=f'vap_{s}a',pos=[cx+.9,-58.3,Z-1.7],look=[cx,-59.35,Z+1.5],fov=52,wait=12),dict(name=f'vap_{s}b',pos=[cx-1.5,-57.7,Z-1.2],look=[cx,-59.35,Z+1.5],fov=52,wait=12)]
json.dump({'commands':['effect clear @a','time set 5000','weather clear','gamemode creative @a',f'tp @a {X} -50 {Z}'],'shots':sh},open('/tmp/vapor.json','w'))
X,Z=6000,600; E=lambda i,x,y,z,yaw:f'summon spacecraft:{i} {X+x} {y} {Z+z} {{Rotation:[{yaw}f,0f]}}'
c=[f'fill {X-20} -61 {Z-15} {X+20} -61 {Z+25} minecraft:packed_ice',f'fill {X-20} -60 {Z+18} {X+20} -50 {Z+20} minecraft:blue_ice','kill @e[type=!player]',E('under_ice_hunter',4,-60,1,215),E('choir_ray',-4,-56,8,130)]+[E('lantern_shoal',-2+(i*7%5)*.55,-59.6+(i*3%4)*.35,-3+(i*5%6)*.45,60) for i in range(11)]
S=lambda n,p,l,f=60,cc=(),w=14:dict(name='eur_'+n,commands=list(cc),pos=[X+p[0],p[1],Z+p[2]],look=[X+l[0],l[1],Z+l[2]],fov=f,wait=w)
json.dump({'commands':['effect clear @a','time set 5000',f'tp @a {X} -50 {Z}'],'shots':[S('1',(8,-57.5,-7),(3.6,-59.3,.5),55,c,60),S('2',(-1,-58.6,-6),(-1,-59.1,-2),40),S('3',(2,-54.5,-1),(-4,-56.5,8),75),S('n',(3,-57,-7),(-1,-57.5,5),75,['time set 18000'],30)]},open('/tmp/eur.json','w'))
