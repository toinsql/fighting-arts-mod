# Saque Rubro · Olho Rubro

Nome provisório. A arma é qualquer katana ou sabre do pacote (no Floodborn, as katanas do Simply Swords), sozinha no primeiro encaixe de estilo. O mod não tem katana própria. Uma espada de nome diferente entra pela tag `fightingarts:iai_blades`. F abre o Simples, X o Comum e V desperta, com as mãos vazias.

A espada mora na bainha: mão direita no cabo, mão esquerda na bainha. Todo ataque é um teleporte, um corte e a espada de volta. O que ele corta vira um rasgo preto com a borda em brasa, e o rasgo só se abre no clique da bainha. É bom em entrar, sair e escolher de onde bater. Sofre quando erra (a recuperação só encurta se acertou), quando é cercado parado e quando a energia acaba no meio da viagem.

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Saque.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Combo de três | 0 | | 0,8, 0,85 e uma cruz de 0,7 + 0,7 |
| 1 | Saque | 25 | 4,5 | Some e corta no primeiro inimigo em 9 blocos, ou no fim do caminho: 2,3. Desperto: 11 blocos e o rasgo estoura no clique, +1,5 em volta |
| 2 | Recuo | 30 | 7,5 | Corta na frente (1,7), pula 7 blocos para trás sem tomar dano e corta atrás (1,7). Desperto: deixa um vulto que segura quem estava perto, e triângulo, quadrado, hexágono e círculo fecham nele: +2,3 |
| 3 | Pisada | 40 | 9 | Aparece 6 blocos acima e cai em cima do primeiro inimigo da mira, ou 6 blocos à frente: 2,7 em volta. Desperto: três pisadas, cada uma maior, que voltam em quem a primeira pegou: 4,2 |
| 4 | Viagem | 5/s ou 1 carga | 3 | Segura a tecla. Voa para onde olha, em terceira pessoa, e o corpo aparece em pontos sorteados em volta do caminho: 0,35 em quem ele toca. Golpe recebido acha só o vulto e custa 15 de energia. Clique: aparece no inimigo da mira e corta 1,8 |
| 5 | Zigue-zague | 85 | 21 | Só desperto. Seis cortes em 14 blocos e tudo se abre no clique: 4,2 mais 0,45 por corte |
| 6 | Boca | 70 | 22 | Só desperto. Dentes saem do chão na mira, até 16 blocos: prendem (1,3) e mordem (3) |
| 7 | Corte do mundo | 180 | 300 | Só desperto. Ver abaixo |

**Lâmina descansada:** 1,5 s sem atacar faz a bainha brilhar, e o próximo clique ou a skill 1 bate 30% mais forte. A bolinha do canto enche junto.

## Skill 7

1. A tecla abre o círculo. O jogador sobe devagar e fica no ar em câmera lenta. Ele tem 6 segundos.
2. O cursor do mouse fica solto na tela. Clicar e arrastar dentro do círculo risca a linha, que sempre vai de uma borda à outra. Com o cursor fora do círculo a câmera gira devagar para aquele lado. A tecla 7 de novo, Esc, a demora ou um atordoamento cancelam e devolvem a energia.
3. Ao soltar, o corte corre 40 blocos no ângulo riscado: 12 vezes o dano da arma em quem estiver no plano.
4. No clique da bainha as partes soltas escorregam, tombam e viram um monte de blocos no chão. Os blocos ficam cortados.

O que ele não corta: bedrock e o que não quebra, blocos com resistência de obsidiana para cima, a tag `fightingarts:uncuttable`, lugares protegidos (o mesmo aviso de quebrar bloco que os mods de proteção já escutam) e tudo o que passar de 16 blocos sólidos seguidos. Baú cortado derrama o que tinha. Pedaços com mais de 2400 blocos continuam de pé com o corte neles. Nas mãos de uma criatura ele não corta blocos.

**Navios (Sable):** corta tábua, tronco e ferro. O corte deixa os blocos que ainda ligam os dois lados, para o navio não se partir em dois. O Toin's Sable Seas recebe o mesmo aviso de um tiro de canhão: a batalha começa e os blocos entram na lista de conserto.

**Config:** `serverconfig/fightingarts-saque.toml` tem `cutBlocks`, `cutShips`, `reach`, `depth`, `largestPiece` e `cooldown`.

## Combos

1. **Comum:** clique, clique, 1, 3.
2. **Fuga que volta:** 2, 1.
3. **Viagem:** 4, clique no ar, 3.
4. **Desperto:** 6, 1, 5, 3.

## Criaturas

Esqueletos wither e strays podem nascer com o estilo (tag `fightingarts:fighters/saque`). A mira delas trava antes do teleporte, então sair do lugar escapa.

## Autoria

Poses em `tools/art/saque_poses.py`, desenhos em `tools/art/saque_art.py`, efeitos em `SaqueFx`, corte em `SaqueCut` e `SaqueFall`. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

## Testes

- `[fixtures:SaqueCheck]`: todas as skills, custos, combos, proteção e o servidor atrasado. `SaqueCheck_floodborn` roda o mesmo dentro do pacote inteiro.
- `[fixtures:SaqueShipCheck]`: corta um navio do Sable com o Toin's Sable Seas e confere a batalha e a lista de conserto.
- `[fixtures:MobDuelCheck_saque] [env:FA_RECORD]`: criatura com o estilo contra uma de Kung Fu, em vídeo.
- `[shots:film]`: vídeos da viagem, do combo e da 7. `[shots:saque]`: fotos.

Os testes baixam a katana e o que ela precisa da lista do FLOODBORN (`tools/testing/packmods.py`).

## Fotogramas de impacto

As skills 1, 2, 3, 5 e 6 mostram a série média. A 7 e o despertar chamam `CombatFeedback.signature` e mostram a série longa do estilo (`CUT` em `ImpactFrames.java`): cena parada, estrela vermelha, silhuetas, estouro deitado na linha riscada, coroa de raios e negativo. O corte só aparece no cenário depois do último desenho.

## Mestre

Tsukiha ensina este estilo (`difficulty` 0.7). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `SaqueArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| Uma Lâmina na Bainha | o estado Simples |  |
| O Som do Clique | a defesa |  |
| Um Piscar | skill 4 | discípulo |
| Entre Dois Lugares | o estado Comum |  |
| Lua de Bando | skill 1 | ondas |
| Uma Linha Só | skill 2 |  |
| A Sombra Que Ficou | skill 3 |  |
| Sob a Lua Partida | o despertar | batalha |
| Olho Aberto | skill 5 |  |
| A Fome da Lâmina | skill 6 |  |
| O Corte do Mundo | skill 7 | batalha |
| A Lua Inteira | o título de mestre |  |
