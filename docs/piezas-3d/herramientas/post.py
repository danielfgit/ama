
"""Outline, WebP and contrast of the rendered pieces. python3 -I post.py RENDER_DIR OUT_DIR peon[,rey...] [OUTLINE_PX]"""
import sys, os, json
from PIL import Image, ImageFilter, ImageChops

src, out, pieces = sys.argv[1], sys.argv[2], sys.argv[3].split(',')
k = int(sys.argv[4]) if len(sys.argv) > 4 else 4
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
INK = {'marfil': hexc('4A3414'), 'granate': hexc('FFF8E7')}   # IvoryInk, IvoryLit: as option A
SQUARES = {'Ivory (LightSquare)': 'F3E6C4', 'SquareDark': '1E2E66', 'IvoryLit': 'FFF8E7',
           'IvoryEdge': 'E6D5AA', 'SquareDarkLit': '2B3F86', 'SquareDarkEdge': '172457'}

def lin(c):
    c /= 255
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
def lum(rgb):
    r, g, b = rgb[:3]
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
def ratio(l1, l2):
    hi, lo = max(l1, l2), min(l1, l2)
    return (hi + 0.05) / (lo + 0.05)

for d in ('sin-contorno', 'webp'):
    os.makedirs(os.path.join(out, d), exist_ok=True)
report = {}
for p in pieces:
    mask = Image.open(f'{src}/mask-{p}.png').convert('RGBA').getchannel('A')
    grown = mask
    for _ in range(k):
        grown = grown.filter(ImageFilter.MaxFilter(3))
    grown = grown.filter(ImageFilter.GaussianBlur(0.6))
    bbox = mask.point(lambda a: 255 if a > 127 else 0).getbbox()
    for f in ('marfil', 'granate'):
        im = Image.open(f'{src}/{f}-{p}.png').convert('RGBA')
        im.save(os.path.join(out, 'sin-contorno', f'{f}-{p}.png'), optimize=True)
        ring = Image.new('RGBA', im.size, INK[f] + (0,)); ring.putalpha(grown)
        piece_only = im.copy(); piece_only.putalpha(ImageChops.multiply(im.getchannel('A'), mask))
        final = im.copy(); final.alpha_composite(ring); final.alpha_composite(piece_only)
        final.save(os.path.join(out, f'{f}-{p}.png'), optimize=True)
        sizes = {}
        for name, img in (('con', final), ('sin', im)):
            for px in (512, 256):
                s = img if px == 512 else img.resize((px, px), Image.LANCZOS)
                for q, kw in (('lossless', dict(lossless=True, quality=100, method=6)), ('q90', dict(quality=90, method=6))):
                    fn = os.path.join(out, 'webp', f'{f}-{p}-{name}-{px}-{q}.webp')
                    s.save(fn, 'WEBP', **kw)
                    sizes[f'{name}-{px}-{q}'] = os.path.getsize(fn)
        sizes['png-con'] = os.path.getsize(os.path.join(out, f'{f}-{p}.png'))
        # Contrast: piece pixels are those of the silhouette (mask alpha >= 50 %), colours of the render.
        px = [c for c, a in zip(im.getdata(), mask.getdata()) if a >= 128]
        mean = tuple(sum(c[i] for c in px) / len(px) for i in range(3))
        lums = [lum(c) for c in px]
        rows = {}
        for sq, h in SQUARES.items():
            ls = lum(hexc(h))
            fill = ratio(lum(mean), ls)
            ink = ratio(lum(INK[f]), ls)
            under = sum(1 for l in lums if ratio(l, ls) < 3) / len(lums)
            rows[sq] = dict(fill=round(fill, 2), ink=round(ink, 2), best=round(max(fill, ink), 2), under3=round(under * 100, 1))
        report[f'{f}-{p}'] = dict(mean='#%02X%02X%02X' % tuple(round(x) for x in mean), bbox=bbox, base_row=bbox[3], sizes=sizes, contrast=rows)
json.dump(report, open(os.path.join(out, 'medidas.json'), 'w'), indent=1, ensure_ascii=False)
print(json.dumps(report, indent=1, ensure_ascii=False))
