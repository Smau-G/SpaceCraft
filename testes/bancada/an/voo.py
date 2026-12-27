import csv,sys,numpy as np
R=list(csv.reader(open(sys.argv[1]))); ms=np.array([float(r[1]) for r in R]); s=[r[2] for r in R]; tela={r[3] for r in R}
print(len(R),'quadros media %.1f p99 %.1f pior %.1f'%(ms[1:].mean(),np.percentile(ms[1:],99),ms[1:].max()),'telas',tela)
print('quadros >100ms:',[(i,s[i],round(ms[i]),R[i][11],R[i][13]) for i in range(1,len(R)) if ms[i]>100][:40])
P=np.array([[float(x) for x in r[4:7]] for r in R]); Q=np.array([[float(x) for x in r[7:11]] for r in R])
for i in range(1,len(R)):
    if s[i]!=s[i-1]:
        ang=np.degrees(2*np.arccos(np.clip(np.abs((Q[i]*Q[i-1]).sum(1-1) if 0 else abs(np.dot(Q[i],Q[i-1]))),0,1)))
        d=np.linalg.norm(P[i]-P[i-1]); v=np.median(np.linalg.norm(np.diff(P[max(0,i-12):i],axis=0),axis=1)); print('TROCA',i,s[i-1],'->',s[i],'ms',ms[i-1:i+4].round(),'salto camera',round(d,3),'normal',round(v,3),'giro graus',round(float(ang),2),'montado',R[i][14])
