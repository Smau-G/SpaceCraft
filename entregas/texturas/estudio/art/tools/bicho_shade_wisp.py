from bicho import *
P=dict(a='#0B1430',b='#14264F',c='#1F4180',d='#3068AE',e='#4F96D0',f='#86C6E8',g='#C2EBF6',h='#F2FFFF',
 k='#060A1C',A='#3E6FA8',B='#6FA9D6',C='#A9D8EE',D='#DDF6FC',E='#FFFFFF')
m=Model('shade_wisp',128,64,P,['abcdefgh','ABCDE'])
# x = nothing solid, only a film of blue light (the glow layer is additive, so this is real translucency)
m.g=dict(x='#0C2C58',y='#091F40',e='#04101C',f='#0A2032',g='#143648',h='#3C90A8',B='#0A2C48',C='#16465E',D='#2C6C84',E='#5CB0C4')
# --- hood: soft folds, open in front
m.bone('head',(0,2,0),(6,0,0))
H=m.cube('head',(-4,-7,-4),(8,7,8))
H.T.stamp(0,0,'''
cdeddeec
ddedfede
ddefeeed
edefeede
eeffeede
deffgeed
effggffe
fgghhggf''')
H.F.stamp(0,0,'''
fgghhggf
ggfeefgg
gd____dg
fc____cf
fc____cf
ed____de
edd__dde''')
H.L.stamp(0,0,'''
gffeeddc
gfeeeddc
gfedeedc
fedcdeed
feddccde
ededdccd
dxedxdcx''')
H.R.stamp(0,0,'''
cddeeffg
cddeeefg
cdeedefg
deedcdef
edccddef
dccddede
xcdxdexd''')
H.B.stamp(0,0,'''
cdeffedc
ddeeedcd
cdedddcc
cdedcddc
ccddcdcc
cdcdccdc
xdcxdcxd''')
H.D=None if False else H.D
face=m.cube('head',(-3,-6,-3.5),(6,6,1)); 
for k,f in face.faces.items(): f.rect(0,0,f.w,f.h,'k')
face.F.stamp(0,0,'''
kkkkkk
kkkkkk
hkkkkh
hhkkhh
fhkkhf
kbkkbk''')
# hood tip drags behind
m.bone('hood_tip',(0,-5.4,2.5),(-14,0,0),'head')
t=m.cube('hood_tip',(-3,-1.5,0),(6,4,5))
t.T.stamp(0,0,'ddeedd\ncdefdd\ndeefed\ndeffed\neefgfe'); t.B.stamp(0,0,'edeede\ncdcddc\ncccdcc\nbccccb'); t.D.rect(0,0,6,5,'b')
t.L.stamp(0,0,'fedee\nedded\nddcdc\ncdccc'); t.R.stamp(0,0,'eedef\ndedde\ncdcdd\ncccdc')
m.bone('hood_tip_2',(0,.3,4.5),(-34,0,0),'hood_tip')
t=m.cube('hood_tip_2',(-1.5,-1,0),(3,2,5))
t.T.stamp(0,0,'fge\nefd\ndec\nded\ncdc'); t.D.rect(0,0,3,5,'b'); t.L.stamp(0,0,'dedef\nccdde'); t.R.stamp(0,0,'fedde\nedcdc'); t.B.stamp(0,0,'fhf\nege')
# --- veil: drawn as hanging folds. rows from the top, x/y film, '_' open air
def V(c,t,face): c.faces[face].stamp(0,0,t)
up10='''
fdcedcfdce
edcedcfdcd
edcedbedcd
edxedbedxd
dcxecxexxd
dxxecxexyd
dxyexxexyd
dxyexyexyc
cxydxydxyc
cyydyydyyc'''
lo10='''
cyydyydyyc
cyyexydyxd
dxyexydyxd
exydxyeyyd
dxydyyexyc
fyyexydyyd
exyfyyeyye
_yyeyyf_yf
_yyg_yg_yg
__yf_yh__h
___h_y____'''
W=dict(back=(0,3.5,14),front=(0,-3.5,-12))
m.bone('veil_back',(0,1.5,3.5),(13,0,0)); c=m.cube('veil_back',(-5,0,0),(10,10,0)); V(c,up10,'F')
m.bone('veil_back_lower',(0,10,0),(12,0,0),'veil_back'); c=m.cube('veil_back_lower',(-5,0,0),(10,11,0)); V(c,lo10,'F')
sd_u='''
dcedcfde
dcedcfdd
cbedcedd
cxedxedc
cxexyexc
dxexyexd
dxdyydxd
cydyydyc
cydyydyc
cydyydyc'''
sd_l='''
cydyydyc
cyexydyd
dxexydyd
dxeyyexd
exdyyexe
dyeyyfye
eyfyyeyf
fyey_gyg
gyf__fyh
hyg__hy_
_yh__yy_'''
SU=SL=None
for n,sx in (('r',-1),('l',1)):
    m.bone('veil_side_'+n,(sx*3.8,1.5,0),(0,0,-sx*11)); 
    c=m.cube('veil_side_'+n,(0,0,-4),(0,10,8)); V(c,sd_u,'R')
    m.bone('veil_side_%s_lower'%n,(0,10,0),(0,0,-sx*8),'veil_side_'+n)
    c=m.cube('veil_side_%s_lower'%n,(0,0,-4),(0,11,8)); V(c,sd_l,'R')
# front curtains, parted: the ice shows between them
fu='''
gfe
gfe
fge
fed
fex
gex
fex
eex
fey
edy'''
fl='''
edy
fey
fex
gex
fey
gfy
f_y
h_f
__g
__h
___'''
for n,sx in (('r',-1),('l',1)):
    m.bone('veil_front_'+n,(sx*5,1.5,-3.5),(-12,0,-sx*3)); mi=sx>0
    f=lambda t:t if not mi else '\n'.join(r[::-1] for r in t.strip().split('\n'))
    c=m.cube('veil_front_'+n,(0 if sx<0 else -3,0,0),(3,10,0)); V(c,f(fu),'F')
    m.bone('veil_front_%s_lower'%n,(0,10,0),(-9,0,0),'veil_front_'+n)
    c=m.cube('veil_front_%s_lower'%n,(0 if sx<0 else -3,0,0),(3,11,0)); V(c,f(fl),'F')
# --- heart of ice
m.bone('crystals',(0,11,0),(0,20,0))
m.bone('crystal_core',(0,0,0),(0,25,8),'crystals')
c=m.cube('crystal_core',(-1.5,-3.5,-1.5),(3,7,3))
for k,t in dict(F='DEC\nECB\nDCB\nEDB\nCDC\nBCA\nBBA',L='CBA\nBBA\nCAA\nCBA\nBBA\nBAA\nAAB',R='DCB\nCCB\nCBA\nDBA\nBCB\nBBA\nABA',B='CDB\nDCB\nCBA\nCCB\nBCA\nBBA\nABA').items(): c.faces[k].stamp(0,0,t)
c.T.stamp(0,0,'DED\nEED\nDDC'); c.D.rect(0,0,3,3,'A')
c=m.cube('crystal_core',(-.5,-5.5,-.5),(1,11,1))
for k in 'FBRL': c.faces[k].stamp(0,0,'E\nD\n_\n_\n_\n_\n_\n_\n_\nC\nB')
c.T.set(0,0,'E'); c.D.set(0,0,'B')
sh=None
for i in range(4):
    m.bone('crystal_%d'%(i+1),(0,(-3.5,1.5,-1,3)[i],0),(0,i*90,0),'crystals')
    c=m.cube('crystal_%d'%(i+1),(-.5,-2,-4.5),(1,4,1),share=sh)
    if not sh:
        sh=c
        for k in 'FL': c.faces[k].stamp(0,0,'E\nD\nC\nB')
        for k in 'BR': c.faces[k].stamp(0,0,'D\nC\nB\nA')
        c.T.set(0,0,'E'); c.D.set(0,0,'A')
m.build().sheet(span=36,cy=8,ground=(64,66,78),night=True)
