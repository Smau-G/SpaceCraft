# same little Moon + Mars cliff for each style, vanilla strip on the left
import json,sys
X0=1200
def scene(x,z,g):   # g: block ids regolith rock ore sand mrock ore2
    c=[]; f=lambda a,b,cc,d,e,ff,b_: c.append(f'fill {x+a} {b} {z+cc} {x+d} {e} {z+ff} {b_}')
    f(-8,-60,-8,30,-45,13,'air')
    for off,(gr,ro,ore),van in ((0,g[:3],0),(12,g[3:],0)):
        f(off-(8 if off==0 else 1),-61,-8,off+(11 if off==0 else 18),-61,13,gr); f(off-(8 if off==0 else 0),-60,9,off+(11 if off==0 else 18),-53,13,ro); f(off-(8 if off==0 else 0),-52,10,off+(11 if off==0 else 18),-52,13,gr); [f(off+a,-59+b,9,off+a,-59+b,9,ore) for a,b in ((-3 if off==0 else 13,0),(-3 if off==0 else 13,1),(-4 if off==0 else 14,1))]; f(off,-60,7,off+10,-56,12,ro); f(off+6,-60,5,off+10,-58,7,ro)
        f(off,-55,8,off+10,-55,12,gr); f(off+6,-57,5,off+10,-57,7,gr); f(off,-60,6,off+2,-60,6,gr)
        for a,b,d in ((3,-59,7),(4,-59,7),(3,-58,7),(8,-59,5),(9,-59,5),(4,-57,7),(1,-57,7)): f(off+a,b,d,off+a,b,d,ore)
    return c
ST={'v':['minecraft:gravel','minecraft:andesite','minecraft:iron_ore','minecraft:red_sand','minecraft:granite','minecraft:diamond_ore'],
 'o':['spacecraft:'+i for i in ('moon_regolith','moon_rock','moon_ilmenite_ore','mars_sand','mars_rock','mars_cobalt_ore')]}
for s in 'abc': ST[s]=[f'spacecraft:zz_{s}_{k}' for k in ('regolith','rock','ilmenite','sand','mrock','cobalt')]
shots=[]
for i,(k,g) in enumerate(ST.items()):
    x=X0+i*60; z=600
    shots.append({'name':'est_'+k,'commands':[f'tp @a {x+11} -57 {z-6}']+scene(x,z,g),'pos':[x+11,-55.6,z-6],'look':[x+11,-57.6,z+7],'fov':62,'wait':60})
    shots.append({'name':'est_'+k+'_p','pos':[x+11,-57.6,z-1],'look':[x+11,-58.4,z+7],'fov':80,'wait':15})
json.dump({'commands':['time set 5000','weather clear',f'tp @a {X0} -50 600'],'shots':shots},open('/tmp/est_job.json','w'))
