"""Baixa alguns mods do Floodborn para a instancia de teste, conferindo o tamanho e o sha512 da lista.

    python3 tools/testing/packmods.py katana           Simply Swords e o que ele precisa
    python3 tools/testing/packmods.py katana ships     mais Sable, Create e Toin's Sable Seas
"""
import hashlib
import subprocess
import sys
from pathlib import Path

LIST = "https://raw.githubusercontent.com/toinsql/FLOODBORN/main/downloads.tsv"
SETS = {
    "katana": ("mods/simplyswords-neoforge", "mods/SimplyTooltips-neoforge", "mods/architectury-", "mods/fzzy_config-", "mods/kotlinforforge-"),
    "ships": ("mods/sable-neoforge", "mods/create-1.21.1", "mods/create-aeronautics-bundled", "mods/Toin-Pirate-Sable-Seas", "mods/player-animation-lib"),
}
WANTED = tuple(name for key in sys.argv[1:] for name in SETS[key])
mods = Path("run/qa/mods")
mods.mkdir(parents=True, exist_ok=True)
found = 0
for line in subprocess.check_output(["curl", "-fsSL", "--retry", "4", LIST]).decode().splitlines():
    policy, digest, size, path, url = line.split("\t")
    if not path.startswith(WANTED):
        continue
    jar = mods / Path(path).name
    subprocess.run(["curl", "-fsSL", "--retry", "4", "--retry-all-errors", "--globoff", "--proto", "=https", url, "-o", str(jar)], check=True)
    if jar.stat().st_size != int(size) or hashlib.sha512(jar.read_bytes()).hexdigest() != digest:
        raise SystemExit("arquivo diferente da lista: " + path)
    found += 1
    print("[QA] mod", jar.name)
if found != len(WANTED):
    raise SystemExit(f"faltaram mods: {found} de {len(WANTED)}")
