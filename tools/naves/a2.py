import sys; sys.path.insert(0,'/home/user/ship/tools')
from rot import *
A=lambda g,p:'{Parts:{slots:{gun:"%s",pod:"%s"}}}'%(g,p)
def luta(nome,nave,g,p,foe,acts):
    play(nome,UP(nave,A(g,p))+[dict(do=['drone '+foe],wait=25),dict(do=['track on','key V','film '+nome],wait=25,foto=1)]+acts+[dict(do=['cut','track off','log'],wait=3)],first=K)
# caca contra gaviao parado no ar
luta('l1','carcara','cannon','missile','hawk 1 -20 0 -',[dict(do=['press attack'],wait=6,foto=1),dict(wait=20,foto=1),dict(do=['key R'],wait=9,foto=1),dict(wait=18,foto=1),dict(wait=30,foto=1),dict(wait=40,foto=1),dict(do=['release attack','log'],wait=5,foto=1)])
luta('l2','hawk','rail','swarm','macaw 40 -10 20 -',[dict(do=['press attack'],wait=9,foto=1),dict(wait=5,foto=1),dict(do=['release attack','key R'],wait=22,foto=1),dict(wait=15,foto=1),dict(do=['tap right'],wait=8,foto=1),dict(do=['press attack'],wait=70,foto=1),dict(do=['release attack','log'],wait=3)])
luta('l3','uirapuru','tesla','torpedo','hawk 30 -10 15 missile',[dict(do=['press attack'],wait=4,foto=1),dict(do=['release attack'],wait=26),dict(do=['key R'],wait=25,foto=1),dict(wait=25,foto=1),dict(do=['key G'],wait=8,foto=1),dict(wait=20,foto=1),dict(wait=50,foto=1)])
junta('l1','l2','l3')
