from bicho import *
P=dict(a='#1F4A66',b='#3A7590',c='#6BA8BA',d='#A4D2DA',e='#D6F0F0',f='#F6FFFC',o='#1C8FA8',p='#4CE0EC',q='#C8FFFA',k='#0C1A26')
m=Model('lantern_shoal',32,32,P,['abcdef','opq']); m.g=dict(o='#0E5A70',p='#3CC8DC',q='#C8FFFA')
m.bone('body',(0,20,0))
# leaf-shaped body: tall, one bone showing through
b=m.cube('body',(-1,-3,-4),(2,5,6))
b.L.stamp(0,0,'cdeedc\ndkcdcd\nedbbbb\nddcdcd\nbcccbb'); b.R.stamp(0,0,'cdeedc\ndcdckd\nbbbbde\ndcdcdd\nbbcccb'); b.T.stamp(0,0,'cc\ndd\nee\nee\ndd\ncc'); b.D.stamp(0,0,'bb\ncc\nbb\ncc\nbb\naa'); b.F.stamp(0,0,'de\ncd\nbb\ncd\nbc'); b.B.stamp(0,0,'cd\nbc\nab\nbc\nab')
s=m.cube('body',(-1,-4,-2),(2,1,3)); s.fill('abcdef',3,2)
n=m.cube('body',(-.5,-1,-6),(1,2,2)); n.fill('abcdef',4,3)
# lantern on a stalk under the chin
m.bone('lantern',(0,1.5,-3),(-25,0,0),'body')
st=m.cube('lantern',(-.5,-1,-1),(1,3,1)); st.fill('abcdef',2,1,ks='FBRLTD')
L=m.cube('lantern',(-1,2,-1.5),(2,2,2)); 
for k in 'FBRLTD': L.faces[k].stamp(0,0,'qp\npo')
# rear: tail leaf in two parts
m.bone('tail_1',(0,-.5,2),(0,0,0),'body'); t=m.cube('tail_1',(-.5,-1.5,0),(1,3,3)); t.L.stamp(0,0,'dcc\nbbc\ncbb'); t.R.stamp(0,0,'ccd\ncbb\nbbc'); t.T.rect(0,0,1,3,'d'); t.D.rect(0,0,1,3,'b')
m.bone('tail_2',(0,0,3),(0,0,0),'tail_1'); f=m.cube('tail_2',(0,-3,0),(0,6,4)); f.R.stamp(0,0,'edc.\n.dcc\n..cb\n..cb\n.dcc\nedc.')
d=m.cube('body',(0,-7,-2),(0,3,5)); d.R.stamp(0,0,'e.d..\nddcd.\nccbcc')
for n_,sx in (('right',-1),('left',1)):
    m.bone('fin_'+n_,(sx,0,-1),(0,sx*35,sx*25),'body'); x=m.cube('fin_'+n_,(0,-1,0),(0,3,3)); x.R.stamp(0,0,'.de\ncdd\n.cd')
if __name__=='__main__': m.build().sheet(20,19,ground=(60,90,110),night=True)
