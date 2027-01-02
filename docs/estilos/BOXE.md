# Boxe · Punho da Fênix

Duas luvas vermelhas e um fogo que não quer morrer. A arma `fightingarts:boxe_arma` sozinha no primeiro encaixe de estilo abre o estilo: F no Simples, X no Comum e V desperta. As luvas nunca aparecem como item na mão: elas calçam os dois punhos, com fitas de bandagem que balançam, e com o estilo guardado elas ficam penduradas na cintura. Receita: quatro couros, lã vermelha, pó de blaze e duas linhas.

É o estilo de quem planta o pé e troca soco. Forte em dano de perto, em atordoar e em não ser empurrado. Sofre com alcance curto, por ser o que menos anda (não tem salto nem golpe no ar), e com o erro: o Shoryuken que não acerta ninguém cai torto e fica aberto.

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Boxe.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | Jab 0,9, cruzado 0,95 e o soco para cima 1,4 |
| 1 | Shoryuken | 35 | 8,5 | Soco girando que sobe 4 blocos e leva o alvo junto: 2,7. Nada o acerta na saída do chão. Errar custa 0,75 s parado na queda. Desperto: cinco golpes numa coluna de fogo, 3,75 |
| 2 | Barragem | 50 | 12 | Sete socos pesados e o direto: 2,79 em 3,3 blocos. Ele anda devagar enquanto bate. Desperto: cada soco solta um corte de fogo que voa 14 blocos, 3,66 |
| 3 | Joelhada | 45 | 11 | Segura a cabeça e sobe o joelho na cara: 2,8, atordoa 1,5 s e dá 9 s de náusea. Desperto: duas joelhadas, a palma encosta no peito e sai a Palma de Fogo, que atravessa 7 blocos. 3,9 |
| 4 | Investida | 25 | 5,5 | Corre uns 10 blocos costurando de um lado para o outro. Projétil não o acerta. Encostou em alguém, sai o soco forte: 1,8. O clique no meio vira o gancho saltado: 2,1. Desperto: 2,3 e 2,6, e deixa um rastro que queima por 3 s |
| 5 | Hadouken | 80 | 21 | Só desperto. A bola leva quem encontra, bate cinco vezes e estoura: 6,5 |
| 6 | Soco no Ar | 90 | 24 | Só desperto. O punho racha o ar, tudo para, e 0,3 s depois o ar estoura: um feixe de 18 blocos que tira 4,4, nove brasas que quicam, um chão quente por 4 s, e quem estava a 4,5 blocos voa longe |
| 7 | Voo da Fênix | 180 | 90 | Só desperto. Ele ajoelha, as asas abrem, e a Fênix sai com o soco. Ela agarra quem encontra, 2,5, sobe e despenca com todos: 6,5 em 6,5 blocos |

O Simples libera 4, o Comum 1 a 4 e o Despertado todas.

## Brasa

Cada ação que acerta acende uma das cinco brasas em volta da luva, na bola ao lado do dash. Elas apagam depois de 8 s sem acertar. Com as cinco acesas as luvas pegam fogo, em qualquer modo, e a próxima skill sai **em chamas**: 25% a mais de dano e o alvo queima por 4 s. A investida e a Fênix não gastam as brasas.

## Pé Firme

No meio de uma skill ele ignora 80% do empurrão. O dano entra normal.

## Renascer

Usar a Fênix acende uma bênção de 12 s, que aparece na segunda bola da HUD. Se ele fosse morrer nesse tempo, renasce com 40% da vida numa explosão de 5 blocos que tira 2. Vale uma vez. O vazio e o `/kill` matam do mesmo jeito. Sair do estilo ou perder as luvas apaga a bênção.

Na água, os golpes despertos dão 80% do dano.

## Despertar

Ele ajoelha, apagado. Bate as luvas uma vez e sai faísca; duas, e elas pegam fogo. Cruza os braços, encolhe e abre de uma vez: as asas. Daí em diante as luvas ficam em brasa.

## Combos

1. **Comum:** 3, 2. A joelhada atordoa perto e a barragem emenda: 5,26 conferidos no teste.
2. **Comum:** 4, clique, clique, clique, 1. Fecha a distância e termina levando o alvo para cima.
3. **Desperto:** 3, 5. A Palma empurra e a bola alcança quem saiu voando.
4. **Desperto:** cinco brasas e depois 6, em chamas.

Uma técnica que **acertou** pode virar outra. A que **errou** vai até o fim. Cada técnica diferente no mesmo alvo vale menos que a anterior.

## Criaturas


## Autoria

Poses em `tools/art/boxe_poses.py`, desenhos em `tools/art/boxe_art.py`, sons em `tools/art/sons/boxe.py`, efeitos em `BoxeFx`. As luvas e as fitas ficam em `BoxeModel`. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

A inspiração é o jeito de lutar do Ryu, de Street Fighter. Forma, texturas, sons e efeitos são próprios.

## Verificação

`BoxeCheck` confere custo, dano e tempo de cada tecla, a altura do Shoryuken, a proteção na saída, o projétil na investida, o gancho, as brasas, a troca de skill, o erro, a Fênix, o renascimento e a perda das luvas. Fotos: `[shots:boxe]`. Vídeos: `[shots:film_boxemovie]`.

## Mestre

Seu Tião Brasa, O Campeão Que Não Caiu, ensina este estilo (`difficulty` 0.58). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `BoxeArts`, o desenho em `client/BoxeLook` e o lugar em `BoxeDojo`.

No duelo e na força total quem luta é ele. O que é só dele: a **contagem** (o sino toca, os números aparecem na tela e no dez o chão inteiro bate) e a fênix, que na segunda vida fica de pé atrás dele e luta junto.

| Missão | Libera | Prova |
| --- | --- | --- |
| Enfaixa Essa Mão | o estado Simples | |
| Dez Assaltos com o Saco | a defesa | |
| Mão de Couro | skill 4 | |
| Correr na Escada | o estado Comum | |
| Três Assaltos | skill 1 | discípulo |
| Noite de Casa Cheia | skill 2 | ondas |
| Peso Pesado | skill 3 | |
| Os Dez Segundos | o despertar | batalha |
| Cinco Brasas | skill 5 | |
| Apagar a Vela | skill 6 | |
| O Décimo Assalto | skill 7 | batalha |
| O Cinturão | o título de mestre | |
