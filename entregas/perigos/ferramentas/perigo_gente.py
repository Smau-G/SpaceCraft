"""raider, raider_captain, castaway: people in suits. Same bones as a vanilla player: head body right_arm left_arm right_leg left_leg."""
from bicho import *
P=dict(a='#1E1B22',b='#2F2A32',c='#453D42',d='#5E5351',e='#7B6C62',f='#9A8876',            # oiled canvas
 g='#3A1D16',h='#5E2E1E',i='#874526',j='#B06334',k='#D08C52',                             # leather / copper
 l='#2B313D',m='#434B59',n='#636D7A',o='#8B949C',p='#B7BCBE',q='#E2E0D8',                 # stolen steel
 r='#5C1712',s='#8E2A1C',t='#C4472A',u='#E8773C',                                         # red paint
 v='#5E3A12',w='#A8701E',x='#E0A83A',y='#F8DC84',                                         # brass
 A='#F08A2E',B='#B5561C',C='#6FE3F0',D='#2A8FB0',E='#D8FFFF',F='#8A8478',G='#B8B2A4',H='#DCD7CA',I='#5F5B56',J='#F2EEE2',
 S='#FFB43C',T='#FFE9A8',U='#8A3E10',
 M='#8D5A3E',N='#A9714E',O='#C48C66',L='#6B4230',K='#2E211C')
RMP=['abcdef','ghijk','lmnopq','rstu','vwxy','IFGHJ','LMNO']
CV='abcdef';LE='ghijk';ST='lmnopq';RD='rstu';BR='vwxy';WH='IFGHJ'
def suit(m,b,fr,sz,rp,lv,seed,**k): return m.cube(b,fr,sz,**k).fill(rp,lv,seed,dens=.16)
def folds(c,rows,ch):
    for y in rows:
        for k in 'FBLR':
            f=c.faces[k]
            for x in range(f.w):
                if (x+y)%5: f.set(x,y,ch)
def base(id,cl,cr,lg,seed):
    """cl/cr: ramps of the left and right sleeve: no suit here was ever one suit"""
    m=Model(id,128,64,P,RMP); m.bone('body',(0,0,0)); B=suit(m,'body',(-4,0,-2),(8,12,4),cl,2,seed)
    for n,sx,rp,s in (('right',-1,cr,seed+1),('left',1,cl,seed+2)):
        m.bone(n+'_arm',(sx*5,2,0)); a=suit(m,n+'_arm',(-3 if sx<0 else -1,-2,-2),(4,12,4),rp,2,s); folds(a,(5,),rp[1]); [a.faces[k].rect(0,9,4,3,'b') for k in 'FBLR']; [a.faces[k].rect(0,8,4,1,'d') for k in 'FBLR']; a.D.rect(0,0,4,4,'a')
        m.bone(n+'_leg',(sx*1.9,12,0)); q=suit(m,n+'_leg',(-2,0,-2),(4,12,4),lg[0 if sx<0 else 1],2,s+4); folds(q,(4,),lg[0 if sx<0 else 1][1])
        for k in 'FBLR': q.faces[k].rect(0,8,4,4,'b'); q.faces[k].rect(0,8,4,1,'d'); q.faces[k].rect(0,11,4,1,'a')
        q.F.rect(1,9,2,1,'c'); q.D.rect(0,0,4,4,'a')
    m.bone('head',(0,0,0)); return m,B
def strap(B,ch,hi,buck):
    for i in range(8):
        y=1+i; B.F.set(i,y,ch); B.F.set(i,y+1,hi) ; B.B.set(7-i,y,ch); B.B.set(7-i,y+1,ch)
    B.F.set(3,4,buck); B.F.set(4,5,buck)
def raider():
    m,B=base('raider',CV,WH,(CV,LE),5)
    m.g=dict(S='#E08A20',T='#FFE0A0',U='#4A2008')
    for k in 'FBLR': f=B.faces[k]; f.rect(0,9,f.w,1,'g'); f.rect(0,10,f.w,1,'b')
    B.F.rect(3,9,2,1,'x'); strap(B,'h','i','x')
    B.F.stamp(5,2,'tu\nst')      # red patch, thread still showing
    # head: a cut-open drum welded into a helmet, one slit
    h=suit(m,'head',(-4,-8,-4),(8,8,8),ST,2,11)
    h.F.stamp(0,0,'oppoppoo\nnmmmmmmn\nmaaaaaam\nmaSTTSam\nmaaaaaam\nnmmllmmn\nmnlmmlnm\nlmmmmmml')
    for k,s in (('L','stus'),('R','sssu')):
        f=h.faces[k]; f.rect(0,2,8,1,'l'); f.rect(0,3,8,2,'t'); 
        for x in (1,4,5): f.set(x,3,'n')
        f.set(6,4,'n'); f.set(2,4,'u'); f.rect(0,5,8,1,'l')
    h.B.rect(1,2,6,4,'l'); h.B.stamp(2,3,'nmmn\nlnnl'); h.T.stamp(0,0,'nooppoon\nonnlnnno\nonnlnnno\nplllllln\npnnlnnno\nonnlnnmn\nonnlnnmn\nnooppoon')
    m.bone('snout',(0,-2,-4),(8,0,0),'head'); c=suit(m,'snout',(-2,-1.5,-2),(4,4,2),LE,2,12); c.F.stamp(0,0,'kjjk\njaaj\njcaj\nijji')
    m.bone('lamp',(3,-8,-3),(0,-8,0),'head'); c=suit(m,'lamp',(-1,-2,-2),(3,3,4),BR,1,13); c.F.stamp(0,0,'xSx\nSTS\nwSw')
    m.bone('antenna',(-3,-8,2),(-10,0,-9),'head'); c=m.cube('antenna',(0,-7,0),(1,7,1)); 
    for k in 'FBLR': c.faces[k].stamp(0,0,'t\nu\no\nn\nn\nm\nm')
    # shoulder made of somebody's hull panel, stripe and all
    m.bone('pauldron',(-1.5,-2,0),(0,0,-10),'right_arm'); c=suit(m,'pauldron',(-3,-1.5,-3),(6,4,6),WH,3,14); 
    for k in 'FBLR': c.faces[k].rect(0,1,6,1,'A'); c.faces[k].rect(0,3,6,1,'I')
    c.T.stamp(0,0,'JHHJHG\nHGHHGH\nAAAAAA\nBBBBBB\nHGGHHG\nGHFGGF')
    # tank and hose on the back
    m.bone('pack',(0,1,2),(0,0,0),'body'); c=suit(m,'pack',(-3,0,0),(6,9,3),ST,1,15); c.B.stamp(0,0,'moooom\nmnnnnm\nttmmtt\nstmmts\nmnnnnm\nmnxynm\nmnwxnm\nlmmmml\nlllllm')
    m.bone('tank',(2,2,2.5),(0,0,4),'body'); c=suit(m,'tank',(0,-2,-1),(3,10,3),BR,1,16); [c.faces[k].rect(0,0,3,1,'y') for k in 'FBLR']; [c.faces[k].rect(0,5,3,1,'v') for k in 'FBLR']
    m.bone('hose',(3,-1,2),(24,0,-20),'body'); c=suit(m,'hose',(0,-3,-1),(1,5,1),LE,1,17)
    m.bone('pouch',(3,10,-2),(0,0,0),'body'); c=suit(m,'pouch',(-1,-1,-1),(3,3,1),LE,2,18); c.F.stamp(0,0,'kkj\njxi\niih')
    return m
def captain():
    m,B=base('raider_captain',RD,CV,(CV,CV),35)
    m.g=dict(S='#E08A20',T='#FFE0A0',U='#4A2008',C='#3AA0B0',E='#B0F0F8')
    B.fill(RD,1,36); 
    for y in range(12): B.F.set(3,y,'r'); B.F.set(4,y,'c' if y%3 else 'x')
    B.F.stamp(0,0,'tt.rr.tt\nstt..tts\n.st..ts.')
    for k in 'FBLR': f=B.faces[k]; f.rect(0,9,f.w,1,'g')
    B.F.stamp(2,8,'vyyv\nwxxw\nvwwv')
    # helmet: a porthole taken from a ship, brass ring, glass gone amber
    h=suit(m,'head',(-4,-8,-4),(8,8,8),ST,1,41)
    h.F.stamp(0,0,'mwxyyxwm\nwxUUUUxw\nxUUSSUUx\nyUSaaSUy\nyUaTTaUy\nxUUaaUUx\nwxUUUUxw\nmwxyyxwm')
    for k in 'LR': f=h.faces[k]; f.stamp(1,1,'wxxw\nxaax\nxmax\nwxxw'); f.rect(0,6,8,1,'l')
    h.T.stamp(0,0,'mnnoonnm\nnmmllmmn\nnmttttmn\nolttttlo\nolttttlo\nnmttttmn\nnmmllmmn\nmnnoonnm')
    # crown of welded blades: one for every ship he kept
    for i,(x,z,H,rz,rx) in enumerate(((-3.6,-2.5,4,-14,4),(-3.8,0,6,-12,0),(-2.5,2.8,7,-6,-10),(2.5,2.8,5,6,-10),(3.8,0,7,12,0),(3.6,-2.5,4,14,4)),1):
        b=f'crown_{i}'; m.bone(b,(x,-7.5,z),(rx,0,rz),'head'); c=m.cube(b,(-1,-H,-.5),(2,H+1,1)); rp=(ST,RD,WH,BR,ST,WH)[i-1]
        for k in 'FBLR':
            f=c.faces[k]
            for y in range(f.h):
                for xx in range(f.w): f.set(xx,y,rp[min(len(rp)-1,(4 if y<2 else 3 if y<4 else 2)-(1 if xx else 0))])
        c.F.set(1,0,'.'); c.B.set(0,0,'.'); c.L.set(0,0,'.')
    m.bone('collar',(0,0,0),(0,0,0),'body'); c=suit(m,'collar',(-5,-1.5,-3),(10,3,6),LE,2,42); [c.faces[k].stamp(0,0,'\n'.join(('kjk'*4)[:c.faces[k].w] if y==0 else ('jij'*4)[:c.faces[k].w] if y==1 else ('hih'*4)[:c.faces[k].w] for y in range(3))) for k in 'FBLR']
    # shoulder: nose cone of a little ship, still smiling
    m.bone('pauldron',(1.5,-2,0),(0,0,12),'left_arm'); c=suit(m,'pauldron',(-3,-3,-3.5),(7,6,7),WH,3,43)
    for k in 'FBLR': c.faces[k].rect(0,4,7,1,'A'); c.faces[k].rect(0,5,7,1,'B')
    c.F.stamp(0,0,'HJJJJJH\nHlHHHlG\nGlHHHlG\nGHaaaGF'); c.L.stamp(1,1,'IIIII\nICEDI\nIIIII')
    # coat: solar foil cut into strips, copper thread
    def coat(W,H,seed):
        r=random.Random(seed); L=[r.randint(H-5,H) for _ in range(W)]; o=[]
        for y in range(H): o.append(''.join('.' if y>=L[x//2*2] else ('w' if x%4==0 else 'l' if y%5==4 else '9' if (x//4+y//5)%2 else '8') for x in range(W)))
        return '\n'.join(o)
    P.update({'8':'#284A8A','9':'#1E2F5A','7':'#3F7CC4'})
    m.bone('coat',(0,1,2.6),(7,0,0),'body'); c=m.cube('coat',(-6,0,0),(12,11,0)); c.F.stamp(0,0,coat(12,11,3).replace('.','9')); 
    m.bone('coat_lower',(0,11,0),(5,0,0),'coat'); c=m.cube('coat_lower',(-6,0,0),(12,10,0)); c.F.stamp(0,0,coat(12,10,4))
    # right arm ends in a docking clamp
    m.bone('clamp',(-1,10,0),(0,0,0),'right_arm'); c=suit(m,'clamp',(-2.5,-2,-2.5),(5,3,5),ST,2,45); [c.faces[k].rect(0,1,5,1,'A') for k in 'FBLR']
    JW=None
    for i in range(3):
        b=f'clamp_{i+1}'; m.bone(b,(0,1,0),(0,i*120,0),'clamp'); m.bone(b+'_j',(0,0,-2),(-14,0,0),b); c=m.cube(b+'_j',(-1,0,-1),(2,5,1),share=JW)
        if not JW: JW=c; c.F.stamp(0,0,'po\non\nnm\nnm\nqp'); c.B.stamp(0,0,'nm\nmm\nml\nml\npo'); [c.faces[k].stamp(0,0,'o\nn\nm\nm\np') for k in 'LR']
    m.bone('pack',(0,2,2),(0,0,0),'body'); suit(m,'pack',(-3,0,0),(6,6,1),ST,1,46)
    return m
def castaway():
    m,B=base('castaway',WH,WH,(WH,WH),65); m.g=dict(C='#1E6070',E='#B0F0F8')
    # one good suit, worn thin: tape on the knee, a drawing on the chest, beard behind the glass
    for k in 'FBLR': f=B.faces[k]; f.rect(0,9,f.w,1,'I'); f.rect(0,3,f.w,1,'A')
    B.F.stamp(1,5,'nnnnn.\nlCEDn.\nlaaan.')
    ra=[c for c in m.cubes() if c.bone=='right_leg'][0]
    for k in 'FBLR': ra.faces[k].stamp(0,3,'pqpo\nopqp\nppoq')
    la=[c for c in m.cubes() if c.bone=='left_arm'][0]
    for k in 'FBLR': la.faces[k].rect(0,3,4,1,'A')
    h=suit(m,'head',(-4,-8,-4),(8,8,8),WH,3,71)
    h.F.stamp(0,0,'JJHHHHJJ\nHIIIIIIH\nHKKKKKKG\nHLNOONMG\nHNaNNaMG\nHKLNNLKG\nHIKKKKIG\nGHHGGHGF')
    h.L.stamp(0,0,'JHHHHHGG\nIIIHHGHG\nDKIHHHGG\nCLIHGGHG\nDMIHIIGF\nIKIGIIGF\nIIGGGGFF\nGGGFGFFF'); h.R.stamp(0,0,'GGHHHHHJ\nGHGHHIII\nGGHHHIKD\nGHGGHILC\nFGIIHIMD\nFGIIGIKI\nFFGGGGII\nFFFGFGGG')
    m.bone('visor',(0,-7,-4),(-62,0,0),'head'); c=m.cube('visor',(-4,0,-1),(8,6,1)); 
    for k in 'FB': c.faces[k].stamp(0,0,'IIIIIIII\nIDDDCCDI\nIDDCCDDI\nIDCCDDDI\nIDDDDDDI\nIIIIIIII')
    [c.faces[k].rect(0,0,c.faces[k].w,c.faces[k].h,'I') for k in 'LRTD']
    m.bone('pack',(0,0,2),(0,0,0),'body'); c=suit(m,'pack',(-4,0,0),(8,10,4),WH,2,72); c.B.stamp(0,0,'GHHHHHHG\nHIIIIIIG\nHIFFFFIG\nHIFAAFIG\nHIFFFFIG\nHIIIIIIG\nHGGGGGGF\nHGttttGF\nGGGGGGGF\nIIIIIIII')
    m.bone('blanket',(0,-.5,0),(0,0,0),'body'); c=suit(m,'blanket',(-5,-1,-3),(10,4,6),LE,2,73)
    for k in 'FBLR':
        f=c.faces[k]
        for x in range(f.w):
            if x%3==1: f.set(x,3,'.')
            f.set(x,1,'s' if x%2 else 'x')
    return m
if __name__=='__main__':
    for fn in (raider,captain,castaway): fn().build().sheet(span=46,cy=6,ground=(120,122,130),views=((0,6),(34,14),(90,4),(205,16)),night=True)
