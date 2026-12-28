"""Contrast of a rendered piece on the squares of every board theme. python3 -I contraste.py RENDER_DIR peon[,rey...]

RENDER_DIR has the renders without outline (marfil-*.png, granate-*.png) and the silhouettes (mask-*.png).
The colours are those of squareLook() in BoardThemes.kt: update them here if a theme changes."""
import sys
from PIL import Image

src, pieces = sys.argv[1], sys.argv[2].split(',')
THEMES = {
    'Azul': ('FFF8E7 F3E6C4 E6D5AA', '2B3F86 1E2E66 172457'),
    'Madera': ('F6DDB0 E6C08A D0A56C', 'A56B35 845022 643A17'),
    'Mármol': ('FAF9F6 E8E5DD D3CFC4', '6E8F84 4E6E64 385249'),
    'Acero y bronce': ('EEF1F4 D3D8DE B4BBC4', 'A8723C 8C5A2B 5E3A18'),
    'Nácar y ébano': ('FFFDF8 F2EEE6 DDD7CC', '4E3A2F 3A2A22 261A15'),
    'Casilla elegida': ('FFD54F', ''),
}
INK = {'marfil': '4A3414', 'granate': 'FFF8E7'}   # IvoryInk, IvoryLit: the outline of post.py

def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def lin(c):
    c /= 255
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
def lum(c):
    return 0.2126 * lin(c[0]) + 0.7152 * lin(c[1]) + 0.0722 * lin(c[2])
def ratio(a, b):
    return (max(a, b) + 0.05) / (min(a, b) + 0.05)

failures = 0
for p in pieces:
    mask = Image.open(f'{src}/mask-{p}.png').convert('RGBA').getchannel('A')
    for f, ink in INK.items():
        im = Image.open(f'{src}/{f}-{p}.png').convert('RGBA')
        px = [c for c, a in zip(im.getdata(), mask.getdata()) if a >= 128]
        fill = lum(tuple(sum(c[i] for c in px) / len(px) for i in range(3)))
        for theme, tones in THEMES.items():
            for kind, row in zip(('clara', 'oscura'), tones):
                if not row:
                    continue
                # The best of fill and outline on each tone; the least favourable tone counts (DISENO.md section 4).
                worst = min(max(ratio(fill, lum(rgb(h))), ratio(lum(rgb(ink)), lum(rgb(h)))) for h in row.split())
                failures += worst < 3
                print(f"{p:8} {f:8} {theme:16} {kind:7} {worst:5.2f} {'' if worst >= 3 else '  < 3:1'}")
print('FAILURES', failures)
