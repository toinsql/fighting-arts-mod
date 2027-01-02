# Mestres, missões e dojos

Cada estilo pode ter um mestre. Quem tem mestre só se aprende com ele, missão por missão. Estilo sem mestre continua aberto como sempre foi.

O Santoryu (Ryūzan, "O Primeiro Espadachim") é o modelo. Um mestre novo precisa de quatro coisas:

| O quê | Onde | Obrigatório |
| --- | --- | --- |
| Ficha do mestre | `data/<mod>/fightingarts/master/<estilo>.json` | sim |
| Missões | `data/<mod>/fightingarts/mission/<estilo>/*.json` | sim |
| Golpes de chefe | `BossArts.of` | não, sem eles o chefe usa só o kit do estilo |
| Dojo | uma classe `Dojo.Theme`, como `SantoryuDojo` | sim |

As texturas são `textures/entity/master/<estilo>.png` e as variações `_duel`, `_full`, `_disciple` e `_disciple_1`. Quem não tem textura usa a do Santoryu.

## Ordem do aprendizado

Uma missão libera **uma** parte do estilo. O despertar e a skill 7 nunca saem juntos: o primeiro duelo libera o despertar, e a skill 7 só vem da segunda batalha, com o mestre em força total. `MasterCheck` reprova uma missão que quebre isso.

No duelo, o chefe não usa a entrada longa do jogador: ele desperta numa explosão de 22 ticks (`MasterGoal.turned`), igual para todos os estilos. O fim dela conta pelo corpo do chefe, mesmo sem alvo, e `unstick` solta um golpe que o deixe parado. `MasterBossCheck` tira o alvo no meio do despertar para provar isso.

A força total (`form` 1) tem duas vidas. O chefe desperta ainda na entrada, antes do primeiro golpe, e fica desperto até o fim. Quando a primeira vida acaba (`StyleBoss.turn`), uma cena curta enche a barra de novo e desperta também o jogador (`StyleService.empower`), sem custo e até o fim da luta; depois ele volta ao Comum. Os golpes de `BossArts` com fase 2 só aparecem na segunda vida. `MasterTrial.heat` aumenta o fogo na borda da arena a cada passo (enquanto ele queima, `edge` segura chefe e jogador na areia), e a segunda vida toca `music_final`.

Dificuldade: nenhum golpe do chefe tira mais de 36% da vida (42% na força total) em meio segundo, com qualquer armadura, e nenhum golpe do jogador tira mais de 3% da vida dele (6,5% com a postura quebrada). Vida e dano mudam em `bossHealth` e `bossDamage`.

As partes são `simple`, `common`, `awakened`, `guard` e `skill1` até `skill7`.

## Dificuldade

`difficulty` na ficha do mestre vai de 0 a 1 e deve acompanhar a força do estilo. Ela muda a vida e o dano do chefe. Santoryu usa 0.45. Matéria e Flowery devem ficar perto de 1.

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

`FA_QUICK=1` roda os duelos na velocidade normal, com fotos em vez de filme.

## Filmar

`MasterFilmCheck_dojo` passeia pelo lugar e `MasterFilmCheck_<missão>` (por exemplo `MasterFilmCheck_cercado`) filma a missão inteira: conversa, luta com as teclas e recompensa. Com `FA_QUICK=1` roda em velocidade normal e tira só fotos. O jogador do filme recebe vida e energia de volta; os objetivos só contam pelo que as teclas fazem.
