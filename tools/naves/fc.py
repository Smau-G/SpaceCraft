import sys,time,subprocess,os,json; sys.path.insert(0,'/home/user/ship/tools')
from play import play
n=sys.argv[1]; pre=sys.argv[2].split(',') if len(sys.argv)>2 else ['420','190','1960']
secs=json.load(open('/home/user/ship/cenas/%s.json'%n))['segundos']; F='/home/user/spacecraft/run/filmes/%s.mp4'%n
if os.path.exists(F): os.remove(F)
play('c_'+n,[dict(commands=['execute in %s run tp @a %s'%(pre[3] if len(pre)>3 else 'minecraft:overworld',' '.join(pre[:3]))],wait=60)]+[dict(commands=['forceload remove all']+['forceload add %d %d %d %d'%(x,z,x+255,z+255) for x in range(200,1200,256) for z in range(1650,2600,256)],wait=300),dict(do=['cena '+n],wait=5)],first=['difficulty easy','kill @e[type=!player]','time set 2000','weather clear','gamerule doMobSpawning false'])
t=time.time()
while time.time()-t<420:
    time.sleep(3); r=subprocess.run(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',F],capture_output=True,text=True)
    if r.stdout.strip(): print('filme',r.stdout.strip(),'%.0fs'%(time.time()-t)); break
subprocess.run(['ffmpeg','-v','error','-y','-i',F,'-vf','fps=%f,scale=480:-1,tile=4x7'%(27.9/float(r.stdout)),'-frames:v','1','-update','1','/tmp/w.png'])
