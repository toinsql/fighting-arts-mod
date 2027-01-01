# 11. Erros que já aconteceram

Todos estes apareceram fazendo a Esgrima ou os outros estilos. O modelo já vem com a correção. A coluna da direita diz como não trazer de volta.

| O que se via | Por quê | Como evitar |
| --- | --- | --- |
| Arma do lado da mão em primeira pessoa | A malha do braço é espelhada e fica 2 pixels para o lado | Não mexa em `<Nome>Animation.hand` |
| Andando, a arma ficava parada no ar e não girava com o braço | A direção da arma era fixa no mundo, quadro a quadro | Use `moving(...)` e clipes `loop=True`. O script prende a arma na mão |
| Lâmina passava do lado da bainha | Mão e bainha animadas separadas | Use só `guardar(k)`. Não anime a bainha por fora |
| Arma pulava de lugar ao guardar | `draw` ou `sheath` em tempo diferente da mão no cabo | O tempo de `TIMING` é o de `guardar(1)` |
| Espada muito longe em primeira pessoa | z grande demais na guarda | Guarda com z perto de 12 |
| Rastro do corte para o lado contrário | Desenho e clipe feitos em separado | Confira com foto `side` ([7.4](07-EFEITOS-E-VISUAL.md#74-de-que-lado-o-corte-vai)) |
| Pernas travadas ou deslizando durante o golpe | O clipe mexia o corpo inteiro | Nome do clipe em `UPPER` |
| Chute sem perna em terceira pessoa | O clipe estava em `UPPER`, e o gerador deixou as pernas na guarda | Perna que chuta em `KICKS` ([3.5](03-ANIMACOES.md#35-pernas-e-corpo-inteiro)) |
| Golpe não pegava mob dentro de mato alto | A mira batia na planta | Use `BasicArea.reached`, `around` ou `line`, nunca o alvo do mouse |
| Segundo golpe rápido não dava dano | O Minecraft protege quem apanhou por 10 ticks | Use sempre o `hit` do modelo. Nunca chame `e.hurt` direto |
| Skill final fraca, ninguém usava | Barata e igual às outras | Cara, demorada e forte ([9.3](09-EQUILIBRIO-E-COMBOS.md#93-orçamento-para-o-seu-estilo)) |
| Grupo de inimigos pagava a skill cara | Energia por cada acerto | O motor só devolve por 2 acertos |
| Alvo preso para sempre | Atordoar somava | Só com `stun`. Ele conta |
| Rajada dava um terço do dano num inimigo de verdade, e o teste passava | O primeiro golpe jogava o alvo para fora do alcance dos outros. O teste usa alvo parado | `gather` em todo golpe menos o último, e medir com `[shots:balance_<id>]` |
| Combo não saía | A skill travava até o fim mesmo acertando | `leaveAt` logo depois do último impacto |
| Ninguém via o limite da área | Só tinha um anel no chão | Área que dura precisa de parede ou bola colorida visível |
| Quem usava não sentia o golpe | Impacto só para quem apanhava | `CombatFeedback.frame` com o próprio jogador |
| Efeito ficou no mundo depois de morrer | Não limpou | Tudo que dura é apagado em `leave` |
| Quem chegava perto não via a área | Só foi avisado no começo | Estado vai no `Status` |
| Arma de outro estilo parou de funcionar | A regra nova aceitava itens demais | `weapon` aceita só os seus itens |
| Texto `death.attack...` cru no chat | Faltou tradução | `conferir_estilo.py` avisa |
| Skill diferente em outro PC | Dano calculado no cliente | Cliente só desenha |

A lista geral do mod, com causa e teste, está em [PREVENCAO-DE-ERROS.md](../PREVENCAO-DE-ERROS.md).
