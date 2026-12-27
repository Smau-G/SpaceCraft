from terra_build import *
v,H=moon(); clr=['time set 3000','weather clear','gamerule doDaylightCycle false']
json.dump(0,open('/dev/null','w'))
def clear(x0,x1): return [f'fill {x} {y} {z} {min(x+31,x1)} {min(y+3,-40)} {z+31} air' for x in range(x0,x1+1,32) for y in range(-60,-40,4) for z in (0,32)]
def restore(): return ['effect clear @a night_vision','time set 6000']
if __name__=='__main__':
    ONLY=sys.argv[1:]
    v,H=moon()
    job('terra_moon',clear(0,82)+['time set 18000','weather clear','effect give @a night_vision 600 0 true']+run(v),[
      dict(name='terra_moon1',pos=[41,-54.5,54],look=[40,-54.5,22],fov=60,wait=70),dict(name='terra_moon2',pos=[37,-56,33],look=[35,-54.5,23],fov=60),
      dict(name='terra_moon3',pos=[46,-56.5,41],look=[54,-56.5,28],fov=60),dict(name='terra_moon4',commands=['effect clear @a night_vision','time set 23850'],pos=[30,-55,47],look=[41,-57,24],fov=60,wait=60)],'tp @a 40 -45 35')
    v,H=mars()
    job('terra_mars',clear(83,165)+['effect clear @a night_vision','time set 1500','weather clear']+run(v),[
      dict(name='terra_mars1',pos=[126,-53.5,56],look=[124,-54.5,22],fov=60,wait=70),dict(name='terra_mars2',pos=[123,-55.5,35],look=[121,-53,23],fov=60),
      dict(name='terra_mars3',pos=[130,-55.5,38],look=[139,-56.5,27],fov=60),dict(name='terra_mars4',pos=[116,-55,43],look=[121,-61,31],fov=65)],'tp @a 125 -45 35')
    def flats(name,x0,ids,time):
        c=[f'time set {time}']
        for k,b in enumerate(ids):
            x=x0+(k%3)*12; z=100+(k//3)*12
            c+= [f'fill {x} -61 {z} {x+11} -61 {z+11} {b}']
        c+=[f'fill {x0} -60 98 {x0+35} -56 99 air']
        for k,b in enumerate(ids[:6]): c+=[f'fill {x0+k*6} -60 98 {x0+k*6+5} -56 98 {b}']
        job(name,c,[dict(name=name+'_a',pos=[x0+18,-58.4,125],look=[x0+18,-61.5,109],fov=80,wait=70),dict(name=name+'_b',pos=[x0+18,-48,126],look=[x0+18,-61,109],fov=70)],f'tp @a {x0+18} -45 112')
    flats('terra_flatm',20,[N+'moon_regolith','stone',N+'moon_dark_regolith',N+'moon_rock',N+'moon_basalt',N+'moon_frosted_regolith'],3000)
    flats('terra_flatr',100,[N+'mars_sand','sand',N+'mars_rock',N+'mars_basalt',N+'mars_clay',N+'mars_dry_ice'],3000)
