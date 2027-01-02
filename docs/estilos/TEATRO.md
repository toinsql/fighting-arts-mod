# Teatro de Papelão · De Verdade

A Flor de Papelão (`fightingarts:teatro_arma`) no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta. Ele luta de mãos vazias: a flor só abre o estilo.

Tudo que ele cria é cenário de papelão. Um golpe de mentira bate fraco e deixa uma pétala dourada no alvo, até 5, por 6 segundos. Um golpe de verdade, que é o soco, a voadora, o mergulho e o último chute do palco, cobra todas as pétalas de uma vez. As pétalas caem se o alvo acerta o dono ou apara um golpe dele. E qualquer cenário se desfaz com um golpe. Ele é ótimo quando emenda mentira com verdade e sofre contra quem quebra o cenário.

## Controles e valores

Dano em vezes o soco, que vale 7 sem efeito nenhum. Pétala: +0,35 cada. Tempos em segundos. Os números moram em `Teatro.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Martelo, espadona e soco | 0 | | 0,55 e uma pétala, 0,55 e uma pétala, 0,9 de verdade |
| 1 | Voadora | 25 | 6 | De verdade: 2 e joga longe. Atravessa a própria parede e derruba ela. Desperto: três clones deixam uma pétala cada, e a voadora vale 2,4 |
| 2 | Dublê | 35 | 10 | Some por 0,8 s e deixa um boneco. Quem bate nele leva 0,8 e duas pétalas. Desperto: dois bonecos que andam e batem, e 2 de novo troca de lugar com um deles |
| 3 | Parede de papelão | 40 | 10 | Segura os inimigos por 6 s e deixa o dono passar. 3 de novo derruba: 2,4. Desperto: três em dominó, 3,4 |
| 4 | Salto | 20 ou 1 carga | 4,5 | 4 no ar chama uma nuvem para pular outra vez. O clique mergulha: 2, de verdade |
| 5 | Elenco | 85 | 21 | Só desperto. Sete figuras, cada uma com o golpe de outro estilo: 3,25 no total e uma pétala cada. Fecha com a voadora: 2 |
| 6 | Vida infinita | 60 | 30 | Só desperto. A placa guarda 5 golpes por 6 s. No fim cobra metade, menos o que ele acertou de verdade. Nunca mata |
| 7 | Palco | 180 | 90 | Só desperto. Três chutes gigantes de 1,4 e um de 3,05 que cobra tudo. Três golpes no sol derrubam o cenário antes e deixam o dono tonto |

## Combos

1. **Comum:** clique, clique, 1. O martelo e a espadona plantam, a voadora cobra.
2. **Comum:** 3 e 1. A voadora fura a parede, e a parede cai por cima.
3. **Comum:** 2, esperar alguém bater no boneco, 1.
4. **Desperto:** 5 fecha sozinho com cinco pétalas. 6 antes de trocar golpe.

## O elenco e os próximos estilos

As figuras da tecla 5 e do despertar saem de `StyleCameo.pick`: sempre 7, sorteadas entre todos os estilos do mod, menos o Teatro. Um estilo novo entra sozinho assim que aparece em `StyleId`. `PaperCast` lê o golpe mais forte dele (`hit3`, `hit2`, `hit1`), o esqueleto e as cores da HUD. Só a arma na mão da figura é opcional: uma linha em `StyleCameo.prop`, que o gerador escreve. O teste `TeatroCheck` reprova um estilo sem figura.

## Arquivos

| Arquivo | O que tem |
| --- | --- |
| `TeatroSkills` | As teclas e o motor |
| `PaperProps`, `PaperEntity` | Pétalas, parede, dublê e sol, para jogador e criatura |
| `TeatroMob` | O estilo nas criaturas |
| `StyleCameo`, `client/PaperCast` | O sorteio e as figuras |
| `client/PaperStage`, `client/PaperFigure` | O desenho das peças e das pessoas de papelão |
| `client/TeatroVfx`, `client/fx/TeatroFx` | Os efeitos |

## Autoria

Poses em `tools/art/teatro_poses.py`, peças de papelão em `tools/art/teatro_paper.py`, item e HUD em `tools/art/teatro_art.py`. Nenhuma imagem, música ou fala de outro jogo. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

## Mestre

Augusto Papelão ensina este estilo (`difficulty` 0.72). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `TeatroArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| O Figurino | o estado Simples |  |
| Ensaio Geral | a defesa |  |
| A Crítica Chegou | skill 4 | discípulo |
| Casa Cheia | o estado Comum |  |
| Noite de Estreia | skill 1 | ondas |
| Sem Cabos | skill 2 |  |
| Quem Era Aquele? | skill 3 |  |
| O Papel Principal | o despertar | batalha |
| Sob o Holofote | skill 5 |  |
| A Turnê Mundial | skill 6 |  |
| O Grande Final | skill 7 | batalha |
| O Último Aplauso | o título de mestre |  |
