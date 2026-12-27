import sys; sys.path.insert(0,'/home/user/ship/tools')
from rot import *
import os
C='/home/user/ship/checks.txt'
if os.path.exists(C): os.remove(C)
play('ck',[dict(commands=['execute in minecraft:overworld run tp @a 0 -59 0 180 0'],wait=60),dict(do=['check'],wait=30)],first=K)
t=open(C).read().split(chr(10)); print(t[0],len(t)); print(chr(10).join(l[:330] for l in t if not l.startswith('ok   item')and not l.startswith('ok   hidro')))
