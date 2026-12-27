import sys; sys.path.insert(0,'/home/user/ship/tools')
import shoot
from rot import *
c=lambda s,g,p:dict(ship=s,parts=dict(slots=dict(gun=g,pod=p)),pose=dict(gear=1.0,lights=True))
V=((-9,3.2,-9),(-3.6,2.6,0))
shoot.run('armas',[c('hawk','cannon','missile'),c('hawk','laser','swarm'),c('hawk','tesla','torpedo'),c('hawk','rail','missile')],[((-8,2.2,-7),(-4.2,3.6,1))],cols=2)
shoot.run('armas2',[c('swallow','cannon','swarm'),c('carcara','rail','torpedo'),c('harpy','rail','torpedo'),c('uirapuru','laser','missile'),c('macaw','cannon','swarm'),c('beija_flor','tesla','none')],['frente'],cols=2)
junta('armas','armas2')
