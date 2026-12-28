#!/usr/bin/env python3
"""Confere um estilo sem abrir o jogo: registros, arquivos, clipes, tempos, traducoes e tamanhos das imagens.

    python tools/estilos/conferir_estilo.py lanca

Termina com OK ou com a lista do que falta. ERRO tem que ser arrumado. AVISO e para voce olhar.
"""
import json
import re
import sys
from PIL import Image
from animar import OBRIGATORIOS
from registros import A, C, GERADOS, J, MOLDES, RAIZ, REGISTROS, ler, trocar

CONTATO = {
    "sonda": ("SPLASH", "TRIDENT_HIT"),
    "quilha": ("ASH", "STONE_BREAK"),
    "farol": ("END_ROD", "AMETHYST_BLOCK_HIT"),
    "seda": ("CRIT", "CHAIN_HIT"),
    "neve": ("SNOWFLAKE", "PLAYER_ATTACK_SWEEP"),
    "viela": ("SMALL_FLAME", "FIREWORK_ROCKET_SHOOT"),
}

LIVRES = ("StyleWeapons.java", "StyleWeaponSlot.java", "QaScenes.java", "README.md")


def padrao(linha):
    """A linha do registro como busca: espacos, numeros e as escolhas do estilo podem mudar."""
    linha = re.sub(r"\\[0-9]", "__X__", linha)
    saida = ""
    for parte in re.split(r"(__[A-Z_]+__|\s+|0x[0-9a-f]+|(?<![A-Za-z_0-9])-?[0-9]*\.?[0-9]+(?![A-Za-z_0-9]))", linha.strip()):
        saida += ".*?" if parte.startswith("__") else r"\s*" if parte.isspace() else r"[-0-9.a-fx]+" if re.fullmatch(r"-?[0-9]*\.?[0-9]+|0x[0-9a-f]+", parte) else re.escape(parte)
    return saida


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    i = sys.argv[1].lower()
    erros, avisos = [], []
    nomes = [f.stem[:-6] for f in (RAIZ / J).glob("*Skills.java") if f.stem[:-6].lower() == i]
    if not nomes:
        raise SystemExit(f"ERRO: nao existe {J}<Nome>Skills.java para o id {i}")
    n = nomes[0]
    external = "FloodbornGear.sample(" in ler(f"{J}{n}.java")[0]
    if external:
        import csv
        score = RAIZ / A / f"styles/{i}_score.csv"
        with score.open(encoding="utf8") as file:
            beats = list(csv.DictReader(file))
        if "WEAPON" in ler(f"{J}{n}.java")[0] or list((RAIZ/"src/main/resources").rglob(i+"_arma.*")):
            erros.append("arma substituta registrada")
        sheet = Image.open(RAIZ/A/f"textures/gui/{i}_seals.png")
        icons = [sheet.crop((x,y,x+32,y+32)) for x in range(0,128,32) for y in (0,32)]
        if len(set(icon.tobytes() for icon in icons if icon.getbbox())) != 8:
            erros.append("selos vazios ou repetidos")
    for arquivo, modo, _, texto, vezes, motivo in REGISTROS:
        if external and motivo == "a arma aceita encantamento de espada":
            continue
        if "__CENAS__" in texto:
            texto = "static void modelo() {"
        linha = next(l for l in texto.split("\n") if "odelo" in l or "MODELO" in l or "__TITULO__" in l)
        if external and i in CONTATO and arquivo.endswith("CombatFeedbackClient.java"):
            particle, sound = CONTATO[i]
            linha = linha.replace("ParticleTypes.CRIT", "ParticleTypes." + particle).replace("SoundEvents.CHAIN_HIT", "SoundEvents." + sound)
        # Dual kits must synchronize and equip BOTH items, including the shield.
        if i in ("farol", "seda"):
            secondary = "new ItemStack(net.minecraft.world.item.Items.SHIELD)" if i == "farol" else "Modelo.sample()"
            if motivo == "armas mandadas ao cliente":
                linha = linha.replace("getItem(0).copy())", "getItem(0).copy(), StyleWeapons.of(player).getItem(1).copy())")
            if motivo == "fotos: equipa o estilo":
                linha = "case MODELO -> { kit.setItem(0, Modelo.sample()); kit.setItem(1, " + secondary + "); }"
            if motivo == "mostra um encaixe so":
                linha = "farol() || archery() || hasMatterBlade() ? 2"
            if motivo == "deixa colocar a arma no encaixe":
                linha = ("return position == 1 && weapons.getItem(2).isEmpty() && (StyleWeapons.straight(first) || Farol.weapon(first));" if i == "farol"
                         else "if (position == 1 && Seda.weapon(first) && Seda.weapon(stack) && weapons.getItem(2).isEmpty()) return true;")
        if external and i in ("viela","neve"):
            if motivo == "mostra um encaixe so":
                linha = "farol() || archery() || hasMatterBlade() ? 2 : SANTORYU_SLOTS"
            if motivo == "deixa colocar a arma no encaixe":
                linha = "Farol.weapon(stack) || Viela.weapon(stack) || Seda.weapon(stack)"
        acha = len(re.findall(padrao(trocar(linha, n).rstrip().rstrip(";,") if modo == "regex" else trocar(linha, n)), ler(arquivo)[0], re.S))
        if acha < (vezes if modo in ("regex", "depois") else 1):
            (avisos if arquivo.endswith(LIVRES) else erros).append(f"{arquivo}: falta o registro \"{trocar(linha, n).strip()[:110]}\" ({motivo})")
    for caminho in [trocar(d, n) for d in MOLDES.values()] + [trocar(g, n) for g in GERADOS]:
        if external and i + "_arma." in caminho:
            continue
        if not (RAIZ / caminho).exists():
            erros.append(f"falta o arquivo {caminho}")
    if erros:
        return fim(erros, avisos)
    # clipes e tempos
    clipes = json.loads(ler(A + f"animations/{i}.json")[0])["animations"]
    if external:
        for beat in beats:
            for view in ("fa_", "fa_fp_"):
                clip = clipes[view + beat["clip"]]
                if abs(clip["animation_length"]*20 - int(beat["length"])) > .01 or not 0 < int(beat["tick"]) < int(beat["length"]):
                    erros.append("contato fora do clipe " + view + str(beat))
    faltam = [c for c in OBRIGATORIOS if "fa_" + c not in clipes]
    if faltam:
        erros.append("faltam clipes: " + ", ".join(faltam))
    tempos = json.loads(ler(A + f"styles/{i}_timing.json")[0])
    for c in ("enter_mode_simple", "enter_mode_common", "enter_mode_common2", "enter_mode_full", "exit_mode_simple", "exit_mode"):
        if c not in tempos:
            erros.append(f"TIMING sem {c}")
        elif abs(tempos[c]["length"] - clipes.get("fa_" + c, {}).get("animation_length", tempos[c]["length"])) > .02:
            erros.append(f"{c}: o clipe dura {clipes['fa_' + c]['animation_length']} e o TIMING diz {tempos[c]['length']}")
    if "impact" not in tempos.get("enter_mode_full", {}):
        erros.append("TIMING de enter_mode_full sem impact")
    for c in OBRIGATORIOS:
        a, b = clipes.get("fa_" + c), clipes.get("fa_fp_" + c)
        if a and b and c.startswith(("hit", "skill", "leap", "dive", "enter", "exit")) and abs(a["animation_length"] - b["animation_length"]) > .02:
            erros.append(f"{c} dura {a['animation_length']} e fp_{c} dura {b['animation_length']}: tem que ser igual")
    # a skill nao pode acabar antes do ultimo golpe, e o clipe nao pode acabar antes do golpe
    java = ler(f"{J}{n}.java")[0]
    bainha = re.search(r"boolean SHEATH = (true|false)", ler(f"{C}{n}Model.java")[0])
    poses = re.search(r"^BAINHA = (True|False)", ler(f"tools/art/{i}_poses.py")[0], re.M)
    if bainha and poses and bainha[1].lower() != poses[1].lower():
        erros.append(f"BAINHA em {i}_poses.py e SHEATH em {n}Model.java estao diferentes")
    # linguas
    efeitos = set(re.findall(r'hit\(p, e, [^;]*?"(\w+)"\)', ler(f"{J}{n}Skills.java")[0]))
    if "extends SchoolCombat" in ler(f"{J}{n}Skills.java")[0]:
        efeitos.update(("1", "2", "3", "5", "6", "7", "dive"))
    chaves = {f"fightingarts.{i}.name", f"fightingarts.{i}.awake"} | {f"death.attack.fightingarts.{i}_{k}" for k in efeitos | {"basic", "awakening"}}
    for idioma in ("pt_br", "en_us"):
        try:
            mapa = json.loads(ler(A + f"lang/{idioma}.json")[0])
        except json.JSONDecodeError as e:
            erros.append(f"lang/{idioma}.json quebrado: {e}")
            continue
        erros += [f"lang/{idioma}.json sem {k}" for k in sorted(chaves - set(mapa))]
    # imagens
    for arquivo, tamanho in ((f"textures/gui/hud/{i}.png", (128, 160)), (f"textures/gui/{i}_seals.png", (128, 64)), (f"textures/item/{i}_arma.png", (16, 16))):
        if external and "_arma." in arquivo:
            continue
        com = Image.open(RAIZ / A / arquivo).size
        if com != tamanho:
            erros.append(f"{arquivo} tem {com} e precisa ter {tamanho}")
    # efeitos: todo Effect precisa de desenho
    nomes_fx = re.search(r"enum Effect \{([^}]*)\}", java)
    vfx = ler(f"{C}{n}Vfx.java")[0]
    for e in re.findall(r"[A-Z_0-9]+", nomes_fx[1] if nomes_fx else ""):
        if not re.search(rf"case [^>]*\b{e}\b", vfx):
            erros.append(f"{n}Vfx.start nao desenha {e}")
    for caminho in [trocar(d, n) for d in MOLDES.values()]:
        if external and i + "_arma." in caminho:
            continue
        t = ler(caminho)[0]
        for k, linha in enumerate(t.split("\n"), 1):
            if re.search(r"\b[Mm]odelo\b|MODELO", linha):
                erros.append(f"{caminho}:{k}: sobrou a palavra modelo")
            if "TROCAR" in linha:
                avisos.append(f"{caminho}:{k}: ainda marcado TROCAR. Decida e apague a palavra TROCAR")
    fim(erros, avisos)


def fim(erros, avisos):
    for a in avisos:
        print("AVISO", a)
    for e in erros:
        print("ERRO ", e)
    print(f"{len(erros)} erros, {len(avisos)} avisos" if erros else f"OK, com {len(avisos)} avisos")
    raise SystemExit(bool(erros))


if __name__ == "__main__":
    main()
