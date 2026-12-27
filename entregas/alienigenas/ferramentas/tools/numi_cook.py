from numi import *
m=new('numi_cook',128,128)
# round, low, a whole kitchen on its back
m.bone('body',(0,13,0)); skin(m.cube('body',(-5,-4,-5),(10,8,14)),2,1)
cloth(m.cube('body',(-6,-5,-4),(12,8,13)),GRN+'I',2,2,{1:'x.',3:'..n.',4:'.nxn',5:'..n.'},hem='xw'); fringe(m,'body',-6,3,9,12,'xn'); fringe(m,'body',-6,3,-4,13,'xn','z'); fringe(m,'body',6,3,-4,13,'xn','z')
m.bone('chest',(0,-2,-4),(3,0,0),'body'); cloth(m.cube('chest',(-5,-7,-4),(10,10,7)),RED,2,5,{2:'n.'}); 
ap=cloth(m.cube('chest',(-3.5,-5,-4.6),(7,8,1)),CRM,3,7,{1:'qq',6:'q.'}); ap.F.stamp(1,3,'i.jj\nihji'); cloth(m.cube('chest',(-5.5,-8,-4.5),(11,3,8)),CRM,2,6,{1:'gh'},hem='wx')
head(m,'chest',(0,-8,-1),(4,0,0),CRM,10,2,3,'hi')
arms(m,'chest',5.8,-5,-1,RED,((-58,-34,12),(-30,-60,8)),20)
legs(m,'body',3.8,3,(-2.5,6.5),4,8,RED,30)
# stove and pot
def iron(c,lv=0):
    T=('#23232B','#363743','#50525F','#747886'); m.pal.update(zip('6789',T)); c.each(lambda X,Y,Z,k:'9' if k=='T' else '6' if k=='D' else '6789'[max(0,min(3,1+(Y==0)*2+(X==0)-(Y>=c.s[1]-1)+((X+Y*3+Z)%8==0)))]); return c
m.bone('stove',(0,-5,3),(0,0,0),'body'); st=iron(m.cube('stove',(-4.5,-5,-4),(9,5,8)))
for k in 'BRL': st.faces[k].stamp(2,1,'6666\n1231\n2342'[:14])
m.bone('pot',(0,-5,0),(0,0,0),'stove'); po=iron(m.cube('pot',(-4,-6,-4),(8,6,8))); rm=iron(m.cube('pot',(-4.5,-7,-4.5),(9,1,9))); 
rm.T.rect(1,1,7,7,'l'); rm.T.stamp(1,1,'llmmmll\nlmnnmml\nmnGHnml\nmnHnnjm\nlmnnjim\nlmmnmml\nllmmlll')
for sx in (-1,1): iron(m.cube('pot',(-6 if sx<0 else 4,-5,-1),(2,1,2)))
m.bone('spoon',(1.5,-6,1),(-20,0,24),'pot'); wood(m.cube('spoon',(-.5,-8,-.5),(1,10,1)),3,3)
m.bone('chimney',(-2.5,-4,4.5),(-6,0,0),'stove'); iron(m.cube('chimney',(-1,-13,-1),(2,13,2))); iron(m.cube('chimney',(-1.5,-15,-1.5),(3,2,3)))
m.bone('weapon',(0,1,0),(70,0,0),'hand_right'); wood(m.cube('weapon',(-.5,-9,-.5),(1,12,1)),3,5); l=wood(m.cube('weapon',(-1.5,-12,-1),(3,3,2)),3,6); l.F.stamp(1,1,'B')
lantern(m,'lantern_1','stove',(5,-4,3.5),GOLD,3,1)
for i,(x,r) in enumerate(((-6.5,RED),(-6.5,GOLD))): pot(m,'body',(-7.5,2+0*i,-1+5*i),4,r)
m.bone('bag_left',(6,-3,3),(0,0,-3),'body'); cloth(m.cube('bag_left',(0,0,-4),(3,6,8)),CRM,1,41,{1:'g.',3:'.r'})
if __name__=='__main__': m.build().sheet(44,4,ground=(196,146,88))
