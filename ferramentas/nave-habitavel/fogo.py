"""Fogo da descida: 64x64, repete nos quatro lados, linguas verticais desenhadas pixel a pixel em 4 tons."""
import random
from PIL import Image
random.seed(8); N=64
h=[[0]*N for _ in range(N)]
for _ in range(74):
    x=random.randrange(N); y=random.randrange(N); n=random.randrange(12,34); w=random.choice((1,1,2,3)); s=random.choice((1,1,2,3))
    for i in range(n):
        k=1-abs(i-n*.62)/(n*.62)      # lingua: engrossa perto da base e afina em cima
        if random.random()<.28: x+=random.choice((-1,1))
        for j in range(max(1,round(w*k+.4))): 
            a,b=(x+j)%N,(y+i)%N; h[b][a]=min(4,max(h[b][a],s if j==0 or k>.5 else 1))
        if s==3 and k>.6: h[(y+i)%N][(x-1)%N]=max(h[(y+i)%N][(x-1)%N],2); h[(y+i)%N][(x+w)%N]=max(h[(y+i)%N][(x+w)%N],1)
C=[(0,0,0,0),(150,38,14,255),(236,98,24,255),(255,196,84,255),(255,240,196,255)]
im=Image.new('RGBA',(N,N))
for y in range(N):
    for x in range(N): im.putpixel((x,y),C[h[y][x]])
im.save('/home/user/spacecraft/src/main/resources/assets/spacecraft/textures/environment/ship_fire.png'); im.resize((512,512),0).save('/tmp/fogo.png')
