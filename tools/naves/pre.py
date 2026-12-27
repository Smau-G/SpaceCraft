import sys,time; sys.path.insert(0,'/home/user/ship/tools')
from play import play
x0,z0,x1,z1=map(int,sys.argv[1:5]); L=[]
for x in range(x0//16,x1//16,16):
    for z in range(z0//16,z1//16,16): L.append((x,z))
n=0
for x,z in L:
    a='%d %d %d %d'%(x*16,z*16,x*16+255,z*16+255)
    play('pre',[dict(commands=['tp @a %d 220 %d'%(x*16+128,z*16+128),'forceload add '+a],wait=int(sys.argv[5])),dict(commands=['forceload remove all'],wait=2)],limit=100); n+=1
print(n,'regioes')
