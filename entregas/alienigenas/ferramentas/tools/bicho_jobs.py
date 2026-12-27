"""writes the shooting jobs for the six creatures. usage: bicho_jobs.py set ..."""
import json,sys
X=3000;G=-60  # top of ground
K=["tp @e[type=%s,x=2900,dx=200,y=-64,dy=60,z=-100,dz=300] ~ -400 ~"%t for t in ("cow","sheep","item","experience_orb")]+["kill @e[type=spacecraft:%s,x=2900,dx=200,y=-64,dy=60,z=-100,dz=300]"%c for c in ('dust_hopper','tube_stalker','shade_wisp','rust_strider','canyon_ray','dune_maw')]
def E(id,x,z,yaw=0,y=G,ns='spacecraft',ex=''): return f"summon {ns}:{id} {X+x} {y} {z} {{Rotation:[{yaw}f,0f]{ex}}}"
def cow(x,z,yaw,t='cow'): return E(t,x,z,yaw,ns='minecraft',ex=',NoAI:1b,Silent:1b')
moon=[f"fill {X-14} -61 -14 {X+14} -61 14 spacecraft:moon_regolith",f"fill {X-14} -61 -14 {X-5} -61 -9 spacecraft:moon_dark_regolith"]
mars=[f"fill {X-16} -61 34 {X+16} -61 66 spacecraft:mars_sand"]
def S(n,pos,look,cmds=(),fov=40,wait=12): return dict(name='bicho_'+n,commands=list(cmds),pos=[X+pos[0],pos[1],pos[2]],look=[X+look[0],look[1],look[2]],fov=fov,wait=wait)
def job(n,shots,z=0,time='6000'): 
    p=f'/tmp/bp/bicho_{n}.json'; json.dump(dict(commands=[f"tp @a {X} -52 {z}",f"time set {time}","weather clear","gamerule doDaylightCycle false"],shots=shots),open(p,'w')); print(p)
