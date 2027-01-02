# Flowery · Omega · Fonte Escura

O Vaso da Flor Dourada (`fightingarts:flowery_arma`) sozinho no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta. Luta de mãos vazias, só com os pés.

Inspirado na luta do Flowery de Deltarune: a Jarona, o bambuzal, os espinhos, os amigos, as cópias e o instante em que ele fica todo branco. Os desenhos são todos deste mod, sem rosto, música, voz ou fala do jogo. Bom em ritmo e em pegar distância. Sofre contra quem espera o branco para levantar a guarda.

## No Branco

Antes de cada Jarona o corpo fica azul, pisca branco e sai voando. Quatro traços perto da mira fecham e ficam brancos na hora certa.

- **Apertar 1 no branco:** acende uma das sete cores e emenda a próxima Jarona (até 3 seguidas, 7 no Omega). Cada uma a mais gasta 8 de energia.
- **Duas batidas rápidas no 1:** finta. Uma sombra vai na frente e quem estiver de guarda desce a guarda para ela.
- **Sete cores acesas:** a próxima skill, menos o salto, sai Omega: 1,4 vez o dano.
- **Guarda levantada no branco:** ele cai e fica 1,4 s no chão. Guarda que já estava de pé só segura o golpe.

As cores apagam uma por uma depois de 15 segundos sem acender outra.

## Controles e valores

Dano em vezes o chute (7, sem armadura). Tempos em segundos. Os números moram em `Flowery.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Chute de frente, chute girado, voadora curta | 0 | | 0,7, 0,7 e 1,1 |
| 1 | Jarona | 25 | 6 | 2. As emendadas: 1,1. Omega: 0,75 cada, e a sétima 1,5 |
| 2 | Bambuzal | 35 | 10 | Cinco fileiras: 2,1 e levanta. A Jarona quebra o azul: 0,8, devolve 20 de energia e acende uma cor. Omega: dos dois lados, 1,6 cada |
| 3 | Espinheiro | 40 | 10 | Nasce atrás do alvo e empurra até você: 2,4. Omega: cipó em espiral que levanta todos, 3,4 |
| 4 | Vitória-régia | 20 ou 1 carga | 4,5 | No ar, 4 de novo: até três folhas, cada uma mais alta. O clique cai chutando: 1,6 mais 0,5 por folha |
| 5 | Amigos | 85 | 21 | Só no Omega. Palavras, facas, luvas, fogo, e a amarela atira a azul, que vira borboletas: 5,3 |
| 6 | Quatro Cópias | 60 | 30 | Só no Omega. Quatro Jaronas e um leque de pétalas: 4,5 |
| 7 | Última Jarona | 180 | 90 | Só no Omega. Sete passagens numa área de 13 blocos: 8,1. Com o último aperto no branco: 9,15 |

O que ele planta (2, 3, 5 e 6) luta sozinho: dá para emendar outra skill em seguida.

No modo Simples, correr vira andar de skate, e pular vira manobra. É só visual.

## Fonte Escura, o segundo despertar

No Omega aparece uma segunda barra, das sete cores. Ela enche 4 por golpe que acerta e 12 por aperto no branco, de um total de 220. Cheia, V outra vez: ele crava uma faca no chão e a fonte nasce. Num raio de 24 blocos todo mundo passa a jogar por turnos.

- **Vez dele, 10 segundos:** quem luta contra ele (até 12, sem contar bicho manso) fica preso numa caixa de 9 por 9 e só pode desviar. As teclas soltam os padrões da tabela, um por cima do outro. No começo da vez ele ganha 80 de energia.
- **Vez deles, 7 segundos:** a caixa abre, todo mundo luta, e ele volta a ter as skills do Omega.
- **Recrutas:** bicho que cairia na caixa vira aliado, até seis. Eles batem 1,5 vez mais forte, somem quando a fonte fecha e voltam na próxima. Agachado, ele não recruta. Chefe e bicho com mais de 120 de vida não viram recruta.
- **Recomeçar:** a primeira morte dele com a fonte aberta não vale. Ele volta com 60% da vida ao lado dela.
- **Como parar:** na vez deles, doze golpes na fonte fecham tudo, e ele fica tonto e sem energia.

A fonte dura seis vezes dele. Também fecha se ele for para mais de 40 blocos, morrer de novo ou guardar o estilo. Quando fecha, ele volta ao Comum. Chefe entra no turno, mas a caixa se forma em volta dele e ele não sai do lugar.

| Tecla | Padrão | Energia | Por toque | Como desviar |
| --- | --- | ---: | ---: | --- |
| 1 | Jaronas cruzadas | 20 | 0,95 | A faixa vermelha avisa. As três últimas vêm juntas |
| 2 | Bambuzal | 25 | 1,1 | Ficar na fileira azul, três vezes |
| 3 | Espinhos que varrem | 30 | 1,3 | Passar pelo vão marcado de verde, duas vezes |
| 4 | Chuva de facas | 25 | 0,5 | Dezoito facas, cada uma com uma linha de mira |
| 5 | Roda dos amigos | 40 | 0,42 | Espiral de 32 bolinhas |
| 6 | Luvas gigantes | 45 | 1,7 | Sair do pedaço vermelho, três vezes |
| 7 | Sete anéis | 120 | 0,6 | O vão de cada anel anda. No fim, o branco pega a caixa inteira: 4 |

Os perigos são conta pura em `FloweryTricks`, igual no servidor e no cliente. As regras moram em `FloweryFountain` e os desenhos em `FloweryDark`. As criaturas não abrem fonte.

## Combos

1. **Comum:** 2, 1 pelo azul, 1 no branco, 1 no branco, 3, clique.
2. **Omega:** 5, 6, 1 sete vezes no branco, e a 7 sai Omega.
3. **Na caixa:** 3 com 4, depois 2 com 1, e a 7 no fim da vez.

## Criaturas

O atolado (`bogged`) usa clique, Jarona, Bambuzal, Espinheiro, Vitória-régia e, desperto, os Amigos. Ele também cai quando alguém defende no branco.

## Autoria

Poses em `tools/art/flowery_poses.py`, desenhos em `tools/art/flowery_art.py`, efeitos em `FloweryVfx`, `FloweryFx` e `Flora` (formas de cor lisa com contorno). O que fica plantado no mundo mora em `FloweryGarden`. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

## Mestre

Narciso ensina este estilo (`difficulty` 1.0). Na força total quem luta é A Primeira Flor. As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `FloweryArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| Um Vaso Só Seu | o estado Simples |  |
| Um, Dois, Três! | a defesa |  |
| A Vez do Outro | skill 4 | discípulo |
| Sementes do Sol | o estado Comum |  |
| O Canteiro Invadido | skill 1 | ondas |
| No Branco! | skill 2 |  |
| Poda Radical | skill 3 |  |
| Brincar de Lutar | o despertar | batalha |
| Todas as Cores | skill 5 |  |
| Seis Amigos | skill 6 |  |
| A Primeira Flor | skill 7 | batalha |
| A Fonte Escura | a Fonte Escura |  |
| O Jardim Inteiro | o título de mestre |  |
