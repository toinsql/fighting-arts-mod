"""Populate only the disposable QA instance. Use the local mod under test."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
from pathlib import Path
import subprocess

manifest = "https://raw.githubusercontent.com/toinsql/FLOODBORN/2eae0dc60043a0cfe0ef1ce616433a4cd7338591/manifesto.txt"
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
entries = [['sempre', 'cabd3256d4c27c3a9adbb4ca4a30efb3007bfb95e77a5c7f2c4f6704ea7f375329dd8c12bed16145d4221091ba31f5a27d187c4cc3df4def985d0f2bf600f0a6', '76186372', 'mods/tpirateswg-2.0.0.jar', 'https://raw.githubusercontent.com/toinsql/FLOODBORN/6b9ddda3bc4373df0c0dae512f91ea47a28d650d/anexos/tpirateswg-2.0.0.jar'] if len(e)==5 and e[3]=='mods/tpirateswg-2.0.0.jar' else e for e in entries]
records = [r for r in entries if len(r)==5 and r[3].startswith("mods/")
           # Dev bootstrap failure and manifest conflict with Corpse 1.1.22, respectively.
           and not r[3].startswith(("mods/CustomSkinLoader_Universal-","mods/pirate_maps-"))
           and r[3].endswith(".jar") and not r[3].startswith("mods/fighting-arts-")]
with ThreadPoolExecutor(6) as pool:
    list(pool.map(download, records))
print("FA-FLOODBORN verified",len(records),"external jars")
