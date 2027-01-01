#!/usr/bin/env python3
"""Poe o som nos filmes do servidor de teste, que roda sem placa de som.

    python3 tools/testing/film_sound.py film-sounds.tsv pasta-dos-sons pasta-dos-filmes

Qa.java anota cada som que o jogo tocou num filme: filme, segundo, arquivo, volume, tom e lado. As linhas @level dizem
quanto os outros sons baixaram num fotograma de impacto. A mistura abaixo repete a conta do jogo, com o mesmo teto.
"""
import csv
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np

SR = 48000


def load(path):
    probe = subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'stream=channels', '-of', 'csv=p=0', str(path)], capture_output=True, text=True, check=True).stdout
    ch = 2 if probe.strip().startswith('2') else 1
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(path), '-f', 'f32le', '-ac', str(ch), '-ar', str(SR), '-'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, 'f4').astype('f8').reshape(-1, ch)


def limit(x, top=.97):
    """O mesmo papel do limitador do OpenAL: abaixa depressa, volta devagar."""
    block = SR // 500
    n = -(-len(x) // block)
    peak = np.array([np.max(np.abs(x[i * block:(i + 1) * block])) if i * block < len(x) else 0 for i in range(n)])
    want = np.minimum(1, top / np.maximum(peak, 1e-9))
    gain, g = np.ones(n), 1.0
    for i in range(n):
        ahead = want[i:i + 3].min()
        g = ahead if ahead < g else g + (ahead - g) * (1 - np.exp(-2 / 200))
        gain[i] = g
    return np.clip(x * np.interp(np.arange(len(x)), np.arange(n) * block, gain)[:, None], -top, top)


def main():
    notes, sounds, films = map(Path, sys.argv[1:4])
    heard = defaultdict(list)
    with open(notes) as f:
        for row in csv.reader(f, delimiter='\t'):
            if len(row) == 6: heard[row[0]].append((float(row[1]), row[2], float(row[3]), float(row[4]), float(row[5])))
    cache = {}
    for film in sorted(films.glob('*.mp4')):
        length = float(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', str(film)], capture_output=True, text=True, check=True).stdout)
        world, frames = np.zeros((int(length * SR), 2)), np.zeros((int(length * SR), 2))
        level = [(0, 1)] + [(at, gain) for at, name, gain, _, _ in heard.get(film.stem, []) if name == '@level']
        for at, name, gain, pitch, pan in heard.get(film.stem, []):
            if name == '@level': continue
            if name not in cache: cache[name] = load(sounds / name)
            x = cache[name]
            when = np.arange(0, len(x) - 1, pitch)
            x = np.stack([np.interp(when, np.arange(len(x)), c) for c in x.T], 1) * gain
            i = max(0, int(at * SR))
            out = frames if '_frame_' in name else world
            n = min(len(x), len(out) - i)
            if n <= 0: continue
            if x.shape[1] == 2: out[i:i + n] += x[:n]
            else:
                side = np.clip(pan, -1, 1) * .55
                out[i:i + n, 0] += x[:n, 0] * np.sqrt((1 - side) / 2) * 1.2
                out[i:i + n, 1] += x[:n, 0] * np.sqrt((1 + side) / 2) * 1.2
        at, gain = zip(*level)
        # Cada anotacao vale ate a seguinte.
        world *= np.array(gain)[np.searchsorted(at, np.arange(len(world)) / SR, 'right') - 1][:, None]
        out = limit(world + frames)
        new = film.with_suffix('.sound.mp4')
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', str(film), '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-map', '0:v', '-map', '1:a', '-c:v', 'copy',
                        '-c:a', 'aac', '-b:a', '192k', '-shortest', '-movflags', '+faststart', str(new)], input=out.astype('f4').tobytes(), check=True)
        new.replace(film)
        print(film.name, len(heard.get(film.stem, [])), 'sons')


if __name__ == '__main__': main()
