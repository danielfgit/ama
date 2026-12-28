
import math, random, sys
from PIL import Image, ImageDraw, ImageFilter
out = sys.argv[1]
random.seed(7)

def grad(w, h, top, bottom):
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / (h - 1)
        d.line([(0, y), (w, y)], fill=tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return img

# 1. Sunset over the sea, with hills and a small boat.
W, H = 1200, 900
img = grad(W, H, (40, 52, 120), (250, 170, 90))
d = ImageDraw.Draw(img, "RGBA")
sun = (W * 0.62, H * 0.52)
for r, a in [(220, 30), (160, 50), (110, 90)]:
    d.ellipse([sun[0]-r, sun[1]-r, sun[0]+r, sun[1]+r], fill=(255, 210, 120, a))
d.ellipse([sun[0]-80, sun[1]-80, sun[0]+80, sun[1]+80], fill=(255, 236, 170, 255))
for i in range(5):
    cx, cy = random.uniform(0, W), random.uniform(60, 300)
    for k in range(6):
        rx, ry = random.uniform(60, 130), random.uniform(20, 40)
        ox = cx + random.uniform(-120, 120); oy = cy + random.uniform(-20, 20)
        d.ellipse([ox-rx, oy-ry, ox+rx, oy+ry], fill=(255, 190, 170, 70))
hills = [(0, 560)] + [(x, 560 - 120 * math.sin(x / 260.0) ** 2 - 40 * math.sin(x / 90.0)) for x in range(0, W + 1, 10)] + [(W, 560), (W, H), (0, H)]
d.polygon(hills, fill=(70, 50, 95, 255))
sea_top = 600
for y in range(sea_top, H):
    t = (y - sea_top) / (H - sea_top)
    d.line([(0, y), (W, y)], fill=(int(60 + 40 * (1 - t)), int(70 + 50 * (1 - t)), int(130 + 30 * t), 255))
for i in range(40):
    y = random.uniform(sea_top + 10, H - 20); w = random.uniform(30, 160) * (1 - (y - sea_top) / (H - sea_top) * 0.3)
    x = sun[0] + random.gauss(0, 60)
    d.line([(x - w / 2, y), (x + w / 2, y)], fill=(255, 220, 150, 160), width=4)
bx, by = 300, 720
d.polygon([(bx - 70, by), (bx + 70, by), (bx + 50, by + 30), (bx - 50, by + 30)], fill=(60, 35, 30, 255))
d.line([(bx, by), (bx, by - 120)], fill=(60, 35, 30, 255), width=5)
d.polygon([(bx + 4, by - 115), (bx + 4, by - 10), (bx + 75, by - 10)], fill=(250, 240, 225, 255))
for i in range(6):
    x, y = 750 + i * 38 + random.uniform(-10, 10), 220 + random.uniform(-25, 25)
    d.arc([x - 14, y - 8, x, y + 8], 200, 340, fill=(50, 40, 70, 255), width=3)
    d.arc([x, y - 8, x + 14, y + 8], 200, 340, fill=(50, 40, 70, 255), width=3)
img.save(out + "/atardecer.jpg", quality=86, optimize=True)

# 2. A garden: sky, a tree, flowers and a path.
W, H = 1000, 1000
img = grad(W, H, (150, 200, 245), (230, 245, 255))
d = ImageDraw.Draw(img, "RGBA")
d.ellipse([760, 60, 900, 200], fill=(255, 230, 110, 255))
for cx, cy in [(180, 160), (470, 110)]:
    for k in range(5):
        r = 50 + 10 * (k % 2)
        d.ellipse([cx + k * 45 - r, cy - r, cx + k * 45 + r, cy + r], fill=(255, 255, 255, 230))
d.rectangle([0, 520, W, H], fill=(110, 175, 90, 255))
d.polygon([(420, H), (580, H), (530, 520), (470, 520)], fill=(215, 190, 145, 255))
d.rectangle([150, 330, 200, 600], fill=(110, 75, 50, 255))
for k in range(14):
    x = 175 + random.uniform(-150, 150); y = 300 + random.uniform(-150, 90); r = random.uniform(60, 100)
    d.ellipse([x - r, y - r, x + r, y + r], fill=(60 + random.randint(0, 40), 130 + random.randint(0, 40), 60, 255))
for k in range(9):
    x = 175 + random.uniform(-140, 140); y = 300 + random.uniform(-130, 80)
    d.ellipse([x - 14, y - 14, x + 14, y + 14], fill=(220, 50, 60, 255))
colours = [(235, 80, 120), (250, 200, 60), (160, 110, 220), (250, 140, 60), (255, 255, 255)]
for k in range(70):
    x = random.uniform(20, W - 20); y = random.uniform(560, H - 20)
    if 390 < x < 610 and y > 600: continue
    s = 10 + (y - 520) / 480 * 26
    c = random.choice(colours)
    d.line([(x, y), (x, y + s * 1.8)], fill=(50, 120, 50, 255), width=3)
    for p in range(5):
        a = p * 2 * math.pi / 5
        px, py = x + math.cos(a) * s * 0.6, y + math.sin(a) * s * 0.6
        d.ellipse([px - s * 0.5, py - s * 0.5, px + s * 0.5, py + s * 0.5], fill=c + (255,))
    d.ellipse([x - s * 0.35, y - s * 0.35, x + s * 0.35, y + s * 0.35], fill=(255, 220, 80, 255))
d.rectangle([680, 430, 900, 600], fill=(240, 220, 190, 255))
d.polygon([(660, 430), (920, 430), (790, 330)], fill=(180, 70, 60, 255))
d.rectangle([765, 510, 815, 600], fill=(120, 80, 60, 255))
d.rectangle([700, 460, 745, 500], fill=(150, 200, 240, 255))
d.rectangle([835, 460, 880, 500], fill=(150, 200, 240, 255))
img = img.filter(ImageFilter.SMOOTH)
img.save(out + "/jardin.jpg", quality=86, optimize=True)
print("ok")
