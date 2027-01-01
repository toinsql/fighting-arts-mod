# 3. Animações

Você mexe em um arquivo: `tools/art/<id>_poses.py`. O começo dele explica cada letra. Você diz **onde a mão está e para onde a arma aponta**, e o script calcula os braços.

## 3.1 O ciclo de trabalho

```bash
python tools/estilos/animar.py lanca
python tools/estilos/ver_poses.py lanca hit1 skill2
```

O segundo comando desenha `build/poses/lanca/hit1.png` em segundos, sem abrir o jogo. Cada coluna é um instante. As linhas são: de frente, de lado, de cima e **olhos** (primeira pessoa). Braço direito verde, esquerdo azul, ponta da arma vermelha. Abra a imagem e olhe. Para ver mais devagar: `--passo 0.03`.

Mude, rode os dois, olhe. Repita até ficar bom. Não passe para o jogo antes disso.

`AVISO ... a mao fica N unidades antes do lugar pedido` quer dizer que o braço não alcança. Até 4 quase não se nota num golpe rápido. Acima disso traga o alvo para perto do ombro (ombros em x 5 e -5, y 22) ou aumente `stretch`.

## 3.2 Por onde começar

1. **`GUARD`**: a pose mais vista. Todo golpe sai dela e volta para ela. Ela sozinha já deve dizer quem é o lutador.
2. **As dez peças** (`RIGHT`, `LEFT`, `MIDDLE`, `TO_RIGHT`, `TO_LEFT`, `ABOVE`, `BELOW`, `PULLED`, `THRUST`, `RAISED`). Todos os golpes são montados com elas. Mude uma peça e o estilo inteiro acompanha.
3. **`hit1`, `hit2`, `hit3`**.
4. **`skill1` a `skill7`** e as versões `_awake`.
5. **Entradas e saídas**: passo 8.

## 3.3 A receita de um golpe

```python
clip("skill3", 1.2, [(0, GUARD), (.26, ABOVE, "o"), (.44, after(ABOVE, -1.2)), (.50, BELOW, "i"), (.82, after(BELOW)), (1.2, GUARD)])
```

| Parte | Aqui | Regra |
| --- | --- | --- |
| Antecipação | 0 a 0.26, sobe a arma | Vá para o lado **contrário** do golpe |
| Espera | 0.26 a 0.44, `after` escorrega um pouco | Quanto mais pesada a arma, mais longa |
| Golpe | 0.44 a 0.50 | 0.05 a 0.09 segundo. Se demorar mais, fica mole |
| Peso | 0.50 a 0.82, `after(BELOW)` | Quase parado, nunca congelado |
| Volta | 0.82 a 1.2 | Termina exatamente em `GUARD` |

O golpe cai no **mesmo tick do servidor**. Aqui 0.50 s = tick 10 = `BLAST_AT` em `<Nome>.java`. Mudou um, mude o outro.

| Clipe | Acerta em | Constante em `<Nome>.java` |
| --- | --- | --- |
| `hit1`, `hit2`, `hit3` | 0.15, 0.15, 0.25 | `BLOW_AT` 3, 3, 5 |
| `skill1`, `skill1_awake` | 0.30, 0.50, 0.70 | `WAVE_AT` 6, 10, 14 |
| `skill2` | 0.55 | `THRUST_AT` 11 |
| `skill3` | 0.50 | `BLAST_AT` 10 |
| `skill5` | 0.40, 0.70, 1.00, 1.40 | `FLURRY_AT` 8, 14, 20, 28 |
| `skill6` | 0.60, 1.10, 1.60 | `CHANT_AT` 12, 22, 32 |
| `skill7` | 1.30 | `FINISH_AT` 26 |

## 3.4 Os princípios da Disney, traduzidos para números

- **Antecipação:** a arma vai para trás antes de ir para a frente. O tronco gira junto (`body` de 35 a 60 graus).
- **Arcos:** as mãos já andam em curva sozinhas. Só ponha `line=True` se quiser linha reta (guardar a arma).
- **Exagero:** no golpe forte incline o tronco 20 a 35 graus e gire 40 a 60. Pose tímida some no jogo.
- **Ação sobreposta:** o script já atrasa cabeça e mão livre. Você só precisa mandar a mão livre (`l`) para o lado oposto da arma, para equilibrar.
- **Aceleração:** `"o"` para sair rápido e frear, `"i"` para peso que cai, `"s"` para o resto.
- **Silhueta:** olhando a imagem pequena, dá para saber qual golpe é? Se dois golpes parecem iguais, mude um.
- **Olhar:** gire a cabeça o contrário do tronco. `body` +50 pede `head` perto de -45.

## 3.5 Pernas e corpo inteiro

`UPPER` lista os clipes em que só o tronco e os braços são do golpe. **Não tire nada de lá.** Se o jogador bater andando, as pernas continuam andando.

Golpe de clique que é chute: deixe o nome em `UPPER` e diga a perna em `KICKS = {"hit1": "right_leg"}`, no arquivo de poses. Sem isso o gerador troca as pernas da pose pela guarda parada e, em terceira pessoa, ninguém vê o chute. No `frame` de `<Nome>Animation.java`, pegue essa perna do clipe inteiro, como o `kicker` de `FloweryAnimation`. Abra a perna para fora do corpo (o segundo número dela): quem joga em terceira pessoa vê tudo por trás, e o tronco esconde um chute reto. `FloweryKickCheck` mede a perna no modelo desenhado.

Andar, correr e cair já têm as pernas do mod. `moving("walk", ARMS, ...)` só pede onde vão os braços. A arma fica presa na mão durante o ciclo todo: o script faz isso, não tente corrigir por fora.

Só `leap`, `dive`, `dive_land` e as cenas de entrada mexem `root` e as pernas.

## 3.6 Clipes obrigatórios

A lista está em `OBRIGATORIOS`, em `tools/estilos/animar.py`. O script para com erro se faltar um. Cada golpe, skill e saída tem um par `fp_` com a **mesma duração**, e o conferidor cobra isso.

## 3.7 Skill com clipe novo

1. Crie `clip("skillX", ...)` e `fp("skillX", ...)` com os mesmos segundos.
2. Ponha o nome em `UPPER` (a não ser que o corpo inteiro se mova de propósito).
3. Em `<Nome>Animation.java`, no método `clip`, diga qual ação usa aquele nome.
4. Se o golpe sai para onde o jogador olha, inclua o nome no método `aim`, senão o braço não acompanha a mira para cima e para baixo.

## 3.8 Pronto quando

- [ ] `animar.py` termina sem ERRO.
- [ ] Vi a imagem de todos os golpes e skills nas quatro linhas.
- [ ] Nenhum braço atravessa a cabeça ou o peito.
- [ ] O instante do golpe bate com a tabela do 3.3.
- [ ] Todo golpe termina em `GUARD`.
