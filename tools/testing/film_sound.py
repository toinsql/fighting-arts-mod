#!/usr/bin/env python3
"""Poe o som nos filmes do servidor de teste, que roda sem placa de som.

    python3 tools/testing/film_sound.py film-sounds.tsv pasta-dos-sons pasta-dos-filmes

Qa.java anota cada som que o jogo tocou num filme: filme, segundo, arquivo, volume, tom e lado.
"""
import csv
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

import numpy as np

SR = 48000


def load(path):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(path), '-f', 'f32le', '-ac', '1', '-ar', str(SR), '-'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, 'f4').astype('f8')


def main():
    notes, sounds, films = map(Path, sys.argv[1:4])
    heard = defaultdict(list)
    with open(notes) as f:
        for row in csv.reader(f, delimiter='\t'):
            if len(row) == 6: heard[row[0]].append((float(row[1]), row[2], float(row[3]), float(row[4]), float(row[5])))
    cache = {}
    for film in sorted(films.glob('*.mp4')):
        length = float(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', str(film)], capture_output=True, text=True, check=True).stdout)
        out = np.zeros((int(length * SR), 2))
        for at, name, gain, pitch, pan in heard.get(film.stem, []):
            if name not in cache: cache[name] = load(sounds / name)
            x = cache[name]
            x = np.interp(np.arange(0, len(x) - 1, pitch), np.arange(len(x)), x) * gain
            i = max(0, int(at * SR))
            n = min(len(x), len(out) - i)
            if n <= 0: continue
            side = np.clip(pan, -1, 1) * .55
            out[i:i + n, 0] += x[:n] * np.sqrt((1 - side) / 2) * 1.2
            out[i:i + n, 1] += x[:n] * np.sqrt((1 + side) / 2) * 1.2
        out = np.where(np.abs(out) > .7, np.sign(out) * (.7 + .28 * np.tanh((np.abs(out) - .7) / .28)), out)
        new = film.with_suffix('.sound.mp4')
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', str(film), '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-map', '0:v', '-map', '1:a', '-c:v', 'copy',
                        '-c:a', 'aac', '-b:a', '160k', '-shortest', '-movflags', '+faststart', str(new)], input=out.astype('f4').tobytes(), check=True)
        new.replace(film)
        print(film.name, len(heard.get(film.stem, [])), 'sons')


if __name__ == '__main__': main()
