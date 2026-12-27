import sys
from PIL import Image
a=[Image.open(f'/home/user/art/shots/bicho_{n}.png').convert('RGB') for n in sys.argv[2:]]
c=int(sys.argv[1]);w,h=a[0].size;S=Image.new('RGB',(w*c,h*-(-len(a)//c)))
for i,x in enumerate(a):S.paste(x,(i%c*w,i//c*h))
S.save('/tmp/bp/s.png')
