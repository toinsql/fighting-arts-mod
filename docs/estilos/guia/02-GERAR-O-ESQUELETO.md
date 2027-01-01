# 2. Gerar o esqueleto

## 2.1 Criar a branch

```bash
git checkout main
git pull
git checkout -b estilo-lanca
```

Troque `lanca` pelo id do seu estilo.

## 2.2 Rodar o gerador

Veja as cores com `python tools/estilos/novo_estilo.py --cores` e rode, em uma linha só:

```bash
python tools/estilos/novo_estilo.py --nome Lanca --titulo "Lança do Trovão" --titulo-en "Thunder Lance" --desperto "Olho da Tempestade" --desperto-en "Eye of the Storm" --arma lanca --guardar costas --rampa THUNDER --rampa-desperta VOLT --rampa-clara STORM --selo SEAL_EYE --peca SHARD
```

| Opção | Valores |
| --- | --- |
| `--arma` | `espada` (uma mão), `lanca`, `martelo`, `machado` (duas mãos) |
| `--guardar` | `bainha` (só espada), `cintura`, `costas` |
| `--rampa`, `--rampa-desperta`, `--rampa-clara` | um nome de `--cores`. Principal, despertar e segundo tom |
| `--fumaca` | `SMOKE`, `DUSTY`, `SOOT`, `STEAM` |
| `--selo` | desenho no chão: `SEAL_BLADES`, `SEAL_ROOTS`, `SEAL_EYE`, `SEAL_TIDE`, `SEAL_COMPASS`, `SEAL_STAVE`, `MOON` |
| `--peca` | o que voa: `LEAF`, `PETAL`, `FEATHER`, `SHARD`, `ROCK`, `THORN`, `DROP`, `SNOW`, `NOTE` |
| `--formato` | de qual estilo vem o desenho do aro da HUD. A cor é sempre a sua |

Com `--ver` no fim ele só confere e não escreve. A última linha tem que ser `OK, com N avisos`. Os avisos `TROCAR` são a sua lista de trabalho dos próximos passos.

**Se aparecer ERRO de âncora**, alguém mudou um arquivo comum do mod. Nada foi escrito. Abra `tools/estilos/registros.py`, ache a linha com aquele motivo e corrija a âncora para um trecho que exista no arquivo de hoje.

**Para jogar fora e gerar de novo** (só numa branch sem trabalho seu ainda):

```bash
git checkout -- .
git clean -fd src docs tools
```

## 2.3 O que nasceu

| Arquivo | Para que serve | Você mexe? |
| --- | --- | --- |
| `src/main/java/fightingarts/<Nome>.java` | arma, energia, recarga, dano, tempos, rede | Sim, a tabela |
| `src/main/java/fightingarts/<Nome>Skills.java` | o que cada tecla faz | Sim, a metade de cima |
| `src/main/java/fightingarts/client/<Nome>Vfx.java` | liga cada aviso do servidor a um desenho | Sim, quando criar um efeito |
| `src/main/java/fightingarts/client/fx/<Nome>Fx.java` | os desenhos | Sim |
| `src/main/java/fightingarts/client/<Nome>Client.java` | teclas, câmera das cenas, título, bolas da HUD | Pouco |
| `src/main/java/fightingarts/client/<Nome>Animation.java` | escolhe o clipe de cada instante | Só `clip` e `aim` |
| `src/main/java/fightingarts/client/<Nome>Model.java` | desenha a arma na mão e guardada | Só as 3 constantes de cima |
| `tools/art/<id>_poses.py` | todas as poses | Sim |
| `tools/art/<id>_art.py` | item, ícones, HUD | Sim |
| `tools/testing/<Nome>Check.java` | teste que joga sozinho | Quando mudar uma skill |
| `docs/estilos/<ID>.md` | ficha pública do estilo | Sim, no fim |

São **gerados, nunca edite na mão**: `src/main/resources/assets/fightingarts/animations/<id>.json`, `styles/<id>_rig.json`, `styles/<id>_timing.json`, `textures/gui/<id>_seals.png`, `textures/gui/hud/<id>.png`, `textures/item/<id>_arma.png` e `models/item/<id>_arma.json`.

O gerador também registrou o estilo em mais de 20 arquivos comuns (`StyleId`, `StyleService`, `CombatHud`...). A lista completa, com o motivo de cada linha, é `tools/estilos/registros.py`. Quem confere se todas estão lá é:

```bash
python tools/estilos/conferir_estilo.py lanca
```

### O estilo novo já nasce nas criaturas e no Elenco do Flowery

**Criaturas.** O gerador liga o estilo aos mobs com uma lista pronta, `STARTER` em `MobTechnique.java`: clique, 1, 2, 3 e salto. Quem usa o estilo está em `data/fightingarts/tags/entity_type/fighters/<id>.json`, que nasce com o saqueador. Quando dois estilos dividem a mesma criatura, o jogo sorteia entre eles, e o outro estilo aparece menos. O desenho de cada golpe sai de `mob` em `<Nome>.java`: se você trocar os nomes de `Effect`, troque lá também. Quando quiser golpes próprios para as criaturas, faça uma lista sua em `MobTechnique.java` e troque `STARTER` por ela, como fizeram `SHEATHED` (Saque) e `PAPER` (Flowery).

**Elenco do Flowery.** A tecla 5 e o despertar do Flowery mostram 7 estilos sorteados, recortados em papelão. Um estilo novo entra no sorteio sozinho, com a cor da HUD e o golpe `hit3` dele. Não precisa fazer nada. O gerador só escreve a linha da arma na mão da figura em `StyleCameo.prop`. O teste `FloweryCheck` reprova se algum estilo ficar sem figura.

## 2.4 Guardar o ponto de partida

Faça um commit agora. Se algo quebrar depois, você volta para cá.

```bash
git add -A
git commit -m "Lanca: esqueleto [fixtures:LancaCheck]"
git push -u origin estilo-lanca
```

O texto entre colchetes pede o teste. Como ler o resultado: [10-TESTES.md](10-TESTES.md). **Só siga se compilou e o teste passou.**

## 2.5 Casos que o gerador não cobre

**Usar um item que já existe** (exemplo: tridente). Em `<Nome>.java` troque o corpo de `weapon` por `return s.is(net.minecraft.world.item.Items.TRIDENT);` e o de `sample` por `return new ItemStack(net.minecraft.world.item.Items.TRIDENT);`. Deixe o item gerado de lado: ele continua no criativo, então apague também o `bus.addListener` do `BuildCreativeModeTabContentsEvent` e a receita `src/main/resources/data/fightingarts/recipe/<id>_arma.json`.

**Uma arma que outro estilo já usa.** Espada comum de ferro já é Santoryu, enxada já é Akker, lâmina fina já é Esgrima. `StyleService.equippedStyle` testa o seu estilo primeiro, então se `weapon` aceitar uma arma de outro, o outro deixa de abrir com ela. Não faça isso.

**Luta sem arma.** Deixe `weapon` com o item gerado e trate como um pergaminho que abre o estilo, igual ao Kung Fu. Em `<Nome>Model.java`, faça `player` e `firstPerson` não chamarem `part`, e nas poses use só `r` e `l`, sem ligar para `sword`.

**Duas armas.** Copie como o Santoryu e a Matéria fazem em `StyleWeapons.java` e `StyleWeaponSlot.java`. É o caso mais trabalhoso. Se a ficha não exigir, prefira uma arma.
