"""Tela do painel de comando, no estilo latao e ponteiros da mesa de trajetoria."""
import sys; sys.path.insert(0,'/home/user/hab/est/art/tools')
import tela
from tela import *
tela.W,tela.H=512,320
L=sys.argv[1]
TX=dict(COMB='FUEL',AR='AIR',FORCA='FE',CASCO='HULL',PESO='WEIGHT',TANQUE='TANKS',PORTA='DOOR') if L else {}
s=S(); s.im=Image.new('RGBA',(512,320),(0,0,0,0))
w,h=324,212; plateB(s,0,0,w,h,21)
# mapa em papel azul
x,y,pw,ph=10,10,200,192
s.r(x-2,y-2,pw+4,ph+4,B['k']); s.r(x-1,y-1,pw+2,ph+2,B['d'])
q=random.Random(6); s.r(x,y,pw,ph,'#1F4468')
for _ in range(460):
    a,b,l=q.randrange(pw-5),q.randrange(ph),q.randint(2,5)
    for i in range(l): s.p(x+a+i,y+b,q.choice(('#214870','#1D4062')))
for i in range(0,pw,14): s.r(x+i,y,1,ph,'#2C5880')
for j in range(0,ph,14): s.r(x,y+j,pw,1,'#2C5880')
for a,b in ((x+4,y-3),(x+pw-16,y-3),(x+4,y+ph-4),(x+pw-16,y+ph-4)): s.r(a,b,12,7,B['k']); s.r(a+1,b+1,10,5,'#B08A3C'); s.r(a+1,b+1,10,1,'#E8CC7C'); s.r(a+1,b+5,10,1,'#6E5220')
# instrumentos: rosto sem ponteiro, o jogo gira o ponteiro
def face(cx,cy,r,red,label,nd,mk):
    tela_dial(s,cx,cy,r,red,label,nd,mk)
def tela_dial(s,cx,cy,r,red,label,nd,mk):
    label=TX.get(label,label)
    keep=S.p
    # desenha o mostrador inteiro e apaga o ponteiro repintando so o miolo
    t=S(); t.im=Image.new('RGBA',(512,320),(0,0,0,0)); dial(t,cx,cy,r,0,mk,red,'',ndiv=nd,needle='#E2DBC2')
    s.im.alpha_composite(t.im); s.tiny(cx-len(label)*2+1,cy+r//2-1,label,'#6A6250')
    s.r(cx-3,cy-3,7,7,CRE[2])
    for i in range(3): s.p(cx-r//2-i+1,cy-r//2+i-1,'#FFFFFF')
face(240,35,21,(0,.2),'COMB',10,5); face(290,35,21,(0,.5),'AR',10,5)
face(236,79,17,(0,.15),'FE',8,4)
# caixa de lampadas
s.r(258,62,56,37,B['k']); s.r(259,63,54,35,B['d']); s.r(260,64,52,33,B['m'])
for i,t_ in enumerate(('CASCO','PESO','TANQUE','PORTA')): s.tiny(272,66+i*8,TX.get(t_,t_),'#E8E2CC')
# visor de recado
s.r(217,103,98,60,B['k']); s.r(218,104,96,58,'#1E2022'); s.r(218,104,96,1,'#0E0F10'); s.r(218,161,96,1,'#34383A')
# base do botao
s.r(217,167,98,35,B['k']); s.r(218,168,96,33,B['d']); s.r(219,169,94,31,B['m'])
for a,b in ((221,171),(308,171),(221,195),(308,195)): s.st(a-1,b-1,'.kk.\nkhlk\nklmk\n.kk.',BR)
# ---- pecas soltas, a direita de x = 330
def lampAt(X,Y,on,c): lamp(s,X,Y,on,c)
for i,(on,c) in enumerate(((1,'g'),(1,'r'),(1,'a'),(0,'g'))): lampAt(332+i*8,2,on,c)
def button(X,Y,kind):
    f={'on':('#FF9A5A','#E0632A','#B0441A'),'hi':('#FFC08A','#F07A3A','#C8541E'),'off':('#8A7A6A','#6A5A4C','#4C3E32')}[kind]
    s.r(X+1,Y,78,24,B['k']); s.r(X,Y+1,80,22,B['k']); s.r(X+1,Y+1,78,22,BR['m']); s.r(X+1,Y+1,78,1,BR['h']); s.r(X+1,Y+2,1,21,BR['l']); s.r(X+1,Y+22,78,1,BR['d'])
    s.r(X+3,Y+3,74,18,B['k']); s.r(X+4,Y+4,72,16,f[1]); s.r(X+4,Y+4,72,2,f[0]); s.r(X+4,Y+4,1,16,f[0]); s.r(X+4,Y+17,72,3,f[2]); s.r(X+75,Y+5,1,15,f[2])
for i,k in enumerate(('on','hi','off')): button(332,12+i*26,k)
# corpos no mapa: circulo riscado, tres tamanhos; e o sol
def body(X,Y,r,sel):
    wh='#DCE8EC' if not sel else '#FFB060'
    s.disc(X+8,Y+8,r,lambda dx,dy,d,r=r:wh if d>r-1 or dx+dy>r*.35 and (dx-dy)%2==0 else '#1F4468')
for i,r in enumerate((3,4,6)):
    for k in (0,1): body(332+i*18,92+k*18,r,k)
s.disc(332+54+8,92+8,6,lambda a,b,d:'#DCE8EC' if d>5 or (a+b)%3==0 else None)
# marcador da nave
s.st(410,92,'....k....\n...kok...\n...kok...\n..kohok..\n..kohok..\n.koohook.\nkoookoook\nkokk.kkok\n.k.....k.',{'k':'#17120E','o':'#F08A2E','h':'#FFE0A0'})
out='/home/user/spacecraft/src/main/resources/assets/spacecraft/textures/gui/ship_helm'+L+'.png'
os.makedirs(os.path.dirname(out),exist_ok=True); s.im.save(out); s.im.resize((1536,960),Image.NEAREST).save('/tmp/painel.png')
