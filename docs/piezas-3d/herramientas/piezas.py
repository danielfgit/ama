
"""AMA design test: 3D chess pieces rendered with Blender (headless). Usage:
blender -b --factory-startup --python piezas.py -- OUT_DIR peon[,rey,...] [SAMPLES]"""
import bpy, bmesh, math, sys, os
from mathutils import Vector

argv = sys.argv[sys.argv.index('--') + 1:]
OUT = argv[0]
PIECES = argv[1].split(',')
SAMPLES = int(argv[2]) if len(argv) > 2 else 192
os.makedirs(OUT, exist_ok=True)

ELEV = math.radians(12)      # camera elevation
ORTHO = 3.75                 # frame size in model units (base radius = 1)
BASE_ROW = 0.92              # the front of every base sits at 92 % of the image height
KEY_LOC, KEY, FILL, RIM = (-4.0, -5.0, 10.0), float(os.environ.get('KEY', 1300)), float(os.environ.get('FILL', 110)), float(os.environ.get('RIM', 450))

def srgb2lin(c):
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

def col(h):
    return tuple(srgb2lin(int(h[i:i + 2], 16) / 255) for i in (0, 2, 4)) + (1.0,)

def rounded(pts, n=8):
    """pts: (r, z, corner_radius). Each corner with a radius becomes a quadratic curve."""
    out = []
    for i, (r, z, rad) in enumerate(pts):
        if rad <= 0 or i == 0 or i == len(pts) - 1:
            out.append((r, z)); continue
        p = Vector((r, z)); a = Vector(pts[i - 1][:2]); b = Vector(pts[i + 1][:2])
        da, db = a - p, b - p
        p1 = p + da.normalized() * min(rad, da.length / 2)
        p2 = p + db.normalized() * min(rad, db.length / 2)
        for k in range(n + 1):
            t = k / n
            q = (1 - t) ** 2 * p1 + 2 * (1 - t) * t * p + t * t * p2
            out.append((q.x, q.y))
    return out

def arc(cr, cz, rad, a0, a1, n=24):
    """Points of a circle arc in the profile plane, angles in degrees (0 = outwards, 90 = up)."""
    return [(cr + rad * math.cos(math.radians(a0 + (a1 - a0) * k / n)),
             cz + rad * math.sin(math.radians(a0 + (a1 - a0) * k / n)), 0) for k in range(n + 1)]

def lathe(name, prof, steps=128):
    bm = bmesh.new()
    vs = [bm.verts.new((max(r, 0.0), 0, z)) for r, z in prof]
    es = [bm.edges.new((vs[i], vs[i + 1])) for i in range(len(vs) - 1)]
    bmesh.ops.spin(bm, geom=vs + es, cent=(0, 0, 0), axis=(0, 0, 1), angle=2 * math.pi, steps=steps, use_merge=True)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    me = bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    for p in me.polygons:
        p.use_smooth = True
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    return ob

# Common foot of every piece: the same base disc and step, so all pieces stand on the same line.
FOOT = [(0, 0, 0), (1.00, 0, 0.03), (1.00, 0.13, 0.05), (0.86, 0.19, 0.03), (0.86, 0.28, 0.05), (0.70, 0.36, 0.06)]

def profile_pawn():
    head_c, head_r = 1.63, 0.42
    neck = 0.27
    z_neck = head_c - math.sqrt(head_r ** 2 - neck ** 2)
    pts = FOOT + [
        (0.60, 0.42, 0.10), (0.48, 0.62, 0.20), (0.39, 0.86, 0.10), (0.35, 1.02, 0.03),
        (0.58, 1.07, 0.05), (0.58, 1.18, 0.05), (neck, 1.24, 0.03), (neck, z_neck, 0),
    ]
    a0 = math.degrees(math.atan2(z_neck - head_c, neck))
    pts += arc(0, head_c, head_r, a0, 90)[1:]
    return rounded(pts)

PROFILES = {'peon': profile_pawn}

def setup():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.render.engine = 'CYCLES'
    sc.cycles.device = 'CPU'
    sc.cycles.samples = SAMPLES
    sc.cycles.use_denoising = True
    sc.render.resolution_x = sc.render.resolution_y = 512
    sc.render.resolution_percentage = 100
    sc.render.film_transparent = True
    im = sc.render.image_settings
    im.file_format = 'PNG'; im.color_mode = 'RGBA'; im.color_depth = '8'
    sc.view_settings.view_transform = 'Standard'
    sc.view_settings.look = 'None'
    w = bpy.data.worlds.new('world'); sc.world = w
    bg = w.node_tree.nodes.get('Background') if w.node_tree else None
    if bg is None:
        try: w.use_nodes = True
        except Exception: pass
        bg = w.node_tree.nodes['Background']
    bg.inputs['Color'].default_value = col('B8C0D8')
    bg.inputs['Strength'].default_value = 0.22

    cam = bpy.data.cameras.new('cam'); cam.type = 'ORTHO'; cam.ortho_scale = ORTHO
    co = bpy.data.objects.new('cam', cam); sc.collection.objects.link(co); sc.camera = co
    zt = (-math.sin(ELEV) + (BASE_ROW - 0.5) * ORTHO) / math.cos(ELEV)
    target = Vector((0, 0, zt))
    co.location = target + Vector((0, -math.cos(ELEV), math.sin(ELEV))) * 30
    co.rotation_euler = (math.pi / 2 - ELEV, 0, 0)
    cam.clip_end = 100

    def area(name, loc, size, energy, aim=(0, 0, 1.2), shadow=True):
        l = bpy.data.lights.new(name, 'AREA'); l.size = size; l.energy = energy
        l.use_shadow = shadow
        o = bpy.data.objects.new(name, l); sc.collection.objects.link(o)
        o.location = loc
        o.rotation_euler = (Vector(aim) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
        return o
    # One main light at the top left, in front (docs/DISENO.md section 2); a weak fill; a rim light behind on the right.
    # Only the main light casts a shadow: high, so the shadow is short and stays inside the picture.
    area('key', KEY_LOC, 4.0, KEY)
    area('fill', (6.5, -4.0, 2.5), 5.0, FILL, shadow=False)
    area('rim', (3.5, 6.0, 5.0), 3.0, RIM, shadow=False)

    bpy.ops.mesh.primitive_plane_add(size=30, location=(0, 0, 0))
    floor = bpy.context.active_object; floor.name = 'floor'
    floor.is_shadow_catcher = True
    return sc, floor

def material(name, finish):
    m = bpy.data.materials.new(name)
    try: m.use_nodes = True
    except Exception: pass
    b = m.node_tree.nodes['Principled BSDF']
    def put(k, v):
        if k in b.inputs: b.inputs[k].default_value = v
        else: print('NO INPUT', k)
    if finish == 'marfil':
        put('Base Color', col('EFE0BA')); put('Roughness', 0.42)
        put('Subsurface Weight', 0.25); put('Subsurface Radius', (1.0, 0.75, 0.5)); put('Subsurface Scale', 0.06)
        put('Coat Weight', 0.25); put('Coat Roughness', 0.25)
    else:
        put('Base Color', col('9E1B32')); put('Roughness', 0.32)
        put('Coat Weight', 1.0); put('Coat Roughness', 0.04); put('Coat IOR', 1.5)
    return m

sc, floor = setup()
mats = {f: material(f, f) for f in ('marfil', 'granate')}
for piece in PIECES:
    ob = lathe(piece, PROFILES[piece]())
    for finish, m in mats.items():
        ob.data.materials.clear(); ob.data.materials.append(m)
        floor.hide_render = False
        sc.cycles.samples = SAMPLES; sc.cycles.use_denoising = True
        sc.render.filepath = os.path.join(OUT, f'{finish}-{piece}.png')
        bpy.ops.render.render(write_still=True)
    # The silhouette without the floor shadow: the post step draws the outline around it.
    floor.hide_render = True
    sc.cycles.samples = 32; sc.cycles.use_denoising = False
    sc.render.filepath = os.path.join(OUT, f'mask-{piece}.png')
    bpy.ops.render.render(write_still=True)
    bpy.data.objects.remove(ob)
print('DONE')
