#!/usr/bin/env python3
"""Os sons do mod: junta as receitas de tools/art/sons/ e escreve os .ogg e o sounds.json.

    python3 tools/art/sons.py                 todos
    python3 tools/art/sons.py dragon_roar     so os que comecam assim
    python3 tools/art/sons.py --medir         so mede, sem escrever

Cada receita soma gravacoes de dominio publico (fontes/, com a origem em fontes/ORIGENS.md) com camadas feitas por conta.
A semente e fixa: rodar de novo da o mesmo som. Precisa de numpy, scipy e ffmpeg.
"""
import importlib
import json
import re
import subprocess
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / 'sons'))
from som import SR, Voice, finish, measure  # noqa: E402
import numpy as np  # noqa: E402

ROOT = HERE.parents[1] / 'src/main'
ASSETS = ROOT / 'resources/assets/fightingarts'
GROUPS = [f.stem for f in sorted((HERE / 'sons').glob('*.py')) if f.stem != 'som']
CAPTIONS = [('swing', 'swing'), ('hit_heavy', 'heavy'), ('hit', 'hit'), ('knock', 'heavy'), ('slam', 'slam'), ('blast', 'blast'), ('wall', 'wall'), ('guard', 'guard'), ('parry', 'parry'),
            ('dash', 'dash'), ('final', 'final'), ('frame', 'frame')]


def recipes():
    return {name: (group, *rest) for group in GROUPS for name, rest in importlib.import_module(group).SOUNDS.items()}


def write(path, x):
    y = np.atleast_2d(x)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', str(len(y)), '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                    '-c:a', 'libvorbis', '-q:a', '4' if len(y) > 1 else '2', str(path)], input=np.clip(y, -1, 1).T.astype('f4').tobytes(), check=True)


def make(job):
    group, name, n, loudness, keep = job
    x = finish(importlib.import_module(group).SOUNDS[name][0](Voice(f'{name}{n}')), loudness)
    if keep: write(ASSETS / 'sounds' / f'{name}{n}.ogg', x)
    return name, n, measure(x)


def caption(name): return next((c for start, c in CAPTIONS if name.startswith(start)), 'voice')


def main():
    wanted = [a for a in sys.argv[1:] if not a.startswith('--')]
    keep = '--medir' not in sys.argv
    every = recipes()
    (ASSETS / 'sounds').mkdir(parents=True, exist_ok=True)
    if keep and not wanted:
        for old in (ASSETS / 'sounds').glob('*.ogg'): old.unlink()
    jobs = [(group, name, n, loudness, keep) for name, (group, _, count, loudness) in every.items() if not wanted or any(name.startswith(w) for w in wanted) for n in range(1, count + 1)]
    with ProcessPoolExecutor() as pool:
        for name, n, m in pool.map(make, jobs, chunksize=1): print(f'{name}{n:<3}', ' '.join(f'{k} {v}' for k, v in m.items()))
    if not keep: return
    index = {name: {'subtitle': f'subtitles.fightingarts.{caption(name)}', 'sounds': [f'fightingarts:{name}{n}' for n in range(1, count + 1)]} for name, (_, _, count, _) in every.items()}
    # A musica vem de musica_mestre.py.
    index |= {f'music_{m}': {'sounds': [{'name': f'fightingarts:music/music_{m}', 'stream': True}]} for m in ('duel', 'full', 'final')}
    (ASSETS / 'sounds.json').write_text(json.dumps(index, indent=1) + '\n')
    java = (ROOT / 'java/fightingarts/CombatSounds.java').read_text()
    known = set(re.findall(r'sound\("(?!music_)(\w+)"\)', java)) | {f'frame_{f}' for f in re.findall(r'plates\("(\w+)"', java)}
    for name in sorted(set(every) ^ known): print('!! so de um lado:', name, '(receita)' if name in every else '(CombatSounds.java)')
    files = list((ASSETS / 'sounds').glob('*.ogg'))
    print(len(files), 'arquivos,', sum(f.stat().st_size for f in files) // 1024, 'KB')


if __name__ == '__main__': main()
