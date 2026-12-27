# Esgrima · Valsa da Alma

Uma espada longa e leve sozinha no primeiro encaixe de estilo. Três espadas continuam sendo Santoryu. F abre o Simples, X o Comum e V desperta, com as mãos vazias.

## Armas e bainhas

`fightingarts:cane_sword` (Bengala-Florete) é a espada do estilo: criativo, `/give` ou bancada (ametista, diamante, espada de ferro e graveto na diagonal). Também servem as espadas de outros mods com nome de lâmina fina ou com velocidade de pelo menos -2,45. Um pacote inclui ou tira itens pelas tags `fightingarts:fencing_blades` e `fightingarts:not_fencing_blades`. A regra está em `Esgrima.blade`.

`ScabbardModel` mede o modelo já carregado de qualquer espada (eixo, largura, guarda e comprimento) e constrói a bainha dela, com couro e metal nas cores do próprio item. Não há um arquivo por espada. A bainha fica na cintura enquanto a lâmina está fora, também nas três espadas do Santoryu.

## Controles e valores

Dano em múltiplos do dano da espada. Tempos em segundos.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | Estocada 0,85, corte lateral 0,95 e três estocadas de 0,5. Cada acerto deixa uma nota no alvo (até 5, por 12 s). O terceiro golpe guarda a lâmina e o clique da guarda abre as notas: 0,2 por nota. |
| 1 | Arremesso da bainha | 20 | 3 | 1,15 e atordoa. A bainha finca no chão e fica lá até 35 s. Buscar dá velocidade e abre as notas. Sem ela o combo não tem o clique. Despertado: 1,7 e gelo, e 1 de novo leva o jogador até a bainha cortando o caminho. |
| 2 | Círculo da pauta | 55 | 14 | O círculo se escreve no ar e a ponta o atravessa meio segundo depois: 2,4 em 15 blocos. Despertado: 3,3 em 24 blocos, com gelo. |
| 3 | Corte da névoa | 35 | 7,5 | Crescente que voa 19 blocos e deixa fumaça: 1,75. Despertado: três crescentes em leque de 1,05, com gelo. |
| 4 | Salto | 20 ou 1 carga | 4,5 | Segure para ver o arco e solte. No ar, o clique mergulha com a ponta: 1,45 em volta da queda, sem dano ao cair. |
| 5 | Alma gigante | 90 | 22 | Só despertado. Uma alma do tamanho de uma casa levanta atrás do portador e repete o braço dele: varre 2,0, varre de volta 2,2 e crava 4,0 numa linha de 16 blocos que levanta gelo. Dá pra andar devagar enquanto ela bate. |
| 6 | Cantiga | 75 | 26 | Só despertado. A lâmina toca na bainha e quem está a 10 blocos adormece. Aliados regeneram. |
| 7 | Silêncio | 110 | 75 | Só despertado. Ver abaixo. |

O Simples libera 4, o Comum 1 a 4 e o Despertado todas. Correndo, o Despertado passa por cima da água. As técnicas 5, 6 e 7 chamam a bainha de volta sozinhas.

## Silêncio (tecla 7)

Área de 12 blocos por 10 s. Quem está dentro, ou entra, vive um tick a cada seis, no servidor e em cada cliente. O ritmo do mundo não muda: `SlowField` só pula o tick das entidades de dentro, então mobs, jogadores, flechas e quedas ficam lentos juntos e nada fica gravado nelas. O cliente estica o tick parcial, pinta a tela de azul, arrasta a imagem, baixa o tom dos sons e a sensibilidade do mouse.

O portador anda normal e não corre. Os golpes dele só escolhem alvos. Ao fim do tempo, ou com 7 de novo, ele guarda a espada devagar. No clique o tempo volta, aparece o fotograma de impacto e cada escolhido recebe 3 vezes o dano da espada, sangramento e visão turva. O portador ganha velocidade por 5 s.

- Dois portadores ativos não ficam lentos um para o outro e podem se escolher. Quem termina primeiro passa a sentir a área que sobrou. Áreas sobrepostas não somam.
- Morte, saída do estilo, perda da espada, desconexão, troca de dimensão e fechamento do mundo encerram a área.
- Sem pós-processamento a tela usa um véu azul simples. O fotograma de impacto segue a opção geral.

## Autoria

`tools/art/esgrima_poses.py` tem as poses e `esgrima_anim.py` gera rig, tempos e os clipes `fa_*`, `_upper` e `_legs`. Uma pose diz onde está a mão e para onde a lâmina aponta e o script resolve os braços. Golpes e técnicas são só tronco e braços: as pernas ficam no próprio ciclo, parado ou andando. Só o salto, o mergulho e as cenas de entrada movem o corpo todo. O script aplica arcos nas mãos, antecipação e exagero nas poses, atraso de cabeça e mão livre por mola e esticada do braço rápido.

`tools/art/esgrima_art.py` desenha itens e ícones, `hud_art.py` a folha da HUD e `fx_art.py` as células `NOTE` e `SEAL_STAVE`. As formas ficam em `EsgrimaFx`. O motivo do estilo é a pauta de cinco linhas com notas.

A inspiração é um espadachim músico de anime. Modelos, texturas, nomes, sons e efeitos são próprios.

## Verificação

`EsgrimaCheck` cobre regra de armas, custos, danos, bainha no chão e de volta, notas, salto sem dano, alma gigante, rotas de combo contra um inimigo que revida, cantiga e todo o Silêncio: ritmo, escolha, fim manual e automático, dois portadores, áreas sobrepostas, perda da espada e morte. Imagens: `[shots:esgrima,sheaths]`.
