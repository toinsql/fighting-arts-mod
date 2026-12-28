"""Valida clipes, ícones e a matriz de capturas do Minecraft gerada por QaScenes.review.

python tools/estilos/auditar_mare.py [pasta com shots-take<estilo>/screenshots]
"""
import csv
import hashlib
import json
import math
from collections import defaultdict
from pathlib import Path
import sys

from PIL import Image, ImageStat

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/fightingarts'
SCHOOLS = 'sonda quilha farol seda neve viela'.split()


def unique(seen, data, key):
    digest = hashlib.sha256(data).digest()
    if digest in seen:
        raise ValueError(f'{key} repete {seen[digest]}')
    seen[digest] = key


def schedule(name, beats):
    # Os ticks representam a agenda do cliente, não o relógio do servidor.
    if name == 'sonda':
        yield 'slots_fp', [6]
    for view in ('fp', 'close'):
        yield 'basic_' + view, [2, 4, 6, 9]
    yield 'reveal', [30, 56, 63, 70, 80]
    for mode, count in [('base', 4), ('awake', 7)]:
        yield ('awake_' if mode == 'awake' else '') + 'hud_fp', [2]
        for key in range(1, count + 1):
            if key == 4:
                ticks = [8, 17, 23]
            else:
                clip = 'skill' + str(key) + ('_awake' if mode == 'awake' and key <= 3 else '')
                seq = beats[clip]
                ticks = {int(seq[0]['tick']) - 2, int(seq[-1]['length']) - 3}
                ticks.update(int(b['tick']) + 2 for b in seq)
            for view in ('fp', 'wide' if key == 7 else 'side'):
                yield f'{mode}_{key}_{view}', sorted(ticks)


def main(folder):
    tracks, masks, pictures, missing = {}, {}, {}, []
    for name in SCHOOLS:
        with (ASSETS / 'styles' / (name + '_score.csv')).open(encoding='utf8') as file:
            beats = defaultdict(list)
            for row in csv.DictReader(file):
                beats[row['clip']].append(row)
        sheet = Image.open(ASSETS / 'textures/gui' / (name + '_seals.png')).getchannel('A')
        for i in range(8):
            x, y = i % 4 * 32, i // 4 * 32
            mask = sheet.crop((x, y, x+32, y+32))
            if not mask.getbbox():
                raise ValueError(f'{name} sem ícone {i}')
            unique(masks, mask.tobytes(), (name, i))

        clips = json.loads((ASSETS / 'animations' / (name + '.json')).read_text())['animations']
        for clip in [*beats, 'leap', 'dive', 'dive_land', 'enter_mode_full']:
            pair = [clips[prefix + clip] for prefix in ('fa_', 'fa_fp_')]
            length = pair[0]['animation_length']
            if length != pair[1]['animation_length']:
                raise ValueError(f'{name}/{clip} duração diferente entre câmeras')
            last = -1
            for beat in beats.get(clip, []):
                tick = int(beat['tick'])
                if not last < tick < int(beat['length']) or abs(int(beat['length'])-length*20) > .001:
                    raise ValueError(f'{name}/{clip} contato inválido no tick {tick}')
                last = tick
            for view, motion in enumerate(pair):
                keys = ['left_arm', 'right_arm', 'right_item']
                if name == 'seda':
                    keys.append('left_item')
                pose = {key: motion['bones'][key] for key in keys}
                for bone in pose.values():
                    for channel in bone.values():
                        for t, values in channel.items():
                            if not 0 <= float(t) <= length + .001 or not all(map(math.isfinite, values)):
                                raise ValueError(f'{name}/{clip} amostra inválida em {t}')
                unique(tracks, json.dumps(pose, sort_keys=True).encode(), (name, clip, view))

        if folder:
            base = folder / ('shots-take'+name) / 'screenshots'
            for label, ticks in schedule(name, beats):
                for tick in ticks:
                    path = base / f'take{name}_{label}_{tick:03d}.png'
                    if not path.exists():
                        missing.append(path.name)
                        continue
                    with Image.open(path) as shot:
                        rgb = shot.convert('RGB')
                        if max(ImageStat.Stat(rgb).stddev) < 6:
                            raise ValueError(f'Conferir tela uniforme em {path.name}')
                        unique(pictures, rgb.tobytes(), path.name)
    print(len(tracks), 'trilhas distintas,', len(masks), 'silhuetas distintas,', len(pictures), 'capturas conferidas')
    if missing:
        raise SystemExit('Faltam ' + str(len(missing)) + ' capturas. ' + ', '.join(missing))


if __name__ == '__main__':
    main(Path(sys.argv[1]) if len(sys.argv) > 1 else None)
