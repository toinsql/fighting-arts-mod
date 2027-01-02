# Esgrima · Valsa da Alma

Uma espada longa e leve sozinha no primeiro encaixe de estilo. Três espadas continuam sendo Santoryu. F abre o Simples, X o Comum e V desperta, com as mãos vazias.

## Armas e bainhas

`fightingarts:cane_sword` (Bengala-Florete) é a espada do estilo: criativo, `/give` ou bancada (ametista, diamante, espada de ferro e graveto na diagonal). Também servem as espadas de outros mods com nome de lâmina fina ou com velocidade de pelo menos -2,45. Um pacote inclui ou tira itens pelas tags `fightingarts:fencing_blades` e `fightingarts:not_fencing_blades`. A regra está em `Esgrima.blade`.

`ScabbardModel` mede o modelo já carregado de qualquer espada (eixo, largura, guarda e comprimento) e constrói a bainha dela, com couro e metal nas cores do próprio item. Não há um arquivo por espada. A bainha fica na cintura enquanto a lâmina está fora, também nas três espadas do Santoryu.

## Controles e valores

Dano em múltiplos do dano da espada. Tempos em segundos.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | Estocada 0,85, corte lateral 0,95 e três estocadas de 0,5. Cada acerto deixa uma nota no alvo (até 5, por 12 s). O terceiro golpe guarda a lâmina e o clique da guarda abre as notas: 0,25 por nota. |
| 1 | Arremesso da bainha | 20 | 3 | 1,8 e atordoa. A bainha finca no chão e fica lá até 35 s. Buscar dá velocidade e abre as notas. Sem ela o combo não tem o clique. Despertado: 2,6 e gelo, e 1 de novo leva o jogador até a bainha cortando o caminho. |
| 2 | Círculo da pauta | 55 | 14 | O círculo se escreve no ar e a ponta o atravessa meio segundo depois: 4,0 em 15 blocos. Despertado: 5,5 em 24 blocos, com gelo. |
| 3 | Corte da névoa | 35 | 7,5 | Crescente que voa 19 blocos e deixa fumaça: 2,6. Despertado: três crescentes em leque de 1,8, com gelo. |
| 4 | Salto | 20 ou 1 carga | 4,5 | Segure para ver o arco e solte. No ar, o clique mergulha com a ponta: 2,2 em volta da queda, sem dano ao cair. |
| 5 | Alma gigante | 90 | 22 | Só despertado. Uma alma do tamanho de uma casa levanta atrás do portador e repete o braço dele: varre 2,0, varre de volta 2,2 e crava 4,0 numa linha de 16 blocos que levanta gelo. Dá pra andar devagar enquanto ela bate. |
| 6 | Cantiga | 60 | 22 | Só despertado. A lâmina toca na bainha e quem está a 10 blocos adormece. Aliados regeneram. O som é uma valsa curta de violino (`violin_song`), composta pro mod: um tempo vale 10 ticks, as três ondas caem nos tempos 2, 3 e 4, e a música acaba quando eles acordam. Ela anda com quem toca e para se ele for interrompido antes da última onda. |
| 7 | Silêncio | 180 | 90 | Só despertado. Ver abaixo. |

O Simples libera 4, o Comum 1 a 4 e o Despertado todas. Correndo, o Despertado passa por cima da água. As técnicas 5, 6 e 7 chamam a bainha de volta sozinhas.

## Lugar entre os estilos e combos

| Estilo | Forte em | Sofre com |
| --- | --- | --- |
| Santoryu | Dano por golpe com três espadas, parry, mobilidade | Preparos longos, pouco controle de longe |
| Enxada | Sangramento, prender e cobrir área | Alvo que foge e quem fecha a distância rápido |
| Matéria | Alcance médio, voo e controle de espaço | Energia zerada ao despertar, lâminas fora da mão |
| Kung Fu | Pressão contínua e agarrão de perto | Alcance curto e canal que o parry interrompe |
| Highwood | Distância e elementos | Quem chega perto, munição e preparo da Suprema |
| Esgrima | Emendar golpes com precisão em um alvo | Errar, energia cara, uma espada só e a bainha longe |

Uma técnica que **acertou** pode virar outra logo depois do impacto (`Esgrima.leaveAt`). A que **errou** vai até o fim. O corte, o arremesso e a cantiga saem da mão e podem emendar sempre. Tecla apertada até 0,4 s antes espera a vez.

Cada técnica diferente que já pegou o mesmo alvo tira 12% da seguinte, até um piso de 64%, e só os dois primeiros atordoamentos da sequência seguram. Quem apanha volta a andar, esquivar e defender. Cada técnica devolve energia por no máximo dois acertos e o fim do Silêncio não devolve nada, então um grupo de inimigos não paga as técnicas caras. Junto com as recargas, isso fecha qualquer sequência.

Rotas conferidas em `EsgrimaCheck` contra um husk que revida:

1. **Comum:** clique, clique, 1, 2. A bainha atordoa e o círculo pega parado. Buscar a bainha abre as notas.
2. **Comum:** 3, 2. A névoa ergue e o círculo alcança.
3. **Despertado:** 1, 2, 1. O segundo 1 leva até a bainha cortando o caminho e abre as notas.
4. **Despertado:** 3, 5, 2. O gelo segura no lugar, o gigante crava e o círculo pega na queda.

## Silêncio (tecla 7)

Área de 12 blocos por 10 s. Quem está dentro, ou entra, vive um tick a cada seis, no servidor e em cada cliente. O ritmo do mundo não muda: `SlowField` só pula o tick das entidades de dentro, então mobs, jogadores, flechas e quedas ficam lentos juntos e nada fica gravado nelas. O cliente estica o tick parcial, pinta a tela de azul, arrasta a imagem, baixa o tom dos sons e a sensibilidade do mouse.

O portador anda normal e não corre. Os golpes dele só escolhem alvos. Ao fim do tempo, ou com 7 de novo, ele guarda a espada devagar. No clique o tempo volta, aparece o fotograma de impacto e cada escolhido recebe 6 vezes o dano da espada mais 2 por golpe marcado, até 6 golpes (18 vezes), com sangramento e visão turva. O portador ganha velocidade por 5 s.

- Dois portadores ativos não ficam lentos um para o outro e podem se escolher. Quem termina primeiro passa a sentir a área que sobrou. Áreas sobrepostas não somam.
- Morte, saída do estilo, perda da espada, desconexão, troca de dimensão e fechamento do mundo encerram a área.
- A área é um domo violeta com pautas e notas que giram na parede (material 13 de `fx.fsh`, 704 faces, sem textura própria). O anel no chão marca o limite e o ponteiro mostra o tempo que resta. No clique o domo quebra.
- No clique, quem usou e quem estava dentro veem a série longa de fotogramas com o corte e a cena em cacos (`Kind.SILENCE`).
- Sem pós-processamento a tela usa um véu azul simples. O fotograma de impacto segue a opção geral.

## Embainhar

Toda volta da lâmina é a mesma pose (`noto` e `fn`): `within` 0 é a ponta na boca e 1 é a guarda no clique. No desenho, `EsgrimaModel.lead` põe a lâmina na linha da bainha e só aproveita da mão quanto ela saiu, então a ponta entra em qualquer espada. `slide` em `TIMING` diz quando.

## Autoria

`tools/art/esgrima_poses.py` tem as poses e `esgrima_anim.py` gera rig, tempos e os clipes `fa_*`, `_upper` e `_legs`. Uma pose diz onde está a mão e para onde a lâmina aponta e o script resolve os braços. Golpes e técnicas são só tronco e braços: as pernas ficam no próprio ciclo, parado ou andando. Só o salto, o mergulho e as cenas de entrada movem o corpo todo. O script aplica arcos nas mãos, antecipação e exagero nas poses, atraso de cabeça e mão livre por mola e esticada do braço rápido.

`tools/art/esgrima_art.py` desenha itens e ícones, `hud_art.py` a folha da HUD e `fx_art.py` as células `NOTE` e `SEAL_STAVE`. As formas ficam em `EsgrimaFx`. O motivo do estilo é a pauta de cinco linhas com notas.

A inspiração é um espadachim músico de anime. Modelos, texturas, nomes, sons e efeitos são próprios.

## Verificação

`EsgrimaCheck` cobre regra de armas, custos, danos, bainha no chão e de volta, notas, salto sem dano, alma gigante, rotas de combo contra um inimigo que revida, cantiga e todo o Silêncio: ritmo, escolha, fim manual e automático, dois portadores, áreas sobrepostas, perda da espada e morte. Imagens: `[shots:esgrima,sheaths]`.

## Mestre

Maestro Valentim ensina este estilo (`difficulty` 0.6). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `EsgrimaArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| O Instrumento | o estado Simples |  |
| Escalas | a defesa |  |
| O Metrônomo | skill 4 | discípulo |
| Uma Oitava Acima | o estado Comum |  |
| Plateia Mal-Educada | skill 1 | ondas |
| A Partitura Perdida | skill 2 |  |
| Contraponto | skill 3 |  |
| Dueto | o despertar | batalha |
| A Voz Fria | skill 5 |  |
| Canção de Ninar | skill 6 |  |
| O Último Movimento | skill 7 | batalha |
| Bis | o título de mestre |  |
