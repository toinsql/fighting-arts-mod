# Yo-yo · Sopro do Grifo

O Yo-yo do Grifo (`fightingarts:yoyo_arma`) sozinho no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta, com as mãos vazias. O elemento é o ar.

Ele luta a cinco passos de distância e anda pelo teto. O que ele tem de só dele é o **Giro** e as **barras**.

## O Giro

| O quê | Como |
| --- | --- |
| Sobe | Cada clique que acerta dá 8, cada skill que acerta dá 6 (até 24), dormir dá 3 por volta (6 em cima de alguém), e balançar numa barra enche sozinho |
| Cai | Três segundos sem nada e ele perde 6 por segundo. Apanhar tira 20 |
| Clique | Com o Giro cheio o clique bate 30% mais |
| **Ventania** | De 60 para cima: o clique alcança mais (5,2 vira 6,6 blocos, e o terceiro 7,2 vira 9) e as skills batem 15% mais |

O Giro é o arco embaixo da mira. O risco maior é onde a Ventania começa.

## As barras

| O quê | Como |
| --- | --- |
| R | Troca o yo-yo pelos bastões, e de volta. Com os bastões na mão, o clique joga uma barra, até 32 blocos |
| Onde crava | Em qualquer face de bloco cheio, parede, teto ou chão. Folha, vidro fino, cerca e planta não seguram |
| Quantas | Seis. A sétima derruba a mais velha. Se o bloco quebra, ela cai |
| 4 com uma barra na mira | O yo-yo se enrola nela e ele balança, a até 26 blocos. Custa 8 de energia (1 carga no Simples) |
| 4 no ar, ou com os bastões na mão, sem barra | Crava uma e já se pendura |
| Pendurado | W, A, S, D embalam, agachar encolhe a linha até ele girar em volta da barra como um ginasta. Pular solta com o impulso do arco. Clicar solta e mergulha |
| Passar por cima de alguém | Chuta, até 1,36 conforme a velocidade |

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Yoyo.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Direita, esquerda, ida e volta | 0 | | 0,75, 0,75 e 0,95, e o terceiro corta de novo na volta, 0,5. Desperto: 10% mais |
| Clique segurado | O yo-yo dorme | 0 | | Fica girando na ponta da linha por até 3 s, moendo 0,2 por vez. Soltar traz de volta com 0,5 a 1,2, quanto mais dormiu mais forte |
| 1 | Hélice | 35 | 8 | Segurar: até 2,5 s, bate 0,26 por vez em 3,6 blocos, prende nas pás quem encosta e devolve flechas. Ao soltar, joga para longe. Desperto: vira a boca de um tornado deitado, 0,2 por vez em 9 blocos, e ao soltar o tornado sai andando em pé, 0,25 por vez |
| 2 | Passeio do Cachorro | 40 | 9 | O yo-yo corre no chão para onde ele olha, 0,8, leva junto e sobe de repente, 1,7. Desperto: quem corre é um filhote de grifo que puxa quem está perto, 0,8 e 2,1 |
| 3 | Laço | 30 | 8,5 | Sem dano. Prende até 3 em 16 blocos. Apertar de novo joga para onde ele olha, esperar puxa. Chefe não sai do lugar: quem vai até ele é você. Desperto: um funil de vento leva todo mundo para a linha, até 6 em 20 blocos |
| 4 | Salto ou barra | 20 ou 1 carga | 4,5 | Sem barra por perto é o salto. No ar, o clique mergulha: 2,2 |
| 5 | Lua de Linha | 90 | 21 | Só desperto. O yo-yo sobe, a linha enrola nele até virar uma lua, e ela cai em quem está na mira, até 18 blocos: 2,8. Mói o chão puxando todo mundo, 0,4 quatro vezes, e estoura: 2,8 |
| 6 | Olho do Furacão | 80 | 22 | Só desperto. Gira em volta de si, seis cortes que sobem, 0,5 cada, e no fim joga todos para cima, 2,2 |
| 7 | Voo do Grifo | 180 | 90 | Só desperto. Assobia, o grifo passa por baixo e ele monta: 5,5 s voando para onde olha, soltando penas de 0,3. Clicar mergulha: as garras levam quem está no caminho, 0,8, e a queda bate 6,2 em 7 blocos |

## Combos

1. **Comum:** 3, 1. Puxa e deixa na frente da Hélice.
2. **Comum, com parede:** R, clique, R, 4, pular, clique.
3. **Desperto:** 3, 5. O laço junta, a lua cai em cima.

## Criaturas

Quem nasce com ele luta a uns 5 blocos. A lista é `SPINNER`, em `MobTechnique.java`: clique, Hélice, a subida, o puxão do laço e o salto.

## Autoria

O yo-yo, as barras, a lua e o grifo em `tools/art/yoyo_mesh.py`, as poses em `tools/art/yoyo_poses.py`, os ícones em `tools/art/yoyo_art.py`, os sons em `tools/art/sons/yoyo.py` e os efeitos em `YoyoFx`. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

## Mestre

Professor Catavento, O Inventor do Parque que Voou, ensina este estilo (`difficulty` 0.7). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `YoyoArts`, o desenho em `client/YoyoLook` e o lugar em `YoyoDojo`.

O duelo é com o professor, e todo golpe dele vai e **volta**. Na força total luta **Zéfiro, o Rei Grifo**, que usa o corpo de `YoyoGriffin` com coroa: garras, rasantes, rajadas de penas e o **olho do furacão**, em que só o meio é calmo. Depois do rasante, do vendaval e das cirandas ele pousa **ofegante** (`winded`): fica parado uns três segundos, e nesse tempo cada golpe do jogador vale uma vez e meia.

| Missão | Libera | Prova |
| --- | --- | --- |
| Isto Não É um Brinquedo | o estado Simples | |
| Vai e Volta | a defesa | |
| Lista do Inventor | skill 4 | |
| Sem Rede | o estado Comum | |
| Número de Dupla | skill 1 | discípulo |
| A Matinê | skill 2 | ondas |
| Os Balões Fugiram | skill 3 | |
| O Grande Número | o despertar | batalha |
| Previsão: Ventania | skill 5 | |
| O Barômetro Quebrou | skill 6 | |
| O Rei Não Usa Coleira | skill 7 | batalha |
| Última Sessão | o título de mestre | |
