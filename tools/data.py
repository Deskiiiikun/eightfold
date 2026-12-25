import json, os
R = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')

def put(path, obj):
    f = os.path.join(R, path)
    if os.path.exists(f) and 'eightfold:item/3d/' in open(f, encoding='utf-8').read():
        return  # hand-made 3D model: never overwrite
    os.makedirs(os.path.dirname(f), exist_ok=True)
    json.dump(obj, open(f, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)

M = 'assets/eightfold/models/item/'
# (third person scale, distance from texture centre to the grip, in 16ths)
HOLD = {'silk_katana': (1.3, 6.5), 'volcanic_hammer': (1.35, 5.5), 'fang_scythe': (1.45, 4.5),
        'venom_spear': (1.55, 3.5), 'frost_halberd': (1.55, 4.0), 'storm_staff': (1.35, 3.0),
        'shadow_daggers': (0.9, 5.0), 'sun_chakram': (0.8, 3.0), 'grapple_gauntlets': (0.75, 3.0),
        'rift_grimoire': (0.7, 2.0)}
for w, (scale, grip) in HOLD.items():
    # Keep the grip where vanilla's handheld model puts it while the weapon grows around it.
    third_t = [0, round(-2.5 + 0.985 * grip * scale, 2), round(1.65 - 0.17 * grip * scale, 2)]
    first = round(min(0.8, 0.55 * scale), 2)
    first_t = [1.13, round(-1.8 + 0.94 * grip * first, 2), round(-0.67 + 0.34 * grip * first, 2)]
    display = {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": third_t, "scale": [scale] * 3},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": third_t, "scale": [scale] * 3},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": first_t, "scale": [first] * 3},
        "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": first_t, "scale": [first] * 3},
    }
    for t in range(6):
        put(f'{M}{w}_t{t}.json', {"parent": "minecraft:item/handheld", "display": display,
                                  "textures": {"layer0": f"eightfold:item/{w}_t{t}"}})
    put(f'{M}{w}.json', {"parent": "eightfold:item/%s_t0" % w, "overrides": [
        {"predicate": {"eightfold:tier": t / 5}, "model": f"eightfold:item/{w}_t{t}"} for t in range(1, 6)]})
for i in ('silk_echo', 'awakening_core', 'fang_key', 'dormant_manacle', 'haven_seed', 'sky_key', 'magma_key', 'storm_key', 'frost_key', 'rift_key',
          'sand_key', 'eclipse_key', 'ninth_key', 'combat_flask', 'heart_shard', 'heart_crystal'):
    put(f'{M}{i}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"eightfold:item/{i}"}})

put(f'{M}spider_egg.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/sniffer_egg"}})

def recipe(name, pattern, key, count=1):
    put(f'data/eightfold/recipe/{name}.json', {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
        "key": {k: {"item": v} for k, v in key.items()},
        "result": {"id": f"eightfold:{name}", "count": count}})

I, S, W = "minecraft:iron_ingot", "minecraft:stick", "minecraft:string"
recipe('silk_katana', ["  I", "WI ", "SW "], {"I": I, "W": W, "S": S})
recipe('volcanic_hammer', ["III", "ISI", " S "], {"I": I, "S": S})
recipe('fang_scythe', ["III", " SP", "S  "], {"I": I, "S": S, "P": "minecraft:spider_eye"})
recipe('venom_spear', ['  P', ' S ', 'S  '], {'P': 'minecraft:spider_eye', 'S': 'minecraft:stick'})
recipe('frost_halberd', ['II ', 'IS ', '  S'], {'I': 'minecraft:iron_ingot', 'S': 'minecraft:stick'})
recipe('shadow_daggers', ['I I', 'S S'], {'I': 'minecraft:iron_ingot', 'S': 'minecraft:stick'})
recipe('storm_staff', [' C ', ' S ', ' S '], {'C': 'minecraft:copper_block', 'S': 'minecraft:stick'})
recipe('sun_chakram', [' G ', 'G G', ' G '], {'G': 'minecraft:gold_ingot'})
recipe('grapple_gauntlets', ['L L', 'I I'], {'L': 'minecraft:leather', 'I': 'minecraft:iron_ingot'})
recipe('rift_grimoire', [' A ', 'ABA', ' A '], {'A': 'minecraft:amethyst_shard', 'B': 'minecraft:book'})
recipe('combat_flask', [" S ", "GAG", " G "], {"S": "minecraft:stick", "G": "minecraft:glass", "A": "minecraft:apple"})
recipe('heart_crystal', ["HH", "HH"], {"H": "eightfold:heart_shard"})
for s in ('venom_stalker','volcanic_core','storm_caller','frost_mirror','sun_pharaoh','shadow_rift','symbiosis_bond','eclipse_crown'):
    for k in ('crown','core','seal','fang'):
        put(f'{M}{s}_{k}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"eightfold:item/{s}_{k}"}})
# the daggers: one model per hand
put(f'{M}offhand_dagger.json', {"parent": "eightfold:item/shadow_daggers_t0", "overrides": [
    {"predicate": {"eightfold:tier": t / 5}, "model": f"eightfold:item/shadow_daggers_t{t}"} for t in range(1, 6)]})

# the grimoire is a real open book, not a flat sprite
def face(tex, uv=(0, 0, 16, 16)):
    return {"uv": list(uv), "texture": tex}
def slab(lo, hi, tex, angle):
    return {"from": lo, "to": hi, "rotation": {"origin": [8, 7, 8], "axis": "z", "angle": angle},
            "faces": {n: face(tex) for n in ("north", "south", "east", "west", "up", "down")}}
for t in range(6):
    put(f'{M}rift_grimoire_t{t}.json', {
        "gui_light": "front",
        "textures": {"cover": f"eightfold:item/grimoire_cover_t{t}", "page": f"eightfold:item/grimoire_page_t{t}",
                     "particle": f"eightfold:item/grimoire_cover_t{t}"},
        "elements": [slab([1, 6, 2], [8, 7, 14], "#cover", -22.5), slab([8, 6, 2], [15, 7, 14], "#cover", 22.5),
                     slab([2, 7, 3], [8, 8.5, 13], "#page", -22.5), slab([8, 7, 3], [14, 8.5, 13], "#page", 22.5)],
        "display": {
            "gui": {"rotation": [60, 0, 0], "scale": [1, 1, 1]},
            "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [90, 0, 0], "scale": [1, 1, 1]},
            "thirdperson_righthand": {"rotation": [15, 0, 0], "translation": [-1, 3, 0], "scale": [0.65, 0.65, 0.65]},
            "thirdperson_lefthand": {"rotation": [15, 0, 0], "translation": [-1, 3, 0], "scale": [0.65, 0.65, 0.65]},
            "firstperson_righthand": {"rotation": [25, 10, 0], "translation": [-1, 2, 0], "scale": [0.65, 0.65, 0.65]},
            "firstperson_lefthand": {"rotation": [25, -10, 0], "translation": [-1, 2, 0], "scale": [0.65, 0.65, 0.65]}}})
recipe('dormant_manacle', ["IWI", "W W", "IWI"], {"I": I, "W": W})
recipe('awakening_core', ["EEE", "EGE", "EEE"], {"E": "eightfold:silk_echo", "G": "minecraft:gold_ingot"})
recipe('fang_key', [" E ", "EME", " E "], {"E": "eightfold:silk_echo", "M": "minecraft:moss_block"})

keys = """item.eightfold.offhand_dagger|Twin Shadow Dagger|خنجر الظل التاني
screen.eightfold.tester|Eightfold Tester|منيو التجربة
tester.eightfold.weapons|All weapons T%s|كل الأسلحة مستوى %s
tester.eightfold.items|Keys and items|المفاتيح والأدوات
tester.eightfold.level|Max level|أقصى مستوى
tester.eightfold.clear|Remove bosses|امسح الزعماء
tester.eightfold.home|Back to spawn|ارجع للبداية
set.eightfold.venom_stalker|Venom Stalker|متعقب السم
set.eightfold.venom_stalker.two|2: +20% Poison and Silk damage|قطعتين: +20% ضرر السم والحرير
set.eightfold.venom_stalker.four|4: poisons nearby foes; partner deals +15% to them|4 قطع: هالة سم، والرفيق يضرهم أكتر 15%
item.eightfold.venom_stalker_crown|Venom Stalker Crown|التاج - متعقب السم
item.eightfold.venom_stalker_core|Venom Stalker Core|القلب - متعقب السم
item.eightfold.venom_stalker_seal|Venom Stalker Seal|الختم - متعقب السم
item.eightfold.venom_stalker_fang|Venom Stalker Fang|الناب - متعقب السم
set.eightfold.volcanic_core|Volcanic Core|قلب البركان
set.eightfold.volcanic_core.two|2: +20% Fire damage|قطعتين: +20% ضرر النار
set.eightfold.volcanic_core.four|4: fire ring when hit; Wildfire resets dodge|4 قطع: حلقة نار عند الإصابة، وانفجار الحريق يرجّع المراوغة
item.eightfold.volcanic_core_crown|Volcanic Core Crown|التاج - قلب البركان
item.eightfold.volcanic_core_core|Volcanic Core Core|القلب - قلب البركان
item.eightfold.volcanic_core_seal|Volcanic Core Seal|الختم - قلب البركان
item.eightfold.volcanic_core_fang|Volcanic Core Fang|الناب - قلب البركان
set.eightfold.storm_caller|Storm Caller|منادي العاصفة
set.eightfold.storm_caller.two|2: +20% Lightning damage|قطعتين: +20% ضرر البرق
set.eightfold.storm_caller.four|4: after 10 blocks, next hit chains lightning|4 قطع: بعد 10 بلوك الضربة الجاية تسلسل برق
item.eightfold.storm_caller_crown|Storm Caller Crown|التاج - منادي العاصفة
item.eightfold.storm_caller_core|Storm Caller Core|القلب - منادي العاصفة
item.eightfold.storm_caller_seal|Storm Caller Seal|الختم - منادي العاصفة
item.eightfold.storm_caller_fang|Storm Caller Fang|الناب - منادي العاصفة
set.eightfold.frost_mirror|Frost Mirror|مرآة الصقيع
set.eightfold.frost_mirror.two|2: +20% Frost damage|قطعتين: +20% ضرر الصقيع
set.eightfold.frost_mirror.four|4: shield every 12s; breaking it slows foes|4 قطع: درع كل 12 ثانية، ولما يتكسر يبطئ الأعداء
item.eightfold.frost_mirror_crown|Frost Mirror Crown|التاج - مرآة الصقيع
item.eightfold.frost_mirror_core|Frost Mirror Core|القلب - مرآة الصقيع
item.eightfold.frost_mirror_seal|Frost Mirror Seal|الختم - مرآة الصقيع
item.eightfold.frost_mirror_fang|Frost Mirror Fang|الناب - مرآة الصقيع
set.eightfold.sun_pharaoh|Sun Pharaoh|فرعون الشمس
set.eightfold.sun_pharaoh.two|2: +25% reaction damage|قطعتين: +25% ضرر التفاعلات
set.eightfold.sun_pharaoh.four|4: reactions heal and grant haste|4 قطع: التفاعلات تعالج وتسرّع
item.eightfold.sun_pharaoh_crown|Sun Pharaoh Crown|التاج - فرعون الشمس
item.eightfold.sun_pharaoh_core|Sun Pharaoh Core|القلب - فرعون الشمس
item.eightfold.sun_pharaoh_seal|Sun Pharaoh Seal|الختم - فرعون الشمس
item.eightfold.sun_pharaoh_fang|Sun Pharaoh Fang|الناب - فرعون الشمس
set.eightfold.shadow_rift|Shadow Rift|صدع الظل
set.eightfold.shadow_rift.two|2: +15% crit rate|قطعتين: +15% نسبة الحرجة
set.eightfold.shadow_rift.four|4: dodge grants invisibility and a sure crit|4 قطع: المراوغة تخفيك وتضمن ضربة حرجة
item.eightfold.shadow_rift_crown|Shadow Rift Crown|التاج - صدع الظل
item.eightfold.shadow_rift_core|Shadow Rift Core|القلب - صدع الظل
item.eightfold.shadow_rift_seal|Shadow Rift Seal|الختم - صدع الظل
item.eightfold.shadow_rift_fang|Shadow Rift Fang|الناب - صدع الظل
set.eightfold.symbiosis_bond|Symbiosis Bond|رابطة التعايش
set.eightfold.symbiosis_bond.two|2: +30% partner damage|قطعتين: +30% ضرر الرفيق
set.eightfold.symbiosis_bond.four|4: partner strikes faster and builds Sync|4 قطع: الرفيق أسرع وبيزود التناغم
item.eightfold.symbiosis_bond_crown|Symbiosis Bond Crown|التاج - رابطة التعايش
item.eightfold.symbiosis_bond_core|Symbiosis Bond Core|القلب - رابطة التعايش
item.eightfold.symbiosis_bond_seal|Symbiosis Bond Seal|الختم - رابطة التعايش
item.eightfold.symbiosis_bond_fang|Symbiosis Bond Fang|الناب - رابطة التعايش
set.eightfold.eclipse_crown|Eclipse Crown|تاج الكسوف
set.eightfold.eclipse_crown.two|2: +15% all damage|قطعتين: +15% كل الضرر
set.eightfold.eclipse_crown.four|4: novas during Overdrive|4 قطع: انفجارات أثناء أقصى طاقة
item.eightfold.eclipse_crown_crown|Eclipse Crown Crown|التاج - تاج الكسوف
item.eightfold.eclipse_crown_core|Eclipse Crown Core|القلب - تاج الكسوف
item.eightfold.eclipse_crown_seal|Eclipse Crown Seal|الختم - تاج الكسوف
item.eightfold.eclipse_crown_fang|Eclipse Crown Fang|الناب - تاج الكسوف
main.eightfold.crown|Main: +8% crit rate|الأساسي: +8% حرجة
main.eightfold.core|Main: +10% damage|الأساسي: +10% ضرر
main.eightfold.seal|Main: +2 hearts|الأساسي: +قلبين
main.eightfold.fang|Main: +10% partner damage|الأساسي: +10% ضرر الرفيق
branch.eightfold.vanguard|Vanguard|الطليعة
branch.eightfold.arcanist|Arcanist|الساحر
branch.eightfold.acrobat|Acrobat|البهلوان
branch.eightfold.symbiosis|Symbiosis|التعايش
branch.eightfold.bastion|Bastion|الحصن
screen.eightfold.character|CHARACTER|الشخصية
screen.eightfold.level|Level %s - points: %s|المستوى %s - النقاط: %s
key.eightfold.character|Character and Skills|الشخصية والمهارات
message.eightfold.equipped|Equipped %s|تم تجهيز %s
message.eightfold.level|Eightfold level %s! Press K|وصلت المستوى %s! اضغط K
item.eightfold.combat_flask|Combat Flask|قارورة القتال
item.eightfold.heart_shard|Heart Shard|شظية قلب
item.eightfold.heart_crystal|Heart Crystal|بلورة القلب
tooltip.eightfold.charges|Charges: %s/%s|الشحنات: %s/%s
tooltip.eightfold.refill|Refill: gold nugget in offhand (sneak), or kill 5 monsters|التعبئة: قطعة ذهب في اليد التانية (مع التسلل) أو اقتل 5 وحوش
message.eightfold.heart|Bonus hearts: %s/10|القلوب الإضافية: %s/10
codex.eightfold.title.fang_key|Forest Fang - 220 HP|ناب الغابة - 220
codex.eightfold.entry.fang_key|Altar: mossy cobblestone. Escape the ring through its gap.|المذبح: حجر مطحلب. اهرب من فتحة الحلقة.
codex.eightfold.title.sky_key|Sky-Tower Weaver - 300 HP|ناسجة السماء - 300
codex.eightfold.entry.sky_key|Altar: chiseled stone bricks. Hide behind walls from the gale.|المذبح: طوب حجري منقوش. استخبى من الريح ورا الحيطان.
codex.eightfold.title.magma_key|Volcano Crusher - 400 HP|ساحق البركان - 400
codex.eightfold.entry.magma_key|Altar: blackstone. Make it charge into a wall.|المذبح: الحجر الأسود. خليه يخبط في الحيطة.
codex.eightfold.title.storm_key|Storm Runner - 480 HP|عدّاء العاصفة - 480
codex.eightfold.entry.storm_key|Altar: copper block. Dodge the charges; leave the lightning circle.|المذبح: كتلة نحاس. راوغ الهجمة واخرج من دايرة البرق.
codex.eightfold.title.frost_key|Frost Queen - 580 HP|ملكة الصقيع - 580
codex.eightfold.entry.frost_key|Altar: packed ice. Get 10 blocks away from the nova.|المذبح: ثلج مضغوط. ابعد 10 بلوك عن الانفجار.
codex.eightfold.title.rift_key|Rift Hunter - 700 HP|صياد الصدع - 700
codex.eightfold.entry.rift_key|Altar: obsidian. Run onto the Void Rune to stagger it.|المذبح: أوبسيديان. اجري على رمز الفراغ عشان يترنّح.
codex.eightfold.title.sand_key|Sand Pharaoh - 820 HP|فرعون الرمال - 820
codex.eightfold.entry.sand_key|Altar: cut sandstone. Lure him off gold; stand on violet.|المذبح: حجر رملي مقطوع. ابعده عن الدهبي وقف على البنفسجي.
codex.eightfold.title.eclipse_key|Eclipse Empress - 1000 HP|إمبراطورة الكسوف - 1000
codex.eightfold.entry.eclipse_key|Altar: crying obsidian. Dodge the beam; stand in the safe ring.|المذبح: أوبسيديان باكي. راوغ الشعاع وقف في دايرة الأمان.
codex.eightfold.title.ninth_key|The Ninth - 650 HP|التاسع - 650
codex.eightfold.entry.ninth_key|Altar: end stone. Use ranged skills until it crash-lands.|المذبح: حجر النهاية. اضرب بمهارات بعيدة لحد ما يقع.
item.eightfold.storm_key|Storm Key|مفتاح العاصفة
item.eightfold.frost_key|Frost Key|مفتاح الصقيع
item.eightfold.rift_key|Rift Key|مفتاح الصدع
item.eightfold.sand_key|Sand Key|مفتاح الرمال
item.eightfold.eclipse_key|Eclipse Key|مفتاح الكسوف
item.eightfold.ninth_key|Hollow Key|المفتاح الأجوف
entity.eightfold.storm_runner|The Storm Runner|عدّاء العاصفة
entity.eightfold.frost_queen|The Frost Queen|ملكة الصقيع
entity.eightfold.rift_hunter|The Rift Hunter|صياد الصدع
entity.eightfold.sand_pharaoh|The Sand Pharaoh|فرعون الرمال
entity.eightfold.eclipse_empress|The Eclipse Empress|إمبراطورة الكسوف
entity.eightfold.hollow_scorpion|The Ninth, Hollow Scorpion|التاسع، العقرب الأجوف
item.eightfold.venom_spear|Venom Spear|رمح السم
tooltip.eightfold.lunge|Right-click: Lunge|زر أيمن: طعنة اندفاعية
codex.eightfold.weapon.venom_spear|A piercing lunge line. Longer from T4.|طعنة خارقة في خط مستقيم. أطول من المستوى 4.
item.eightfold.frost_halberd|Frost Halberd|مطرد الصقيع
tooltip.eightfold.frost_sweep|Right-click: Frost Sweep|زر أيمن: مسحة الصقيع
codex.eightfold.weapon.frost_halberd|A wide slowing sweep. Absorption from T4.|ضربة واسعة بتبطئ الأعداء. درع امتصاص من المستوى 4.
item.eightfold.shadow_daggers|Twin Shadow Daggers|خناجر الظل
tooltip.eightfold.blink|Right-click: Blink Backstab|زر أيمن: طعنة من الخلف
codex.eightfold.weapon.shadow_daggers|Blink behind the nearest foe for a sure crit.|انتقل ورا أقرب عدو بضربة حرجة مضمونة.
item.eightfold.storm_staff|Storm Bow-Staff|عصا العاصفة
tooltip.eightfold.bolt|Right-click: Lightning Beam|زر أيمن: شعاع البرق
codex.eightfold.weapon.storm_staff|A 28-block lightning beam.|شعاع برق مداه 28 بلوك.
item.eightfold.sun_chakram|Sun Chakram|قرص الشمس
tooltip.eightfold.disc|Right-click: Flame Disc|زر أيمن: قرص اللهب
codex.eightfold.weapon.sun_chakram|A piercing disc that hits twice.|قرص خارق بيضرب مرتين.
item.eightfold.grapple_gauntlets|Grapple Gauntlets|قفازات الخطاف
tooltip.eightfold.grapple|Right-click: Grapple|زر أيمن: الخطاف
codex.eightfold.weapon.grapple_gauntlets|Pull yourself 26 blocks and slam on the way.|اسحب نفسك لحد 26 بلوك واضرب اللي حواليك.
item.eightfold.rift_grimoire|Rift Grimoire|كتاب الصدع
tooltip.eightfold.void_beam|Right-click: Void Beam|زر أيمن: شعاع الفراغ
codex.eightfold.weapon.rift_grimoire|A 30-block void beam. Caster weapon.|شعاع فراغ مداه 30 بلوك. سلاح سحري.
codex.eightfold.weapon.silk_katana|From T2: a dash-slash through enemies.|من المستوى 2: اندفاعة تقطع الأعداء.
codex.eightfold.weapon.volcanic_hammer|From T2: a fiery ground slam. Flame ring at T5.|من المستوى 2: ضربة أرض نارية، وحلقة لهب في المستوى 5.
codex.eightfold.weapon.fang_scythe|From T2: pulls enemies in and poisons them.|من المستوى 2: يسحب الأعداء ويسممهم.
item.eightfold.fang_scythe|Fang Scythe|منجل الناب
item.eightfold.sky_key|Sky Key|مفتاح السماء
item.eightfold.magma_key|Magma Key|مفتاح الحمم
entity.eightfold.sky_weaver|The Sky-Tower Weaver|ناسجة برج السماء
entity.eightfold.volcano_crusher|The Volcano Crusher|ساحق البركان
key.eightfold.codex|Open Codex|فتح السجل
screen.eightfold.codex|EIGHTFOLD CODEX|سجل الثماني
tooltip.eightfold.reap|Right-click: Reap (pull and poison)|زر أيمن: الحصاد (سحب وتسميم)
codex.eightfold.tab.weapons|Weapons|الأسلحة
codex.eightfold.tab.lords|Lords|الزعماء
codex.eightfold.tab.elements|Guide|الدليل
codex.eightfold.katana|Silk Katana|كاتانا الحرير
codex.eightfold.katana.text|Fast. From T2: a dash-slash through enemies.|سريعة. من المستوى 2: اندفاعة تقطع الأعداء.
codex.eightfold.hammer|Volcanic Hammer|المطرقة البركانية
codex.eightfold.hammer.text|Heavy. From T2: a fiery ground slam.|ثقيلة. من المستوى 2: ضربة أرض نارية.
codex.eightfold.scythe|Fang Scythe|منجل الناب
codex.eightfold.scythe.text|From T2: pulls enemies in and poisons them.|من المستوى 2: يسحب الأعداء ويسممهم.
codex.eightfold.fang|Forest Fang - 220 HP|ناب الغابة - 220
codex.eightfold.fang.text|Altar: mossy cobblestone. Escape the ring through its gap.|المذبح: حجر مطحلب. اهرب من فتحة الحلقة.
codex.eightfold.sky|Sky-Tower Weaver - 300 HP|ناسجة السماء - 300
codex.eightfold.sky.text|Altar: chiseled stone bricks. Hide behind walls from the gale.|المذبح: طوب حجري منقوش. استخبى من الريح ورا الحيطان.
codex.eightfold.magma|Volcano Crusher - 400 HP|ساحق البركان - 400
codex.eightfold.magma.text|Altar: blackstone. Make it charge into a wall.|المذبح: الحجر الأسود. خليه يخبط في الحيطة.
codex.eightfold.partner|Spider Partner|رفيق العنكبوت
codex.eightfold.partner.text|Hatch the egg, feed the spider meat, and ride it once grown.|افقس البيضة، أكّل العنكبوت لحمة، واركبه لما يكبر.
codex.eightfold.reactions|Reactions|التفاعلات
codex.eightfold.reactions.text|Hit with two different elements within 10 seconds.|اضرب بعنصرين مختلفين خلال 10 ثواني.
codex.eightfold.upgrade|Evolving|التطوير
codex.eightfold.upgrade.text|Core in offhand, sneak and use the weapon.|النواة في اليد التانية، وتسلّل واضغط بالسلاح.
item.eightfold.silk_katana|Silk Katana|كاتانا الحرير
item.eightfold.volcanic_hammer|Volcanic Hammer|المطرقة البركانية
item.eightfold.silk_echo|Silk Echo|صدى الحرير
item.eightfold.awakening_core|Awakening Core|نواة الصحوة
item.eightfold.dormant_manacle|Dormant Manacle|القيد الخامد
item.eightfold.fang_key|Fang Key|مفتاح الناب
item.eightfold.haven_seed|Haven Seed|بذرة الملاذ
message.eightfold.creative_only|Creative mode only|في وضع الإبداع فقط
entity.eightfold.spider_partner|Spider Partner|رفيق العنكبوت
entity.eightfold.forest_fang|The Forest Fang|ناب الغابة
itemGroup.eightfold|Eightfold|الثماني
category.eightfold|Eightfold|الثماني
key.eightfold.dodge|Dodge-Dash|اندفاعة المراوغة
bossbar.eightfold.stagger|Stagger|الترنّح
tooltip.eightfold.tier|Tier %s|المستوى %s
tooltip.eightfold.skill_locked|Skill unlocks at Tier 2|المهارة تفتح في المستوى 2
tooltip.eightfold.slam|Right-click: Ground Slam|زر أيمن: ضربة الأرض
tooltip.eightfold.dash_slash|Right-click: Dash Slash|زر أيمن: شقّ الاندفاع
tooltip.eightfold.upgrade|Sneak + use with a core in offhand to evolve|تسلّل واضغط والنواة في اليد الأخرى للتطوير
message.eightfold.sync|Sync %s%%|التناغم %s%%
message.eightfold.overdrive|OVERDRIVE!|أقصى طاقة!
element.eightfold.silk|Silk|حرير
element.eightfold.poison|Poison|سم
element.eightfold.fire|Fire|نار
element.eightfold.frost|Frost|صقيع
element.eightfold.lightning|Lightning|برق
element.eightfold.shadow|Shadow|ظل
reaction.eightfold.steam_melt|Steam Melt|انصهار البخار
reaction.eightfold.wildfire_blast|Wildfire Blast|انفجار الحريق
reaction.eightfold.shatter_shock|Shatter Shock|صدمة التحطيم
reaction.eightfold.venom_overload|Venom Overload|فرط السم
reaction.eightfold.web_bind|Web Bind|قيد الشبكة
reaction.eightfold.eclipse_shift|Eclipse Shift|تحوّل الكسوف"""
rows = [l.split('|') for l in keys.splitlines()]
names_ = {k: (e, a) for k, e, a in rows}
for k, e, a in list(rows):
    if k.startswith('codex.eightfold.weapon.'):
        w = k.rsplit('.', 1)[1]
        rows.append(['codex.eightfold.entry.' + w, e, a])
        rows.append(['codex.eightfold.title.' + w, *names_['item.eightfold.' + w]])
put('assets/eightfold/lang/en_us.json', {k: e for k, e, a in rows})
put('assets/eightfold/lang/ar_sa.json', {k: a for k, e, a in rows})
