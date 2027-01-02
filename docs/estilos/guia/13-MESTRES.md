# Mestres, missões e dojos

Cada estilo pode ter um mestre. Quem tem mestre só se aprende com ele, missão por missão. Estilo sem mestre continua aberto como sempre foi.

Os quinze estilos têm mestre:

| Estilo | Mestre | Lugar | Força total |
| --- | --- | --- | --- |
| Santoryu | Ryūzan | templo e espadas no chão | ele mesmo |
| Enxada | Velho Bram | celeiro e lavoura | **O Espantalho** |
| Diable | Madame Flambard | cozinha | ela mesma |
| Kung Fu | Mestre Tao | mosteiro entre cachoeiras | ele mesmo |
| Highwood | Araúna | dentro de uma árvore | ela mesma |
| Esgrima | Maestro Valentim | sala de concerto congelada | ele mesmo |
| Saque | Tsukiha | sob a lua partida | ela mesma |
| Teatro | Augusto Papelão | palco de papelão | ele mesmo |
| Matéria | Ezequiel | templo dos anéis | **Ofanim**, o anjo de rodas e olhos |
| Flowery | Narciso | jardim dourado | **A Primeira Flor**, luta por turnos numa caixa |
| Boxe | Seu Tião Brasa | ringue dentro de uma fundição | ele mesmo, com a Fênix |
| Pistolas Duplas | Serafina Jararaca | saloon cercado pelo esqueleto de uma cobra | ela mesma, com a Boiuna |
| Nunchaku | Vó Zulmira | cemitério de lanternas e um sino gigante | ela mesma, com os ecos |
| Bastão | Gonçalo Serra | topo de montanha com mãos de pedra | **A Serra**, um colosso de blocos |
| Yo-yo | Professor Catavento | parque que voou | **Zéfiro**, o Rei Grifo |

O Santoryu é o modelo. Um mestre novo precisa de quatro coisas:

| O quê | Onde | Obrigatório |
| --- | --- | --- |
| Ficha do mestre | `data/<mod>/fightingarts/master/<estilo>.json` | sim |
| Missões | `data/<mod>/fightingarts/mission/<estilo>/*.json` | sim |
| Golpes de chefe | uma classe `<Estilo>Arts` ligada em `BossArts.moves` | não, sem eles o chefe usa só o kit do estilo |
| Desenho dos golpes | uma `MasterLook` em `client/<Estilo>Look.java` | não, sem ela só mudam as cores |
| Dojo | uma classe `Dojo.Theme`, como `SantoryuDojo` | sim |

As texturas são `textures/entity/master/<estilo>.png` e as variações `_duel`, `_full`, `_disciple` e `_disciple_1`. Quem não tem textura usa a do Santoryu.

## Ordem do aprendizado

Uma missão libera **uma** parte do estilo. O despertar e a skill 7 nunca saem juntos: o primeiro duelo libera o despertar, e a skill 7 só vem da segunda batalha, com o mestre em força total. `MasterCheck` reprova uma missão que quebre isso.

No duelo, o chefe não usa a entrada longa do jogador: ele desperta numa explosão de 22 ticks (`MasterGoal.turned`), igual para todos os estilos. O fim dela conta pelo corpo do chefe, mesmo sem alvo, e `unstick` solta um golpe que o deixe parado. `MasterBossCheck` tira o alvo no meio do despertar para provar isso.

A força total (`form` 1) tem duas vidas. O chefe desperta ainda na entrada, antes do primeiro golpe, e fica desperto até o fim. Quando a primeira vida acaba (`StyleBoss.turn`), uma cena curta enche a barra de novo e desperta também o jogador (`StyleService.empower`), sem custo e até o fim da luta; depois ele volta ao Comum. Os golpes de `BossArts` com fase 2 só aparecem na segunda vida. `MasterTrial.heat` aumenta o fogo na borda da arena a cada passo (enquanto ele queima, `edge` segura chefe e jogador na areia), e a segunda vida toca `music_final`.

Duração: o duelo leva **2 minutos ou mais** e a força total **4 minutos ou mais**, com a vida normal do chefe. `StyleBoss.paced` faz valer só 30% o dano que vem mais rápido que esse ritmo, para um braço muito forte não pular a luta. O que se ganha quebrando a postura ou esperando a brecha gasta metade do ritmo. `MasterBossCheck` mede o tempo e reprova a luta curta (`MasterBossCheck_<estilo>_full_quick` joga em velocidade normal, só com fotos).

Fúria: a cada quarto de vida perdido (`StyleBoss.rage`), o chefe afasta o jogador e emenda golpes grandes sem pausa (`MasterGoal.surge`). Ele também passa a atacar mais rápido e a defender melhor. A vez do jogador (`quiet`) continua valendo. Na virada da força total o jogador recupera a vida inteira.

Dificuldade: nenhum golpe do chefe tira mais de 40% da vida (48% na força total) em meio segundo, com qualquer armadura, e nenhum golpe do jogador tira mais de 2% da vida dele (3,5% na brecha, 4,5% com a postura quebrada). Vida e dano mudam em `bossHealth` e `bossDamage`.

As partes são `simple`, `common`, `awakened`, `guard` e `skill1` até `skill7`. Três estilos têm uma parte a mais: `orb` (Matéria), `fists` (Kung Fu) e `fountain` (Flowery).

## Golpes de chefe

`ArtKit` tem as formas que se repetem: `Row` (sequência de golpes dourados), `Dash` (atravessa a arena), `Hops` (salta em cima) e `Volley` (rajada). `MasterGoal` tem as peças soltas:

| Peça | O que faz | Resposta do jogador |
| --- | --- | --- |
| `cut`, `crescent`, `shot`, `hunt` | golpe ou projétil dourado | aparar |
| `beam`, `lane`, `disc`, `bolt` | área vermelha com aviso no chão | sair |
| `shock`, `arm` baixo | anel ou braço rente ao chão | pular |
| `band`, `ArtKit.rings` | anéis do chão, um de cada vez | trocar de anel |
| `wall` | parede que cruza a arena, com um vão | ir ao vão (ou pular, com vão 0) |
| `spotlight`, `reap` | só um lugar é seguro | ficar na luz |
| `stillness` | quem se mexe apanha | parar |
| `field`, `prop` | efeito no chão e objeto do estilo | |
| `drum` | fatias da arena, como as câmaras de um revólver: uma acende e bate | sair da fatia |
| `echo` | o mesmo golpe de novo, um tempo depois | contar os dois |
| `ArtKit.spot` / `ArtKit.hand` | um ponto certo da arena / a mão do chefe | |
| `call` | aviso grande na tela (`gui.fightingarts.master.call.N`) | |

A pose aceita uma ação do kit ou um clipe cru: `=clipe@12` faz o tick 12 do clipe cair no golpe e `=clipe~` repete o clipe.

## Chefe que não é gente

`MasterLook.mesh` desenha um corpo feito de peças (blocos ou modelo), já no lugar e virado para a frente; `body` desenha o resto com a tinta do mod.

`StyleBoss.beastly` diz quais estilos trocam de corpo na força total. A ficha leva `beast_name` e `beast_title`, `MasterLook.body` desenha o corpo e os golpes da força total (`forms` 2) são só dele. Esse chefe não usa o kit nem levanta guarda.

A Primeira Flor usa turnos (`FloweryArts.Turn`): na vez dela o jogador fica numa caixa e os padrões são os mesmos da Fonte Escura (`FloweryTricks`). Depois `quiet` deixa a flor sem ação e sem defesa por 105 ticks (80 na segunda vida), e nesse tempo os golpes do jogador valem uma vez e meia. Uma vez inteira sem levar nada quebra parte da postura dela.

## O lugar

`Dojo` faz a base comum: planalto, arena de 18 blocos, tatame e cinco bonecos. Cada `Theme` troca `arena`, `hall`, `shed`, `gate`, `light` e `decorate`. Use fogueira e não fogo: fogo queima a madeira do dojo. No mundo normal, o dojo nasce depois da vegetação (`top_layer_modification`), e `Dojo.sweep` corta uma vez as copas que uma árvore vizinha deixou por cima. Por isso toda folha do dojo precisa de `PERSISTENT`. Todos os dojos dividem o mesmo sorteio (`structure_set/dojos.json`), com pelo menos 9 chunks entre um e outro. Um estilo novo entra nessa lista. Em um arquivo próprio, ele poderia nascer em cima de outro dojo.

## Dificuldade

`difficulty` na ficha do mestre vai de 0 a 1 e deve acompanhar a força do estilo. Ela muda a vida e o dano do chefe. Santoryu usa 0.45. Matéria e Flowery devem ficar perto de 1. `duel_life` e `full_life` (1 se faltarem) acertam só a vida: use menos que 1 em quem foge muito e mais em quem fica na frente do jogador, até o tempo da luta ficar certo.

## Missão

```json
{
  "id": "cercado",
  "order": 60,
  "title": "Cercado",
  "icon": "minecraft:iron_bars",
  "unlock": ["skill2"],
  "offer": ["O que o mestre diz ao oferecer, uma página por linha."],
  "remind": "O que ele diz se você volta antes de terminar.",
  "complete": ["O que ele diz no fim."],
  "demo": "lua",
  "objectives": [{"type": "hit", "together": 3, "count": 4, "text": "Acerte três inimigos no mesmo ataque"}],
  "trial": {"kind": "waves", "waves": [[{"entity": "minecraft:zombie", "count": 5}]]},
  "reward": {"xp": 80}
}
```

| `type` | Conta quando |
| --- | --- |
| `kit` | o equipamento do estilo está completo |
| `bring` | o jogador traz `item` (com `keep`, não entrega) |
| `use` | uma skill é usada, mesmo sem acertar ninguém (`skill`) |
| `combo` | um combo básico termina |
| `hit` | um golpe acerta. Filtros: `skill`, `basic`, `air`, `together`, `awakened` |
| `kill` | um inimigo cai com o estilo em uso |
| `block`, `parry`, `dodge` | a defesa funciona |
| `awaken` | cada segundo desperto |
| `trial` | a prova na arena é vencida |

`target` aceita um id, `#tag`, `@ranged` ou uma lista. Com `flawless`, tomar dano zera a contagem.

A prova (`trial`) tem três tipos: `spar` (discípulo), `waves` (ondas) e `boss` (`form` 0 é o duelo, 1 é a força total). `time` põe limite em segundos e `blind` tira a visão.

## Mudar as missões em outro mod ou datapack

Uma missão com o mesmo `id` e `priority` maior substitui a anterior. `requires` diz quais mods precisam estar instalados. É assim que as missões do FLOODBORN entram: veja `mission/santoryu/floodborn/`.

Por código, `MasteryEvent.Start`, `Progress`, `Complete` e `Mastered` saem no barramento do NeoForge. Um objetivo de tipo desconhecido anda com `Mastery.advance(player, "tipo", 1)`.

## Comandos

| Comando | Faz |
| --- | --- |
| `/mestre dojo <estilo> [pos]` | constrói o dojo inteiro |
| `/mestre npc <estilo>` | põe só o mestre |
| `/mestre achar <estilo>` | diz onde fica o dojo mais próximo |
| `/mestre liberar <quem> <estilo>` | libera tudo |
| `/mestre zerar <quem> <estilo>` | começa de novo |
| `/mestre missao <quem> <estilo> <missao>` | pula até uma missão |

`config/fightingarts-masters.toml` tem `learnFromMasters` (desligado, tudo volta a ser livre), `bossHealth`, `bossDamage` e `spareTheFallen`.

## Testes

| Teste | Confere |
| --- | --- |
| `MasterCheck` | dojo, conversas, todas as missões, todas as travas, os dois duelos e a derrota |
| `MasterCheck_floodborn` | o mesmo com as missões do FLOODBORN |
| `MasterWorldCheck` | o dojo que nasce sozinho num mundo normal |
| `MasterDojoCheck` | fotos do dojo, filme da primeira conversa e do boneco |
| `MasterBossCheck` e `MasterBossCheck_full` | filme dos duelos, jogados pelas teclas |

Para outro estilo, ponha o nome depois do teste: `MasterCheck_enxada`, `MasterBossCheck_materia_full`, `MasterCheck_flowery_floodborn`. Sem nome, o teste usa o Santoryu.

`FA_QUICK=1` roda os duelos na velocidade normal, com fotos em vez de filme.

## Filmar

`MasterFilmCheck_dojo` passeia pelo lugar e `MasterFilmCheck_<missão>` (por exemplo `MasterFilmCheck_cercado`) filma a missão inteira: conversa, luta com as teclas e recompensa. Com `FA_QUICK=1` roda em velocidade normal e tira só fotos. O jogador do filme recebe vida e energia de volta; os objetivos só contam pelo que as teclas fazem.
