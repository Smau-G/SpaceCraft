import numpy as np, math
_T=np.random.RandomState(7).rand(16,16,16)
def noise(x,y,z):
    q=[int(math.floor(v)) for v in(x,y,z)]; f=[v-i for v,i in zip((x,y,z),q)]; f=[t*t*(3-2*t) for t in f]; s=0
    for i in(0,1):
        for j in(0,1):
            for k in(0,1): s+=_T[(q[0]+i)%16,(q[1]+j)%16,(q[2]+k)%16]*(f[0] if i else 1-f[0])*(f[1] if j else 1-f[1])*(f[2] if k else 1-f[2])
    return s
