#!/usr/bin/env bash
# Perfil descartável do Actions. Não altera as opções dos jogadores.
set -euo pipefail
game=$1 pack=$2
mkdir -p "$game"/{config,mods,shaderpacks}
while IFS=$'\t' read -r path sha url; do
  case "$path" in mods/*|"shaderpacks/$pack.zip") ;; *) continue;; esac
  curl --retry 4 -fsSL "$url" -o "$game/$path"
  echo "$sha  $game/$path" | sha512sum -c -
done < "$(dirname "$0")/shaders.tsv"
if [ "$pack" = off ]; then printf 'enableShaders=false\ndisableUpdateMessage=true\n' > "$game/config/iris.properties"; exit 0; fi
test -s "$game/shaderpacks/$pack.zip"
printf 'enableShaders=true\nshaderPack=%s.zip\ndisableUpdateMessage=true\n' "$pack" > "$game/config/iris.properties"
# Limite de memória compartilhada do llvmpipe.
if [ "$pack" = photon ]; then echo SH_SKYLIGHT=false > "$game/shaderpacks/photon.zip.txt"; fi
if [ "$pack" = kappa ]; then echo ResolutionScale=1.0 > "$game/shaderpacks/kappa.zip.txt"; fi
