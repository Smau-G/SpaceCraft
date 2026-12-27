xvfb-run -a -s "-screen 0 640x480x24" sh -c "$1" ; python3 - $2 <<'P'
import sys
from PIL import Image
n=sys.argv[1:]; im=Image.new('RGB',(1920,540*((len(n)+1)//2)))
for i,k in enumerate(n): im.paste(Image.open(k+'.png'),(i%2*960,i//2*540))
im.save('sheet.png')
P
