# 7. Efeitos, impacto, som e tela

## 7.1 Como um efeito aparece

1. O servidor chama `fx(p, Effect.BLAST, 24, n, de, ate)`.
2. `<Nome>Vfx.start` recebe e escolhe o desenho.
3. `<Nome>Fx.blast(pen, ...)` desenha a cada quadro, com `t` = ticks desde o começo.

Efeito novo: um nome no `enum Effect` (em `<Nome>.java`), um `case` em `<Nome>Vfx.start`, um método em `<Nome>Fx`. Efeito que fica ligado o tempo todo (aura, área) vai em `<Nome>Vfx.paint`.

## 7.2 A cara do mod

Todos os estilos parecem do mesmo mod porque seguem isto:

- **Camadas:** miolo branco fino (`Ramp.WHITE`), cor principal, segundo tom, e só então fumaça ou poeira. Uma cor chapada sozinha parece errada.
- **Três tons por cor.** Você nunca escreve cor solta: escolhe uma `Ramp`, que já tem escuro, meio e claro.
- **Tudo se desfaz.** O terceiro número de `ink` (`gone`, de 0 a 1) corrói a forma. Nada some de uma vez nem fica só transparente.
- **Matéria reage à luz do lugar:** antes de fumaça e poeira use `.place(light)`. Energia não usa.
- **O golpe é curto:** corte 6 a 9 ticks, impacto 10 a 18, fumaça 14 a 20, efeito final até 34.
- **Nada tapa a visão em primeira pessoa.** Teste com `own`.
- **Um símbolo do estilo** por skill, no máximo. O resto é forma simples.

## 7.3 As formas (`src/main/java/fightingarts/client/fx/Pen.java`)

Sempre escolha a tinta antes: `p.ink(Ramp.GOLD, força, gone).seed(seed);`

| Forma | Para |
| --- | --- |
| `slash(o, x, y, raio, a, b, grossura, k)` | corte em arco. `k` de 0 a 1 |
| `wake(ribs...)` | faixa livre: rastro, crescente, espiral |
| `beam(a, b, meia largura)`, `streak`, `shaft` | feixe, risco, coluna fina |
| `ring(o, x, y, raio, largura)` | anel. No chão use os eixos `X` e `Z` |
| `bolt(a, b, largura, seed, tremor, galhos)` | raio |
| `floor(Cell.X, 0, lugar, raio, giro)` | desenho no chão |
| `board(Cell.X, quadro, lugar, tamanho, giro)` | figura que olha para a câmera |
| `front(lugar, raio)` | onda que corre no chão |
| `bubble(centro, raio)` e `wall(centro, raio)` | bola de pressão e parede de área |
| `dust`, `smoke`, `sparks` | poeira no chão, fumaça que sobe, faíscas |
| `crystal`, `spike`, `root`, `water`, `box` | sólidos: cristal, espinho, raiz, água, caixa |

Ajudas de tempo: `out(k)` sai rápido, `in(k)` começa devagar, `ease(k)` suave, `span(t, de, ate)` vira 0 a 1, `chance(seed, i)` sorteio fixo, `polar(ângulo, raio, y)` ponto em volta.

Figuras prontas: `Cell.java`. Cores: `Ramp.java` ou `python tools/estilos/novo_estilo.py --cores`.

**Copiar um efeito de outro estilo** é permitido e bom: abra `EsgrimaFx`, `SantoryuFx`, `EnxadaFx`, `KungFuFx`, `MatterFx` ou `HighwoodFx` na mesma pasta, copie o método para o seu `<Nome>Fx` e troque as `Ramp`. Não chame o método do outro direto.

O raio do desenho vem do servidor (`to.x`) ou da mesma constante do dano. Nunca escreva outro número.

## 7.4 De que lado o corte vai

`<Nome>Fx.swing` desenha o golpe 1 da direita para a esquerda, o 2 ao contrário e o 3 de cima para baixo. Se você mudou os clipes `hit1` a `hit3`, mude o `n` aqui para combinar. Esse erro já aconteceu em três estilos: confira na foto com o jogador de lado.

## 7.5 Quadro de impacto

A cena para e uma série de desenhos em preto e branco passa na tela (silhueta, raios, estouro, negativo). Use **pouco**: skill 2, último golpe da 5, a 7 e o despertar.

```java
CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, ponto, direção);   // golpe reto
CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, ponto, direção);    // estouro grande
CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, ponto, direção); // só a skill 7 e o despertar: série longa
```

Chame no mesmo tick do golpe e mesmo que não acerte ninguém: quem usa também precisa sentir. O estouro de tinta se deita na `direção`. A faísca do fim usa a cor de destaque do estilo no HUD, então não há cor para escolher aqui.

## 7.6 Som

Todo som de luta vem de `CombatSounds`. Não use `SoundEvents` do Minecraft em golpe nem em skill.

**A regra:** antes de escolher o som, responda "o que é esta skill?". Dragão ruge. Raiz range e solta terra. Corrente corre elo por elo. Sino toca. Depois some o que a skill é com a pancada. Skill que só tem som de batida está errada.

Três momentos, três sons:

1. **preparo**: o que cresce, puxa ar ou range antes. Termina no tick do golpe.
2. **saída**: a arma ou a coisa passando (`SWING_BLADE`, `SWING_HEAVY`, `SWING_KICK`, `SWING_LIGHT`, `SWING_PAPER` nos cliques).
3. **chegada**: `SLAM` no chão, `BLAST` no estouro, ou o som próprio da skill. O acerto no inimigo (`hit`) e o peso já tocam sozinhos. Não toque de novo.

Toque assim: `sound(p, lugar, CombatSounds.NOME, 1, 1)`. Os arquivos já têm o volume certo. Volume 2 ou 3 não fica mais alto: só faz o som ir mais longe. Use tom entre .9 e 1.1 para variar golpes seguidos.

**O fotograma de impacto toca sozinho.** `CombatFeedback.frame` toca o som médio e `CombatFeedback.signature` o forte, do tamanho dos desenhos, e os outros sons baixam enquanto dura. Não ponha outro som para "reforçar" o fotograma.

### Fazer um som novo

1. Crie `tools/art/sons/<id>.py` copiando o formato de `tools/art/sons/saque.py`. Cada som é uma função que soma camadas com `mix((som, dB, atraso), ...)`. `src('nome')` pega uma gravação de `tools/art/sons/fontes/`. A lista com a origem de cada uma está em `ORIGENS.md`.
2. Em `SOUNDS`, no fim do arquivo: `'nome': (funcao, quantas versões, volume em LUFS)`. Golpe leve perto de -20, skill de -18 a -14, assinatura -10.
3. Ponha a constante em `CombatSounds.java`, entre `// <sons>` e `// </sons>`, igual às outras. O arquivo da pasta entra sozinho.
4. Rode `python3 tools/art/sons.py <nome>`. Ele grava o `.ogg` e mostra as medidas. `caixinha` é quanto o som perde numa caixa de notebook: se passar de -6, falta médio, só tem grave. Sem argumento ele refaz tudo e avisa nome que existe só de um lado.
5. Filme com `[shots:film_sons_<id>]` e ouça.

Gravação nova só entra em domínio público (CC0), com a linha dela em `ORIGENS.md`. Som de anime, de jogo ou "achado na internet" não entra.

O som do acerto do estilo é uma linha em `hit`, no fim de `src/main/java/fightingarts/CombatSounds.java`. O esqueleto já vem com o de lâmina: troque se a arma for outra.

### A câmera de cada golpe

Fica em `src/main/java/fightingarts/client/CameraMoves.java` e é só desenho: a mira não sai do lugar. O estilo novo já nasce com um movimento para os três cliques. Para dar um à skill 2, que corta no tick 6, ponha em `plan`, antes do `default`:

```java
case LANCA -> {
    switch (a.key()) {
        case 2 -> b.sweep(6, RIGHT, 1.6);   // tick, lado, força
        default -> {}
    }
}
```

Escolha a palavra pelo desenho do golpe: `sweep` lateral, `chop` de cima, `upper` para cima, `thrust` reto, `slam` no chão, `blast` estouro, `rush` investida. Força 1 é um clique e 2,5 é a skill 7. A tabela inteira está em [COMBATE-E-MOVIMENTO](../COMBATE-E-MOVIMENTO.md#câmera-do-golpe).

## 7.7 A HUD e os ícones

`tools/art/<id>_art.py`:

- `TOM` e `REALCE`: cinco tons cada, do contorno ao brilho. Mudou aqui, mude as quatro cores do estilo em `src/main/java/fightingarts/client/CombatHud.java` (brilho, clara, realce, escura).
- `FORMATO`: de qual estilo vem o aro.
- `selo1` a `selo7` e `emblema`: um desenho por tecla, coordenadas de 0 a 32. No máximo **três formas grandes**. Ele aparece com 20 a 34 pixels.

Rode o script e abra `src/main/resources/assets/fightingarts/textures/gui/<id>_seals.png` e `textures/gui/hud/<id>.png`. Tamanho, posição, número da tecla e gasto já são iguais em todos os estilos: não mexa em `CombatHud` além das cores.

## 7.8 Pronto quando

- [ ] Cada skill se reconhece por uma foto.
- [ ] Cor e símbolo são os mesmos em efeito, HUD, ícone e cena.
- [ ] Em primeira pessoa dá para ver o inimigo durante todas as skills.
- [ ] O corte vai para o mesmo lado da arma, e a câmera também.
