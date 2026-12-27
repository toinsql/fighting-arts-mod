#!/usr/bin/env python3
"""Transforma tools/art/<id>_poses.py em clipes do jogo.

    python tools/estilos/animar.py lancaderaio        escreve animations/, styles/<id>_rig.json e styles/<id>_timing.json
    python tools/estilos/animar.py --conferir esgrima compara com o que esta no mod e nao escreve nada

O motor e o mesmo da Esgrima (tools/art/esgrima_anim.py). Aqui so entram os nomes do estilo e tres ajudas:
pendurar() escolhe onde a arma fica guardada, junto=1 faz a mao esquerda segurar a mesma arma, e o aviso de mao que nao alcanca.
"""
import sys
import tempfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
ARTE = RAIZ / "tools/art"
MOTOR = ARTE / "esgrima_anim.py"
AJUDAS = '''
def pendurar(lugar, aponta, cima=(0, 1, 0)):
    """Onde a arma guardada fica no corpo parado: lugar do cabo, para onde a ponta aponta, para onde o lado de cima olha."""
    base = euler(frame(aponta, cima))
    for i, (n, pai, o, r) in enumerate(RIG):
        if n == "waist":
            RIG[i] = (n, pai, tuple(lugar), tuple(round(float(v), 3) for v in base))
            BIND[n] = (pai, np.array(lugar, float), np.array(RIG[i][3], float))


# Distancia maxima da mao esquerda ate a direita, medida pela arma. Positivo = mais perto da ponta.
SEGUNDA_MAO = [5.0]
LONGE = {}
AGORA = [""]
_solve, _lerp = solve, lerp_spec


def lerp_spec(a, b, f):
    if "junto" in a or "junto" in b:
        a, b = P(**a), P(**b)
        a.setdefault("junto", 0)
        b.setdefault("junto", 0)
    return _lerp(a, b, f)


def solve(p, last):
    peso = p.get("junto", 0)
    if peso > 0 and "within" not in p and "r" in p and "sword" in p:
        p = P(**p)
        partes = {k: (np.array(p[k][0], float), np.array(p[k][1] if len(p[k]) > 1 else (0, 0, 0), float)) for k in ("root", "body", "head") if k in p}
        tr, tp = world(partes)["torso"]
        mundo = lambda v: tp + tr @ (np.array(v[1:], float) - BIND["torso"][1]) if v[0] == "t" else np.array(v, float)
        s = p["sword"]
        ponta = unit(s[0] if isinstance(s[0], (tuple, list, np.ndarray)) else s)
        # A mao desliza pelo cabo: fica em SEGUNDA_MAO, ou no ponto mais longe que o braco alcanca antes disso.
        cabo, alcance = mundo(p["r"]), 9 + .85 * p.get("stretch", 3.2)
        ombro = tp + tr @ (BIND["left_arm"][1] - BIND["torso"][1])
        lado = 1 if SEGUNDA_MAO[0] > 0 else -1
        perto = float((ombro - cabo) @ ponta) * lado
        fora = float(np.linalg.norm(cabo + ponta * perto * lado - ombro))
        no_cabo = perto + math.sqrt(max(0, alcance ** 2 - fora ** 2))
        na_arma = cabo + ponta * lado * max(1.5, min(abs(SEGUNDA_MAO[0]), no_cabo))
        livre = mundo(p["l"]) if "l" in p else na_arma
        p["l"] = tuple(livre * (1 - peso) + na_arma * peso)
    out = _solve(p, last)
    w = world({k: v for k, v in out.items() if ":" not in k})
    tr, tp = w["torso"]
    for lado, braco, s in (("r", "right_arm", 1), ("l", "left_arm", -1)):
        if lado not in p or braco not in out:
            continue
        alvo = p[lado]
        alvo = tp + tr @ (np.array(alvo[1:], float) - BIND["torso"][1]) if alvo[0] == "t" else np.array(alvo, float)
        r, o = w[braco]
        falta = float(np.linalg.norm(alvo - (o + r @ np.array([s, -9, 0.0]))))
        if falta > LONGE.get((AGORA[0], lado), 0):
            LONGE[(AGORA[0], lado)] = falta
    return out


'''


def trocar(texto, de, para, vezes=1):
    if texto.count(de) != vezes:
        raise SystemExit(f"O motor {MOTOR.name} mudou: esperava {vezes}x o trecho {de!r}. Nao mexa nele; desfaca a mudanca.")
    return texto.replace(de, para)


def fonte(nome):
    """O motor com os nomes do estilo."""
    t = MOTOR.read_text(encoding="utf-8")
    t = trocar(t, '"esgrima_poses.py"', f'"{nome}_poses.py"')
    t = trocar(t, ".read_text()", '.read_text(encoding="utf-8")', 2)
    for parte in (f"styles/%s_rig.json", "styles/%s_timing.json", "animations/%s.json"):
        t = trocar(t, '(ROOT / "' + parte % "esgrima", '(SAIDA / "' + parte % nome)
    t = trocar(t, "CLIPS, SAMPLES = {}, {}\n", AJUDAS + "CLIPS, SAMPLES = {}, {}\n")
    # O aviso de alcance precisa saber qual clipe esta sendo feito.
    t = trocar(t, "    n = max(1, round(length * FPS))\n", "    AGORA[0] = name\n    n = max(1, round(length * FPS))\n")
    return trocar(t, "    source = source or name\n", "    AGORA[0] = name\n    source = source or name\n")


def rodar(nome, saida, principal=True):
    espaco = {"__file__": str(MOTOR), "__name__": "__main__" if principal else "motor", "SAIDA": saida}
    exec(compile(fonte(nome), str(MOTOR), "exec"), espaco)
    return espaco


def so_motor():
    """As funcoes do motor sem nenhuma pose, para o visualizador."""
    t = fonte("esgrima").split("CLIPS, SAMPLES = {}, {}\n")[0]
    espaco = {"__file__": str(MOTOR), "__name__": "motor", "SAIDA": None}
    exec(compile(t, str(MOTOR), "exec"), espaco)
    return espaco


OBRIGATORIOS = """idle idle2 idle_crouch idle_crouch2 walk walk_left walk_right walk_back walk_crouch run jump fall fall_loop fall_ground
fall_ground_walk_transition defend_start defend_loop hit1 hit2 hit3 skill1 skill1_awake skill2 skill2_awake skill3 skill3_awake skill5 skill6 skill7
leap dive dive_land enter_mode_simple enter_mode_common enter_mode_common2 enter_mode_full exit_mode_simple exit_mode
fp_idle fp_walk fp_run fp_jump fp_fall fp_fall_loop fp_defend_start fp_defend_loop fp_hit1 fp_hit2 fp_hit3 fp_skill1 fp_skill1_awake fp_skill2
fp_skill2_awake fp_skill3 fp_skill3_awake fp_skill5 fp_skill6 fp_skill7 fp_leap fp_dive fp_dive_land fp_enter_mode_simple fp_exit_mode_simple fp_exit_mode""".split()


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if len(args) != 1:
        raise SystemExit(__doc__)
    nome = args[0]
    recursos = RAIZ / "src/main/resources/assets/fightingarts"
    arquivos = [f"styles/{nome}_rig.json", f"styles/{nome}_timing.json", f"animations/{nome}.json"]
    if "--conferir" in sys.argv:
        with tempfile.TemporaryDirectory() as pasta:
            pasta = Path(pasta)
            (pasta / "styles").mkdir()
            (pasta / "animations").mkdir()
            rodar(nome, pasta)
            ruins = [a for a in arquivos if (pasta / a).read_text() != (recursos / a).read_text()]
        print("IGUAL ao que esta no mod" if not ruins else "DIFERENTE: " + ", ".join(ruins))
        raise SystemExit(bool(ruins))
    e = rodar(nome, recursos)
    faltam = [c for c in OBRIGATORIOS if "fa_" + c not in e["CLIPS"]]
    if faltam:
        raise SystemExit("ERRO: faltam clipes: " + ", ".join(faltam))
    # Primeira pessoa fica fora: la o corpo inteiro se desloca e so o desenho na tela importa.
    for (clipe, lado), falta in sorted(e["LONGE"].items(), key=lambda x: -x[1]):
        if falta > 3 and not clipe.startswith("fp_"):
            print(f"AVISO {clipe}: a mao {'direita' if lado == 'r' else 'esquerda'} fica {falta:.1f} unidades antes do lugar pedido. Traga o alvo para perto do ombro ou aumente stretch.")


if __name__ == "__main__":
    main()
