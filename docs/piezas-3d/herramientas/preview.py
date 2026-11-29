
import sys
from PIL import Image, ImageDraw
d = sys.argv[1]; piece = sys.argv[2]; out = sys.argv[3]
bgs = [(0xF3,0xE6,0xC4),(0x1E,0x2E,0x66)]
tiles=[]
for f in ('marfil','granate'):
    im = Image.open(f'{d}/{f}-{piece}.png').convert('RGBA')
    for bg in bgs:
        t = Image.new('RGBA', im.size, bg+(255,)); t.alpha_composite(im); tiles.append(t)
W=512
sheet = Image.new('RGB',(W*4, W*2),(5,10,36))
for i,t in enumerate(tiles): sheet.paste(t.convert('RGB'),(i*W,0))
# second row: same at about 60 dp on a 3x phone (180 px), enlarged with nearest to show the real pixels
for i,t in enumerate(tiles):
    s = t.resize((180,180), Image.LANCZOS).resize((360,360), Image.NEAREST)
    sheet.paste(s.convert('RGB'),(i*W+76, W+76))
sheet.save(out)
