#!/usr/bin/env python3
"""Make hand-made 3D item models loadable by 1.21.1 without changing their design.

The game only accepts element rotations of 0, +-22.5, +-45 and coordinates in -16..32.
Quarter turns are baked into the box, leftovers snap to the nearest legal angle, and
oversized models are shrunk around the centre with the display scale grown to match.
"""
import glob, json, os

MODELS = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/eightfold/models/item')
LEGAL = (-45, -22.5, 0, 22.5, 45)
# where each axis index goes after a +90 degree turn: (source index, sign) per output index
TURN = {'x': ((0, 1), (2, -1), (1, 1)), 'y': ((2, 1), (1, 1), (0, -1)), 'z': ((1, -1), (0, 1), (2, 1))}
NORMALS = {'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0),
           'down': (0, -1, 0), 'south': (0, 0, 1), 'north': (0, 0, -1)}


def turn_vec(v, axis):
    return tuple(v[i] * s for i, s in TURN[axis])


def quarter_turn(element, axis, origin):
    a, b = ([p - o for p, o in zip(element[k], origin)] for k in ('from', 'to'))
    a, b = turn_vec(a, axis), turn_vec(b, axis)
    element['from'] = [round(min(p, q) + o, 4) for p, q, o in zip(a, b, origin)]
    element['to'] = [round(max(p, q) + o, 4) for p, q, o in zip(a, b, origin)]
    names = {v: k for k, v in NORMALS.items()}
    element['faces'] = {names[turn_vec(NORMALS[f], axis)]: face for f, face in element['faces'].items()}


def legalise(element):
    rot = element.get('rotation')
    if not rot or rot['angle'] in LEGAL:
        return
    angle = (rot['angle'] + 180) % 360 - 180
    turns = 0
    while angle > 45:
        angle, turns = angle - 90, turns + 1
    while angle < -45:
        angle, turns = angle + 90, turns - 1
    for _ in range(turns % 4):
        quarter_turn(element, rot['axis'], rot['origin'])
    rot['angle'] = min(LEGAL, key=lambda a: abs(a - angle))


def shrink(model):
    elements = model['elements']
    reach = max(abs(v - 8) for e in elements for v in e['from'] + e['to'])
    if reach <= 24:
        return
    f = 23.99 / reach
    scaled = lambda point: [round(8 + (v - 8) * f, 4) for v in point]
    for e in elements:
        e['from'], e['to'] = scaled(e['from']), scaled(e['to'])
        if 'rotation' in e:
            e['rotation']['origin'] = scaled(e['rotation']['origin'])
    for view in model.get('display', {}).values():
        view['scale'] = [round(s / f, 4) for s in view.get('scale', [1, 1, 1])]


for path in sorted(glob.glob(os.path.join(MODELS, '*.json'))):
    with open(path) as fh:
        text = fh.read()
    model = json.loads(text)
    if 'elements' not in model:
        continue
    before = json.dumps(model, sort_keys=True)
    for e in model['elements']:
        legalise(e)
    shrink(model)
    if json.dumps(model, sort_keys=True) != before:
        with open(path, 'w') as fh:
            json.dump(model, fh, separators=(',', ':') if '\n' not in text.strip() else None,
                      indent=2 if '\n' in text.strip() else None)
        print(os.path.basename(path))
