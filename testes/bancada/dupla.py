import socket,struct,time,re,sys
def con():
    for _ in range(100):
        try: s=socket.create_connection(('127.0.0.1',25575),20); return s
        except OSError: time.sleep(2)
s=None
def raw(t,b):
    p=struct.pack('<ii',1,t)+b.encode()+b'\0\0'; s.sendall(struct.pack('<i',len(p))+p)
    n=struct.unpack('<i',s.recv(4))[0]; d=b''
    while len(d)<n: d+=s.recv(n-len(d))
    return d[8:-2].decode()
s=con(); raw(3,'teste'); t0=time.time()
def c(b,q=False):
    r=raw(2,b)
    if not q: print(f'{time.time()-t0:5.0f}s > {b} => {r[:230]}',flush=True)
    return r
def ate(nomes,lim=110):
    f=time.time()+lim
    while time.time()<f:
        r=c('list',True)
        if all(n in r for n in nomes): return True
        time.sleep(1)
    print('NAO ENTROU',nomes,c('list')); return False
C='execute in spacecraft:cosmos run '
ate(['Ana','Beto']); time.sleep(4)
c('gamemode creative @a'); c('gamerule doDaylightCycle false')
c(C+'tp Ana 40960 75 24576'); c(C+'tp Beto 40974 75 24576 90 0'); time.sleep(5)
c('execute at Ana run summon spacecraft:sparrow ~ ~ ~6 {Tags:["n1"]}'); time.sleep(5)
c('ride Ana mount @e[tag=n1,limit=1]'); time.sleep(2); c('tick query'); c('say SINAL 1')
for k in range(3): time.sleep(3); c('data get entity @e[tag=n1,limit=1] Pos')
c('say SINAL 3'); time.sleep(4); c('list'); c('execute as @e[type=spacecraft:sparrow] run data get entity @s Pos')
ate(['Ana'],60); time.sleep(4)
c('execute as Ana on vehicle run data get entity @s Pos'); c('execute as @e[type=spacecraft:sparrow] run data get entity @s Pos'); c('say SINAL 4'); time.sleep(5)
c('ride Beto mount @e[tag=n1,limit=1]'); time.sleep(1); c('execute as Beto on vehicle run say estou na nave'); c('ride Beto dismount'); c('ride Ana dismount')
c('execute in overworld run tp Ana 0 200 0'); c('execute in overworld run tp Beto 14 200 0 90 0'); time.sleep(6)
c('execute in overworld run fill -4 199 -4 18 199 10 stone'); c('execute in overworld run tp Ana 0 200 0'); c('execute in overworld run tp Beto 14 200 0 90 0')
c('execute in overworld run summon spacecraft:sparrow 0 200 6 {Tags:["n2"]}'); time.sleep(3); c('ride Ana mount @e[tag=n2,limit=1]'); time.sleep(1); c('say SINAL 5')
f=time.time()+100
while time.time()<f:
    time.sleep(4); d=c('data get entity Ana Dimension',True); p=c('data get entity Ana Pos',True); print(f'{time.time()-t0:5.0f}s',d[-24:],p[-60:],flush=True)
    if 'cosmos' in d: break
c('tick query'); c('execute at Ana run tp Beto ~8 ~2 ~ 90 0'); time.sleep(3); c('say SINAL 6'); time.sleep(5)
c('gamemode survival Beto'); c('give Beto diamond 5'); c('kill Beto'); time.sleep(6); c('data get entity Beto Dimension'); c('execute in spacecraft:cosmos run data get entity @e[type=item,limit=1] Item'); c('say SINAL 7'); time.sleep(6)
c('list'); c('stop')
