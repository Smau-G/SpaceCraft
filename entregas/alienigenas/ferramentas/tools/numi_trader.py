from numi import *
m=new('numi_trader',128,128)
m.bone('body',(0,12,0))
skin(m.cube('body',(-4,-3,-5),(8,6,13)),2,1)
zig={1:'nn....nn....',2:'..nn..'+'..nn..',3:'....nn....nn'}
cloth(m.cube('body',(-5,-4,-4),(10,7,12)),RED,2,2,{1:'mn',3:'x..x',4:'.xx.',5:'x..x'},hem='nmnnmn')
fringe(m,'body',-5,3,8,10,'nx'); fringe(m,'body',-5,3,-4,12,'nxn','z'); fringe(m,'body',5,3,-4,12,'nxn','z')
cloth(m.cube('body',(-5.5,-5,-1),(11,4,7)),IND,2,3,{1:'y.y.',2:'xsxt'},hem='xw')
m.bone('chest',(0,-2,-4),(4,0,0),'body')
cloth(m.cube('chest',(-4,-8,-3),(8,10,6)),CRM,2,5,{4:'hi',5:'..h.',6:'hi',8:'rs'}); 
cloth(m.cube('chest',(-4.5,-9,-3.5),(9,3,7)),GOLD,2,6,{1:'gh.'},hem='nm')   # scarf
m.bone('scarf',(2.5,-6,-3.8),(-5,0,-6),'chest'); s=m.cube('scarf',(-1.5,0,0),(3,7,0)); s.F.stamp(0,0,'mnm\nnnm\nmnm\nggg\nnnm\nmnm\nn.n')
head(m,'chest',(0,-9,-.5),(2,0,0),RED,10,3,3,'on')
arms(m,'chest',4.8,-6,-.5,CRM,((-46,-40,16),(-20,-52,14)),20)
legs(m,'body',3,2,(-2.5,6),3,10,IND,30)
# arch over the back with three lanterns, each hangs from its own bone
m.bone('arch',(0,-4,3),(0,0,0),'body')
for sx in (-1,1):
    wood(m.cube('arch',(-6 if sx<0 else 5,-15,-.5),(1,16,1)),2,1); wood(m.cube('arch',(-5 if sx<0 else 3,-17,-.5),(2,1,1)),3,2); wood(m.cube('arch',(-5.5 if sx<0 else 4.5,-16,-.5),(1,1,1)),3,2)
wood(m.cube('arch',(-3.5,-18,-.5),(7,1,1)),3,4)
lantern(m,'lantern_1','arch',(-4,-16,0),GOLD,3,2); lantern(m,'lantern_2','arch',(0,-17,0),RED,3,3); lantern(m,'lantern_3','arch',(4,-16,0),GRN+'I',3,2)
box(m.cube('body',(-5,-9,2),(10,5,5)),3,RED)
roll(m.cube('body',(-5.5,-8,7),(11,4,4)),GOLD,4)
m.bone('bag_right',(-5.5,-2,3),(0,0,4),'body'); cloth(m.cube('bag_right',(-3,0,-3),(3,5,6)),GRN+'I',2,40,{0:'nm',2:'..x'}); m.bone('bag_left',(5.5,-2,3),(0,0,-4),'body'); cloth(m.cube('bag_left',(0,0,-3),(3,6,6)),GOLD,1,41,{0:'xw',3:'g.'})
if __name__=='__main__': m.build().sheet(40,4,ground=(196,146,88),night=True)
