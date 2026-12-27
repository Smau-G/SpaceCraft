import sys
from PIL import Image
o=sys.argv[1]; l=sys.argv[2:]
S=Image.new('RGB',(1840,520*((len(l)+1)//2)))
for i,n in enumerate(l): S.paste(Image.open(f'/home/user/art/shots/{n}.png').convert('RGB').resize((918,516),1),(i%2*922,i//2*520))
S.save(o)
