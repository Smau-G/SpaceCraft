import sys; sys.path.insert(0,'/home/user/ship/tools')
from rot import *
CL='fill -20 -60 -110 20 -30 -20 air'
play('y_broca',UP('uirapuru',B)+[dict(wait=90),dict(commands=['fill -14 -60 -75 14 -34 -30 stone','fill -4 -46 -50 4 -42 -48 diamond_ore'],do=['press up','film broca'],wait=30,foto=1)]+[dict(do=['log'],wait=20,foto=1)]*5+[dict(do=['release up','log','cut'],wait=5,foto=1),dict(commands=['tp @e[type=spacecraft:uirapuru] 0 200 0'],wait=2)]+[dict(pos=[0,-40,-10],look=[0,-46,-60],wait=15,foto=1)],first=K+[CL])
# conserto: soldador de verdade no survival
D='{Parts:{Hull:40f,Dead:1b,Broken:{engine:0.8f,tank:0.5f}}}'
play('y_solda',[dict(commands=['execute in minecraft:overworld run tp @a 0 -59 4 180 0','give @a spacecraft:ship_welder','give @a spacecraft:repair_plate 64'],wait=100),dict(commands=['summon spacecraft:beija_flor 0 -60 0 '+D],wait=30,foto=1)]+[dict(do=['use','log'],wait=33) for _ in range(5)]+[dict(foto=1,wait=2),dict(do=['log'],wait=2)],first=K)
junta('y_broca','y_solda')
