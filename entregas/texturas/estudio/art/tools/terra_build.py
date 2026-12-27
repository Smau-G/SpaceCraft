"""emit jobs. Moon diorama around x=30,z=30 ; Mars x=90 ; flats x=150"""
import json,random,math,sys
N='spacecraft:'
def run(vox):
    """voxels dict -> fill commands merged along x"""
    out=[];seen=set()
    for (x,y,z),b in sorted(vox.items(),key=lambda k:(k[0][1],k[0][2],k[0][0])):
        if (x,y,z) in seen: continue
        x2=x
        while vox.get((x2+1,y,z))==b: x2+=1
        for i in range(x,x2+1): seen.add((i,y,z))
        out.append(f'fill {x} {y} {z} {x2} {y} {z} {b}')
    return out
def noise(x,z,s): return math.sin(x*.31+s)*math.cos(z*.27+s*2)+.6*math.sin(x*.13-z*.21+s*3)
def air(v,H,ox,oz):
    for (x,z),h in H.items():
        h=h[0] if isinstance(h,tuple) else h
        for y in range(h+1,0): v.setdefault((x+ox,-60+y,z+oz),'air')
    return v,H
def moon(ox=40,oz=30):
    v={}; r=random.Random(5); S=37
    crat=[(-6,9,5),(9,12,3.5),(3,3,2.5),(-14,3,3)]
    H={}
    for x in range(-S,S+1):
        for z in range(-18,34):
            h=noise(x,z,1)*1.0
            for cx,cz,R in crat:
                d=math.hypot(x-cx,z-cz)
                if d<R: h-=2.2*(1-(d/R)**2)+.2
                elif d<R+1.8: h+=.9
            if z<-6: h+=max(0,(-6-z))*2.4+ (3 if z<-7 else 0) + noise(x*2,z*2,4)*1.6
            if z>12: h+=(z-12)*.12
            if abs(x)>20: h+=(abs(x)-20)*.7+noise(x*2,z*2,6)
            H[x,z]=min(13,max(-3,round(h)))
    for (x,z),h in H.items():
        for y in range(-3,h+1):
            dark=noise(x*1.4,z*1.4,7)>.55
            top=y>h-1
            cliff=z<-6
            if cliff: b='moon_basalt' if y<3+noise(x,z,9)*1.5 else 'moon_rock'
            else: b='moon_dark_regolith' if dark else 'moon_regolith'
            if cliff and top and y>7: b='moon_regolith'
            v[x+ox,-60+y,z+oz]=N+b
    ore={'moon_ilmenite_ore':[(-9,1),(-8,1),(-8,2),(-7,1),(2,1),(3,1),(3,0)],'moon_ice_ore':[(-3,5),(-2,5),(-2,6),(-1,6),(-1,7),(10,6),(11,6)],'moon_iron_ore':[(4,5),(5,5),(5,6),(6,5),(-10,6),(-11,6)],}
    for b,ps in ore.items():
        for x,y in ps:
            for z in range(-18,-3):
                if (x+ox,-60+y,z+oz) in v and z<-6: zz=z
            v[x+ox,-60+y,zz+oz]=N+b
    for x,z in((-3,-2),(-2,-2),(-2,-1),(6,1),(7,1)): v[x+ox,-60+H[x,z],z+oz]=N+'helium3_regolith'
    for x in range(-21,-12):
        for z in range(-6,1):
            if noise(x*2,z*2,3)>-.2: v[x+ox,-60+H[x,z],z+oz]=N+'moon_frosted_regolith'
    # ruin wall
    for x in range(12,20):
        t=[5,5,4,5,5,3,2,1][x-12]; g=0
        for y in range(-2,t+1):
            b='polished_moon_rock' if y==0 or x==12 else 'moon_rock_bricks'
            if x in(14,15) and y in(2,3): b='lunar_glass'
            v[x+ox,-60+y,oz-2]=N+b
    for z in range(-2,4):
        t=[5,4,4,3,2,1][z+2]
        for y in range(-2,t+1): v[12+ox,-60+y,z+oz]=N+('polished_moon_basalt' if y in(0,4) or z==-2 else 'moon_basalt_bricks')
    return air(v,H,ox,oz)
def mars(ox=125,oz=30):
    v={};S=37;H={}
    for x in range(-S,S+1):
        for z in range(-18,34):
            h=1.4*math.sin((x+z*.7)*.32)+.7*math.sin(z*.45-x*.1)
            wz=-7+round(1.6*math.sin(x*.4)); 
            if z<wz: h=min(14,6+2.2*(wz-z)//1.0+noise(x*2,z*2,2)) if z>wz-2 else 12+round(noise(x,z,3))
            c=z<wz or abs(x)>23+2*math.sin(z*.5)
            if c and z>=wz: h=11+round(noise(x,z,3))
            H[x,z]=(max(-3,round(h)),c)
    for (x,z),(h,c) in H.items():
        for y in range(-3,h+1):
            if c: b='mars_basalt' if y<0 else 'mars_rock' if y<4 else 'mars_layered_rock' if y<9 else 'mars_sandstone' if y<h else 'mars_sand'
            else: b='mars_sand'
            v[x+ox,-60+y,z+oz]=N+b
    def face(x,y): 
        return max(z for z in range(-18,0) if H[x,z][1] and H[x,z][0]>=y)
    ore={'mars_iron_ore':[(-9,2),(-8,2),(-8,3),(-7,2),(-7,1),(3,3),(4,3)],'mars_cobalt_ore':[(-2,1),(-1,1),(-1,2),(0,2),(8,2),(8,1)],'mars_buried_ice':[(-5,10),(-4,10),(-3,10),(-2,10),(5,9),(6,9),(7,9)]}
    for b,ps in ore.items():
        for x,y in ps:
            if H[x,face(x,y)][0]>=y: v[x+ox,-60+y,face(x,y)+oz]=N+b
    for x,z in((-6,0),(-5,0),(-5,1),(-4,1),(-4,0),(-6,1),(-3,2)): v[x+ox,-60+H[x,z][0],z+oz]=N+'perchlorate_crust'
    for x in range(-3,6):
        for z in range(5,11):
            if (x-1)**2/16+(z-7.5)**2/7<1: v[x+ox,-60+H[x,z][0],z+oz]=N+'mars_clay'
    for x in range(-19,-12):
        for z in range(-3,3):
            if (x+16)**2/11+(z)**2/6<1: v[x+ox,-60+H[x,z][0],z+oz]=N+'mars_dry_ice'
    for x in range(11,20):
        t=[6,6,5,5,4,5,3,2,2][x-11]
        for y in range(-3,t+1):
            b='polished_mars_rock' if y<=0 else 'mars_rock_bricks'
            if x in(11,12): b='cut_mars_sandstone' if y!=3 else 'chiseled_mars_sandstone'
            v[x+ox,-60+y,oz-3]=N+b
    for z in range(-3,4):
        for y in range(-3,[6,5,4,4,2,2,1][z+3]+1): v[11+ox,-60+y,z+oz]=N+('polished_mars_basalt' if y in(1,5) else 'mars_basalt_bricks' if z>-3 else 'cut_mars_sandstone')
    return air(v,H,ox,oz)
def job(name,cmds,shots,tp):
    shots[0].setdefault('commands',[]); shots[0]['commands']=cmds+shots[0]['commands']
    json.dump({'commands':[tp],'shots':shots},open(f'/tmp/{name}.json','w'))
