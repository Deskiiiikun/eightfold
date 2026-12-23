# Pixel-art generator for Eightfold (32x32, vanilla-style: 1px tinted outline, 5-step ramps)
from PIL import Image
import os, random
ROOT=os.path.join(os.path.dirname(__file__),'..','src','main','resources','assets','eightfold','textures')
def h(c): return tuple(int(c[i:i+2],16) for i in (0,2,4))+(255,)
def ramp(s): return [h(x) for x in s.split()]
STEEL=ramp('2b3044 4d5670 7d889e b4c0cc eef4f4')
IRON=ramp('2e2a2c 524b4a 7a716c a69d94 d4ccc0')
GOLD=ramp('4a2a14 87501c c4872a ebb94a ffe89a')
TEAL=ramp('0c3a3e 14706a 22a898 4fe0c4 c8fff0')
FIRE=ramp('4a0f10 9a2414 e0551a ff9a2a ffe37a')
WRAP=ramp('171420 2a2438 3f3654 584c70 746890')
WOOD=ramp('24140e 40241a 5e3724 7e4e30 9e6a42')
def new(n=32): return Image.new('RGBA',(n,n),(0,0,0,0))
def put(im,x,y,c):
    if 0<=x<im.width and 0<=y<im.height: im.putpixel((x,y),c)
def outline(im,col):
    src=im.copy()
    for y in range(im.height):
        for x in range(im.width):
            if src.getpixel((x,y))[3]: continue
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
                a,b=x+dx,y+dy
                if 0<=a<im.width and 0<=b<im.height and src.getpixel((a,b))[3]:
                    put(im,x,y,col);break
def save(im,p):
    f=os.path.join(ROOT,p); os.makedirs(os.path.dirname(f),exist_ok=True); im.save(f)

from PIL import ImageDraw
def sym(pts): return pts+[(a,-d) for a,d in reversed(pts)]
W=WRAP
W=WOOD
def inside(px,py,poly):
    hit=False
    for (x1,y1),(x2,y2) in zip(poly,poly[1:]+poly[:1]):
        cross=(x2-x1)*(py-y1)-(y2-y1)*(px-x1)
        if abs(cross)<1e-6 and min(x1,x2)-1e-6<=px<=max(x1,x2)+1e-6 and min(y1,y2)-1e-6<=py<=max(y1,y2)+1e-6: return True
        if (y1>py)!=(y2>py) and px<x1+(py-y1)*(x2-x1)/(y2-y1): hit=not hit
    return hit
def render(half_fn, mats):
    # Vanilla-style raster: hard pixel edges, flat tones, lit top-left, material-tinted outline.
    im=new(); owner={}
    for poly,r,spine in half_fn:
        m={(x,y) for y in range(32) for x in range(32) if inside(x+31-y, x-31+y, poly)}
        for x,y in m:
            d=x-31+y
            lit=(x,y-1) not in m or (x-1,y) not in m
            dark=(x,y+1) not in m or (x+1,y) not in m
            if spine and abs(d)<=spine[1]: c=spine[0][3]
            elif lit and not dark: c=r[4]
            elif dark and not lit: c=r[1]
            else: c=r[3] if d<=0 else r[2]
            if (lit or dark) and (x,y) in owner and owner[(x,y)] is not r: c=r[0]
            put(im,x,y,c); owner[(x,y)]=r
    for y in range(32):
        for x in range(32):
            if (x,y) in owner: continue
            for n in ((x+1,y),(x,y+1),(x-1,y),(x,y-1)):
                if n in owner: put(im,x,y,owner[n][0]); break
    return im
def dia(c,l,w): return [(c-l,0),(c,w),(c+l,0),(c,-w)]
def box(a0,a1,w): return sym([(a0,w),(a1,w)])
ICE=ramp('10205a 1c50b0 2090e8 48d8f8 e8ffff'); VI=ramp('230c50 4a1ca8 8038e0 c070ff f8e0ff')
DK=ramp('14141c 242634 383c50 54607a 8894ac'); SIL=ramp('2a2c40 50546c 848ca4 c0c8d8 f4f8ff')
PINK=ramp('3a0830 8a1060 d82890 ff70c0 ffd8f0')
def grey(im):
    px=im.load()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,al=px[x,y]
            if al:
                v=.3*r+.59*g+.11*b; px[x,y]=tuple(int((c*.55+v*.45)*.88) for c in (r,g,b))+(al,)
    return im
def sparks(im,pal):
    for x,y,c in ((19,3,4),(29,14,4),(14,9,3),(23,19,3),(9,15,2),(17,5,2)):
        if im.getpixel((x,y))[3]==0: put(im,x,y,pal[c])
    return im
# design "B": long crystal blade, energy spine, curled wing guard. Same silhouette grows per tier.
def katana(t):
    k=max(t,1)
    blade=[None,SIL,ICE,ICE,ICE,VI][k]; wing=[None,SIL,ICE,ICE,GOLD,GOLD][k]
    jewel=PINK if k>=4 else TEAL
    w=[0,3,4,5,5,5.5][k]; tip=[0,54,58,62,62,62][k]
    parts=[(box(8,22,1.6),WOOD,None),(dia(5,5,4),wing if k>=2 else DK,None),(dia(5,2,1.6),jewel,None),
           (dia(14,2.5,3),wing,None),
           (sym([(25,w*0.6),(30,w),(tip-10,w-0.5),(tip,0)]),blade,(jewel if k>=5 else TEAL,1.1) if k>=2 else None)]
    if k==1: guard=[(19,2),(21,7),(26,6),(27,1)]
    elif k==2: guard=[(19,2),(20,8),(24,10),(26,7),(27,3),(29,1)]
    else: guard=[(19,2),(20,11),(25,13),(27,9),(24,8),(28,3),(29,1)]
    parts+=[(sym(guard),wing,None),(dia(24,3.5,3.5),DK,None),(dia(24,1.8,1.8),jewel,None)]
    if k>=4: parts+=[(sym([(30,w),(34,w+4),(36,w)]),wing,None)]   # second pair of barbs
    im=render(parts,None)
    if t==5: sparks(im,VI)
    return grey(im) if t==0 else im

def hammer(t):
    k=max(t,1)
    head=[None,DK,DK,ramp('1c0c10 3c141a 601e22 8c3028 c05038'),ramp('1c0c10 3c141a 601e22 8c3028 c05038'),ramp('160a20 2c1040 481860 6c2478 a040a0')][k]
    trim=[None,SIL,GOLD,GOLD,GOLD,GOLD][k]
    wd=[0,11,12,13,13,13][k]; dp=[0,7,8,9,9,10][k]; c=42
    parts=[(box(8,c,1.6),WOOD,None),(dia(5,5,4),trim,None),(dia(14,2.5,3),trim,None),(box(c-dp-5,c-dp+1,3),trim,None),
           (sym([(c-dp,wd-4),(c-dp+3,wd),(c+dp-3,wd),(c+dp,wd-4)]),head,None)]
    if k>=2:   # capped striking faces
        for side in (1,-1):
            parts.append(([(c-dp,side*(wd-3)),(c-dp+1,side*wd),(c+dp-1,side*wd),(c+dp,side*(wd-3))],trim,None))
    if k>=3: parts.append((sym([(c+dp-2,4),(c+dp+(4 if k<5 else 8),0)]),trim,None))   # crown spike
    if k>=4:
        for side in (1,-1):
            parts.append(([(c+dp-3,side*6),(c+dp+4,side*(wd-1)),(c+dp-2,side*(wd-3))],trim,None))
    if k>=2: parts+=[(dia(c,[0,0,4,5,6,7][k],[0,0,4,5,6,7][k]),DK,None),(dia(c,[0,0,2.5,3.5,4,5][k],[0,0,2.5,3.5,4,5][k]),FIRE,None)]
    im=render(parts,None)
    if t==5: sparks(im,FIRE)
    return grey(im) if t==0 else im

def gem(pal,shape):
    im=new(16)
    for y in range(16):
        for x in range(16):
            dx,dy=x-7.5,y-7.5
            ok = abs(dx)+abs(dy)<=6 if shape=='d' else dx*dx+dy*dy<=30
            if ok:
                s=max(0,min(4,int(2-(dx+dy)/3)))
                put(im,x,y,pal[s])
    put(im,6,5,pal[4]); put(im,5,6,pal[4])
    outline(im,pal[0]); return im

def spider(base,accent,n=(64,32),seed=1):
    random.seed(seed); im=Image.new('RGBA',n,base[2])
    for y in range(n[1]):
        for x in range(n[0]):
            s=2+random.choice((-1,0,0,0,1))
            if y%6==0: s=1          # carapace plate seams
            if y%6==1: s=min(4,s+1) # plate highlight
            im.putpixel((x,y),base[s])
    for x in range(8,60,7):
        for y in (14,20,27): put(im,x,y,accent[3]); put(im,x+1,y,accent[2])
    return im
def eyes(accent):
    im=Image.new('RGBA',(64,32),(0,0,0,0))
    # head front face of the vanilla spider UV: x 40..48, y 12..20
    for x,y,c in ((41,15,4),(42,15,3),(45,15,3),(46,15,4),(43,14,3),(44,14,3),(41,17,2),(46,17,2)): put(im,x,y,accent[c])
    return im

GRN=ramp('10260f 1f4a1a 3a8a28 7ccc3c e0ff90')
def scythe(t):
    k=max(t,1)
    bl=[None,SIL,SIL,GRN,GRN,VI][k]; trim=[None,DK,DK,DK,GOLD,GOLD][k]
    r=[0,0,1,2,3,4][k]   # the sickle tip reaches further down each tier
    xy=lambda pts:[(x+31-y, x-31+y) for x,y in pts]
    parts=[(box(6,46,1.6),WOOD,None),(dia(5,4,3),trim if k>1 else DK,None),(dia(16,2.5,3),trim,None),
           (xy([(23,7),(18,2),(11,1),(6-r//2,4),(3-r//2,9),(2,15+r),(5,11),(9,7),(14,6),(20,11)]),bl,None),
           (xy([(21,6),(26,4),(29,7),(27,12),(22,13),(19,10)]),trim,None),
           (xy([(27,6),(31,1),(30,8),(27,10)]),bl,None),
           (dia(44,2.5,2.5),FIRE if k>=5 else TEAL,None)]
    im=render(parts,None)
    if t==5: sparks(im,VI)
    return grey(im) if t==0 else im
for i in range(6): save(scythe(i),f'item/fang_scythe_t{i}.png')
sh=Image.new('RGBA',(32*6*8,256),(60,62,70,255))
for i in range(6): sh.alpha_composite(scythe(i).resize((256,256),Image.NEAREST),(i*256,0))
sh.convert('RGB').save('/home/claude/scythe_preview.png')
save(gem(ICE,'d'),'item/sky_key.png')
save(gem(FIRE,'d'),'item/magma_key.png')
save(spider(ramp('101a30 1c2c50 2c4474 4868a0 80a0d0'),ICE,seed=3),'entity/sky_weaver.png')
save(eyes(ICE),'entity/sky_weaver_eyes.png')
save(spider(ramp('140808 26100c 3c1a12 58281a 7c3c24'),FIRE,seed=5),'entity/volcano_crusher.png')
save(eyes(FIRE),'entity/volcano_crusher_eyes.png')

def xy(pts): return [(x+31-y, x-31+y) for x,y in pts]
def finish(im,t,pal):
    if t==5: sparks(im,pal)
    return grey(im) if t==0 else im
def pick(t,*v): return v[max(t,1)-1]

def spear(t):
    k=max(t,1); bl=pick(t,SIL,SIL,GRN,GRN,VI); tr=pick(t,DK,DK,DK,GOLD,GOLD)
    p=[(box(3,44,1.5),WOOD,None),(dia(4,3,3),tr,None),
       (sym([(40,2),(46,3+k*.6),(52,3+k*.4),(62,0)]),bl,(TEAL,.6) if k>=3 else None),(sym([(38,3),(42,3.5),(44,2)]),tr,None)]
    if k>=2: p.append((sym([(40,2),(38,6+k),(46,4),(45,2)]),tr,None))
    return finish(render(p,None),t,VI)
def halberd(t):
    k=max(t,1); bl=pick(t,SIL,SIL,ICE,ICE,VI); tr=pick(t,DK,DK,SIL,GOLD,GOLD)
    p=[(box(3,54,1.5),WOOD,None),(dia(4,3,3),tr,None),
       ([(38,0),(34,-8-k),(44,-10-k//2),(54,-8),(50,-3),(52,0)],bl,None),
       ([(42,0),(45,7),(50,0)],tr,None),(sym([(52,2),(55,3),(62,0)]),bl,None),(dia(45,3,3),tr,None),(dia(45,1.5,1.5),TEAL,None)]
    return finish(render(p,None),t,ICE)
def daggers(t):
    k=max(t,1); bl=pick(t,SIL,SIL,VI,VI,VI); tr=pick(t,DK,DK,DK,GOLD,GOLD)
    a=xy([(9,20),(12,13),(19,7),(28,3),(25,12),(18,19),(12,23)])
    g=xy([(6,17),(9,16),(16,23),(15,26),(12,25),(7,20)])
    hilt=xy([(9,20),(12,23),(6,29),(3,26)])
    return finish(render([(hilt,WOOD,None),(a,bl,(TEAL,.6) if k>=4 else None),(g,tr,None),(dia(5,3,2.5),tr,None)],None),t,VI)
def staff(t):
    k=max(t,1); cr=pick(t,SIL,SIL,ICE,ICE,VI); tr=pick(t,DK,DK,GOLD,GOLD,GOLD)
    p=[(box(3,44,1.5),WOOD,None),(dia(4,3,3),tr,None),(dia(30,3,3),tr,None),
       (sym([(40,2),(46,6+k*.5),(56,6+k*.5),(54,3+k*.3),(47,3),(44,1)]),tr,None),(dia(52,4+k*.6,3+k*.3),cr,None)]
    return finish(render(p,None),t,ICE)
def chakram(t):
    k=max(t,1); ring=pick(t,SIL,SIL,GOLD,GOLD,GOLD); im=new()
    for y in range(32):
        for x in range(32):
            dx,dy=x-15.5,y-15.5; r=(dx*dx+dy*dy)**.5
            if 7<=r<=11.5:
                s=4 if (r>10.3 and dx+dy<0) else 1 if (r<8 or dx+dy>6) else 3 if dx+dy<0 else 2
                put(im,x,y,ring[s])
    blades=[]
    for sx,sy in ((1,0),(0,1),(-1,0),(0,-1))[:4]:
        pts=[(10,-3),(13+k*.5,-1),(15.5,4),(11,3)]
        rot=[(15.5+px*sx-py*sy, 15.5+px*sy+py*sx) for px,py in pts]
        blades.append((xy(rot),FIRE if k>=3 else ring,None))
    im.alpha_composite(render(blades,None))
    for i in range(-6,7):
        put(im,15+i,15+i,WRAP[3]); put(im,16+i,15+i,WRAP[1])
    for x,y in ((15,15),(16,15),(15,16),(16,16)): put(im,x,y,(FIRE if k>=2 else SIL)[3])
    outline(im,h('140810'))
    return finish(im,t,FIRE)
def gauntlet(t):
    k=max(t,1); pl=pick(t,SIL,SIL,DK,DK,VI); tr=pick(t,DK,GOLD,GOLD,GOLD,GOLD)
    p=[(xy([(4,21),(11,28),(8,31),(1,24)]),WOOD,None),
       (xy([(5,18),(13,9),(20,8),(26,14),(24,20),(14,27)]),pl,None),
       (xy([(12,9),(17,3),(20,6),(16,12)]),pl,None),(xy([(17,11),(23,5),(26,8),(21,15)]),pl,None),(xy([(21,16),(27,11),(30,14),(24,20)]),pl,None),
       (xy([(5,18),(8,16),(17,25),(14,28)]),tr,None),(xy([(14,13),(19,13),(19,19),(14,19)]),TEAL if k<5 else FIRE,None)]
    if k>=3: p+=[(xy([(18,4),(23,0),(20,6)]),tr,None),(xy([(24,7),(30,3),(26,10)]),tr,None)]
    return finish(render(p,None),t,ICE)
def grimoire(t):
    k=max(t,1); cov=pick(t,DK,DK,VI,VI,VI); tr=pick(t,SIL,SIL,SIL,GOLD,GOLD); im=new()
    def fill(x0,y0,x1,y1,c):
        for y in range(y0,y1+1):
            for x in range(x0,x1+1): put(im,x,y,c)
    fill(8,6,25,28,SIL[3]); fill(8,26,25,26,SIL[1])          # pages
    fill(6,3,23,25,cov[2]); fill(6,3,23,3,cov[3]); fill(6,24,23,25,cov[1])
    fill(6,3,8,25,cov[1]); fill(7,3,7,25,cov[0])              # spine
    for x,y in ((9,4),(21,4),(9,22),(21,22)): fill(x,y,x+1,y+1,tr[3])
    eye=TEAL if k<4 else PINK
    for d in range(-5,6):
        w=5-abs(d)
        fill(16-w,13+d,16+w,13+d,tr[2] if abs(d)>2 or w<2 else eye[2])
    fill(15,11,17,15,eye[3]); fill(16,12,16,14,cov[0])
    if k>=3:
        for x,y in ((3,6),(28,10),(2,19),(28,23)): fill(x,y,x+1,y+1,VI[3])
    outline(im,h('100a1c'))
    return finish(im,t,VI)

NEW={'venom_spear':spear,'frost_halberd':halberd,'shadow_daggers':daggers,'storm_staff':staff,
     'sun_chakram':chakram,'grapple_gauntlets':gauntlet,'rift_grimoire':grimoire}
sh=Image.new('RGBA',(160*6,160*7),(60,62,70,255))
for row,(name,fn) in enumerate(NEW.items()):
    for i in range(6):
        im=fn(i); save(im,f'item/{name}_t{i}.png'); sh.alpha_composite(im.resize((160,160),Image.NEAREST),(i*160,row*160))
sh.convert('RGB').save('/home/claude/new_weapons_preview.png')

BOSSES={
 'storm_runner':('1c1a10 34301a 565022 807628 b8ac3c','3a2a00 7a5a00 d8a800 ffe040 fffbc0','storm_key'),
 'frost_queen':('1a2c40 2c4a64 48708c 7aa8c0 c4e8f4','10205a 1c50b0 2090e8 48d8f8 e8ffff','frost_key'),
 'rift_hunter':('08060e 120c20 1e1434 2e2050 483478','230c50 4a1ca8 8038e0 c070ff f8e0ff','rift_key'),
 'sand_pharaoh':('3a2408 604010 946818 c89428 f0c858','0c3a3e 14706a 22a898 4fe0c4 c8fff0','sand_key'),
 'eclipse_empress':('100c18 1e1630 302248 48346c 6c509c','4a2a14 87501c c4872a ebb94a ffe89a','eclipse_key'),
 'hollow_scorpion':('2a2a28 4a4a44 6c6c62 969688 c8c8b4','0c3040 186080 30a0c0 70e0f0 e0ffff','ninth_key')}
for n,(name,(base,accent,key)) in enumerate(BOSSES.items()):
    save(spider(ramp(base),ramp(accent),seed=11+n),f'entity/{name}.png')
    save(eyes(ramp(accent)),f'entity/{name}_eyes.png')
    save(gem(ramp(accent),'d' if n%2 else 'o'),f'item/{key}.png')

def flask():
    im=new(16)
    red=ramp('4a0a12 8a1420 d42834 ff5c60 ffc0b8')
    for y in range(16):
        for x in range(16):
            if (x-7.5)**2+(y-9.5)**2<=22: put(im,x,y,SIL[3] if y<8 else red[3 if x<7 else 2])
    for x,y in ((5,9),(5,10),(6,8)): put(im,x,y,red[4])
    for y in (3,4):
        for x in (6,7,8,9): put(im,x,y,SIL[4 if x<8 else 2])
    for y in (1,2):
        for x in (6,7,8,9): put(im,x,y,WOOD[3 if x<8 else 1])
    outline(im,h('201018')); return im
def heart(full):
    im=new(16); red=ramp('4a0a20 8a1440 d82860 ff6c90 ffd0dc')
    rows=['..XXX...XXX..','.XXXXX.XXXXX.','XXXXXXXXXXXXX','XXXXXXXXXXXXX','.XXXXXXXXXXX.','..XXXXXXXXX..','...XXXXXXX...','....XXXXX....','.....XXX.....','......X......']
    for j,row in enumerate(rows):
        for i,ch in enumerate(row):
            if ch=='X' and (full or i<=6-(j%2)): put(im,i+1,j+3,red[3 if i+j<8 else 2 if i+j<14 else 1])
    for x,y in ((3,5),(4,4),(5,4)): put(im,x,y,red[4])
    outline(im,h('200814')); return im
save(flask(),'item/combat_flask.png')
save(heart(False),'item/heart_shard.png')
save(heart(True),'item/heart_crystal.png')

SETC={'venom_stalker':GRN,'volcanic_core':FIRE,'storm_caller':ramp('3a2a00 7a5a00 d8a800 ffe040 fffbc0'),'frost_mirror':ICE,
      'sun_pharaoh':GOLD,'shadow_rift':VI,'symbiosis_bond':TEAL,'eclipse_crown':PINK}
ART={'crown':['','','','X....X....X','XX..XXX..XX','XXX.XXX.XXX','XXXXXXXXXXX','XXXXXoXXXXX','XXXXXXXXXXX','ggggggggggg'],
     'core':['','....XXX....','..XXXXXXX..','.XXXgggXXX.','.XXgoooogX.','XXXgoooogXX','.XXgoooogX.','.XXXgggXXX.','..XXXXXXX..','....XXX....'],
     'seal':['','.ggggggggg.','.gXXXXXXXg.','.gXXXoXXXg.','.gXXoooXXg.','.gXXXoXXXg.','..gXXXXXg..','...gXXXg...','....gXg....','.....g.....'],
     'fang':['','..ggggggg..','..gXXXXXg..','...XXXXXX..','....XXXXX..','....XXXXX..','.....XXXX..','.....XXX...','......XX...','......X....']}
for name,pal in SETC.items():
    for slot,rows in ART.items():
        im=new(16)
        for j,row in enumerate(rows):
            for i,ch in enumerate(row):
                if ch=='X': put(im,i+2,j+3,pal[3 if i<5 else 2 if i<8 else 1])
                elif ch=='g': put(im,i+2,j+3,GOLD[3 if i<6 else 2])
                elif ch=='o': put(im,i+2,j+3,pal[4])
        outline(im,pal[0]); save(im,f'item/{name}_{slot}.png')

for t in range(6):
    k=max(t,1); cov=[DK,DK,VI,VI,VI][k-1]; tr=[SIL,SIL,SIL,GOLD,GOLD][k-1]
    cover=new(16); page=new(16)
    for y in range(16):
        for x in range(16):
            edge = x in (0,15) or y in (0,15)
            put(cover,x,y,tr[2] if (x<3 or x>12) and (y<3 or y>12) else cov[1] if edge else cov[2])
            put(page,x,y,SIL[4] if not edge else SIL[3])
    for y in (3,5,7,9,11):
        for x in range(2,13 - (y%4)): put(page,x,y,(VI if k>=3 else DK)[2])
    if t==0: cover, page = grey(cover), grey(page)
    save(cover,f'item/grimoire_cover_t{t}.png'); save(page,f'item/grimoire_page_t{t}.png')

prev=[]
for t in range(6):
    for name,fn in (('silk_katana',katana),('volcanic_hammer',hammer)):
        im=fn(t); save(im,f'item/{name}_t{t}.png'); prev.append(im)
save(gem(TEAL,'d'),'item/silk_echo.png')
save(gem(GOLD,'o'),'item/awakening_core.png')
save(gem(ramp('10260f 1f4a1a 3a7a28 6cb83c c4f070'),'d'),'item/fang_key.png')
save(gem(ramp('2a2030 4a3a56 7a6488 ac96b8 e4d4ec'),'o'),'item/dormant_manacle.png')
save(gem(TEAL,'o'),'item/haven_seed.png')
save(spider(ramp('10121c 1a1f2e 252c40 36405a 4a5678'),TEAL),'entity/spider_partner.png')
save(eyes(TEAL),'entity/spider_partner_eyes.png')
save(spider(ramp('0f1a0c 1d3016 304a20 4a6a2c 6a8c3c'),ramp('1a2a08 3a5a10 6a9a18 b0e030 eaff90'),seed=8),'entity/forest_fang.png')
save(eyes(ramp('1a2a08 3a5a10 6a9a18 c8f040 f4ffb0')),'entity/forest_fang_eyes.png')

sheet=Image.new('RGBA',(32*6*8,32*2*8),(60,62,70,255))
for i,im in enumerate(prev):
    big=im.resize((256,256),Image.NEAREST); sheet.alpha_composite(big,((i//2)*256,(i%2)*256))
sheet.convert('RGB').save('/home/claude/preview.png')

# The first two stages keep their simple silhouettes but show a hint of their element,
# so no weapon ever reads as a grey lump in the hand.
def tint_early():
    hues = {'silk_katana': (90, 230, 220), 'volcanic_hammer': (255, 120, 50), 'fang_scythe': (130, 220, 70),
            'venom_spear': (170, 230, 60), 'frost_halberd': (110, 200, 255), 'storm_staff': (255, 220, 70),
            'shadow_daggers': (170, 100, 255), 'sun_chakram': (255, 190, 60), 'grapple_gauntlets': (80, 220, 170),
            'rift_grimoire': (190, 110, 255)}
    folder = 'src/main/resources/assets/eightfold/textures/item'
    for name, hue in hues.items():
        files = [f'{name}_t{t}.png' for t in (0, 1)]
        if name == 'shadow_daggers':
            files += [f for f in os.listdir(folder) if f.startswith('offhand') and f.endswith(('t0.png', 't1.png'))]
        for f in files:
            path = f'{folder}/{f}'
            if not os.path.exists(path):
                continue
            strength = .5 if f.endswith('t0.png') else .65
            im = Image.open(path).convert('RGBA'); px = im.load()
            for y in range(im.height):
                for x in range(im.width):
                    r, g, b, a = px[x, y]
                    high, low = max(r, g, b), min(r, g, b)
                    if a and high > 70 and high - low < 75:   # metal and stone, not wood or outlines
                        lum = (.3 * r + .59 * g + .11 * b) / 190
                        px[x, y] = tuple(min(255, int(c * (1 - strength) + h * lum * strength))
                                         for c, h in zip((r, g, b), hue)) + (a,)
            im.save(path)

tint_early()
