"""Todos os lugares do mod que precisam conhecer um estilo.

Quem usa: novo_estilo.py (escreve) e conferir_estilo.py (confere). Cada item tem um arquivo, o trecho da Esgrima que
serve de ancora e o que entra para o estilo novo. `Modelo`, `modelo` e `MODELO` viram o nome do estilo.
"""
import re
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
J = "src/main/java/fightingarts/"
C = J + "client/"
M = C + "mixin/"

# (arquivo, modo, ancora, texto, quantas vezes a ancora aparece, para que serve)
# antes / depois: linha nova antes ou depois da linha que tem a ancora, com o mesmo recuo.
# junto: o texto entra colado antes da ancora, na mesma linha.
# regex: a ancora e uma expressao regular e o texto e a troca.
REGISTROS = [
    (J + "StyleId.java", "regex", r'(\n    [A-Z0-9_]+\("[a-z0-9_]+"\));\n', r'\1,' + "\n" + r'    MODELO("modelo");' + "\n", 1, "identidade do estilo, sempre no fim da lista"),
    (J + "FightingArts.java", "depois", "Esgrima.register(modBus);", "Modelo.register(modBus);", 1, "registra item e pacotes de rede"),
    (J + "DebugCommands.java", "depois", "EsgrimaSkills.reset(player);", "ModeloSkills.reset(player);", 1, "comando de teste que zera recargas"),
    (J + "StyleWeapons.java", "antes", "public boolean hasHoe() {", """/** A arma do estilo sozinha no primeiro encaixe. */
public boolean modelo() {
    return Modelo.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
}
""", 1, "diz quando o equipamento e deste estilo"),
    (J + "StyleWeapons.java", "junto", "hasHoe() || kungFu() ?", "modelo() || ", 1, "mostra um encaixe so"),
    (J + "StyleWeaponSlot.java", "depois", "if (weapons.archery()) return false;", """if (weapons.modelo() && position != 0) return false;
if (Modelo.weapon(stack)) return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();""", 1, "deixa colocar a arma no encaixe"),
    (J + "CombatConsumables.java", "junto", "!EsgrimaSkills.busy(player)", "!ModeloSkills.busy(player) && ", 1, "nao come no meio da skill"),
    (J + "CombatDash.java", "junto", "!EsgrimaSkills.busy(player)", "!ModeloSkills.busy(player) && ", 1, "nao esquiva no meio da skill"),
    (J + "BasicArea.java", "regex", r'(        [A-Z_0-9]+\([-0-9., ]+From\.[A-Z]+\));\n\n        final double reach',
     r'\1,' + "\n        MODELO_1(3.2, 70, 18, From.RIGHT),\n        MODELO_2(3.2, 70, 18, From.LEFT),\n        MODELO_3(3.6, 60, 26, From.FRONT);\n\n        final double reach", 1, "alcance e abertura dos tres golpes normais"),
    # ---- StyleService: o ciclo de vida
    (J + "StyleService.java", "junto", "!EsgrimaSkills.busy(player)", "!ModeloSkills.busy(player) && ", 1, "nao levanta a guarda no meio da skill"),
    (J + "StyleService.java", "junto", "EsgrimaSkills.busy(player) || EsgrimaSkills.walksOnly(player)", "ModeloSkills.busy(player) || ", 1, "nao troca de modo no meio da skill"),
    (J + "StyleService.java", "depois", "if (state.style == StyleId.ESGRIMA) EsgrimaSkills.leave(player);", "if (state.style == StyleId.MODELO) ModeloSkills.leave(player);", 2, "limpa ao embainhar e quando o despertar acaba"),
    (J + "StyleService.java", "depois", "if (id == StyleId.ESGRIMA) return state.comboStart", "if (id == StyleId.MODELO) return state.comboStart + Modelo.RECOVERY[Math.min(3, state.combo)];", 1, "quando o proximo golpe pode sair"),
    (J + "StyleService.java", "depois", "if (s.style == StyleId.ESGRIMA && (!EsgrimaSkills.canBasic(player)", "if (s.style == StyleId.MODELO && !ModeloSkills.canBasic(player)) return;", 1, "bloqueia o clique durante skills"),
    (J + "StyleService.java", "antes", "if (s.style == StyleId.ENXADA) {\n            if (!fallingOnly", """if (s.style == StyleId.MODELO) {
    if (!fallingOnly) {
        s.combo = s.combo > 0 && now - s.comboStart <= COMBO_WINDOW_TICKS + 6 ? s.combo % 3 + 1 : 1;
        s.comboStart = now;
        ModeloSkills.basic(player, snapshot(player.getUUID(), s));
        sync(player, s);
    }
    return;
}""", 1, "conta o combo de tres golpes"),
    (J + "StyleService.java", "depois", 'if (s.style == StyleId.ESGRIMA && s.phase.equals("ACTIVE")) return s.combo != 0', 'if (s.style == StyleId.MODELO && s.phase.equals("ACTIVE")) return s.combo != 0 && now - s.comboStart < Modelo.RECOVERY[Math.min(3, s.combo)];', 1, "trava do golpe"),
    (J + "StyleService.java", "antes", "if (equipment.archery()) return StyleId.HIGHWOOD;", "if (equipment.modelo()) return StyleId.MODELO;", 1, "equipamento -> estilo, antes dos outros"),
    (J + "StyleService.java", "depois", "case ESGRIMA -> StyleWeapons.of(player).fencing();", "case MODELO -> StyleWeapons.of(player).modelo();", 1, "kit valido"),
    (J + "StyleService.java", "depois", "case ESGRIMA -> StyleWeapons.of(player).fencing() ? List.of(", "case MODELO -> StyleWeapons.of(player).modelo() ? List.of(StyleWeapons.of(player).getItem(0).copy()) : List.of();", 1, "armas mandadas ao cliente"),
    (J + "StyleService.java", "depois", "if (s.style == StyleId.ESGRIMA) EsgrimaSkills.sync(p);", "if (s.style == StyleId.MODELO) ModeloSkills.sync(p);", 1, "manda o estado ao cliente"),
    (J + "StyleService.java", "depois", 'if (s.style == StyleId.ESGRIMA && s.phase.equals("SHEATHING")) sheathTicks', 'if (s.style == StyleId.MODELO && s.phase.equals("SHEATHING")) sheathTicks = Modelo.duration(s.phase, s.mode);', 1, "duracao de guardar a arma"),
    (J + "StyleService.java", "antes", "if (s.style == StyleId.ENXADA) {\n            boolean awakening", """if (s.style == StyleId.MODELO) {
    if (s.phase.equals("ACTIVE")) ModeloSkills.tick(p, now);
    else if (!s.phase.equals("SHEATHING")) {
        if (s.phase.equals(AWAKENING)) {
            KungFuSkills.place(p, s.anchor);
            if (age >= Modelo.IMPACT && age <= Modelo.IMPACT + 16) awakeningWave(p, s, age - Modelo.IMPACT);
        }
        ModeloSkills.scene(p, s.phase, s.mode, age);
        if (age >= Modelo.duration(s.phase, s.mode)) activate(p, s, currentSwords, now);
    }
    return;
}""", 1, "tick do estilo e cenas de entrada"),
    (J + "StyleService.java", "junto", "s.style == StyleId.ESGRIMA || s.style == StyleId.MATERIA", "s.style == StyleId.MODELO || ", 1, "o dano do clique e do estilo e nao do jogo"),
    (J + "StyleService.java", "depois", "if (s != null && s.style == StyleId.ESGRIMA) EsgrimaSkills.track(tracked, watcher);", "if (s != null && s.style == StyleId.MODELO) ModeloSkills.track(tracked, watcher);", 1, "quem chega perto recebe o estado"),
    (J + "StyleService.java", "regex", r'\n( +)EsgrimaSkills\.leave\((p|player)\);\n', "\n" + r'\1EsgrimaSkills.leave(\2);' + "\n" + r'\1ModeloSkills.leave(\2);' + "\n", 4, "limpa ao sair, morrer, trocar de dimensao e perder a arma"),
    # ---- cliente
    (C + "CombatHud.java", "regex", r'(        [A-Z0-9_]+\(0x[0-9a-f]+, 0x[0-9a-f]+, 0x[0-9a-f]+, 0x[0-9a-f]+\));\n\n        final int glare', r'\1,' + "\n        MODELO(__SKIN__);\n\n        final int glare", 1, "cores da HUD"),
    (C + "CombatHud.java", "depois", "case ESGRIMA -> ESGRIMA;", "case MODELO -> MODELO;", 1, "cores da HUD"),
    (C + "CombatHud.java", "depois", "case ESGRIMA -> EsgrimaClient.row(style, shared, now);", "case MODELO -> ModeloClient.row(style, shared, now);", 1, "bolas de skill"),
    (C + "CombatHud.java", "depois", "case ESGRIMA -> EsgrimaClient.tools(tools, now);", "case MODELO -> ModeloClient.tools(tools, now);", 1, "bolinhas extras do canto"),
    (C + "StyleClient.java", "depois", "EsgrimaClient.install();", "ModeloClient.install();", 1, "liga o cliente"),
    (C + "StyleClient.java", "depois", "EsgrimaClient.changed(s);", "ModeloClient.changed(s);", 1, "mudanca de fase"),
    (C + "StyleClient.java", "junto", "old.style()==StyleId.ESGRIMA", "old.style()==StyleId.MODELO || ", 1, "limpa a HUD ao tirar a arma"),
    (C + "StyleClient.java", "junto", "s.style()==StyleId.ESGRIMA) entryImpactTick", "s.style()==StyleId.MODELO || ", 1, "titulo proprio na entrada"),
    (C + "StyleClient.java", "depois", "EsgrimaClient.tick();", "ModeloClient.tick();", 1, "tick do cliente"),
    (C + "StyleClient.java", "depois", "else if (EsgrimaClient.equipped()) EsgrimaClient.keys();", "else if (ModeloClient.equipped()) ModeloClient.keys();", 1, "teclas 1 a 7"),
    (C + "StyleClient.java", "junto", "EsgrimaClient.lock()", "ModeloClient.lock() || ", 1, "trava o andar em skills paradas"),
    (C + "StyleClient.java", "junto", "local().style()==StyleId.ESGRIMA ||", "local().style()==StyleId.MODELO || ", 1, "camera propria"),
    (C + "StyleClient.java", "depois", "case ESGRIMA -> EsgrimaClient.camera(", "case MODELO -> ModeloClient.camera(entryCamera.heading, feet, local(), elapsed / 20);", 1, "camera propria"),
    (C + "StyleClient.java", "antes", "if (EsgrimaClient.equipped()) {", """if (ModeloClient.equipped()) {
 if(draw) ModeloClient.title(g,local(),(MC.level.getGameTime()+partialTick-local().phaseStart())/20.);
 return;
}""", 1, "titulo na tela"),
    (C + "AnimationRenderer.java", "antes", "if (current != null && current.style() == fightingarts.StyleId.ESGRIMA) {", """if (current != null && current.style() == fightingarts.StyleId.MODELO) {
    ModeloAnimation.apply(model, player, current, partialTick);
    return;
}""", 1, "poses em terceira pessoa"),
    (C + "AnimationRenderer.java", "junto", "current.style() == fightingarts.StyleId.ESGRIMA || current.style()", "current.style() == fightingarts.StyleId.MODELO || ", 1, "o combo do Santoryu nao toca aqui"),
    (C + "AnimationRenderer.java", "antes", "} else if (state != null && state.style() == fightingarts.StyleId.ESGRIMA) {", """} else if (state != null && state.style() == fightingarts.StyleId.MODELO) {
    ModeloAnimation.jump(player, event.rightLeading());""", 1, "perna da frente no pulo"),
    (C + "SwordLayer.java", "antes", "if (s.style() == fightingarts.StyleId.ESGRIMA) {", """if (s.style() == fightingarts.StyleId.MODELO) {
    ModeloModel.player(pose,buffers,light,p,getParentModel(),s,partial);
    if (s.phase().equals("ACTIVE")) drawLeftConsumable(pose,buffers,light,p,partial);
    return;
}""", 1, "arma em terceira pessoa"),
    (C + "CombatContactWorld.java", "depois", "case ESGRIMA -> Ramp.THUNDER;", "case MODELO -> Ramp.__RAMPA__;", 1, "cor da faisca do acerto"),
    (C + "CombatFeedbackClient.java", "depois", "ESGRIMA -> ParticleTypes.CRIT;", "case MODELO -> ParticleTypes.CRIT;", 1, "particula do dano continuo"),
    (J + "CombatSounds.java", "depois", "ESGRIMA, SAQUE -> HIT_BLADE.get();", "case MODELO -> HIT_BLADE.get();", 1, "som do acerto"),
    (C + "CameraMoves.java", "antes", "case ESGRIMA -> {\n                var k = EsgrimaClient.state(me);", """case MODELO -> {
    var k = ModeloClient.state(me);
    yield k == null || k.action() == 0 || k.action() == fightingarts.Modelo.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
}""", 1, "a camera sabe que skill esta rodando"),
    (C + "FxStage.java", "depois", "PAINTERS.add(EsgrimaVfx::paint);", "PAINTERS.add(ModeloVfx::paint);", 1, "efeitos que ficam ligados"),
    (M + "VanillaHandSlideMixin.java", "junto", "fightingarts.client.EsgrimaClient.equipped()", "fightingarts.client.ModeloClient.equipped() || ", 3, "a mao do jogo some"),
    (M + "MinecraftAttackMixin.java", "junto", "fightingarts.client.EsgrimaClient.equipped()", "fightingarts.client.ModeloClient.equipped() || ", 1, "o clique vira golpe do estilo"),
    (M + "PunchyArmRendererMixin.java", "junto", "fightingarts.client.EsgrimaClient.equipped()", "fightingarts.client.ModeloClient.equipped() || ", 1, "convive com o mod Punchy"),
    (M + "FirstPersonHandMixin.java", "junto", "fightingarts.client.EsgrimaAnimation.hand(event)", "fightingarts.client.ModeloAnimation.hand(event) || ", 1, "maos em primeira pessoa"),
    # ---- criaturas que lutam com o estilo
    (J + "MobTechnique.java", "depois", "case SAQUE -> Saque.duration(phase,mode);", "case MODELO -> Modelo.duration(phase,mode);", 1, "criaturas: duracao do despertar"),
    (J + "MobTechnique.java", "depois", "case SAQUE -> awake || slot <= Saque.VOYAGE;", "case MODELO -> slot <= 4;", 1, "criaturas: quais teclas usam"),
    (J + "MobTechnique.java", "depois", "case SAQUE -> Saque.BLOW_AT[1+combo%3];", "case MODELO -> Modelo.BLOW_AT[1+combo%3];", 1, "criaturas: quando o golpe acerta"),
    (J + "MobTechnique.java", "depois", "case SAQUE -> Saque.RECOVERY[1+combo%3];", "case MODELO -> Modelo.RECOVERY[1+combo%3];", 1, "criaturas: pausa do golpe"),
    (J + "MobTechnique.java", "depois", "case SAQUE, TEATRO -> cost;", "case MODELO -> cost;", 1, "criaturas: custo"),
    (J + "MobTechnique.java", "depois", "case SAQUE, TEATRO -> cooldown;", "case MODELO -> cooldown;", 1, "criaturas: recarga"),
    (J + "MobTechnique.java", "depois", "case SAQUE -> SHEATHED;", "case MODELO -> STARTER;", 1, "criaturas: lista de golpes"),
    (J + "MobEffectsBridge.java", "depois", 'case TEATRO -> throw new IllegalStateException("drawn by TeatroMob");', "case MODELO -> Modelo.mob(slot,id,tick,awake,MobStyles.opponent(actor) == null ? 0 : MobStyles.opponent(actor).strike%3,feet,eye,point);", 1, "criaturas: desenho do golpe"),
    (C + "MobPresentation.java", "depois", "case SAQUE -> SaqueAnimation.mobTrack(name);", "case MODELO -> ModeloAnimation.mobTrack(name);", 1, "criaturas: animacao"),
    (C + "MobPresentation.java", "depois", 'case ESGRIMA, SAQUE, TEATRO -> "hit" + (f.combo()+1);', 'case MODELO -> "hit" + (f.combo()+1);', 1, "criaturas: combo"),
    (C + "MobWeapons.java", "antes", "case KUNGFU -> { }", "case MODELO -> ModeloModel.mob(stack,buffers,light,actor,parts,pose,Modelo.weapon(main) ? main : Modelo.sample());", 1, "criaturas: arma na mao"),
    # ---- o elenco do Teatro: o estilo novo ja aparece la sozinho, isto e so a arma na mao da figura
    (J + "StyleCameo.java", "depois", "case SAQUE -> Saque.sample();", "case MODELO -> Modelo.sample();", 1, "arma da figura no Elenco do Teatro"),
    # ---- testes, fora do .jar
    ("src/qa/java/fightingarts/Qa.java", "depois", "EsgrimaSkills.reset(p);", "ModeloSkills.reset(p);", 1, "fotos: zera recargas"),
    ("src/qa/java/fightingarts/Qa.java", "depois", "case ESGRIMA -> kit.setItem(0,", "case MODELO -> kit.setItem(0, Modelo.sample());", 1, "fotos: equipa o estilo"),
    ("src/qa/java/fightingarts/Qa.java", "depois", 'if (want("esgrima")) QaScenes.esgrima();', 'if (want("modelo")) QaScenes.modelo();', 1, "fotos: liga as cenas"),
    ("src/qa/java/fightingarts/QaScenes.java", "antes", "static void esgrima() {", "__CENAS__", 1, "fotos: as cenas"),
    ("src/qa/java/fightingarts/QaScenes.java", "junto", "StyleId.ESGRIMA}) {\n            if (!Qa.want(\"balance_\"", "StyleId.MODELO, ", 1, "medicao de dano"),
    ("tools/testing/AwakenedSkillsCheck.java", "depois", 'case ESGRIMA -> "EsgrimaAnimation";', 'case MODELO -> "ModeloAnimation";', 1, "teste antigo que percorre todos os estilos"),
    ("tools/testing/AwakenedSkillsCheck.java", "depois", 'case ESGRIMA -> "CYCLES";', 'case MODELO -> "CYCLES";', 1, "teste antigo que percorre todos os estilos"),
    ("tools/testing/MobTechniqueCheck.java", "depois", "Saque.effects = Saque.effects.andThen(", "Modelo.effects = Modelo.effects.andThen(f -> hit.add(String.valueOf(clientAction)));", 1, "teste antigo que percorre os golpes das criaturas"),
    ("tools/testing/style-suites.json", "regex", r'("esgrima": \["EsgrimaCheck"\])', r'"modelo": ["ModeloCheck"],' + "\n    " + r'\1', 1, "lista de testes"),
    ("src/main/resources/data/minecraft/tags/item/swords.json", "regex", r'("fightingarts:cane_sword")', r'\1, "fightingarts:modelo_arma"', 1, "a arma aceita encantamento de espada"),
    ("docs/estilos/README.md", "depois", "| Jogar com uma espada longa e leve e sua bainha |", "| Jogar com o estilo __TITULO__ | [__TITULO__](MODELO.md) |", 1, "indice"),
]

# arquivo do molde -> arquivo do estilo
MOLDES = {
    "Modelo.java": J + "Modelo.java",
    "ModeloSkills.java": J + "ModeloSkills.java",
    "ModeloClient.java": C + "ModeloClient.java",
    "ModeloAnimation.java": C + "ModeloAnimation.java",
    "ModeloModel.java": C + "ModeloModel.java",
    "ModeloVfx.java": C + "ModeloVfx.java",
    "ModeloFx.java": C + "fx/ModeloFx.java",
    "ModeloCheck.java": "tools/testing/ModeloCheck.java",
    "modelo_poses.py": "tools/art/modelo_poses.py",
    "modelo_art.py": "tools/art/modelo_art.py",
    "criaturas.json": "src/main/resources/data/fightingarts/tags/entity_type/fighters/modelo.json",
    "receita.json": "src/main/resources/data/fightingarts/recipe/modelo_arma.json",
    "FICHA.md": "docs/estilos/MODELO.md",
}
A = "src/main/resources/assets/fightingarts/"
# escritos pelos scripts de animacao e de arte
GERADOS = [A + "animations/modelo.json", A + "styles/modelo_rig.json", A + "styles/modelo_timing.json", A + "textures/gui/modelo_seals.png",
           A + "textures/gui/hud/modelo.png", A + "textures/item/modelo_arma.png", A + "models/item/modelo_arma.json"]


def trocar(texto, nome):
    """Modelo, modelo e MODELO viram o estilo. nome = LancaDeRaio -> lancaderaio e LANCADERAIO."""
    return texto.replace("Modelo", nome).replace("MODELO", nome.upper()).replace("modelo", nome.lower())


def ler(caminho):
    """Texto com \\n e se o arquivo usava \\r\\n (Windows)."""
    bruto = (RAIZ / caminho).read_bytes().decode("utf-8")
    return bruto.replace("\r\n", "\n"), "\r\n" in bruto


def gravar(caminho, texto, crlf=False):
    alvo = RAIZ / caminho
    alvo.parent.mkdir(parents=True, exist_ok=True)
    alvo.write_bytes((texto.replace("\n", "\r\n") if crlf else texto).encode("utf-8"))


def aplicar(texto, modo, ancora, novo, vezes):
    """Devolve (texto novo, erro)."""
    if modo == "regex":
        texto2, n = re.subn(ancora, novo, texto)
        return texto2, None if n == vezes else f"a ancora devia aparecer {vezes}x e apareceu {n}x"
    n = texto.count(ancora)
    if n != vezes:
        return texto, f"a ancora devia aparecer {vezes}x e apareceu {n}x"
    if modo == "junto":
        return texto.replace(ancora, novo + ancora), None
    saida, resto = [], texto
    for _ in range(n):
        i = resto.index(ancora)
        comeco = resto.rfind("\n", 0, i) + 1
        fim = resto.index("\n", i) + 1
        linha = resto[comeco:i]
        recuo = linha[:len(linha) - len(linha.lstrip())]
        bloco = "".join((recuo + l if l.strip() else "") + "\n" for l in novo.split("\n"))
        if modo == "antes":
            saida += [resto[:comeco], bloco, resto[comeco:fim]]
        else:
            saida += [resto[:fim], bloco]
        resto = resto[fim:]
    return "".join(saida) + resto, None
