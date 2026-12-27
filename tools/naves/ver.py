import sys,json; sys.path.insert(0,'/home/user/ship/tools')
import shoot
F={'uirapuru':dict(hull='black',stripe='red',detail='gold',light='amber')}
def cfg(ship='uirapuru',slots={},paint=None,pose={},**k): 
    p={'slots':slots} if slots else {}; pt=paint or F.get(ship)
    if pt: p['paint']=pt
    return dict(ship=ship,parts=p,pose={**{'gear':1.0,'lights':True},**pose},**k)
FLY={'gear':0.0,'main':1.0,'air':1.0}
