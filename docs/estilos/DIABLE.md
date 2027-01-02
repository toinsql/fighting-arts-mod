# Perna Negra · Diable Jambe

Um cozinheiro que luta só com as pernas, de mãos nos bolsos. O sapato `fightingarts:diable_arma` sozinho no primeiro encaixe de estilo abre o estilo: F no Simples, X no Comum e V desperta. O sapato não aparece na mão, e a espada guardada não muda o dano: quem bate é a perna. Receita: couro, bloco de carvão e vara de blaze.

É o estilo de quem fica no ar e emenda chutes de perto. Forte em mobilidade, golpes em grupo e dano seguido num alvo só. Sofre com alcance curto, com o erro (quem erra espera o golpe acabar) e com água, que enfraquece o fogo.

## Controles e valores

Dano em vezes o dano de um chute, que é 6 mais o dano de ataque do jogador (7 sem efeitos). Tempos em segundos. Os números moram em `Diable.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | Direita 0,75, direita alta 0,8 e giro com a esquerda 1,25, que pega em volta |
| 1 | Mouton Shot | 30 | 7,5 | Arranca até o alvo: pescoço, costelas e o coice com os dois pés. 2,7 no total. Desperto, o último vira Flambage Shot: um corte de fogo que voa. 3,5 |
| 2 | Concassé | 35 | 9,5 | Salta girando em mortais e desce o calcanhar: 2,7 em 3,2 blocos. Desperto: 3,2 em 4,4 blocos, e o chão fica em brasa por 2 s |
| 3 | Extra Hachis | 35 | 10 | Barragem como no anime: as pernas trocam de lugar sem parar, com espaço entre elas, e cada uma deixa uma lança de tinta que fecha no alvo. 2,7 no total, ou 3,7 desperto, com mais alcance |
| 4 | Sky Walk | 20 ou 1 carga, e 3 por chute no ar | 4,5 | Salta para onde olha. No ar, cada aperto chuta o ar e sobe mais: 3 vezes no Simples, 5 no Comum e 7 desperto. O clique mergulha: 1,6, mais 0,15 por chute no ar, até 4. A tecla 2 no ar vira um Concassé mais forte |
| 5 | Party Table Kick Course | 85 | 21 | Só desperto. De ponta-cabeça, as pernas viram hélice e o fogo sobe num tornado que puxa quem está a 7 blocos. 6,65 no total |
| 6 | Pedalada, Poêle à Frire | 60 | 22 | Só desperto. Pedala em roda de fogo levando os alvos junto e termina gravando a grelha: até 4,7 |
| 7 | Ifrit Jambe, Boeuf Burst | 180 | 90 | Só desperto. O fogo fica azul e ele some: três passagens de 0,8 e o chute final de 6,2. Enquanto some, nada o acerta. Depois o fogo fica azul por 10 s, com 10% a mais de dano |

O Simples libera 4, o Comum 1 a 4 e o Despertado todas.

## Ponto da carne

Desperto, cada golpe de fogo cozinha o alvo: malpassado, ao ponto e bem passado. Depois de 7 s sem apanhar ele esfria. Um golpe pesado num alvo bem passado serve o prato, o Bien Cuit: 0,9 no alvo e 0,4 em quem está a 2,8 blocos. O bife ao lado do dash mostra o ponto do alvo.

Na água o fogo apaga: os golpes despertos dão 80% do dano e não cozinham.

## Hell Memories

A passiva de vida baixa, nos três modos. Com **30% da vida ou menos** ele lembra do inferno e o corpo inteiro pega fogo:

- os chutes dão **15% a mais**;
- o **próximo golpe pesado** (o giro do combo, o Mouton Shot, o Concassé, o fim da barragem e os finais despertos) vira o chute Hell Memories: o alvo some numa bola de fogo, leva **1,2** e queima por 3 s, e quem está a 3 blocos leva 0,5. Recarrega em 30 s.

O disco ao lado do dash só aparece em chamas: aceso é golpe pronto, cinza é recarga. O fogo apaga com 45% da vida ou dentro da água. A pose de pegar fogo não prende o jogador, qualquer golpe passa na frente dela. Sair do estilo não zera a recarga.

## Despertar

Ele gira no lugar, cada vez mais rápido, raspando o pé no chão. As faíscas viram um tornado e a perna direita pega fogo. Daí em diante ela fica em brasa. Parado, ele fica de mão no bolso com a perna levantada.

## Combos

1. **Comum:** 3, 2. A barragem segura e o calcanhar cai em cima: 5,04 conferidos no teste.
2. **Comum:** 4, 4, 4, 2. Sobe chutando o ar e desce com o Concassé mais forte.
3. **Desperto:** 5, 6. O tornado cozinha e serve, e a Pedalada leva quem sobrou.
4. **Desperto:** 3, 1. A barragem cozinha até o ponto e o Flambage Shot serve.

Uma técnica que **acertou** pode virar outra. A que **errou** vai até o fim. Cada técnica diferente no mesmo alvo vale menos que a anterior.

## Criaturas

Usam mouton, concasse, hachis, passo_ceu e mesa_festa, com a mesma barragem. Com 30% da vida ou menos também pegam fogo e batem 15% mais forte, mas não têm o chute.

## Autoria

Poses em `tools/art/diable_poses.py`, desenhos em `tools/art/diable_art.py`, efeitos em `DiableFx`. As pernas da barragem ficam em `DiableModel.fan`, por fora, e em `DiableAnimation.barrage`, em primeira pessoa. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

A inspiração é o Sanji de One Piece. Modelos, texturas, sons e efeitos são próprios.

## Verificação

`DiableCheck` confere dano, tempo, custo e alcance de cada tecla, os chutes no ar, a parede, a troca de skill, o ponto da carne, o fogo azul, a água, o Hell Memories e a perda do sapato. Fotos: `[shots:diable]`. Vídeos: `[shots:film_diablemovie]`.

## Mestre

Madame Flambard ensina este estilo (`difficulty` 0.65). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `DiableArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| Sapato de Serviço | o estado Simples |  |
| Amaciar a Carne | a defesa |  |
| Lista de Compras | skill 4 |  |
| Omelete Não Encosta no Chão | o estado Comum |  |
| Cliente Difícil | skill 1 | discípulo |
| Hora do Rush | skill 2 | ondas |
| Picadinho | skill 3 |  |
| Ponto da Casa | o despertar | batalha |
| Flambar | skill 5 |  |
| Banquete | skill 6 |  |
| O Fogo Azul | skill 7 | batalha |
| Chef da Casa | o título de mestre |  |
