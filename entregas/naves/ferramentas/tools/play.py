"""play.py: roteiro no jogo com nave de verdade. passos = lista de dict(do=[...],commands=[...],wait=ticks,name=foto,hud=bool) ou vista (pos,look)."""
import json,os,time,sys
from PIL import Image
S='/home/user/ship/'
def play(name,steps,cols=3,limit=100,first=()):
    if os.path.exists(S+'log.txt'): os.remove(S+'log.txt')
    sh=[]
    for i,s in enumerate(steps):
        d=dict(s)
        if 'pos' not in d: d['free']=True
        d.setdefault('wait',10)
        if d.pop('foto',False): d['name']=f'{name}_{i}'
        elif 'name' in d: pass
        sh.append(d)
    q=S+'queue/'+name
    for e in('.done','.err'):
        if os.path.exists(q+e): os.remove(q+e)
    json.dump(dict(commands=list(first),settle=5,shots=sh),open(q+'.tmp','w')); os.rename(q+'.tmp',q+'.json'); t=time.time()
    while time.time()-t<limit and not os.path.exists(q+'.done'):
        if os.path.exists(q+'.err'): print(open(q+'.err').read()); break
        time.sleep(.2)
    else:
        if not os.path.exists(q+'.done'): print('timeout')
    print('%.0fs'%(time.time()-t)); 
    if os.path.exists(S+'log.txt'): print(open(S+'log.txt').read())
    F=[S+'shots/'+d['name']+'.png' for d in sh if 'name' in d]; F=[f for f in F if os.path.exists(f)]
    if not F: return
    w,h=640,360; o=Image.new('RGB',(w*min(cols,len(F)),h*-(-len(F)//cols)))
    for i,f in enumerate(F): o.paste(Image.open(f).convert('RGB').resize((w,h)),(i%cols*w,i//cols*h))
    o.save(S+'shots/'+name+'.png')
