# Animação, modelos e arte

## Fontes de autoria e exportação

| Fonte | Papel |
| --- | --- |
| `C:\Users\toins\OneDrive\Documentos\animações\santoryu_cespada.bbmodel` | Fonte moderna salva, formato `modded_entity`, 52 clipes, 348 cubos, textura embutida 256×128. Em outra máquina, localize este nome e confirme contagem e locators com [Rig](../RIG.md). A fonte vive fora do repositório. |
| `C:\Users\toins\OneDrive\Documentos\animações\santoryu.bbmodel` | Modelo anterior de 16 clipes e 16 elementos, textura 64×64. Identifique pelos clipes `desembainhar` e `embainhar`. Útil como referência histórica. |
| `enxada.bbmodel` | Fonte do Akker com 50 clipes. O export gera 150 faixas, a hierarquia de grupos e durações de entrada, saída e agarre. Veja o comando em [Akker](ENXADA.md#validação-e-autoria). |
| `chunli.bbmodel` | Fonte do [Kung-Fu](KUNG-FU.md) com 51 clipes. O perfil `kungfu` gera 153 faixas, rig e durações. O salto usa a pose no quadro zero de `skill4` com rotação procedural. |
| `laminamateria.bbmodel` | Fonte das Lâminas de Matéria com 66 clipes na revisão atual. O perfil `matter` gera 198 faixas, a hierarquia com `right_item_copia` e `left_item_copia` e as durações. [Matéria](MATERIA.md#animação-e-cinemáticas) |
| [rift_dragon.bbmodel](../../tools/assets/rift_dragon.bbmodel) | Fonte Bedrock com 71 elementos e sem clipes. |
| [rift_dragon.geo.json](../../src/main/resources/assets/fightingarts/styles/rift_dragon.geo.json) | Geometria entregue, textura 64×64, cabeça e `spine1`…`spine11`, somando 71 cubos. |

Use como fonte de clipes o projeto de animação anexado pelo usuário na abertura da conversa do novo estilo. Sem esse projeto, mantenha poses vanilla e relógios de gameplay em código. Com modelo, salve no Blockbench, mantenha nomes e pivôs e exporte primeiro fora do repositório. Para o perfil padrão de Santoryu, o script grava o JSON de clipes. Para `enxada`, também grava rig e timing em `styles/` ao lado do diretório de animações. Um novo perfil que use outros localizadores deve declará-los no exportador. A geometria e as texturas de modelos separados continuam com seu próprio pipeline.

```powershell
$fonte = 'C:\Users\toins\OneDrive\Documentos\animações\santoryu_cespada.bbmodel'
$saida = Join-Path $env:TEMP ('fa-export-' + [guid]::NewGuid().ToString('N'))
node .\tools\export-santoryu.js $fonte $saida
Get-FileHash (Join-Path $saida 'santoryu.json'), '.\src\main\resources\assets\fightingarts\animations\santoryu.json'
git diff --no-index -- '.\src\main\resources\assets\fightingarts\animations\santoryu.json' (Join-Path $saida 'santoryu.json')
node .\tools\verify-assets.js $fonte
```

Use [export-santoryu.js](../../tools/export-santoryu.js) e leia o diff antes de instalar o candidato. Código 1 no diff sinaliza diferenças. [verify-assets.js](../../tools/verify-assets.js) compara o asset do checkout com uma exportação temporária da fonte. Passe o caminho e, para Akker, Matéria ou Kung-Fu, acrescente `enxada`, `matter` ou `kungfu`, respectivamente. A opção `--packaged` verifica clipes, máscaras, rig e relógios dos quatro conjuntos usando os arquivos versionados. Depois de trocar um asset, confira o comportamento no cliente.

Para a Matéria, execute `node .\tools\export-santoryu.js $fonte $saida matter` com a sua cópia de `laminamateria.bbmodel`. Compare `matter.json` e os dois arquivos `matter_*.json` da pasta irmã `styles`. A câmera e o servidor leem o tempo exportado e somam a pausa correspondente. Durante a subida do despertar de Matéria, preserve a trajetória da cópia da espada em relação à raiz que acompanha o jogador. Os localizadores convergem para as mãos no fim do voo. O voo jogável usa o Punchy! Moves com Fluid & Foolish quando disponível.

**Giro em primeira pessoa.** A auditoria encontrou diferenças históricas nos canais de `right_item` e `left_item` em `fa_fp_skill3` e `fa_fp_skill3_upper`. As duas faixas agora correspondem à fonte. A escala dos itens vem do Blockbench e o renderer omite as espadas dos punhos enquanto desenha o par no mesmo pivô central do giro. O verificador padrão compara os keyframes do Santoryu nas três faixas. Confira o resultado atual em [Evidências](EVIDENCIAS.md#revisão-do-akker).

Para o Dragão, abra o projeto fonte e exporte geometria Bedrock para temporário. Compare ordem das partes, pivôs, UVs, cubos e escala com o geo distribuído. [RiftDragon.model](../../src/main/java/fightingarts/client/RiftDragon.java) lê `minecraft:geometry`, percorre as partes na ordem do JSON e cria cubos em relação ao pivô. Usa o PNG separado `rift_scales.png`. O cliente interpola os pontos de voo do servidor e posiciona as vértebras com atraso no mesmo percurso da cabeça. O Java anima mandíbula, rastro e ocultação no plano de impacto. Conserve a ordem e confira o volume autoritativo da cabeça antes de alterar o tamanho. Teste perfil, frente, mudanças de direção e o trecho em que o corpo entra na parede.

## Do quadro-chave à pose

1. Nomeie os ossos `body` ou `torso`, `head`, `right_arm/left_arm`, `right_leg/left_leg` e os itens do [Rig](../RIG.md). O exportador mapeia `torso` para `body`. Guarda posição XYZ e pivôs em unidades de modelo (16 por bloco), rotação em graus, escala sem unidade e tempo em segundos. Um clipe existe no projeto, depois no JSON e só toca em jogo quando um seletor o usa.
2. Posição, rotação e escala geram chaves numéricas no JSON de formato 1.8.0. Step ganha amostra antes da próxima chave. Bézier e Catmull-Rom são amostradas pelo exportador, com `ceil(span × 60)` subdivisões e mínimo próprio. Nos canais, `num` converte valores não finitos para zero. Prefira valores numéricos no Blockbench e confira expressões que dependam de Molang. A duração exportada é o maior valor entre duração declarada e última chave suportada. A partição `fa_<nome>_upper` exclui pernas, `fa_<nome>_legs` inclui só pernas. `fa_<nome>` é a faixa full. Campos de `loop` e chamadas `sample`/`sampleOnce` definem repetição ou hold. `AnimationRenderer.Clip` e `Pose.mix` interpolam canais e fazem blend, com arco angular curto na troca.
3. [AnimationRenderer](../../src/main/java/fightingarts/client/AnimationRenderer.java) lê clipes, separa relógios de fase, combo e skill, aplica idle/gait e overlays. Em terceira pessoa, [PlayerPoseMixin](../../src/main/java/fightingarts/client/mixin/PlayerPoseMixin.java) aplica às partes do jogador, e [SwordLayer](../../src/main/java/fightingarts/client/SwordLayer.java) liga os itens a punhos ou cabeça. Os sinais do caminho de modelo usam deslocamento `(-x,-y,+z)/16` e ângulos de conversão. No servidor [SwordSweepGeometry](../../src/main/java/fightingarts/SwordSweepGeometry.java) calcula base e ponta de lâmina. Compare trajetória, hitbox e tempo de combo.
4. Em primeira pessoa, [FirstPersonStyleRenderer](../../src/main/java/fightingarts/client/FirstPersonStyleRenderer.java) compõe câmera → braço/manga → origem do item relativa ao braço → canal animado do item → `espada_*_AJUSTE` → transformação de exibição do item. `applyCameraBone` e `placeCameraSword` convertem deslocamentos ao espaço da câmera em unidades por 16, com sinais e ajustes próprios. Braço slim tem compensação no punho. Escala zero nos três eixos esconde a arma. Na guarda TP, preserve `root`, `body`, `head` e `right_item2` da pose neutra para manter a espada da boca.
5. Compare `animation_length × 20` com fase, impacto e recuperação. `enter_mode_common2` tem 2,625 s e é reamostrado em 65 ticks. `fp_hitcombo1/2/3` têm 4,04167 s no arquivo, com limite de apresentação de 1,13 s para 1/2 e 1,92 s para o 3, sujeito à interrupção. `skill3` e `fp_skill3` têm 5,125 s e a gameplay usa 103 ticks, com dash no 43. Mudar a duração do arquivo sozinho deixa os tempos de gameplay como estavam.

Para um estilo que segue o tempo de autoria, gere uma tabela comum de durações no export. Use `EnxadaAnimationTiming` como referência para calcular os ticks a partir dos segundos e distinguir fim do clipe de fim da câmera. Separe o ajuste local da arma dos keyframes de entrada, inclusive se houver lançamento e recaptura. Reuse `AnimationRenderer.PoseTransition` por jogador e perspectiva e `Pose.blendChannels` para que a camada de golpe tome apenas seus canais. [Prevenção de erros](PREVENCAO-DE-ERROS.md#animação-e-equipamento)

## Convenções e inventário

Nomes abaixo são as chaves de autoria. O JSON acrescenta `fa_` e as partições. O mesmo clipe pode ser amostrado só em um braço ou canal.

`AnimationRenderer` seleciona clipes full e consulta `_legs` para ciclo de caminhada/corrida. A faixa `_upper` existe no export e no verificador. As sobreposições de tronco ou braços selecionam canais dos clipes full. `walk_left` e `walk_right` entram em terceira pessoa quando o deslocamento é predominantemente lateral em relação à direção da mira. Seus ossos de espada herdam de `walk` os canais sem chave no clipe lateral.

| Ação | Terceira pessoa e observador | Primeira pessoa |
| --- | --- | --- |
| Entrada, upgrade e embainhar | `enter_mode_simple`, `enter_mode_common`, `enter_mode_common2`, `enter_mode_full`, `exit_mode_simple`, `exit_mode` | Simples usa `enter_mode_simple/exit_mode_simple`. Embainhar comum/despertado usa `fp_embainhar`. Entradas cinematográficas trocam a perspectiva momentaneamente. |
| Repouso e deslocamento | `idle`, `idle2`, `idle_crouch`, `idle_crouch2`, `walk`, `walk_back`, `walk_left`, `walk_right`, `walk_crouch`, `run`. | `fp_idle`, `fp_walk`, `fp_run`, `fp_random_left`, `fp_random_right`. Agachar usa a base `fp_idle`. |
| Ar e pouso | `jump`, `fall`, `fall_loop`, `fall_ground`, `fall_ground_walk_transition` | `fp_jump`, `fp_fall`, `fp_fall_loop`, retomada e blend das mãos. |
| Ataque normal, queda e Fenda | `hit_combo1/2/3`, `attack_falling`, `attack_falling_loop`, `hit_falling`. A Fenda usa o segundo ataque. | `fp_hitcombo1/2/3`, `fp_attack_falling`, `fp_attack_falling_loop`, `fp_hitfalling`. |
| Investida, Vendaval e Salto | Preparo/impacto usam clipes de queda na Investida. Vendaval `skill3`. Salto usa `jump/fall` e fixa rotações de braços/torso. | `fp_skill3` no Vendaval. Investida e Salto equivalentes com prefixo FP. |
| Guarda | `defend_start`, `defend_loop`, reversão/blend ao soltar | `fp_defend_start`, `fp_defend_loop`, reversão/blend. |
| Visão, Dragão e Corrida | `skill1_enter/idle/walk` para Visão, `skill2` em cabeça/tronco/braço direito para Dragão, locomoção/combos 1–2 para corrida. | Visão baixa mãos e na saída aplica rotação do clipe reverso conforme blend. Dragão usa canais de rotação de `skill2`. Corrida usa poses de locomoção/ataque. |

### Passada durante as transições

A entrada do modo simples e a saída dos modos simples, comum e despertado usam a camada de locomoção das pernas em todos os estilos. Enquanto houver deslocamento, mantenha a fase atual do ciclo e aplique às pernas a passada compatível com velocidade e direção. O clipe de sacar ou embainhar continua aplicado ao tronco, aos braços e à arma. Ao parar ou voltar a andar no meio da animação, misture a pose suavemente sem reiniciar a fase. Reaproveite `AnimationRenderer.LegCycle` nos estilos com clipes próprios e conserve a passada vanilla naqueles sem modelo.

Use a mesma alternância da perna da frente em salto no saque simples, em combate ativo e ao embainhar. Em água, use salto ou queda para o corpo sem apoio em terceira pessoa. Em primeira pessoa, use as animações habituais das mãos enquanto estiver na água. O estado de nado vanilla permanece bloqueado em ambas as perspectivas. Para locomoção agachada em primeira pessoa, use `fp_idle`.

### Base de pouso `fall_ground`

Para estilos com clipes próprios, reutilize a detecção de pouso do Santoryu em `AnimationRenderer.updateAirMotion` ou o helper compartilhado que a encapsular. Registre o maior Y desde a decolagem, reconheça a fase descendente e compare esse maior Y com o Y do contato real com o chão. O pouso animado exige **2 blocos de queda** (com a tolerância existente de 0,001 bloco) e exclui voo criativo. A duração no ar, por si só, não qualifica um pouso. Caminhar no plano, subir um degrau ou aterrissar de um salto normal no mesmo nível não ativa esses clipes.

Use `fall_ground` parado e `fall_ground_walk_transition` quando houver deslocamento horizontal na chegada ou retomada de caminhada. Preserve o blend entre as fontes e a continuidade da passada. Se o jogador voltar a saltar imediatamente, conserve a pose aérea conforme a janela de re-pulo do Santoryu. A [confirmação de pouso do Leap](COMBATE-E-MOVIMENTO.md#leap-balístico-e-suas-interrupções) é um caminho explícito da habilidade e continua separada do gatilho da queda normal.

Use a oscilação de câmera do Santoryu nos três estilos. Em FP, siga o fluxo normal de pose da mão. `fall_ground` e `fall_ground_walk_transition` pertencem à terceira pessoa e não devem ser adaptados para braço, mão ou arma em FP, mesmo quando o modelo não tiver clipe específico. Separe o balanço habitual da câmera e a recuperação da pose aérea da animação de pouso. Use os clipes do modelo fornecido para o estilo atual. Sem modelo, use as animações vanilla.

## Revisão de quadros em jogo

- **Ataque confirmado em FP.** `recordFirstPersonAttack` recebe snapshots e a fila por braço em `FirstPersonStrikes` separa inícios em pelo menos 6 ticks apresentados. Repetir o mesmo braço reinicia o relógio. O outro braço pode continuar. Faça sequência em pé/agachado com pausa de frame, clique aéreo confirmado e vazio, e repita o mesmo braço. Compare o impacto a partir de `fp_hitcombo1/2/3` e `fp_hitfalling`.
- **Entrada e pulo.** Compare `enter_mode_common` no chão com a entrada aérea. Use a [base de pouso](#base-de-pouso-fall_ground). `StyleService.jump` alterna a perna e `AirJump` manda a indicação ao observador. `smoothJumpRotation` usa uma janela de blend de rotação dos braços dobrada em relação à base. Confira salto seguido, caminhada e sprint em FP, F5 e outro cliente. `RemotePlayer` da fixture cobre amostragem remota local.
- **Mão e HUD.** `AttackHotbar` e [VanillaHandSlideMixin](../../src/main/java/fightingarts/client/mixin/VanillaHandSlideMixin.java) levantam/baixam braços e barras. Teste abertura, upgrade e cancelamento. Em consumo, `renderConsumable` compõe o item com transformação vanilla de comer e aproxima o punho do grip, mantendo braço/manga e skin slim. [CombatEatRendererMixin](../../src/main/java/fightingarts/client/mixin/CombatEatRendererMixin.java) muda só a cadência visual de mastigação. Confira ombro fora do enquadramento, reposição da espada e duração real separadamente.
- **Giro.** Confira `right_arm`, `left_arm`, `right_item`, `left_item` e seus ajustes por volta de 0,667 e 2,125 s de `fp_skill3`. O renderer centraliza pelo punho visível, pondera a profundidade, estima o tamanho pela projeção da lâmina no idle e aplica a mesma escala à arma e VFX. Compare o tamanho nos frames de início/fim do giro. Em F5, confira centro à frente e ambas as espadas no mesmo pivô. Em guarda, compare a boca antes/depois e os quatro ossos preservados.

## Arte em jogo e verificação

### HUD e arte adaptável

[CombatHud](../../src/main/java/fightingarts/client/CombatHud.java) desenha a HUD de todos os estilos com um texel por pixel de GUI.

| Parte | Regra |
| --- | --- |
| Discos | Ficam no lugar da hotbar, lado a lado, com 30 pixels cada, ou 26 quando há seis ou mais. Mostram ícone, tecla em cima e custo embaixo. A recarga escurece o disco como um relógio e mostra os segundos. Sem energia, o disco e o custo apagam. O disco em uso acende. |
| Barras do Minecraft | `CombatHud.lift` sobe vida, fome, armadura, XP e a mensagem da hotbar pela altura dos discos. Não as redesenhe. |
| Canto inferior direito | Emblema do estilo, energia ou cargas, despertar, esquiva e utilitários. `Tool` recebe arte, tecla, preenchimento, brilho e, quando existe, saldo ou pontos. |
| Estilo | `Skin` guarda as cores. A folha `textures/gui/hud/<estilo>.png` tem anel normal e desperto, emblema e o enfeite das pontas. O enfeite some quando a tela é estreita. |

As folhas saem de [hud_art.py](../../tools/art/hud_art.py). Rode `python3 tools/art/hud_art.py` depois de mudar a arte e confira na tela pequena e na grande, com o número máximo de habilidades, sem energia, em recarga e desperto. Tire custos e saldos da ação disponível e do estado sincronizado. [Base compartilhada](BASE-COMPARTILHADA.md)

### Motor de efeitos

Os efeitos de combate e de habilidade passam por [Pen](../../src/main/java/fightingarts/client/fx/Pen.java) e pelo shader `fx`. [FxStage](../../src/main/java/fightingarts/client/FxStage.java) junta tudo do quadro e desenha em quatro passes, sólido, marca no chão, fumaça e luz. O que é luz também alimenta o brilho.

- **Cor.** `Ramp` tem cinco tons por tema, do escuro ao quase branco. A textura guarda só o tom, e a rampa pinta. Um estilo novo pede uma rampa nova e reaproveita as peças.
- **Peças.** `Cell` lista as animações da folha `textures/fx/shapes.png`, como estrela, fumaça, lasca, corte, chama e gota. [fx_art.py](../../tools/art/fx_art.py) gera a folha, o ruído, as rampas e os enums `Cell` e `Ramp`. Não edite os dois enums à mão.
- **Formas.** `board` vira para a câmera, `floor` e `plane` deitam a peça numa superfície, `ring` abre num plano, `slash` é o corte curvo, `wake` e `streak` são rastros, `bolt` é raio, `sparks`, `smoke` e `dust` são grupos. As formas se dissolvem por ruído em vez de só perder opacidade.
- **Tempo.** `FxStage.play(posição, duração, desenho)` toca um efeito solto. O que acompanha o jogador é redesenhado por quadro a partir do snapshot. Use o relógio do mundo, para o efeito parar junto com o jogo.
- **Perto da câmera.** O shader apaga o que está a menos de 1,25 bloco dos olhos. Em primeira pessoa, desenhe à frente ou mais longe em vez de aumentar.
- **Luz.** Passe `FxStage.light(posição)` a fumaça, poeira e terra. Brilho, lâmina e magia ignoram a luz do lugar.


### Assets do Santoryu

Veja o [mapa da arte vigente](../SANTORYU_ART.md). O pedido final da conversa substituiu ícones de itens vanilla por versões simplificadas dos ícones anteriores. Os ícones usam células 16×16, e as espadas antigas conservam os tamanhos originais. Efeitos grandes usam resolução proporcional ao tamanho em jogo. Verde e violeta combinados migraram para verdes nos efeitos temáticos, com nuvens e fumaça cinza, mira vermelha e moldura preservadas. A skill 2 ficou preta/grafite, a skill 3 usa menta nos três cortes FP e tint variado no giro, o olho fechado ativo é branco. O emblema de entrada foi para o alto.

Use a skill local `minecraft-imagegen` em `C:\Projetos\Fighting Arts\.agents\skills\minecraft-imagegen\SKILL.md` para gerar/editar bitmaps. Em outra máquina, procure a skill pela pasta e nome ou use a ferramenta de geração instalada para o projeto. Separe células, preserve bordas alpha, valide em fundos claros/escuros e em escalas de GUI distintas. Use UV contínuo nas fitas e decalques. Retoque de cor da Fenda exige alfa idêntico para conservar o terreno atingido.

[prepare-awakening.py](../../tools/assets/prepare-awakening.py) e [prepare-storm.py](../../tools/assets/prepare-storm.py) usam Python/Pillow e PNGs de entrada do ImageGen. Escrevem no projeto resolvido relativamente ao próprio script. Para inspecionar a saída, copie o script e a estrutura de pastas correspondente para um diretório temporário. A rotina do despertar produz 512×512 e a de nuvens 256×256. A revisão atual usa 256×256 e 192×192, respectivamente. A dimensão normalizada de nuvem aceita outra amostragem. `AwakeningEffects.guiCell` usa célula 64 e depende desse layout. Os scripts históricos não reproduzem os recortes e a paleta atuais byte a byte. Os PNGs brutos do ImageGen ficam fora do checkout.

## Mods opcionais e fontes externas

Foram encontrados `punchy-3.1b-neoforge-1.21.1.jar` e `punchy-moves-1.0.9-neoforge-1.21.1.jar` em `run/mods` e `run-client2/mods`. Os metadados dos JARs confirmam as versões. Moves requer `punchy_expressions` a partir de 1.0.3 e o cliente registra esse mod. Consulte `C:\Projetos\Decomp\Punchy 3.1b\LEIA-ME-PRIMEIRA-PESSOA.md` e `C:\Projetos\Decomp\Punchy Moves\analise\LEIA-ME-ANIMACOES.md`. Em outra máquina procure esses títulos ou as árvores de recursos dos JARs locais. O resumo de Moves examina 1.0.7 e serve para convenções de arquivo e camadas. A instalação testada usa 1.0.9.

Os metadados do Fighting Arts exigem Minecraft e NeoForge. [PunchyArmRendererMixin](../../src/main/java/fightingarts/client/mixin/PunchyArmRendererMixin.java) suprime o passe de mãos externo quando o Fighting Arts o substitui. [SightEyesMixin](../../src/main/java/fightingarts/client/mixin/SightEyesMixin.java) usa `PlayerAnimationEngine.emoteFace` opcional do Moves e presença do Punchy para expressão `shut`. A HUD, o shader e a mecânica da Visão são próprios do Fighting Arts. Mantenha complementos de render no cliente. O [histórico anterior](../QA_SANTORYU.md) registra que o Punchy 3.1b tentou carregar uma classe de tela no servidor físico.
