from reg import *
import sys
def disco(w,wav,pt,en,comp_,tpt,ten):
    x=load(wav,False); 
    p=OUT+'sounds/music/'; os.makedirs(p,exist_ok=True); sf.write(f'/tmp/{w}.wav',x,SR,subtype='PCM_24'); os.system(f'ffmpeg -v error -y -i /tmp/{w}.wav -map_metadata -1 -c:a libvorbis -q:a 5 {p}{w}.ogg')
    mo=x.mean(1); sf.write(f'/tmp/{w}m.wav',limit(mo*db(-16-lufs(mo)),-1.5),SR,subtype='PCM_24'); os.makedirs(p+'disc',exist_ok=True); os.system(f'ffmpeg -v error -y -i /tmp/{w}m.wav -map_metadata -1 -c:a libvorbis -q:a 4 {p}disc/{w}.ogg')
    REG['music.'+w]={'sounds':[{'name':'spacecraft:music/'+w,'stream':True}]}; REG['music_disc.'+w]={'sounds':[{'name':'spacecraft:music/disc/'+w,'stream':True}]}
    D_='/home/user/work/pack/data/spacecraft/jukebox_song/'; os.makedirs(D_,exist_ok=True); L=round(len(x)/SR,1)
    json.dump({'sound_event':'spacecraft:music_disc.'+w,'description':{'translate':'jukebox_song.spacecraft.'+w},'length_in_seconds':L,'comparator_output':comp_},open(D_+w+'.json','w'),indent=1)
    PT['jukebox_song.spacecraft.'+w]='SpaceCraft - '+tpt; EN['jukebox_song.spacecraft.'+w]='SpaceCraft - '+ten
    PT['item.spacecraft.music_disc_'+w]='Disco de Música'; EN['item.spacecraft.music_disc_'+w]='Music Disc'
    for f,s in ((w,True),('disc/'+w,False)): INFO.append(dict(id=('music.' if s else 'music_disc.')+w,file='music/'+f,dur=L,loop=False,stereo=s,why='Sinfonia de '+pt+(' (estéreo, tocada no mundo)' if s else ' (mono, para a jukebox ter distância)')))
disco('moon','out/music_moon.wav','Lua','Moon',3,'Mar da Tranquilidade','Sea of Tranquility')
disco('mars','out/music_mars.wav','Marte','Mars',5,'Vales Marineris','Valles Marineris')
disco('venus','out/music_venus.wav','Vênus','Venus',4,'Acima das Nuvens','Above the Clouds')
disco('europa','out/music_europa.wav','Europa','Europa',6,'O Canto que Vem de Baixo','The Song from Below')
for l in sorted(set(open('moonmusic.py').read().split())) : pass
exec(open('used_probe.py').read()) if os.path.exists('used_probe.py') else None
for u in glob.glob('used_*.json'): USED.update(json.load(open(u)))
os.makedirs(OUT+'sounds/music',exist_ok=True); os.system(f'ffmpeg -v error -y -f lavfi -i anullsrc=r=44100:cl=mono -t 0.5 -c:a libvorbis {OUT}sounds/music/uncharted.ogg')
REG['music_disc.uncharted']={'sounds':[{'name':'spacecraft:music/uncharted','stream':True}]}
json.dump({'sound_event':'spacecraft:music_disc.uncharted','description':{'translate':'jukebox_song.spacecraft.uncharted'},'length_in_seconds':211,'comparator_output':15},open('/home/user/work/pack/data/spacecraft/jukebox_song/uncharted.json','w'),indent=1)
for a,b,c in [('jukebox_song.spacecraft.uncharted','SpaceCraft - Sinfonia de um mundo sem mapa','SpaceCraft - Symphony of an uncharted world'),('jukebox_song.spacecraft.uncharted.of','SpaceCraft - Sinfonia de %s','SpaceCraft - Symphony of %s'),('item.spacecraft.music_disc_uncharted','Disco de Música','Music Disc'),('item.spacecraft.music_disc_uncharted.from','SpaceCraft - Sinfonia de %s','SpaceCraft - Symphony of %s')]: PT[a]=b; EN[a]=c
USED=set(u for u in USED if not u.startswith('out/')); 
json.dump(dict(reg=REG,pt=PT,en=EN,info=INFO,used=sorted(USED)),open('part_zmusic.json','w'),ensure_ascii=False)
