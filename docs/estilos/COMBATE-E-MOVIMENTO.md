# Receitas de combate e movimento

Os números abaixo são referência do Santoryu. Ao copiar uma receita, separe parâmetros de balanceamento, estado por execução e regras de validação. O servidor decide movimentos e dano. Câmera, HUD e render complementam o evento sem autorizar o acerto. As cenas de reprodução ficam em [Testes e regressões](TESTES-E-REGRESSOES.md).

## Receitas acrescentadas pelo Akker

- **Movimento em canal e degrau.** Separe vetor horizontal autorizado, impulso de salto, colisão e direção desejada. Reaplique a intenção horizontal quando a caixa liberar após um obstáculo. Use a forma de colisão efetiva para o apoio, inclusive terra arada, laje e escada. Compare começo/fim do canal e recupere os atributos mesmo após interrupção. [Implementação](../../src/main/java/fightingarts/EnxadaSkills.java)
- **Corte pela mira.** Use yaw e pitch se a ficha pedir mira tridimensional. Projete a mesma origem, direção e abertura no render. Elimine acertos duplicados entre golpe e onda quando os dois representam um mesmo ataque. Diferencie esse caso de um combo com vários impactos intencionais.
- **Dano e restrição.** Quando o dano periódico deve preservar o lugar do alvo, escolha um tipo com a tag `no_knockback`. Para golpes sucessivos intencionais, verifique a janela vanilla de invulnerabilidade e o registro de dano apropriado. Use `SantoryuSkills.stun` e os hooks de restrição compartilhados para impedir ataques, carga de arma e pavio quando a ficha pedir. Teste recuperações e fontes indiretas.
- **Percurso e terreno.** Separe aquisição, persistência do alvo e segredo visual. Nas raízes, projete trechos conectados por superfície e por vítima. Em perda do alvo, restaure o que a ação moveu. `EnxadaSoil` exemplifica a retirada e o retorno do bloco. Buracos e névoa precisam de regras de recuperação e de visibilidade para usuário, vítima e observador. [Prevenção de erros](PREVENCAO-DE-ERROS.md#combate-movimento-e-alvos)

## Combo, varredura e ataque em queda

**Gatilho e recuperação.** O cliente intercepta ataque no vazio/bloco ou deixa a interação com a entidade chegar pela ação vanilla. [StyleService](../../src/main/java/fightingarts/StyleService.java) em `attackEvent`, `attack`, `isAttackLocked` e `styleAttackDamage` escolhe 1 (direita), 2 (esquerda), 3 (duas mãos). Janela de encadeamento de 40 ticks após o primeiro e 30 após o segundo. Os bloqueios são 10, 10 e 20 ticks, e o próximo golpe depois do terceiro volta ao primeiro. A janela e o tempo visível do clipe são independentes. O dano direto usa as armas selecionadas nos atributos e o pipeline vanilla. O terceiro usa as duas mãos em qualquer modo.

**Acerto em área.** [BasicArea](../../src/main/java/fightingarts/BasicArea.java) guarda o espaço que cada golpe básico cobre à frente do jogador, com alcance, abertura para os lados e abertura vertical. A faixa segue a mira para cima e para baixo. Cada alvo dentro dela leva o dano inteiro do golpe, uma vez.

| Golpe | Alcance | Abertura para cada lado | De onde vem |
| --- | --- | --- | --- |
| Espada direita (1) | 3 | 75° | Direita para a esquerda, em 3 ticks |
| Espada esquerda (2) | 3 | 75° | Esquerda para a direita, em 3 ticks |
| Duas espadas (3) | 3,4 | 85° | Dos dois lados para o meio |
| Enxada de lado (1) | 3,2 | 90° | Direita para a esquerda, em 2 ticks |
| Enxada de cima (2) | 3,6 | 32° | À frente, de uma vez |
| Punhos do Kung Fu | 3 | 24° | À frente, de uma vez |
| Chutes do Kung Fu, também agachado e em queda | 3 | 62° | À frente, de uma vez |

Quem está na mira leva primeiro. `BasicArea.ready` impede que a proteção vanilla de meio segundo engula o golpe seguinte em quem levou o anterior no fim do arco. Só bloco com colisão para o golpe, então capim, samambaia, plantação e flor deixam passar. A montaria do próprio jogador nunca leva o golpe. Os bichos domados por ele e os suportes de armadura só levam quando estão na mira. A Matéria acerta quem está na rota das lâminas arremessadas e o Highwood, quem a flecha encontra.

**Lâmina do Santoryu.** `SantoryuSkills.normalSweep/sweepTick` agenda o golpe com o combo e exclui o alvo primário, que já levou o ataque vanilla. Além da área, a varredura testa a própria lâmina. [SwordSweepGeometry.blade](../../src/main/java/fightingarts/SwordSweepGeometry.java) lê clipe e rig, compõe o localizador e fornece base e ponta em mundo. Em cada um dos ticks 1 a 5, seis subpassos interpolam cinco pontos da lâmina. A lista da execução deduplica por UUID, inclusive se várias amostras cruzarem a entidade. Guarda, outra skill ou fase fora de `ACTIVE` cancelam a varredura.

**Alvo dentro de planta.** O jogo mira no contorno da planta antes de mirar no mob que está nela. [PlantAim](../../src/main/java/fightingarts/client/PlantAim.java) refaz essa mira no clique do Santoryu e ignora bloco sem colisão, dentro do alcance vanilla. Os outros estilos escolhem o alvo no servidor, que já ignora plantas.

**Lado do corte.** [SwingFx](../../src/main/java/fightingarts/client/SwingFx.java) desenha o rastro do golpe. O corte nasce alto no lado da mão que bate e termina baixo no lado oposto, como a ponta da lâmina em `fa_hit_combo1` a `3`. Ao trocar um clipe, confira o lado do rastro e a coluna "De onde vem".

**Queda normal.** `updateFallingAttack` acompanha topo, velocidade e chão por baixo. A preparação exige descida, mira para baixo (pitch mínimo 5°), diferença possível de pelo menos 3 blocos e uso único por queda, com até 2 ticks de graça no pouso. Voo, elytra, água, lava, montaria, escalada ou proteção do leap limpam o preparo. A pose usa `attack_falling` e loop. `attack` registra `fallingHitStart` ao usar a queda normal já preparada, inclusive num pedido vazio. O dano calcula duas espadas no simples ou três nos demais. Só o contato confirmado em `confirmHit`/`finishFallingDash` inicia avanço horizontal com Y preservado e deduplicação da varredura. O avanço secundário usa 25% do impacto primário. O clique durante o leap usa a regra própria abaixo, com promoção de pose no acerto. Reproduza as duas quedas para distinguir as regras.

## Investida e onda viajante

Separe três objetos com tempos e pontos de término próprios. [SantoryuSkills](../../src/main/java/fightingarts/SantoryuSkills.java) contém `use`, `dash`, `safeMove`, `Wave` e `advanceWave`. [SkillEffects](../../src/main/java/fightingarts/client/SkillEffects.java) recebe e desenha os eventos.

| Objeto | Sequência e autoridade |
| --- | --- |
| Deslocamento | Tecla 1. 15 ticks de preparação móvel, ou preparo zero no leap após a janela. No impacto capture yaw do servidor. Limite um vetor horizontal de 6/11 blocos pela caixa e colisão. `safeMove` checa borda e chunk de destino. O dash da Investida usa teleporte relativo em Y. A gravidade continua no cliente controlador. `strike` varre o trajeto, raio 1,2, aplica dano e registra os hits. `c.dashed` impede nova execução. Recuperação de 25 ticks após a preparação. |
| Rastro | Evento com início/fim reais depois do movimento. Raios texturizados, faíscas e ramificações permanecem com fade por cerca de 1 s. No despertado, filamentos na preparação convergem para a arma. Usa `lightning`, `chargeBlade` e `SkillMesh`. |
| Onda | Só na variante despertada. Nasce no ponto final do dash mais 0,78 da altura dos olhos. Usa vetor de olhar, incluindo pitch, e ~1,33 bloco/tick. Copia os UUIDs já atingidos no dash e fixa o dano naquele instante. `advanceWave` encerra em outro mundo, fora da borda, sem chunks carregados no segmento ou no primeiro bloco colidível. A onda atravessa entidades válidas e pode persistir enquanto o caster estiver vivo no mesmo nível. |

Para implementar outra onda, mantenha ID, nível, posição, velocidade, dano e deduplicação por lançamento. A cada tick, forme o segmento, verifique disponibilidade de terreno, faça clip de blocos com `COLLIDER` e sem fluidos e termine o segmento no contato. `advanceWave` coleta entidades na AABB do segmento inflada por 1,15 e exige visibilidade da origem daquele tick. Esse teste fornece um volume permissivo. Se a nova geometria precisar de precisão por lâmina, acrescente uma fase estreita compatível com o visual e cubra os cantos da AABB.

Envie `WAVE`/`WAVE_IMPACT` por ID a jogadores a até 64 blocos da origem do segmento, inclusive quem está perto do trajeto e longe do caster. `WaveFrame` interpola `from/to`, mantém direção em segmentos degenerados e expira entradas antigas. `renderWave` desenha as duas lâminas de mão cruzadas e um corte mais plano e alto da boca. A imagem é amostrada em fitas contínuas. O impacto alimenta esse mesmo renderer com o último segmento recortado, que termina em fade. Uma animação de colisão própria seria uma extensão. Teste dois alvos antes da parede, um atrás, marcador perto da parede e borda/chunk descarregado. Na fixture, confirme dano após a distância do dash e ausência de dano atrás da parede.

## Leap balístico e suas interrupções

**Mira e impulso.** `SkillHud.keys` mantém a mira enquanto o 4 está pressionado. `SkillEffects.aim` usa [LeapTrajectory.aim](../../src/main/java/fightingarts/LeapTrajectory.java) com posição interpolada da câmera/jogador e mostra curva e anel vermelho. No release, `SantoryuSkills.use` resolve novamente com dados do servidor. Modos simples/comum/despertado usam 15/20/25 blocos horizontais, ápice nominal 10/10/20. A skill custa uma carga simples ou 20 de energia, aplica recarga de 60 ticks e não causa dano por si.

**Terreno.** A mira recorta colisão sólida em até 80 blocos para escolher a coluna, limitando alcance horizontal e ignorando a superfície de água como chão. Mirar no céu usa a direção horizontal no limite. Mirar numa face/teto desloca o ponto para dentro e procura a superfície superior alcançável. Para chão mirado sob teto, tente a face de cima do chão primeiro. Busca de coluna de 0,25 em 0,25 até 40 blocos abaixo da origem e `fit` exigem caixa livre na chegada e ao longo de cada passo. O ápice diminui em incrementos de 0,1. A geometria de colisão incorpora lajes e escadas. Se nenhuma superfície servir, `openLaunch` fornece impulso recortado e traçado de até 80 passos, inclusive em água aberta, túnel ou beirada sobre o vazio. O traçado usa arrasto aéreo e o terreno real pode alterar o resultado. O solver depende das consultas de colisão do nível para borda e chunks. Teste a laje, a escada, a subida de topo, a coluna sob teto, a borda e o vazio separados.

**Relógio físico.** `solve` busca `vy` para atingir o ápice com o ciclo `vy = (vy - gravidade) × .98`, estima tempo de voo e divide a distância horizontal pela soma do arrasto `.91`. Aplique `plan.velocity()` uma vez no servidor. O evento 7 aplica no cliente controlador, com `hurtMarked=false` para evitar outro pacote de movimento vanilla que reinicie a subida. Saia do voo de elytra quando necessário. Evite âncoras e teleporte por tick. Os mixins de [água](../../src/main/java/fightingarts/mixin/CombatWaterPlayerMixin.java) e [cliente](../../src/main/java/fightingarts/client/mixin/CombatSwimmingClientMixin.java) são relevantes para manter previsão e movimento. Montaria, espectador, voo criativo, arma ausente, offhand cheia e ação incompatível continuam bloqueando a skill conforme [Arquitetura](ARQUITETURA.md), mesmo que o terreno admita o arco.

**Pouso e transições.** `leapStart` mais `leapLanded` distinguem proteção, voo e pouso. A skill visual se encerra no chão, faz fumaça/som e o evento 8 aciona o registro client-side de `fall_ground` ou a variante em movimento. `suppressFalling` tem uma janela de 10 ticks após pousar e limite de 160 ticks para o voo. Um novo pulo encerra a janela quando o jogador está no ar e sobe pelo menos 0,125 bloco acima do ponto de pouso. Uma leitura isolada de `onGround=false` conserva a proteção. `leapFall` anula dano de queda enquanto protegido. Defina explicitamente se outra habilidade de movimento deve preservar essa imunidade.

**Interrupções.** O voo mantém câmera livre. A aceitação de outra ação substitui a skill atual, e os marcadores físicos do leap ainda são úteis até limpar a proteção. Com pelo menos 10 ticks e sem pouso, a Investida executa dash único sem preparo, preservando componente Y. Um clique aéreo com alvo válido passa pelo caminho de ataque real. A confirmação no servidor converte o combo provisório em `hit_falling` direto. Sem acerto, fica o combo normal, sem `attack_falling`. Dragão durante skill 4 ainda em voo sai de imediato, guarda a mira atual, causa metade do dano de lançamento, mantém custo e reduz 300 ticks de recarga. Teste subida e descida, clique vazio e confirmado, e verifique Y imediatamente antes e depois em vez de aceitar só a aparência do clipe.

## Upgrade, Visão e física vanilla

Use a [tabela de fases](ARQUITETURA.md#fases-e-física) como contrato. `UPGRADING` usa a mesma física da entrada direta. Zere a velocidade horizontal e preserve Y, gravidade e colisão. A preparação da Visão também bloqueia controles sem ancorar. Teste soltar X na queda, abrir a skill 6 acima do chão e conferir posição, `onGround`, distância de queda e retomada, além da pose. Uma entrada no solo mantém a pose da entrada. Um pouso real pode selecionar as animações de queda. `AWAKENING` usa âncora porque só começa no chão. `DRAWING` escolhe um caminho aéreo próprio. Em água, sprint não deve entrar em nado, mas pulo, afundar com agachar e leap permanecem possíveis.

## Fenda de superfície, stun e eco

Ao apertar 2, `moonSlash` usa `hit_combo2`, impacta aos 3 ticks e fica ocupada por 12. Valida entidades em semidisco frontal de raio √2 × alcance vanilla, altura inclinada pelo pitch e linha de visão. O dano aprovado registra a entidade, interrompe item em uso e cria stun de 30 ticks. O renderer [MoonMarkLayer](../../src/main/java/fightingarts/client/MoonMarkLayer.java) reaproveita vértices animados e UV inicial por marca, mantendo o corte preso à geometria do mob.

Em terreno, [MoonSlashSurface.project](../../src/main/java/fightingarts/MoonSlashSurface.java) amostra células da máscara alfa, projeta raios e recorta polígonos nos AABBs reais das faces. UVs contínuas mantêm o desenho através de canto, altura e profundidade. [MoonSurface](../../src/main/java/fightingarts/client/MoonSurface.java) desenha com um deslocamento pequeno da face, revela e expira em 6 s. A mesma máscara de `moon_fissure.png` afeta a projeção no servidor. Trocar dimensão ou alfa pode mudar o conjunto de blocos atingidos. Na revisão auditada a cor mudou para preto/grafite com alfa idêntico à versão de referência.

Se a mira realmente cortar uma entidade (`struckAimedTarget` após dano confirmado), a projeção do terreno e a lista de fraturas são puladas. O eco ainda atinge os alvos aprovados. No despertado, `cutBlocks` reúne as faces e anda para dentro da normal, no máximo duas camadas ou dez nos 200 ticks depois de desligar a Visão. Ar, bloco líquido, material inquebrável, chunk indisponível e falta de permissão interrompem um caminho. No tick de cada camada, `tickEcho` verifica mundo, bloco original, permissão, borda e chunk. `gameMode.destroyBlock` realiza a quebra, com evento de som/partícula também ao minerador, sem progresso animado. Primeiro eco em 20 ticks, camadas seguintes a cada 3 ticks. Para copiar use os mesmos dados de contato para visual e dano e preserve o controle de autorização de `cuttingBlock`.

`STUNS` segura XYZ do mob/jogador na âncora de impacto durante o stun, para o uso de item e bloqueia ataques via [CombatRestrictions](../../src/main/java/fightingarts/CombatRestrictions.java), [StunnedMovementMixin](../../src/main/java/fightingarts/mixin/StunnedMovementMixin.java), [StunnedMobMixin](../../src/main/java/fightingarts/mixin/StunnedMobMixin.java) e [StunnedCreeperMixin](../../src/main/java/fightingarts/mixin/StunnedCreeperMixin.java). Reproduza com arco em uso, creeper iniciando o pavio e um jogador. Prove início, intervalo e recuperação no servidor. A checagem baseada em ticks do cliente já oscilou. Consulte a [matriz](TESTES-E-REGRESSOES.md).

## Empurrão e freada

[CombatSlide](../../src/main/java/fightingarts/CombatSlide.java) decide quem é empurrado. O empurrão é aplicado no fim do tick do servidor, depois do knockback vanilla. Criaturas andam no servidor. O jogador anda no próprio cliente com a mesma curva, em [SlideClient](../../src/main/java/fightingarts/client/SlideClient.java), para não brigar com a previsão de movimento. A velocidade cai por `(1 - idade / duração)^1,6`, em 6 ticks no empurrão leve e 11 no forte.

| Situação | Quem anda | Velocidade inicial em blocos por tick |
| --- | --- | --- |
| Primeiro e segundo golpe do combo | Alvo, sem sair do chão | 0,16, para continuar ao alcance |
| Terceiro golpe | Alvo, com salto de 0,25 | 0,48. Ao tocar o chão sobram 62% e começa a freada |
| Contra-ataque na abertura do parry | Alvo, com salto de 0,28 | 0,56 |
| Bloqueio | Quem defendeu e, menos, quem bateu | 0,25 mais 0,016 por ponto de dano, entre 0,28 e 0,54. Atacante 0,17 |
| Parry | Só quem bateu | 0,38 |

Resistência a knockback reduz o valor, e o que o encantamento ou a corrida acrescentam entra por cima. Montaria, água, lava, voo, stun e dash em curso recusam o empurrão. Durante a freada, o controle do jogador volta aos poucos. O pulo depois de 3 ticks e o dash encerram a freada. O corpo inclina contra o movimento, um pé trava à frente e o outro arrasta. Cada passo deixa no chão um risco quente que esfria, fumaça e o som do bloco pisado.

O golpe básico de Santoryu, Akker e Kung-Fu também dá um passo curto até um alvo que ficou logo fora do alcance, entre 1,7 e 4,4 blocos na mira. Andar para trás cancela esse passo.

## Câmera do golpe

[CombatCamera](../../src/main/java/fightingarts/client/CombatCamera.java) soma empurrões curtos com forma: sobem rápido, passam um pouco do ponto e voltam a zero. A mira nunca muda, só o desenho. [CameraMoves](../../src/main/java/fightingarts/client/CameraMoves.java) é o texto, com uma palavra por tipo de ataque.

| Palavra | Para que serve | O que se vê |
| --- | --- | --- |
| `sweep` | corte ou chute lateral | a câmera varre e inclina para o lado do golpe |
| `chop` | golpe de cima | cai e volta |
| `upper` | golpe para cima | sobe com ele |
| `thrust` | estocada, soco reto | avança e fecha o zoom |
| `slam` | pancada no chão | baque para baixo e um repique pequeno |
| `shot` | disparo | coice curto |
| `blast` | estouro, área | recua e abre o zoom |
| `rush` | investida, teleporte | fica para trás e alcança |
| `charge`, `wide` | preparo, golpe enorme | fecha devagar ou se afasta enquanto dura |
| `flurry` | rajada | um empurrãozinho por golpe, alternando o lado |

O primeiro número é o tick do golpe contado do começo da ação, e o último é a força, com 1 para um golpe comum. Golpe que só sai quando o jogador solta ou acerta vai em `frame`, que toca junto com o fotograma de impacto. A câmera descansa durante o fotograma e anda depois dele. Em primeira pessoa os ângulos valem 85%. A opção de tremor da câmera controla tudo, e zero desliga.

## Último inimigo, parede e corpo

- **Último inimigo.** [CombatFinish](../../src/main/java/fightingarts/CombatFinish.java) avisa só quem deu o golpe, e só quando não sobra nenhum inimigo da luta por perto. Depois há 5 s de descanso. No cliente, [FinalBlow](../../src/main/java/fightingarts/client/FinalBlow.java) desacelera o corpo que cai, a pose de quem bateu e os efeitos dele. O jogador continua andando e batendo na velocidade normal.
- **Parede.** Quem é jogado longe e bate numa parede solta pó, lascas do próprio bloco e rachaduras que somem sozinhas. Não quebra bloco e não dá dano. O servidor confere a parede, então todos por perto veem.
- **Corpo.** [BodyJuice](../../src/main/java/fightingarts/client/BodyJuice.java) amassa o alvo de 4,5% a 12% na direção do golpe e volta com mola em 8 ticks. Não muda a caixa de colisão.

Cada um tem a sua opção nas preferências de apresentação.

## Dash e fila de ataques básicos

O dash compartilhado tem as medidas da esquiva do Zenith: impulso de 1,02 bloco por tick no chão, com um salto baixo de 0,16, e de 0,8 no ar ou na água, onde a queda cai pela metade. O servidor autoriza e o cliente do próprio jogador aplica o impulso ao receber o aviso, então parede, degrau e convés valem como em qualquer passo. Sem direção apertada, o dash vai para trás. As outras ações esperam 4 ticks. A camada de pose usa as pernas e o Z do torso. O dash também corta a recuperação de um golpe básico, a partir de 6 ticks do golpe ou de 9 no terceiro. Riscos de vento e poeira acompanham o trecho percorrido e uma marca de freada fecha o movimento. O disco de esquiva no canto da HUD mostra impulso, recarga e disponibilidade. Por 9 ticks, golpes de chefes (tag `fightingarts:unshaken`) não acertam; golpes de jogadores e de outras criaturas acertam. A recarga é de 17 ticks, no chão ou no ar, e cada dash gasta um pouco de fome. Golpes e habilidades conservam seus próprios deslocamentos e tempos de recuperação.

Um clique nos últimos 3 ticks de recuperação fica na fila por jogador. A Matéria mede a recuperação pelo retorno da última lâmina em voo. Um alvo direto do Santoryu é revalidado no momento da execução. Guarda, skill, dash e perda da condição de agir limpam a fila.

## Outros padrões

| Padrão | Modelo e teste mínimo |
| --- | --- |
| Vendaval com pivô compartilhado | Tecla 3. Giro em `SwordModel.renderSpin` usa o ponto entre punhos em FP e centro à frente em terceira pessoa. Impacto no tick 43, dash 10, tremor e três cortes juntos em primeira pessoa, agora verde-menta. Giro mantém verdes variados e prata. `fireStart` +12 ticks, impactos 4 e 1, 40 ticks de fogo. Despertado puxa alvos na preparação e agenda três raios de 5 por alvo, nos ticks 8/18/28 após registro. Teste pivô e escala em F5/FP, acerto e raios uma vez no tempo certo. |
| Defesa e parry | Segure botão direito. `StyleDefense.setHeld/block` verifica frente e exceções de escudo e só gasta no bloqueio. Um parry dentro de 2 ticks desarma o atacante por 26 ticks, com 8 ticks de rearme após soltar. Guarda solta no cancelamento e libera regeneração. Teste frente, costas, arco perfurante, bloqueio frontal com recurso insuficiente e espada da boca intacta. |
| Corrida canalizada | Segure 5, solte para enviar `-5`. `tickRush` mantém até 200 ticks, cobra a cada dois ticks, varre volume entre posições e alterna mão a cada tentativa elegível. Reataque após 20 ticks por UUID. Empurrão busca até 7 blocos com colisão. O caminho de jogador usa velocidade sincronizada e o de mob usa `move`. `endRush` restaura atributos e zera X/Z, preservando Y. Teste soltura precoce, degrau e segundo contato. |
| Visão como toggle | Pressione 6 para entrar/sair. `scanTargets` envia dados só ao jogador, e `endVision` limpa targets, remove lentidão, inicia recarga e marca janela da Fenda profunda. Guarda e golpes bloqueados, 4 permitido após a preparação. `BlindSight` faz transição de shader, mãos e HUD. Teste cancelamento por energia e saída manual com dano bruto/efetivo. |
| Dragão com trajetória e penetração | Tecla 7. `advanceDragon` guia a cabeça pela mira após a subida, clipa o movimento e testa caixas expandidas. O dano diminui com o giro acumulado e com os acertos. Os alvos são ordenados pelo contato e deduplicados. A parede encerra o voo, e o corpo segue os pontos da cabeça com atraso antes de atravessar o plano de contato. Teste mira em voo, dois alvos em sequência e parede atrás. |
| Despertar com espectadores | V do comum no chão. `StyleService.awakeningWave` aplica dano uma vez e cresce até 20 blocos. `AwakeningEffects` e `AwakeningStorm` reconstroem a cena pelo snapshot e pela semente, renderizam nuvens, raios, fuligem e céu. Alcance cosmético 30. Teste caster em FP/F5, espectador dentro e fora do raio, e cancelamento removendo arma. |


## Mensagens de morte

Golpes dos estilos carregam a identidade do ataque na fonte de dano; `StyleDeathMessage` fornece a mensagem traduzível para vítimas jogadoras, e o anúncio continua sob as regras normais do Minecraft. Efeitos posteriores, como sangramento, espinhos, ondas, eco e raios, conservam a habilidade que os originou. Ao acrescentar um golpe que causa dano, passe sua chave própria e inclua traduções em `pt_br` e `en_us`. Danos ambientais e fogo vanilla mantêm suas mensagens normais.
