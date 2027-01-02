# Pistolas Duplas · Olho de Víbora

As duas pistolas são um item só, as Víboras Gêmeas (`fightingarts:pistolas_arma`), sozinho no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta, com as mãos vazias. Não tem elemento: no Comum tudo é pólvora, e desperto o que sai do cano é cobra.

Ela manda de longe e sofre de perto. O que ela tem de só dela é o **tambor**: seis balas em cada arma, e a recarga tem ritmo.

## O tambor

| O quê | Como |
| --- | --- |
| Gasto | Clique 1 gasta uma da direita, clique 2 uma da esquerda, clique 3 uma de cada. Skill não gasta bala |
| Recarregar | Sozinho quando as duas esvaziam, ou na tecla R (a mesma de trocar de forma). Dura 0,9 s |
| No ritmo | Clicar (ou R) quando o marcador passa na faixa verde: a recarga acaba na hora e carrega 6 balas **Presa** (12 desperto) |
| Presa | +40% de dano, atravessa e pula para o inimigo mais perto, a até 6 blocos, com metade do dano |
| Fora do ritmo | Perde a chance daquela recarga, e só |

As balas aparecem dos dois lados da mira. Usar uma skill no meio da recarga cancela a recarga.

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Pistolas.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Direita, esquerda, as duas | 0 | | 0,5, 0,5 e 0,85. Alcance 26 blocos: inteira até 10, cai até 60% no fim. Colada no alvo vira coronhada e vale 70% |
| 1 | Tiro Duplo | 35 | 8 | Os dois canos juntos, 30 blocos, atravessa: 2,6, e estoura no fim. Desperto: feixe que segue a mira, 1,9 em cinco pulsos, e explode 1,6 em 4,5 blocos |
| 2 | Ricochete | 40 | 10 | Leque de cinco balas da direita, 0,45 cada, que marca com um olho. Apertar de novo em até 3 s é de graça: a esquerda solta uma bala que pula de marca em marca, 1,4. Desperto: três camadas, uma delas em pé, e três moedas para o alto; o segundo aperto acerta as moedas e chove bala |
| 3 | Mini Uzi | 45 | 11 | Segurar: até 2,8 s de bala, 0,12 cada. Desperto: uma em cada mão, as balas atravessam, e no fim o cano solta um bafo que empurra, 0,9 |
| 4 | Coice | 20 ou 1 carga | 4,5 | Atira para onde olha, 1,2 até 7 blocos, e é jogado para o lado contrário. Carrega duas balas em cada arma e não leva dano de queda. No ar dá para repetir uma vez de graça (duas desperto) |
| 5 | Seis Víboras | 85 | 20 | Só desperto. Três tiros teleguiados de cada arma, 0,4 cada, que grudam e explodem em sequência, 0,7 cada |
| 6 | Ninhada | 70 | 22 | Só desperto. Tiro forte, 2, com cinco cobras em volta. Cada cobra morde alguém, 0,4, prende e aperta, 1,6 |
| 7 | Boiuna | 180 | 90 | Só desperto. A cobra grande sobe enrolada nele, abre a boca em cima do ombro e é disparada: leva junto quem está no caminho, 0,8, e no fim dá o bote, 6,5 em 5,5 blocos |

## Medido no jogo

Dano num inimigo que anda e é empurrado, com a arma do teste: clique por 3 s 19 (desperto 28), 1 = 18 (24), 3 = 23 (26), 5 = 45, 6 = 28, 7 = 54. A 2 deu 5 (8) só no primeiro aperto; num alvo parado os dois apertos dão 3 vezes a arma. Medido com `[shots:balance_pistolas]`.

**Fraqueza:** colada no alvo ela bate menos, a recarga abre uma janela de 0,9 s, e as skills fortes prendem os pés até o tiro sair.

## Combos

1. **Comum:** 2, 2, 1. O leque segura, a resposta joga para cima e o Tiro Duplo fecha.
2. **Comum, no ar:** 4, clique, clique, 4. Sai de perto atirando e volta a encher o tambor.
3. **Desperto:** 6, 5. Quem está preso não foge das seis bombas.

## Criaturas

O saqueador pode nascer com ela. A lista é `GUNNER`, em `MobTechnique.java`: tiro, Tiro Duplo, bala que pula, mini uzi e o coice, que ele usa quando alguém chega perto. Ele luta a uns 7 blocos.

## Autoria

As pistolas em `tools/art/pistolas_gun.py`, as poses em `tools/art/pistolas_poses.py`, os ícones em `tools/art/pistolas_art.py`, os sons em `tools/art/sons/pistolas.py` e os efeitos em `PistolasFx`. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).
