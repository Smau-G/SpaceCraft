from numi import *
m=new('numi_guide',128,128)
# slim, long legs, tall pointed hood, walks ahead with a light on a pole
m.bone('body',(0,9,0)); skin(m.cube('body',(-3,-3,-4),(6,5,10)),2,1)
cloth(m.cube('body',(-4,-4,-3),(8,6,9)),IND,2,2,{1:'x.',3:'.y..',4:'yty.'},hem='nm'); fringe(m,'body',-4,2,6,8,'ny'); fringe(m,'body',-4,2,-3,9,'ny','z'); fringe(m,'body',4,2,-3,9,'ny','z')
m.bone('chest',(0,-2,-3),(6,0,0),'body'); cloth(m.cube('chest',(-3.5,-10,-2.5),(7,12,5)),IND,1,5,{5:'nmn',7:'.t'}); cloth(m.cube('chest',(-4,-11,-3),(8,4,6)),CRM,2,6,{1:'qr.',2:'.q'},hem='wx')
m.bone('scarf',(-2,-8,3),(14,0,6),'chest'); s=m.cube('scarf',(-2,0,0),(4,11,0)); s.F.stamp(0,0,'wxxw\nwxxw\nwqqw\nwxxw\nwxxw\nwqqw\nwrrw\nwxxw\nwxxw\nnmnm\nn.n.')
head(m,'chest',(0,-11,-.5),(-2,0,0),IND,10,6,3,'yx')
arms(m,'chest',4.2,-8,-.3,IND,((-72,-20,10),(-8,-24,10)),20,8)
legs(m,'body',2.2,1,(-2.2,4.5),3,14,CRM,30)
m.bone('weapon',(0,1,0),(92,0,0),'hand_right'); wood(m.cube('weapon',(-.5,-22,-.5),(1,40,1)),2,7); wood(m.cube('weapon',(-.5,-23,-5.5),(1,1,6)),3,8); cloth(m.cube('weapon',(-1,-3,-1),(2,4,2)),RED,2,9)
lantern(m,'lantern_1','weapon',(0,-22,-5),GOLD,4,2)
# rolled maps in a quiver
m.bone('quiver',(0,-6,3.5),(0,0,24),'chest'); wood(m.cube('quiver',(-2,-3,-1),(4,9,3)),1,50)
for x,h in ((-1.5,3),(.5,2)): c=m.cube('quiver',(x,-3-h,0),(1,h,1)); c.each(lambda X,Y,Z,k:'y' if k=='T' else 'x' if Y else 'w')
if __name__=='__main__': m.build().sheet(46,2,ground=(196,146,88))
