import socket,struct,sys
s=socket.create_connection(('127.0.0.1',25575),20)
def cmd(t,b):
    p=struct.pack('<ii',1,t)+b.encode()+b'\0\0'; s.sendall(struct.pack('<i',len(p))+p)
    n=struct.unpack('<i',s.recv(4))[0]; d=b''
    while len(d)<n: d+=s.recv(n-len(d))
    return d[8:-2].decode()
cmd(3,'teste')
import time
for c in sys.argv[1:]:
    if c.startswith('dormir '): time.sleep(float(c[7:])); continue
    print('>',c,'=>',cmd(2,c))
