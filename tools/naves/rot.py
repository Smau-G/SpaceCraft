import sys; sys.path.insert(0,'/home/user/ship/tools')
from PIL import Image
from play import play
K=['kill @e[type=!player]','clear @a','time set 2500']
P='{Parts:{name:"SEVERINA",voice:"joker",slots:{bow:"cannon",wings:"delta",engines:"trio",spine:"turret",belly:"booster"},paint:{hull:"teal",stripe:"white",detail:"copper",light:"green",pattern:"marajoara"}}}'
UP=lambda n,p='':[dict(commands=['execute in minecraft:overworld run tp @a 0 -59 12 180 0'],wait=100),dict(commands=['summon spacecraft:%s 0 -60 0 %s'%(n,p or '{}')],wait=15),dict(do=['ride'],wait=6),dict(do=['press sprint'],wait=12),dict(do=['release sprint'],wait=5),dict(do=['press jump'],wait=4),dict(do=['release jump'],wait=150)]
Z=['summon zombie %d -60 %d {NoAI:1b,PersistenceRequired:1b,Silent:1b}'%(x,z) for x,z in((0,-60),(8,-40),(-8,-45))]
B=P.replace('cannon','drill')
def junta(*n,out='/tmp/w.png'):
    a=[Image.open('/home/user/ship/shots/%s.png'%x) for x in n]; W=Image.new('RGB',(1920,sum(x.height for x in a))); y=0
    for x in a: W.paste(x,(0,y)); y+=x.height
    W.resize((1440,W.height*3//4)).save(out)
play('w0',[dict(wait=40)])
