exec(open('/tmp/a2.py').read().split("# caca contra")[0])
import subprocess
def cena(n,ts,cols=3,crop="crop=800:600:240:20"):
    fs=[]
    for i,t in enumerate(ts):
        o=f'/tmp/c_{n}_{i}.png'; subprocess.run(['ffmpeg','-v','error','-y','-ss',str(t),'-i',f'/home/user/spacecraft/run/filmes/{n}.mp4','-frames:v','1','-vf',crop,o]); 
        import os
        if os.path.exists(o): fs.append(Image.open(o))
    w,h=fs[0].size; o=Image.new('RGB',(w*cols,h*-(-len(fs)//cols)))
    for i,f in enumerate(fs): o.paste(f,(i%cols*w,i//cols*h))
    return o
if __name__=='__main__':
    luta('m1','carcara','cannon','missile','hawk 1 -26 0 -',[dict(do=['press attack'],wait=40),dict(do=['key R'],wait=60),dict(do=['key R'],wait=60),dict(do=['key R'],wait=60),dict(do=['key R'],wait=60),dict(do=['release attack','log'],wait=20)])
    luta('m2','hawk','rail','swarm','swallow 1 -30 0 -',[dict(do=['press attack'],wait=70),dict(do=['key R'],wait=60),dict(do=['release attack'],wait=60)])
    a=cena('m1',[1.5,2.2,3.4,4.0,5.5,7,8.5,10,11.5]); b=cena('m2',[1.4,1.9,2.05,2.4,4.6,4.8,5.2,6,7]); 
    o=Image.new('RGB',(a.width,a.height+b.height)); o.paste(a,(0,0)); o.paste(b,(0,a.height)); o.resize((1440,o.height*1440//o.width)).save('/tmp/w.png')
