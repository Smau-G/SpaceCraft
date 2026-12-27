from lib import *
@functools.lru_cache(None)
def I(k):
    T={'piano':(VC+'Chordophones/Zithers/Grand Piano, Steinway B/Sus/*.wav',0,'vl2'),'pianof':(VC+'Chordophones/Zithers/Grand Piano, Steinway B/Sus/*.wav',0,'vl3'),
    'cello':(VS+'Strings/Cello Section/susvib/*.wav',12,'v1'),'cellof':(VS+'Strings/Cello Section/susvib/*.wav',12,'v3'),'viola':(VS+'Strings/Viola Section/susvib/*.wav',12,'v1'),'violaf':(VS+'Strings/Viola Section/susvib/*.wav',12,'v2'),
    'violin':(VS+'Strings/Violin Section/susVib/*.wav',12,'v1'),'violinf':(VS+'Strings/Violin Section/susVib/*.wav',12,'v2'),'bass':(VS+'Strings/Solo Contrabass/SusVib/*.wav',12,'v1'),'horn':(VS+'Brass/F Horn/sus/*.wav',12,'v1|v2'),'hornf':(VS+'Brass/F Horn/sus/*.wav',12,'v3'),
    'harp':(VS+'Strings/Harp/*.wav',0,None),'chime':(VC+'Idiophones/Struck Idiophones/Hand Chimes/*main.wav',12,None),'vibow':(VC+'Idiophones/Struck Idiophones/Vibraphone/Bowed/*.wav',12,None),
    'strum':(VC+'Chordophones/Composite Chordophones/Strumstick/Finger/*.wav',12,'vl2'),'strumf':(VC+'Chordophones/Composite Chordophones/Strumstick/Finger/*.wav',12,'vl3'),'bpizz':(VS+'Strings/Solo Contrabass/Pizz/*.wav',12,'v1'),'psalt':(VC+'Chordophones/Zithers/Psaltery, Bowed and Plucked/LongBow/*.wav',12,None),
    'organ':(VC+'Aerophones/Edge-blown Aerophones/Pipe Organ/Quiet/*.wav',12,None),'flute':(VS+'Woodwinds/Flute/susvib/*.wav',12,None),'clar':(VS+'Woodwinds/Clarinet/susLong/*.wav',12,'v1'),'tuba':(VS+'Brass/Tuba/sus/*.wav',12,'v1'),'trom':(VS+'Brass/Tenor Trombone/sus/*.wav',12,'v1'),
    'celtrem':(VS+'Strings/Cello Section/trem/*.wav',12,'v1'),'vlasp':(VS+'Strings/Viola Section/spic/*.wav',12,None),'celsp':(VS+'Strings/Cello Section/spic/*.wav',12,None),'glock':(VC+'Idiophones/Struck Idiophones/Glockenspiel/*.wav',None,None),'kalimba':(VC+'Idiophones/Plucked Idiophones/Kalimba, Kenya/*.wav',None,None)}
    p,s,f=T[k]; i=Inst(p,s,filt=f); i.oneshot=k in('piano','pianof','harp','chime','strum','strumf','bpizz','vlasp','celsp','glock','kalimba'); return i
