"""Converts the pack's boss/scorpion/partner models into one JSON format the mod loads.
Usage: python3 -I tools/models.py <extracted-pack-dir>. Reads the pack as data only."""
import json, os, re, shutil, sys

pack = sys.argv[1]
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
assets = os.path.join(root, "src/main/resources/assets/eightfold")
models, textures = os.path.join(assets, "rigs"), os.path.join(assets, "textures/entity/rig")
os.makedirs(models, exist_ok=True)
os.makedirs(textures, exist_ok=True)
old = os.path.join(pack, "source/assets/eightfold/textures/entity")
names = {"sky_tower_weaver": "sky_weaver"}

def save(name, tex, parts, legs):
    with open(os.path.join(models, name + ".json"), "w") as f:
        json.dump({"tex": tex, "parts": parts, "legs": legs}, f, separators=(",", ":"))

for b in json.load(open(os.path.join(pack, "bosses.json")))["bosses"]:
    name = names.get(b["id"], b["id"])
    parts = [{"n": p["name"], "p": None if p["parent"] == b["group"] else p["parent"],
              "o": p["pivot"], "r": p["rotation_rad"],
              "c": [c["uv"] + c["offset"] + c["size"] for c in p["cubes"]]} for p in b["parts"]]
    save(name, [512, 512], parts, [[l["a"], l["b"], l["side"], l["phase"]] for l in b["legs"]])
    for key, suffix in (("body", ""), ("phase2", "_p2"), ("glow", "_glow")):
        shutil.copyfile(os.path.join(pack, "textures", b["textures"][key]), os.path.join(textures, name + suffix + ".png"))

num = r"\(?(?:\(float\))?(-?[\d.]+)f\)?"
call = re.compile(r'(?:class_5610 (\w+) = )?(\w+)\.method_32117\("([\w-]+)", (.*)\);\s*$')
cube = re.compile(r"method_32101\((\d+), (\d+)\)|method_32097\(" + ", ".join([num] * 6) + r"\)")
move = re.compile(r"method_32091\(" + ", ".join([num] * 6) + r"\)|method_32090\(" + ", ".join([num] * 3) + r"\)")

def java(path, name):
    src = open(path).read()
    size = re.search(r"class_5607\.method_32110\(\(class_5609\)\w+, \(int\)(\d+), \(int\)(\d+)\)", src)
    tex = [int(size[1]), int(size[2])] if size else None
    parts, variables, missed = [], {}, 0
    for line in src.splitlines():
        m = call.search(line.strip())
        if not m:
            missed += "method_32117" in line
            continue
        var, parent, part, body = m.groups()
        uv, cubes = [0, 0], []
        for c in cube.finditer(body):
            if c[1] is not None:
                uv = [int(c[1]), int(c[2])]
            else:
                cubes.append(uv + [float(c[i]) for i in range(3, 9)])
        t = move.search(body)
        o, r = [0, 0, 0], [0, 0, 0]
        if t and t[1] is not None:
            o, r = [float(t[i]) for i in (1, 2, 3)], [float(t[i]) for i in (4, 5, 6)]
        elif t:
            o = [float(t[i]) for i in (7, 8, 9)]
        if var:
            variables[var] = part
        parts.append({"n": part, "p": variables.get(parent), "o": o, "r": r, "c": cubes})
    legs, have = [], {p["n"] for p in parts}
    for p in parts:
        n = p["n"]
        upper = re.fullmatch(r"l(\d+)a", n) or re.fullmatch(r"la(-?\d+)", n)
        if upper:
            lower = n[:-1] + "b" if n.endswith("a") else "lb" + upper[1]
            if lower in have:
                legs.append([n, lower, 1 if p["o"][0] >= 0 else -1, len(legs) // 2])
    cubes = sum(len(p["c"]) for p in parts)
    print(name, "tex", tex, "parts", len(parts), "cubes", cubes, "legs", len(legs), "unparsed", missed)
    return tex, parts, legs

for cls, name, files in (("ScorpionModel", "hollow_scorpion", ("scorpion.png", "scorpion_glow.png")),
                         ("PartnerModels", "partner", ("partner_spider.png", "partner_spider_glow.png"))):
    tex, parts, legs = java(os.path.join(pack, "source/com/eightfold/entity", cls + ".java"), name)
    from_png = open(os.path.join(old, files[0]), "rb").read(24)
    tex = tex or [int.from_bytes(from_png[16:20], "big"), int.from_bytes(from_png[20:24], "big")]
    save(name, tex, parts, legs)
    shutil.copyfile(os.path.join(old, files[0]), os.path.join(textures, name + ".png"))
    shutil.copyfile(os.path.join(old, files[1]), os.path.join(textures, name + "_glow.png"))
shutil.copyfile(os.path.join(textures, "hollow_scorpion.png"), os.path.join(textures, "hollow_scorpion_p2.png"))
shutil.copyfile(os.path.join(old, "partner_sovereign.png"), os.path.join(textures, "partner_p2.png"))
for role in ("orin", "kael", "mira", "talia", "vex"):
    shutil.copyfile(os.path.join(old, f"npc_{role}.png"), os.path.join(assets, f"textures/entity/npc_{role}.png"))
