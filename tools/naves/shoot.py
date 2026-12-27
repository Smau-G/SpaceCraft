"""shoot.py nome '{ship,parts,pose}' vista... : fotografa no jogo e junta numa folha. Vista: frente, tras, lado, cima, baixo, perto ou x,y,z>x,y,z"""
import sys,json,os,time
from PIL import Image
S='/home/user/ship/'
def snbt(v):
    if isinstance(v,dict): return '{'+','.join(f'{k}:{snbt(x)}' for k,x in v.items())+'}'
    if isinstance(v,str): return '"'+v+'"'
    if isinstance(v,bool): return '1b' if v else '0b'
    return f'{float(v)}f'
V={'frente':((-17,8,-24),(0,3.5,-2)),'tras':((18,11,24),(0,3.5,1)),'lado':((30,6,0),(0,3.8,0)),'cima':((0,36,6),(0,3,0)),'baixo':((-14,1.2,-16),(0,4,0)),'rosto':((-7,5.5,-19),(0,4,-9)),'bico':((0,4.5,-28),(0,4,0))}
def run(name,cfgs,views,k=1.,time_of_day=2500,fov=50,extra=[],cols=2,gy=-60,wait=14,look=None):
    cmds=['time set %d'%time_of_day,'kill @e[type=spacecraft:studio_ship]','tp @a 0 -50 0']
    shots=[]
    for ci,c in enumerate(cfgs):
        y0=gy+c.get('y',0)
        for vi,v in enumerate(views):
            p,l=V[v] if isinstance(v,str) else v; kk=c.get('k',k)
            cm=[] if vi else ['kill @e[type=spacecraft:studio_ship]','summon spacecraft:studio_ship 0 %s 0 {Rotation:[180f,%sf],Cfg:%s}'%(y0,c.get('tilt',0),snbt({q:c[q] for q in('ship','parts','pose') if q in c}))]
            shots.append(dict(name=f'{name}_{ci}_{vi}',pos=[p[0]*kk,p[1]*kk+y0,p[2]*kk],look=[l[0]*kk,l[1]*kk+y0,l[2]*kk],fov=fov,commands=cm,wait=wait))
    j=dict(commands=cmds+extra,shots=shots); q=S+'queue/'+name
    for e in('.done','.err'):
        if os.path.exists(q+e): os.remove(q+e)
    json.dump(j,open(q+'.tmp','w')); os.rename(q+'.tmp',q+'.json'); t=time.time()
    while time.time()-t<100:
        if os.path.exists(q+'.done'): break
        if os.path.exists(q+'.err'): sys.exit(open(q+'.err').read())
        time.sleep(.2)
    else: sys.exit('timeout')
    ims=[Image.open(S+'shots/'+s['name']+'.png').convert('RGB') for s in shots]
    if len(ims)==1: ims[0].save(S+'shots/'+name+'.png'); return
    w,h=(1280,720) if len(ims)<3 else (960,540); cols=min(cols,len(ims)); rows=-(-len(ims)//cols); o=Image.new('RGB',(w*cols,h*rows))
    for i,m in enumerate(ims): o.paste(m if (w,h)==m.size else m.resize((w,h),Image.LANCZOS),(i%cols*w,i//cols*h))
    o.save(S+'shots/'+name+'.png'); print('ok %.0fs'%(time.time()-t))
if __name__=='__main__': run(sys.argv[1],json.loads(sys.argv[2]),sys.argv[3].split(','),float(sys.argv[4]) if len(sys.argv)>4 else 1.)
