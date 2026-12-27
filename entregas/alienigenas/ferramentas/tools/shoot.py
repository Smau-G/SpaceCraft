"""shoot.py job.json [timeout_s] : sends a job to the running game, waits, prints the shot paths."""
import sys,json,os,time,shutil
j=sys.argv[1]; t=float(sys.argv[2]) if len(sys.argv)>2 else 240; n=os.path.basename(j)[:-5]; q='/home/user/art/queue/'
d=json.load(open(j))
for e in ('.done','.err'):
    if os.path.exists(q+n+e): os.remove(q+n+e)
shutil.copy(j,q+n+'.tmp'); os.rename(q+n+'.tmp',q+n+'.json'); t0=time.time()
while time.time()-t0<t:
    if os.path.exists(q+n+'.done'): print(f'ok {time.time()-t0:.0f}s'); [print('/home/user/art/shots/'+s['name']+'.png') for s in d['shots']]; sys.exit()
    if os.path.exists(q+n+'.err'): sys.exit('ERRO '+open(q+n+'.err').read())
    time.sleep(.5)
sys.exit('timeout; veja /tmp/mc.log')
