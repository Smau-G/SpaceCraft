
from terra_build import *
M='moon_rock moon_basalt moon_rock_bricks moon_basalt_bricks polished_moon_rock polished_moon_basalt moon_regolith moon_dark_regolith|moon_ilmenite_ore moon_ice_ore moon_iron_ore minecraft:iron_ore helium3_regolith moon_frosted_regolith lunar_glass minecraft:stone'
R='mars_rock mars_basalt mars_rock_bricks mars_basalt_bricks polished_mars_rock polished_mars_basalt mars_layered_rock mars_clay|mars_sandstone cut_mars_sandstone chiseled_mars_sandstone minecraft:red_sandstone mars_iron_ore mars_cobalt_ore mars_buried_ice perchlorate_crust|mars_sand mars_dry_ice minecraft:sand minecraft:cobblestone'
def pan(name,x0,txt):
    c=['time set 3000','weather clear','effect clear @a night_vision',f'fill {x0-1} -60 143 {x0+24} -48 143 air',f'fill {x0-1} -60 141 {x0+24} -48 142 minecraft:light_gray_concrete']
    rows=txt.split('|'); shots=[]
    for r,l in enumerate(rows):
        for k,b in enumerate(l.split()):
            b=b if ':' in b else N+b; x=x0+k*3; y=-59+r*4
            if 'glass' in b: c.append(f'fill {x} {y} 140 {x+2} {y+2} 142 air')
            c.append(f'fill {x} {y} 142 {x+2} {y+2} 142 {b}')
        for h in(0,1): shots.append(dict(name=f'{name}{r}{h}',pos=[x0+6+12*h,-57.5+r*4,151.5],look=[x0+6+12*h,-57.5+r*4,142],fov=42,wait=50 if r+h==0 else 15))
    job(name,c+[f'setblock {x0} -60 139 air'],shots[:4],f'tp @a {x0+12} -45 150')
pan('terra_pm',20,M); pan('terra_pr',100,R)
