# Nunchaku · Corrente das Almas

A arma `fightingarts:nunchaku_arma` sozinha no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta, com as mãos vazias.

O estilo mais rápido e mais curto do mod. Não tem elemento: a força vem dos fantasmas. Cada clique que acerta guarda um, e a próxima skill solta todos para repetir o golpe de outros lados. É bom grudado no inimigo, contra grupos pequenos e para confundir. Sofre contra quem mantém distância: o clique alcança 2,7 blocos, e cada pancada que ele leva custa um fantasma.

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Nunchaku.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | 0,5, 0,5 e 0,85. Direita, esquerda e um de cima com um fantasma cruzando. Cada acerto guarda um eco |
| 1 (segure) | Moinho | 20 + 5 por quarto de volta | 6 | Gira à direita, na frente, à esquerda e na frente. 0,36 por quarto, até 2,4 s, andando. Na frente, devolve flechas. Desperto: cada troca de lado solta um corte circular que cresce, 0,16 |
| 2 | Ciclone | 45 | 10 | Quem encosta gira junto: 4 × 0,35, e 1,3 ao ser jogado longe. Desperto: 5,5 blocos, três tombos de 0,5 cada vez mais perto do centro, e 1,6 |
| 3 | Pisão | 45 | 9,5 | Bastão no chão 0,6 e um anel que corre 5 blocos, 2,0. Pular escapa do anel. Desperto: três fantasmas pisam em volta e empurram para o meio, onde cai um pé gigante: até 4,95 em quem fica no meio |
| 4 | Helicóptero | 10 por segundo | 6 | Sobe uns 2 blocos e fica parado no ar, só andando de lado, até o jogador parar ou a energia acabar. 4 de novo desce sem dano, e a energia acabando também. O clique mergulha: 1,9 |
| 5 | Minhoca | 85 | 21 | Só desperto. Um portal abre embaixo do alvo, a minhoca morde e sai carregando para onde o jogador olha, mastiga duas vezes, sobe e joga no chão: 6,0. Sair de cima do portal escapa. Chefes levam a mordida e não são carregados |
| 6 | Clones | 60 | 22 | Só desperto. Some por 1,1 s e deixa quatro clones com a pele, a roupa e o nome dele, por 10 s. Cada batida vale só 0,06. Qualquer dano desfaz, e quem caiu na mentira dá um eco ao dono |
| 7 | O Último Elo | 180 | 80 | Só desperto. Duas minhocas mordem as pontas de uma corrente e viram um nunchaku do tamanho de uma casa: três voltas de 1,0 que arrastam todos para a frente e um tombo de 6,2. Depois a corrente quebra e cada uma volta para o seu portal |

**Voo:** a tecla paga os 10 do primeiro segundo e não cobra nada a mais pela subida. Voando, a energia não volta sozinha, então a barra cheia dá 20 s no ar. No Simples não há energia: cada uma das cinco cargas segura 4 s, e elas também param de voltar durante o voo. A recarga conta desde a subida.

**Ecos:** até três, girando em volta do corpo e mostrados na HUD. 1, 2, 3 e o mergulho soltam todos no primeiro acerto, 0,35 cada. Levar dano tira um.

## Combos

1. **Comum:** clique, clique, clique, 3 (com três ecos), 2.
2. **Desperto:** 2, clique três vezes, 5, e 1 quando o alvo cai.
3. **Fuga:** 6 no meio da briga, sair andando sumido e voltar por trás com 3.

## Escolhas feitas na criação

O pedido deixava pontos em aberto. Ficou assim:

- **Cores:** pérola e aço no normal, verde de alma no desperto. O símbolo são dois elos presos com uma chama.
- **Ecos:** mecânica nova, para os fantasmas existirem também nos cliques e no modo Comum.
- **Flechas devolvidas no moinho, anel que dá para pular e portal que avisa:** um estilo curto precisa de um jeito de chegar perto, e quem apanha precisa de um jeito de escapar.
- **3 desperto:** pisam os fantasmas e depois um pé gigante.
- **6:** junta os dois quadros do caderno, "clones fantasmas que batem" e "sumir e deixar clone".
- **7:** junta o nunchaku gigante do caderno com as minhocas. As minhocas são o nunchaku.
- **Entrada:** termina na pose da lutadora do caderno, de pernas cruzadas, braço esticado e o nunchaku escondido atrás das costas.

## Medido no jogo

`balance_nunchaku`, com a espada que vale 5,9 por "arma", num inimigo que anda e é empurrado, em 2 de janeiro de 2027:

| Peça | Comum | Desperto |
| --- | ---: | ---: |
| Cliques por 3 s | 26,8 | 26,8 |
| 1 | 25,0 | 35,8 |
| 2 | 15,8 | 19,3 |
| 3 | 15,4 | 29,2 |
| 5 | | 35,4 |
| 6 | | 14,4 a 23,4 |
| 7 | | 56,3 |

- **6 tem dano, e a tabela do guia pede zero.** O pedido diz "clones que batem". A soma é pequena e some se alguém encostar neles.
- **O último clique não joga longe**, como nos outros estilos. O alvo recua até uns 3,7 blocos, para o pisão alcançar.

## Onde mexer

- Poses: `tools/art/nunchaku_poses.py`. `solto(...)` é o bastão solto: uma direção por quadro, gravada no osso `flail_item`. `python3 tools/art/nunchaku_ver.py hit1` desenha um clipe com os dois bastões.
- Arma em 3D, corrente e rastro: `NunchakuModel`. Textura em `tools/art/nunchaku_art.py`. O rastro é calculado das poses de instantes atrás.
- Efeitos: `NunchakuFx`. Fantasmas com pose: `NunchakuGhost`. Minhoca em viagem: `NunchakuWorm`. Clones: `GhostEntity` e `GhostRenderer`.
- Sons: `tools/art/sons/nunchaku.py`.
- Teste: `tools/testing/NunchakuCheck.java`. Fotos `[shots:nunchaku]`, vídeos `[shots:film_nunchakumovie]`.

## Mestre

Vó Zulmira, A Guardiã dos Ecos, ensina este estilo (`difficulty` 0.7). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `NunchakuArts`, o desenho em `client/NunchakuLook` e o lugar em `NunchakuDojo`.

Cada golpe dela volta um tempo depois, feito por um **eco** (`MasterGoal.echo`). Quando some, só a verdadeira tem sombra. Na segunda vida os fantasmas ficam em volta da arena, vendo.

| Missão | Libera | Prova |
| --- | --- | --- |
| O Nunchaku do Anselmo | o estado Simples | |
| Cuidado com a Testa | a defesa | |
| Flores pra Quem Ficou | skill 4 | |
| Como uma Pipa | o estado Comum | |
| Visita do Neto | skill 1 | discípulo |
| A Procissão | skill 2 | ondas |
| O Que os Ossos Contam | skill 3 | |
| A Quarta Xícara | o despertar | batalha |
| Ensaio do Coro | skill 5 | |
| Cinco no Espelho | skill 6 | |
| O Último Elo | skill 7 | batalha |
| Guardar o Portão | o título de mestre | |
