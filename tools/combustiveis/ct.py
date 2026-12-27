# acha na folha conectada qual quadro tem moldura em cada lado
import numpy as np
from PIL import Image
im=np.asarray(Image.open('/root/cr/assets/create/textures/block/railway_casing_connected.png').convert('RGB')).astype(int)
def gold(p): return (p[...,0]>p[...,2]+45)
for j in range(8):
    r=[]
    for i in range(8):
        t=im[j*16:j*16+16,i*16:i*16+16]; g=gold(t)
        r.append(''.join(c if v>.8 else '-' for c,v in zip('LRTB',(g[2:14,0].mean(),g[2:14,15].mean(),g[0,2:14].mean(),g[15,2:14].mean()))))
    print(j,r)
