# 10. Testes

São quatro degraus. Só suba quando o de baixo passar.

## Degrau 1: sem abrir o jogo (segundos)

```bash
python tools/estilos/animar.py lanca
python tools/estilos/ver_poses.py lanca
python tools/estilos/conferir_estilo.py lanca
```

O conferidor lista registro que falta, clipe com duração errada, texto sem tradução, efeito sem desenho e imagem de tamanho errado. ERRO se arruma na hora.

## Degrau 2: compilar

No computador: `./gradlew :build` (Windows: `gradlew.bat :build`). O `.jar` sai em `build/libs/`.

No GitHub: qualquer push numa branch `estilo-*` compila sozinho (fluxo `.github/workflows/qa.yml`).

## Degrau 3: o jogo joga sozinho

No computador: `./gradlew :runQa -Pfixture=LancaCheck`. No GitHub: ponha `[fixtures:LancaCheck]` na mensagem do commit.

Passou = aparece `FA-REVIEW PASS`. Falhou = aparece `FA-LANCA FAIL` e o motivo, com o esperado e o que deu.

O teste está em `tools/testing/<Nome>Check.java`. Cada linha é `then(espera em ticks, "nome", ação)`. Os números vêm de `<Nome>.java`, então mudar dano não quebra nada. Mudou o **jeito** de uma skill, mude o passo dela.

**Nunca apague um passo só para passar.** Se a skill mudou de propósito, troque o que ele espera.

Rode também os testes comuns quando terminar: `[fixtures:NextStyleCheck,SharedBaseCheck,DeathMessageCheck,EsgrimaCheck]`.

Estes já falhavam antes do seu estilo e **não são culpa sua**: `VisualCheck`, `MatterCheck`, `DefenseCheck`, `WaterSightCheck`. `KungFuCheck` às vezes passa e às vezes não. Se outro falhar, é seu.

## Degrau 4: fotos

No computador: `./gradlew :runQa -Pscenes=lanca_common`. No GitHub: `[shots:lanca_common,lanca_awakened,lanca_entry,lanca_awaken]`. Cada nome vira um trabalho separado, e vale todo nome de cena que começa com aquilo.

As cenas estão em `src/qa/java/fightingarts/QaScenes.java`, no método do seu id. `skill("lanca_common", 2, "fp", 3, 4, 2, 5, 10, 12)` quer dizer: tecla 2, câmera `fp`, olhar 3 graus para baixo, inimigo a 4 blocos, e depois de esperar 2 ticks tira fotos nos ticks 5, 10 e 12. Câmeras: `fp`, `side`, `front`, `near`, `left`, `wide`, `far`, `tall`, `sky`.

### Onde ver o resultado no GitHub

Cada trabalho grava numa branch própria: `ci/build`, `ci/fixture-LancaCheck`, `ci/shots-lanca_common`. Nela estão o registro e as fotos.

```bash
git fetch origin ci/shots-lanca_common
git checkout FETCH_HEAD -- .
```

Rode isso numa **cópia separada** do projeto, para não misturar com o seu trabalho.

### O que olhar em cada foto

1. A arma está na mão, no cabo? Em primeira e em terceira pessoa?
2. No tick do golpe a arma está estendida e o efeito sai dela?
3. O corte vai para o lado do braço?
4. As pernas estão na pose delas, sem deslizar?
5. Dá para ver o inimigo?
6. A HUD tem as cores e os ícones certos?
7. Alguma coisa roxa e preta? É textura faltando.

Foto preta ou sem o estilo quer dizer que a cena não abriu: leia o registro.

## O que as máquinas não provam

Dois jogadores de verdade, o modpack inteiro, PC fraco, e se é divertido. Escreva isso na entrega. Quem joga e aprova é o Toin.
