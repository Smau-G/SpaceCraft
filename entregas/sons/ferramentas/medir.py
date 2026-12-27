# folha de medidas: duracao, espera ate o primeiro ataque, brilho e volume de cada arquivo de um grupo
import json,sys; from lib import *
d=json.load(open(f'part_{sys.argv[1]}.json'))
for i in d['info']:
    x,_=sf.read('pack/assets/spacecraft/sounds/'+i['file']+'.ogg',always_2d=True); x=x.mean(1); e=np.sqrt(S.fftconvolve(x**2,np.ones(441)/441,'same').clip(0)); on=np.flatnonzero(e>e.max()*.25)[0]/SR; X=np.abs(np.fft.rfft(x))**2; f=np.fft.rfftfreq(len(x),1/SR); c=(X*f).sum()/X.sum(); lo=X[f<60].sum()/X.sum()
    fl=[]; 
    if len(x)<.12*SR: fl.append('CURTO')
    if on>.3 and any(k in i['file'] for k in('bite','step','hit','hurt','slam','land','stomp','pop','shoot','ram','shock','zap')): fl.append('ATRASO')
    if lo>.5: fl.append('SUBGRAVE')
    if c<90: fl.append('SURDO')
    print(f"{i['file'].replace('entity/',''):34s} {i['dur']:5.2f}s ataque {on:4.2f} brilho {c:5.0f} rms {20*np.log10(rms(x)):4.0f} {' '.join(fl)}")
