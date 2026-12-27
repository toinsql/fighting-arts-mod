#!/usr/bin/env python3
"""Cria um estilo de luta novo que ja compila, ja abre no jogo e ja tem as 7 skills funcionando. Depois voce troca as pecas.

    python tools/estilos/novo_estilo.py --nome Lanca --titulo "Lanca do Trovao" --desperto "Olho da Tempestade" ^
        --arma lanca --guardar costas --rampa THUNDER --rampa-desperta VOLT --selo SEAL_EYE --peca SHARD

    --nome            nome do codigo: so letras e numeros, comeca com maiuscula, sem acento. Vira Lanca, lanca e LANCA
    --titulo          nome que o jogador le (com acento)
    --titulo-en       o mesmo em ingles (se faltar, usa o --titulo)
    --desperto        nome do despertar
    --desperto-en     o mesmo em ingles
    --arma            espada, lanca, martelo ou machado: muda o desenho do item e se usa duas maos
    --guardar         bainha (so espada), cintura ou costas
    --rampa           cor principal dos efeitos e da HUD. Lista: python tools/estilos/novo_estilo.py --cores
    --rampa-desperta  cor do despertar
    --rampa-clara     segundo tom (padrao: AIR)
    --fumaca          SMOKE, DUSTY, SOOT ou STEAM
    --selo            desenho no chao: SEAL_BLADES SEAL_ROOTS SEAL_EYE SEAL_TIDE SEAL_COMPASS SEAL_STAVE MOON
    --peca            o que voa: LEAF PETAL FEATHER SHARD ROCK THORN DROP SNOW NOTE
    --formato         de qual estilo vem o formato do aro da HUD: santoryu enxada materia kungfu highwood esgrima
    --ver             so confere se da para criar, sem escrever nada
"""
import argparse
import re
import subprocess
import sys
from registros import A, C, MOLDES, RAIZ, REGISTROS, aplicar, gravar, ler, trocar

SPRITES = {
    "espada": """
.............ooo
............obbo
...........obBbo
..........obBbo.
.........obBbo..
........obBbo...
.......obBbo....
......obBbo.....
.oo..obBbo......
.ogooBBbo.......
..ogGBbo........
...ogGo.........
..ohogGo........
.oHho.ogo.......
otho...oo.......
oto.............
""",
    "lanca": """
............oooo
..........oobbbo
.........obbbBdo
.........obBBdo.
........orbBdo..
.......oRtrdo...
......ohooRo....
.....ohHo.o.....
....ohHo........
...ohHo.........
..ohHo..........
.ohHo...........
ohHo............
ogo.............
Ggo.............
.o..............
""",
    "martelo": """
......ooooo.....
.....odBBbbo....
....odTTBBbbo...
....odtTTBBbo...
.....odtTRBbbo..
......odRrTBbo..
.......orTTBdo..
......ohodtTdo..
.....ohHoodtdo..
....ohHo..odo...
...ohHo....o....
..ohHo..........
.ohHo...........
ogHo............
oGgo............
.oo.............
""",
    "machado": """
.....oooo.......
....obbBdo.oo...
...obbBBddohho..
...obBBtdohHo...
...obBttoHHo....
...oBddtRoBdo...
....oddohRtBdo..
.....oohHotdBBo.
.....ohHo.odBbo.
....ohHo...oBbo.
...ohHo.....oo..
..ohHo..........
.ohHo...........
ogHo............
oGgo............
.oo.............
""",
}


def rampas():
    t, _ = ler(C + "fx/Ramp.java")
    return {n: tuple(int(x, 16) for x in v) for n, *v in re.findall(r"\b([A-Z]+)\(0x([0-9a-f]{6}), 0x([0-9a-f]{6}), 0x([0-9a-f]{6})\)", t)}


def misturar(a, b, f):
    return sum(round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s for s in (16, 8, 0))


def tons(r):
    """Cinco tons, do contorno ao brilho, tirados dos tres de uma rampa."""
    fundo, meio, claro = r
    return (misturar(fundo, 0x05050a, .82), misturar(fundo, 0x05050a, .30), misturar(meio, fundo, .25), misturar(meio, claro, .55), misturar(claro, 0xffffff, .65))


# Tamanho na mao, em vezes a espada do jogo
TAMANHO = {"espada": "1", "lanca": "1.4f", "martelo": "1.2f", "machado": "1.15f"}

MORTES = {
    "basic": ("%1$s perdeu a luta para %2$s", "%1$s lost the fight against %2$s"), "1": ("%1$s não desviou da onda de %2$s", "%1$s did not dodge the wave of %2$s"),
    "2": ("%1$s foi atravessado por %2$s", "%1$s was run through by %2$s"), "3": ("%2$s abriu o chão embaixo de %1$s", "%2$s broke the ground under %1$s"),
    "5": ("%1$s não aguentou a rajada de %2$s", "%1$s could not stand the flurry of %2$s"), "7": ("%1$s sumiu no golpe final de %2$s", "%1$s vanished in the last blow of %2$s"),
    "dive": ("%2$s caiu em cima de %1$s", "%2$s landed on %1$s"), "awakening": ("%1$s chegou perto demais do despertar de %2$s", "%1$s stood too close to the awakening of %2$s"),
}

CENAS = """/** Fotos do estilo. [shots:modelo] tira todas, [shots:modelo_common] so as que comecam assim. */
static void modelo() {
    kit(StyleId.MODELO);
    enter(StyleId.MODELO, StyleMode.SIMPLE);
    hud("modelo_simple");
    ceremony(StyleId.MODELO, StyleMode.COMMON, "modelo_entry", 12, 24, 30, 36, 42, 50);
    hud("modelo_common");
    for (String v : new String[]{"fp", "side"})
        scene("modelo_common_basic", v, 4, () -> husk(new Vec3(0, 0, 2.2)), () -> blows(0, 10, 21), 24, 1, 2, 3, 5, 11, 12, 13, 15, 23, 25, 26, 28, 34);
    for (String v : new String[]{"fp", "side"}) {
        skill("modelo_common", 1, v, 3, 6, 2, 4, 6, 8, 11, 16);
        skill("modelo_common", 2, v, 3, 4, 2, 5, 10, 12, 14, 18);
        skill("modelo_common", 3, v, 3, 2.6, 2, 5, 9, 11, 13, 18);
    }
    scene("modelo_common_4", "far", -6, () -> husk(new Vec3(0, 0, 8)), () -> {
        me(p -> ModeloSkills.input(p, Modelo.LEAP));
        Qa.later(18, () -> me(p -> StyleService.attack(p, false)));
    }, 2, 2, 6, 12, 17, 21, 24, 27, 30);
    ceremony(StyleId.MODELO, StyleMode.AWAKENED, "modelo_awaken", 14, 34, 42, 54, 60, 63, 72, 86);
    hud("modelo_awakened");
    for (String v : new String[]{"fp", "wide"}) {
        skill("modelo_awakened", 1, v, 3, 6, 2, 6, 10, 14, 18);
        skill("modelo_awakened", 2, v, 3, 4, 2, 8, 12, 15, 20);
        skill("modelo_awakened", 3, v, 3, 2.6, 2, 9, 12, 18, 24);
        skill("modelo_awakened", 5, v, 3, 2.6, 2, 7, 10, 15, 21, 27, 30, 36);
        skill("modelo_awakened", 6, v, 3, 4, 2, 9, 14, 24, 34, 40);
        skill("modelo_awakened", 7, v, 3, 3, 2, 10, 20, 26, 28, 32, 40);
    }
}
"""


def opcoes():
    a = argparse.ArgumentParser(formatter_class=argparse.RawDescriptionHelpFormatter, description=__doc__)
    a.add_argument("--nome")
    a.add_argument("--titulo")
    a.add_argument("--titulo-en")
    a.add_argument("--desperto")
    a.add_argument("--desperto-en")
    a.add_argument("--arma", choices=SPRITES, default="espada")
    a.add_argument("--guardar", choices=("bainha", "cintura", "costas"))
    r = rampas()
    a.add_argument("--rampa", choices=r, default="GOLD", metavar="COR")
    a.add_argument("--rampa-desperta", choices=r, default="HOLY", metavar="COR")
    a.add_argument("--rampa-clara", choices=r, default="AIR", metavar="COR")
    a.add_argument("--fumaca", choices=("SMOKE", "DUSTY", "SOOT", "STEAM"), default="SMOKE")
    a.add_argument("--selo", choices=("SEAL_BLADES", "SEAL_ROOTS", "SEAL_EYE", "SEAL_TIDE", "SEAL_COMPASS", "SEAL_STAVE", "MOON"), default="SEAL_COMPASS")
    a.add_argument("--peca", choices=("LEAF", "PETAL", "FEATHER", "SHARD", "ROCK", "THORN", "DROP", "SNOW", "NOTE"), default="SHARD")
    a.add_argument("--formato", choices=("santoryu", "enxada", "materia", "kungfu", "highwood", "esgrima"), default="esgrima")
    a.add_argument("--cores", action="store_true")
    a.add_argument("--ver", action="store_true")
    return a.parse_args(), r


def lingua(arquivo, novas):
    """Poe as linhas no fim do JSON sem mexer nas outras."""
    t, crlf = ler(arquivo)
    corpo = t.rstrip()
    assert corpo.endswith("}")
    corpo = corpo[:-1].rstrip()
    for k, v in novas:
        v = v.replace("\\", "\\\\").replace('"', '\\"')
        corpo += f',\n  "{k}": "{v}"'
    return corpo + "\n}\n", crlf


def main():
    o, r = opcoes()
    if o.cores:
        for n, c in r.items():
            print(f"{n:8} " + " ".join(f"#{x:06x}" for x in c))
        return
    if not (o.nome and o.titulo and o.desperto):
        raise SystemExit("ERRO: faltam --nome, --titulo ou --desperto. Ajuda: python tools/estilos/novo_estilo.py --help")
    n = o.nome
    if not re.fullmatch(r"[A-Z][A-Za-z0-9]{2,20}", n):
        raise SystemExit("ERRO: --nome so aceita letras sem acento e numeros, comecando com maiuscula. Exemplo: LancaDeRaio")
    if "modelo" in n.lower():
        raise SystemExit("ERRO: o nome nao pode ter a palavra modelo")
    ids = re.findall(r'\("([a-z0-9_]+)"\)', ler("src/main/java/fightingarts/StyleId.java")[0])
    if n.lower() in ids or any((RAIZ / trocar(d, n)).exists() for d in MOLDES.values()):
        raise SystemExit(f"ERRO: ja existe um estilo ou arquivo com o nome {n}")
    guardar = o.guardar or ("bainha" if o.arma == "espada" else "costas")
    if guardar == "bainha" and o.arma != "espada":
        raise SystemExit("ERRO: bainha so serve para --arma espada. Use --guardar costas ou --guardar cintura")
    tom, realce = tons(r[o.rampa]), tons(r[o.rampa_desperta])
    hexa = lambda cores: ", ".join(f"0x{c:06x}" for c in cores)
    ceu = r[o.rampa_desperta][0]
    troca = {
        "__TITULO__": o.titulo, "__BAINHA__": "true" if guardar == "bainha" else "false", "__BAINHA_PY__": str(guardar == "bainha"), "__COSTAS__": str(guardar == "costas"),
        "__DUAS_MAOS__": str(o.arma != "espada"), "__RAMPA__": o.rampa, "__RAMPA_DESPERTA__": o.rampa_desperta, "__RAMPA_CLARA__": o.rampa_clara, "__FUMACA__": o.fumaca,
        "__SELO__": o.selo, "__PECA__": o.peca, "__TOM__": hexa(tom), "__REALCE__": hexa(realce), "__FORMATO__": o.formato, "__SPRITE__": SPRITES[o.arma].strip("\n"),
        "__CEU__": ", ".join(f"{(ceu >> s & 255) / 255 * .8:.2f}" for s in (16, 8, 0)), "__SKIN__": ", ".join(f"0xff{c:06x}" for c in (tom[4], tom[3], realce[3], tom[0])),
        "__IMPACTO__": f"0xff{tom[0]:06x}, 0xff{tom[4]:06x}", "__CENAS__": CENAS, "__TAMANHO__": TAMANHO[o.arma], "__DESPERTO__": o.desperto,
    }

    def pronto(texto):
        texto = trocar(texto, n)
        for _ in range(2):
            for k, v in troca.items():
                texto = texto.replace(k, trocar(v, n) if k == "__CENAS__" else v)
        return texto

    # Primeiro monta tudo na memoria. So escreve se nada deu errado.
    novos, erros = {}, []
    for arquivo, modo, ancora, texto, vezes, motivo in REGISTROS:
        atual, crlf = novos.get(arquivo) or ler(arquivo)
        feito, erro = aplicar(atual, modo, ancora, pronto(texto), vezes)
        if erro:
            erros.append(f"{arquivo} ({motivo}): {erro}\n    ancora: {ancora.splitlines()[0]}")
        novos[arquivo] = (feito, crlf)
    if erros:
        raise SystemExit("ERRO: o mod mudou e estas ancoras nao batem mais. Nada foi escrito.\n" + "\n".join(erros))
    i = n.lower()
    for idioma, en in (("pt_br", False), ("en_us", True)):
        titulo, desperto = (o.titulo_en or o.titulo, o.desperto_en or o.desperto) if en else (o.titulo, o.desperto)
        linhas = [(f"item.fightingarts.{i}_arma", titulo), (f"fightingarts.{i}.name", titulo), (f"fightingarts.{i}.awake", f"{titulo} • {desperto}")]
        linhas += [(f"death.attack.fightingarts.{i}_{k}", v[en]) for k, v in MORTES.items()]
        novos[A + f"lang/{idioma}.json"] = lingua(A + f"lang/{idioma}.json", linhas)
    pasta = RAIZ / "tools/estilos/modelo"
    for molde, destino in MOLDES.items():
        texto = pronto((pasta / molde).read_text(encoding="utf-8"))
        sobra = re.search(r"__[A-Z_]{3,}__", texto)
        if sobra and molde.endswith(".java") or sobra and sobra[0] not in ("__name__", "__file__"):
            raise SystemExit(f"ERRO: sobrou {sobra[0]} em {molde}")
        novos[trocar(destino, n)] = (texto, False)
    if o.ver:
        print(f"Da para criar {n}: {len(novos)} arquivos. Nada foi escrito.")
        return
    for arquivo, (texto, crlf) in novos.items():
        gravar(arquivo, texto, crlf)
        print("escrito", arquivo)
    for comando in ([sys.executable, f"tools/art/{i}_art.py"], [sys.executable, "tools/estilos/animar.py", i], [sys.executable, "tools/estilos/ver_poses.py", i], [sys.executable, "tools/estilos/conferir_estilo.py", i]):
        print("\n> " + " ".join(comando[1:]), flush=True)
        if subprocess.run(comando, cwd=RAIZ).returncode:
            raise SystemExit("ERRO no comando acima")


if __name__ == "__main__":
    main()
