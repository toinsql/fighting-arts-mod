"""Populate only the disposable QA instance. Use the local mod under test."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
from pathlib import Path
import subprocess

manifest = "https://raw.githubusercontent.com/toinsql/FLOODBORN/182f380405928e735a5a27ff9117a7f5fa6bdca7/manifesto.txt"
mods = Path("run/qa/mods")
mods.mkdir(exist_ok=True, parents=True)

def download(record):
    policy, digest, size, path, url = record
    jar = mods / Path(path).name
    subprocess.run(["curl", "-fsSL", "--retry", "4", "--retry-all-errors", "--globoff",
                    "--proto", "=https", url, "-o", str(jar)], check=True)
    if jar.stat().st_size != int(size) or hashlib.sha512(jar.read_bytes()).hexdigest() != digest:
        raise ValueError(path)

lines = subprocess.check_output(["curl", "-fsSL", "--retry", "3", manifest]).decode().splitlines()
entries = [line.split("\t") for line in lines]
records = [r for r in entries if len(r)==5 and r[3].startswith("mods/")
           # Dev bootstrap failure and manifest conflict with Corpse 1.1.22, respectively.
           and r[3] not in {"mods/CustomSkinLoader_Universal-15.1.jar","mods/pirate_maps-1.1.8.jar"}
           and r[3].endswith(".jar") and not r[3].startswith("mods/fighting-arts-")]
with ThreadPoolExecutor(6) as pool:
    list(pool.map(download, records))
print("FA-FLOODBORN verified",len(records),"external jars")
