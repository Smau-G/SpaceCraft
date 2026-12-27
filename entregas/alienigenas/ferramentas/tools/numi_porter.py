from numi import *
m=new('numi_porter',256,128)
# gentle giant of the caravan: broad back, tiny head low in front, a house of cargo on top
m.bone('body',(0,2,0)); skin(m.cube('body',(-8,-6,-12),(16,12,26)),2,1)
cloth(m.cube('body',(-9,-7,-10),(18,11,23)),RED,2,2,{1:'mn',3:'x...x..x',4:'.x.x....',5:'..x..xx.',6:'.x.x....',7:'x...x..x',9:'rs'},hem='nnmn')
fringe(m,'body',-9,4,13,18,'nx',L=3); fringe(m,'body',-9,4,-10,18,'nx',L=3); fringe(m,'body',-9,4,-10,23,'nxn','z',3); fringe(m,'body',9,4,-10,23,'nxn','z',3)
cloth(m.cube('body',(-9.5,-8,-6),(19,6,15)),IND,2,3,{1:'y.',3:'.t.y',4:'t.y.'},hem='xw')
m.bone('chest',(0,-1,-11),(14,0,0),'body'); skin(m.cube('chest',(-6,-6,-5),(12,11,8)),2,4); cloth(m.cube('chest',(-6.5,-7,-3),(13,10,5)),GOLD,2,6,{2:'gh',4:'x.',6:'gh'},hem='xw')
m.bone('neck',(0,-3,-4),(-26,0,0),'chest'); skin(m.cube('neck',(-3.5,-3,-6),(7,7,8)),2,5); [lantern(m,'lantern_4','neck',(0,4,-3),GOLD,3,1)]
head(m,'neck',(0,1,-6),(12,0,0),GOLD,10,2,3,'gh')
legs(m,'body',5.5,5,(-8,9),6,17,IND,30)
m.bone('cargo',(0,-8,1),(0,0,0),'body')
box(m.cube('cargo',(-9,-8,-7),(9,8,14)),3,RED); box(m.cube('cargo',(1,-7,-7),(8,7,8)),5,IND); box(m.cube('cargo',(1,-6,2),(8,6,6)),6,GOLD)
box(m.cube('cargo',(-7,-14,-5),(12,6,9)),7,GRN+'I'); roll(m.cube('cargo',(-10,-12,8),(20,5,5)),RED,4); roll(m.cube('cargo',(-8,-16,8),(16,4,4)),IND,4)
for (x,y,z),s,r in (((7,-7,-3),4,RED),((7,-6,5),4,CRM),((-3,-14,-2),5,GOLD)): pot(m,'cargo',(x,y,z),s,r)
for sx in (-1,1): c=m.cube('cargo',(-9.5 if sx<0 else 8.5,-9,-2),(1,16,1)); c.each(lambda X,Y,Z,k:'v' if Y%3 else 'u')
m.bone('arch',(0,-14,0),(0,0,0),'cargo')
for z in (-6,5):
    for sx in (-1,1): wood(m.cube('arch',(-8.5 if sx<0 else 7.5,-9,z),(1,18 if z<0 else 17,1)),2,1)
wood(m.cube('arch',(-9,-10,-6.2),(18,1,1)),3,2); wood(m.cube('arch',(-9,-10,5.2),(18,1,1)),3,2)
m.bone('awning',(0,-10,0),(0,0,0),'arch'); a=cloth(m.cube('awning',(-9.5,-1,-8),(19,1,15)),GOLD,3,8)
for z in range(15):
    for x in range(19): a.T.set(x,z,(RED[2] if (z+x)%9 else RED[3]) if (x//3)%2 else (CRM[3] if (z*2+x)%7 else CRM[4])); a.D.set(x,z,RED[1] if (x//3)%2 else CRM[2])
for z,k in ((-8,'F'),(7,'B')):
    c=m.cube('awning',(-9.5,0,z),(19,3,0)); [c.F.rect(x,0,1,3 if (x%3)==1 else 2,RED[2] if (x//3)%2 else CRM[3]) for x in range(19)]
lantern(m,'lantern_1','arch',(-8,-9,-6),RED,3,1); lantern(m,'lantern_2','arch',(8,-9,-6),GOLD,3,1); lantern(m,'lantern_3','arch',(8,-9,6),GRN+'I',3,1)
p='body'
m.bone('tail',(0,-3,14),(28,0,0),'body'); skin(m.cube('tail',(-1.5,-1,-1),(3,8,2)),2,60); t=m.cube('tail',(-2,7,-1.5),(4,3,3)); cloth(t,RED,2,61,{0:'nm'})
if __name__=='__main__': m.build().sheet(78,-6,ground=(196,146,88))
