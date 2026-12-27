"""Texturas e modelos do casco da nave habitavel. Tudo em 16 px por bloco, sem redimensionar nada."""
import json, os
from PIL import Image
R='/home/user/spacecraft/src/main/resources/'
A=R+'assets/spacecraft/'
T=A+'textures/block/'
hx=lambda s:tuple(int(s[i:i+2],16) for i in (0,2,4))+(255,)
# do escuro ao claro; sombra puxa para o azul, luz para o quente
DARK=[hx(c) for c in ('14161d','1c1f28','262a34','313640','3d434d','4d545e','656c74')]
WHITE=[hx(c) for c in ('3c424e','6b727c','8f959b','aeb2b4','c6c8c6','d9d9d4','ebe9e2')]
OR=[hx(c) for c in ('7a3416','b5561c','f08a2e','ffc066','fff0c0')]
YE=[hx(c) for c in ('8a5a12','c98a1c','eab02e','f8d060')]
LT=[hx(c) for c in ('8fb8c8','d8f4ff','ffffff')]

class Im:
    def __init__(s,w,h,c): s.i=Image.new('RGBA',(w,h),c); s.w=w; s.h=h
    def p(s,x,y,c): s.i.putpixel((x%s.w,y%s.h),c)
    def r(s,x,y,w,h,c):
        for j in range(h):
            for i in range(w): s.p(x+i,y+j,c)

def plate(m,P,x,y,w,h,t,style=''):
    """Chapa com junta escura a direita e embaixo, fio de luz em cima e a esquerda, sombra do outro lado."""
    m.r(x,y,w,h,P[t]); 
    m.r(x+w-1,y,1,h,P[0]); m.r(x,y+h-1,w,1,P[0])
    W,H=w-1,h-1
    m.r(x,y,W,1,P[min(6,t+1)]); m.r(x,y,1,H,P[min(6,t+1)])
    m.r(x+W-1,y+1,1,H-1,P[t-1]); m.r(x+1,y+H-1,W-1,1,P[t-1])
    if 'c' in style: # cantos cortados
        for a,b in ((x,y),(x+W-1,y),(x,y+H-1),(x+W-1,y+H-1)): m.p(a,b,P[0])
    if 'r' in style: # rebites com ponto de luz
        for a,b in ((x+2,y+2),(x+W-4,y+2),(x+2,y+H-4),(x+W-4,y+H-4)): m.p(a,b,P[min(6,t+2)]); m.p(a+1,b+1,P[max(0,t-2)])
    if 'v' in style: # grelha
        for k in range(y+3,y+H-3,3): m.r(x+3,k,W-6,1,P[0]); m.r(x+3,k+1,W-6,1,P[min(6,t+1)])
    if 'h' in style: # escotilha rebaixada
        a,b,c,d=x+3,y+3,W-6,H-6
        m.r(a,b,c,d,P[t-1]); m.r(a,b,c,1,P[0]); m.r(a,b,1,d,P[0]); m.r(a,b+d-1,c,1,P[min(6,t+1)]); m.r(a+c-1,b,1,d,P[min(6,t+1)])
        m.r(a+c-4,b+d//2,2,1,P[min(6,t+2)])
    if 'k' in style: # calha horizontal
        m.r(x+1,y+H//2,W-2,1,P[0]); m.r(x+1,y+H//2+1,W-2,1,P[min(6,t+1)])
    if 'd' in style: # desgaste: riscos curtos na borda de cima
        m.r(x+4,y+1,3,1,P[min(6,t+1)]); m.r(x+W-7,y+1,2,1,P[min(6,t+1)]); m.r(x+3,y+H-2,4,1,P[max(0,t-2)])

