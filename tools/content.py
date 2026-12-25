# Resources for the world, lobby and RPG content. Run after textures.py and data.py.
import json, os, random, math
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
A = os.path.join(R, 'assets', 'eightfold'); D = os.path.join(R, 'data')

def put(path, obj):
    if os.path.exists(path) and 'eightfold:item/3d/' in open(path, encoding='utf-8').read():
        return  # hand-made 3D model: never overwrite
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)

def save(im, rel):
    p = os.path.join(A, 'textures', rel); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)

def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4)) + (255,)
def ramp(s): return [rgb(x) for x in s.split()]
def new(w, h=None): return Image.new('RGBA', (w, h or w), (0, 0, 0, 0))
def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height: im.putpixel((x, y), c)

STONE = ramp('2c2c34 45454f 62626e 84848e a8a8b0'); DEEP = ramp('15151c 22222c 32323e 46465a 5c5c74')
MOSS = ramp('1c2e14 304a1c 486a28 668c38 8cb04c'); SILK = ramp('6a8c90 92b4b6 bcdada dcf0ee ffffff')
GOLD = ramp('4a2a14 87501c c4872a ebb94a ffe89a'); TEAL = ramp('0c3a3e 14706a 22a898 4fe0c4 c8fff0')
VIO = ramp('230c50 4a1ca8 8038e0 c070ff f8e0ff'); RED = ramp('3a0c0c 7a1c18 c03c24 f07038 ffc870')
ICE = ramp('10305a 1c60a8 3098d8 70d0f8 e8ffff'); POI = ramp('1a2a08 3a5a10 6a9a18 b0e030 eaff90')
BOLT = ramp('4a3a08 8a6c10 d0a818 ffe040 fffbc0'); IRON = ramp('2e2a2c 524b4a 7a716c a69d94 d4ccc0')

def noise(base, seed, levels=(1, 2, 2, 2, 3)):
    rnd = random.Random(seed); im = new(16)
    for y in range(16):
        for x in range(16): px(im, x, y, base[rnd.choice(levels)])
    return im

def bricks(base, seed):
    im = noise(base, seed)
    for y in range(16):
        for x in range(16):
            if y % 8 == 7 or (x + (8 if y // 8 else 0)) % 16 == 15: px(im, x, y, base[0])
    return im

def rune(im, pal, pts):
    for x, y in pts:
        px(im, x, y, pal[3])
        for dx, dy in ((1, 0), (0, 1)):
            if (x + dx, y + dy) not in pts: px(im, x + dx, y + dy, pal[1])

def diamond(cx, cy, r): return [(x, y) for x in range(16) for y in range(16) if abs(x - cx) + abs(y - cy) == r]
WEB = [(i, i) for i in range(16)] + [(i, 15 - i) for i in range(16)] + [(7, i) for i in range(16)] + [(i, 7) for i in range(16)] + diamond(7, 7, 4) + diamond(7, 7, 6)

# ---------------------------------------------------------------- blocks
blocks = {}
im = bricks(DEEP, 1); rune(im, VIO, diamond(7, 7, 5) + [(7, 7), (8, 7), (7, 8), (8, 8)]); blocks['seal_pedestal'] = im
im = bricks(DEEP, 2); rune(im, RED, diamond(7, 7, 4) + diamond(7, 7, 2)); blocks['trial_core'] = im
im = new(16)
for x, y in WEB: px(im, x, y, SILK[3])
for y in range(16):
    for x in range(16):
        if im.getpixel((x, y))[3] == 0: px(im, x, y, SILK[1][:3] + (110,))
blocks['silk_seal'] = im
im = noise(SILK, 4, (0, 1, 1, 2))
rnd = random.Random(9)
for _ in range(7):
    cx, cy = rnd.randrange(2, 13), rnd.randrange(2, 13)
    for dx in range(3):
        for dy in range(3): px(im, cx + dx, cy + dy, POI[2 if dx + dy < 2 else 3])
for x, y in WEB[::2]: px(im, x, y, SILK[4])
blocks['brood_nest'] = im
im = bricks(STONE, 5); rune(im, TEAL, diamond(7, 7, 5) + diamond(7, 7, 2) + [(7, 7)]); blocks['wayshrine'] = im
im = bricks(DEEP, 6)
for i in range(16):
    px(im, i, 0, GOLD[3]); px(im, i, 1, GOLD[1]); px(im, i, 15, GOLD[1])
rune(im, GOLD, diamond(7, 8, 3)); blocks['trophy_pedestal'] = im
im = bricks(DEEP, 7); rune(im, VIO, diamond(7, 7, 6) + diamond(7, 7, 3)); blocks['halls_altar'] = im
for name, im in blocks.items():
    save(im, f'block/{name}.png')
    put(f'{A}/blockstates/{name}.json', {"variants": {"": {"model": f"eightfold:block/{name}"}}})
    put(f'{A}/models/block/{name}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": f"eightfold:block/{name}"}})
    put(f'{A}/models/item/{name}.json', {"parent": f"eightfold:block/{name}"})

# ---------------------------------------------------------------- items
def sprite(rows, pal):
    """rows of 16 chars: . empty, 0-4 ramp index"""
    im = new(16)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.': px(im, x, y, pal[int(ch)])
    return im

def item(name, im):
    save(im, f'item/{name}.png')
    put(f'{A}/models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"eightfold:item/{name}"}})

GEM = ['................', '................', '.....000000.....', '....04443330....', '...0443333320...', '..044333333220..',
       '..033344332220..', '..032244222210..', '...0222222110...', '....02222110....', '.....021110.....', '......0110......',
       '.......00.......', '................', '................', '................']
for n, pal in zip(["multistrike", "chain_arc", "nova_ring", "vampire_leech", "swift_cast", "giant_reach", "sync_surge",
                   "fire_infusion", "frost_infusion", "storm_infusion", "venom_infusion"],
                  [IRON, BOLT, VIO, RED, TEAL, MOSS, GOLD, RED, ICE, BOLT, POI]):
    im = sprite(GEM, pal)
    marks = {'multistrike': [(6, 6), (8, 6), (10, 6)], 'chain_arc': [(9, 4), (8, 5), (7, 6), (8, 6), (7, 7)],
             'nova_ring': diamond(7, 6, 2), 'vampire_leech': [(7, 5), (7, 6), (8, 6), (7, 7), (8, 7)],
             'swift_cast': [(6, 5), (7, 6), (6, 7), (8, 5), (9, 6), (8, 7)], 'giant_reach': [(x, 6) for x in range(4, 12)],
             'sync_surge': [(7, y) for y in range(4, 10)] + [(x, 6) for x in range(5, 10)]}
    for x, y in marks.get(n, [(7, 5), (6, 6), (8, 6), (7, 8)]): px(im, x, y, pal[4])
    item(n + '_gem', im)

DUST = ['................'] * 8 + ['.......00.......', '.....003300.....', '....03344330....', '...0233333220...', '..022322322210..',
        '..011222221110..', '...0000000000...', '................']
item('artifact_dust', sprite(DUST, VIO))
COCOON = ['................', '......000.......', '.....04430......', '....0443320.....', '....0333220.....', '...043323320....',
          '...033232220....', '...032322210....', '...043223320....', '...033322210....', '....0322210.....', '....0222110.....',
          '.....02110......', '......010.......', '.......0........', '................']
im = sprite(COCOON, SILK)
for x, y in [(6, 6), (7, 7), (8, 8), (5, 9), (7, 4)]: px(im, x, y, VIO[2])
item('chaos_cocoon', im)
TROPHY = ['................', '.....000000.....', '..00044333200...', '.0..04333320..0.', '.0..04333220..0.', '..0004332220000.',
          '.....033220.....', '......0220......', '.......21.......', '.......21.......', '.....003200.....', '....00000000....',
          '....01111110....', '....00000000....', '................', '................']
LORD_PAL = [POI, ICE, RED, BOLT, ramp('2a5a80 4a90b8 78c0e0 b0e8f8 ffffff'), VIO, GOLD, ramp('3a0830 8a1060 d82890 ff70c0 ffd8f0'), STONE]
LORDS = ["forest_fang", "sky_weaver", "volcano_crusher", "storm_runner", "frost_queen", "rift_hunter", "sand_pharaoh",
         "eclipse_empress", "hollow_scorpion"]
for i, n in enumerate(LORDS):
    im = sprite(TROPHY, GOLD)
    for x, y in [(7, 2), (8, 2), (6, 3), (7, 3), (8, 3), (9, 3), (7, 4), (8, 4)]: px(im, x, y, LORD_PAL[i][3 if y < 4 else 2])
    item(n + '_trophy', im)

for i, name in enumerate(['glass_ring', 'leech_ring', 'gambler_coin', 'phoenix_charm', 'hunter_eye', 'echo_pendant']):
    pal = [ICE, RED, GOLD, RED, POI, VIO][i]
    im = new(16)
    if i < 3:
        for x in range(16):
            for y in range(16):
                d = ((x - 7.5) ** 2 + (y - 9) ** 2) ** 0.5
                if 3 <= d < 5.5: px(im, x, y, GOLD[1] if d >= 4.8 or d < 3.6 else GOLD[3])
        for x, y in diamond(7, 3, 2): px(im, x, y, pal[3])
        px(im, 7, 2, pal[4])
    else:
        for y in range(1, 7):
            px(im, 1 + y, y, GOLD[2]); px(im, 14 - y, y, GOLD[2])
        for x, y in diamond(7, 10, 4): px(im, x, y, pal[2])
        for x, y in diamond(7, 10, 2): px(im, x, y, pal[4])
    item(name, im)
# ---------------------------------------------------------------- armour
SETS = [("silkweave", ramp('3a4850 5c747c 88a8ac bcd8d8 f0ffff'), TEAL), ("mossfang", MOSS, POI),
        ("skystrider", ramp('1c3458 2c5888 4484b8 78b8e0 d0f0ff'), BOLT), ("magmaplate", ramp('180c0c 301816 4c2620 6c3a2c 90543c'), RED),
        ("stormstride", ramp('26222c 403a4c 5c546c 847c98 b4acc8'), BOLT), ("frostmonarch", ICE, SILK),
        ("riftphantom", ramp('0c0814 1a102c 2a1a46 402a68 5c4090'), VIO), ("sunforged", GOLD, TEAL),
        ("eclipse", ramp('100818 241030 3c1a4c 602c70 8c4898'), GOLD), ("hollow", ramp('504c3c 787258 a49c7c ccc4a0 f4eccc'), VIO),
        ("thornwarden", MOSS, POI), ("shadowwrap", DEEP, VIO)]
# same colours as ArmorSets.COLORS
GLOW = [rgb(h) for h in '5fe8d0 8be04a 6cc8ff ff6a2a ffe14a a8e8ff c87aff ffc23a ff5ac8 d8d09a 3ad46a 8a5cff'.split()]
WHITE = ramp('5a5e68 8c919c b9bec8 dde1e8 f7f9fc')

def trim(style, x, y):
    return [y % 5 == 2, (x + y) % 6 == 0, x % 4 == 1 and y % 3 != 0, abs(x % 8 - 4) == y % 5,
            (x // 2 + y // 2) % 4 == 0 and (x + y) % 2 == 0, x % 6 == 2 or y == 1][style % 6]
ICONS = {
    'helmet': ['................', '................', '................', '.....000000.....', '...0044443300...', '..044333333320..',
               '..043333333220..', '..033a3333a220..', '..0320000002 0..', '..0320....0220..', '..000......000..'],
    'chestplate': ['................', '..000......000..', '.04430....03320.', '.043320000232 20', '.03333aaaa222210', '..0033333322100.',
                   '....03333220....', '....03aaaa20....', '....03333220....', '....04333220....', '....03322210....', '....00000000....'],
    'leggings': ['................', '...0000000000...', '...044333333 0..', '...0aaaaaaaa0...', '...0333003220...', '...0330..0220...',
                 '...0330..0220...', '...0330..0220...', '...0320..0210...', '...0320..0210...', '...0000..0000...'],
    'boots': ['................'] * 6 + ['..0000....0000..', '..0440....0430..', '..0330....0320..', '..0aa0....0aa0..', '.03330....03220.',
              '.02220....02210.', '.00000....00000.']}
for index, (name, _, _) in enumerate(SETS):
    pal, hue = WHITE, GLOW[index]
    acc = [tuple(int(c * k) for c in hue[:3]) + (255,) for k in (0.35, 0.5, 0.65, 0.85, 1.0)]
    for piece, rows in ICONS.items():
        im = new(16)
        for y, row in enumerate(rows):
            for x, ch in enumerate(row[:16]):
                if ch in '01234': px(im, x, y, pal[int(ch)])
                elif ch == 'a': px(im, x, y, acc[3])
                elif ch == ' ': px(im, x, y, pal[1])
        item(f'{name}_{piece}', im)
    # worn layers: paint the vanilla armour UV regions
    for layer in (1, 2):
        im = new(64, 32); rnd = random.Random(name)
        glow, full = new(64, 32), new(64, 32)
        def part(u, v, w, h, d, top=0, bottom=None, band=None):
            bottom = h if bottom is None else bottom
            faces = [(u, v + d + top, d, bottom - top), (u + d, v + d + top, w, bottom - top),
                     (u + d + w, v + d + top, d, bottom - top), (u + 2 * d + w, v + d + top, w, bottom - top)]
            if top == 0: faces.append((u + d, v, w, d))
            for fx, fy, fw, fh in faces:
                for y in range(fh):
                    for x in range(fw):
                        edge = y == fh - 1 or x == 0 or x == fw - 1
                        px(im, fx + x, fy + y, pal[1] if edge else pal[4] if y == 0 else pal[rnd.choice((3, 3, 3, 4))])
                        if trim(index, x, y):
                            px(im, fx + x, fy + y, pal[2]); px(glow, fx + x, fy + y, hue); px(full, fx + x, fy + y, hue)
                        else:
                            px(full, fx + x, fy + y, tuple(c * (7 if edge else 3) // 20 for c in hue[:3]) + (255,))
                if band is not None and band < fh:
                    for x in range(fw):
                        px(im, fx + x, fy + band, pal[1]); px(glow, fx + x, fy + band, hue); px(full, fx + x, fy + band, hue)
        if layer == 1:
            part(0, 0, 8, 8, 8, band=2)           # head
            for x in range(10, 14):
                for y in range(12, 16): [px(t, x, y, (0, 0, 0, 0)) for t in (im, glow, full)]   # face opening
            px(im, 11, 9, acc[4]); px(im, 12, 9, acc[4])
            part(16, 16, 8, 12, 4, band=8)        # body
            for x, y in ((23, 23), (24, 23), (23, 24), (24, 24)): px(im, x, y, acc[3])
            part(40, 16, 4, 12, 4, bottom=5, band=4)   # shoulders
            part(0, 16, 4, 12, 4, top=6, band=1)       # boots
        else:
            part(16, 16, 8, 12, 4, top=7, band=0)      # belt
            part(0, 16, 4, 12, 4, bottom=9, band=6)    # legs
        save(im, f'models/armor/{name}_layer_{layer}.png')
        save(glow, f'models/armor/{name}_glow_{layer}.png')
        save(full, f'models/armor/{name}_full_{layer}.png')

# ---------------------------------------------------------------- the five keepers (player-layout skins)
def skin(robe, trim, hair, skin_c, eyes, beard=False, hood=False):
    im = new(64); rnd = random.Random(str(robe))
    def cube(u, v, w, h, d, colour):
        for fx, fy, fw, fh in ((u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2*d + w, v + d, w, h),
                               (u + d, v, w, d), (u + d + w, v, w, d)):
            for y in range(fh):
                for x in range(fw):
                    base = colour(x, y, fw, fh)
                    k = rnd.choice((0.93, 1.0, 1.0, 1.05))
                    px(im, fx + x, fy + y, tuple(min(255, int(c * k)) for c in base[:3]) + (255,))
    SK = rgb(skin_c); H = rgb(hair)
    cube(0, 0, 8, 8, 8, lambda x, y, w, h: H if y < 2 else SK)
    # face (front of head is at 8..15, 8..15)
    for y in range(8, 16):
        for x in range(8, 16):
            if y < 10 or (x in (8, 15) and y < 13): px(im, x, y, H)
    for x in (9, 13): px(im, x, 12, rgb('ffffff'))
    for x in (10, 14): px(im, x, 12, rgb(eyes))
    px(im, 11, 14, rgb('7a4a3a')); px(im, 12, 14, rgb('7a4a3a'))
    if beard:
        for y in range(13, 16):
            for x in range(9, 15):
                if y > 13 or x in (9, 14): px(im, x, y, H)
    if hood:
        for y in range(8, 16):
            for x in (8, 15): px(im, x, y, robe[1])
        for x in range(8, 16): px(im, x, 8, robe[2]); px(im, x, 9, robe[1])
    body = lambda x, y, w, h: trim[3] if y == 8 or (w == 8 and x in (3, 4) and y < 8) else robe[2] if y < 9 else robe[1]
    cube(16, 16, 8, 12, 4, body)
    arm = lambda x, y, w, h: SK if y >= 10 else trim[2] if y == 9 else robe[2]
    cube(40, 16, 4, 12, 4, arm); cube(32, 48, 4, 12, 4, arm)
    leg = lambda x, y, w, h: rgb('2a1c14') if y >= 9 else robe[1]
    cube(0, 16, 4, 12, 4, leg); cube(16, 48, 4, 12, 4, leg)
    return im
for name, args in {
        'orin': (ramp('14284a 20406c 30609a 4880c0 70a8e0'), GOLD, 'd8d8dc', 'c89878', '3060a0', True, True),
        'kael': (ramp('3a0c0c 5c1a14 7c2c1c a04428 c06438'), IRON, '2a1810', 'a87050', '3a2418', True, False),
        'mira': (ramp('230c50 3a1878 5828a8 7c48d0 a878f0'), SILK, '6a2890', 'e8c0a8', '7030c0', False, False),
        'talia': (ramp('12301c 1c4a28 2c6c38 449050 68b470'), GOLD, 'c06020', 'e0b090', '208040', False, False),
        'vex': (ramp('0a0a10 14141e 22222e 363646 50505e'), VIO, '101018', 'b89888', 'c070ff', False, True)}.items():
    save(skin(*args), f'entity/npc_{name}.png')

# partner icon for the title card
im = new(32)
art = ["................", "..0..........0..", "...0........0...", ".0..0..00..0..0.", "..0..0222200..0.", "...002222220000.",
       "..00022t22t2000.", ".0...022222000.0", "0...00222220..0.", "...0..0220..0...", "..0....00....0..", ".0............0."]
for y, row in enumerate(art):
    for x, ch in enumerate(row):
        c = {'0': rgb('05060a'), '2': rgb('252c40'), 't': TEAL[3]}.get(ch)
        if c:
            for dx in range(2):
                for dy in range(2): px(im, x*2 + dx, y*2 + 4 + dy, c)
save(im, 'gui/partner_icon.png')

# ---------------------------------------------------------------- data: tags, recipes, the Halls dimension
W = ["silk_katana", "volcanic_hammer", "fang_scythe", "venom_spear", "frost_halberd", "shadow_daggers", "storm_staff",
     "sun_chakram", "grapple_gauntlets", "rift_grimoire"]
def tag(name, values): put(f'{D}/minecraft/tags/item/{name}.json', {"replace": False, "values": ['eightfold:' + v for v in values]})
tag('swords', W)
for t, p in (('head_armor', 'helmet'), ('chest_armor', 'chestplate'), ('leg_armor', 'leggings'), ('foot_armor', 'boots')):
    tag(t, [f'{s[0]}_{p}' for s in SETS])
tag('trimmable_armor', [f'{s[0]}_{p}' for s in SETS for p in ICONS])
for piece, pattern in (('helmet', ["ESE", "E E"]), ('chestplate', ["E E", "SES", "EEE"]), ('leggings', ["ESE", "E E", "E E"]), ('boots', ["E E", "S S"])):
    put(f'{D}/eightfold/recipe/silkweave_{piece}.json', {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
        "key": {"E": {"item": "eightfold:silk_echo"}, "S": {"item": "minecraft:leather"}}, "result": {"id": f"eightfold:silkweave_{piece}", "count": 1}})
put(f'{D}/eightfold/dimension_type/shifting_halls.json', {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False,
    "has_ceiling": False, "ambient_light": 0.35, "fixed_time": 18000, "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0,
    "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False, "logical_height": 256, "min_y": 0,
    "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:the_end"})
put(f'{D}/eightfold/dimension/shifting_halls.json', {"type": "eightfold:shifting_halls", "generator": {"type": "minecraft:flat",
    "settings": {"biome": "minecraft:the_void", "layers": [], "features": False, "lakes": False, "structure_overrides": []}}})

# ---------------------------------------------------------------- text (merged into the files data.py wrote)
rows = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'lang_extra.txt'), encoding='utf-8').read().splitlines()
for i, lang in enumerate(('en_us', 'ar_sa')):
    p = f'{A}/lang/{lang}.json'; d = json.load(open(p, encoding='utf-8'))
    for row in rows:
        if row and not row.startswith('#'):
            k, *v = row.split('|'); assert len(v) == 2, row; d[k] = v[i]
    put(p, d)
print('content ok')
