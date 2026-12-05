# Testes e regressões

Protocolo para Minecraft 1.21.1, NeoForge 21.1.265 e Java 21. Consulte a revisão de referência e as correções posteriores em [Evidências](EVIDENCIAS.md). Use a skill `minecraft-testing` em `C:\Projetos\Fighting Arts\.agents\skills\minecraft-testing\SKILL.md` para planejar novas verificações. Em outro checkout, procure a skill local pelo nome. A instrumentação daqui é compilada fora do JAR. Cada fixture usa o servidor integrado real ou um servidor dedicado de teste.

## Executar

1. Abra PowerShell na raiz, com Java 21 e `javac` no PATH, Node e dependências Gradle e assets do jogo disponíveis. Use um mundo de teste fechado, com `level.dat`. Os runners de cliente usam cache Gradle em modo offline. Prepare dependências e assets primeiro.
2. Rode build e verificador. Para exportação em temporário e uso da fonte em outro caminho, veja [Animação](ANIMACAO-E-ASSETS.md#fontes-de-autoria-e-exportação).
3. Escolha a fixture pela cobertura. O script copia o mundo para `%TEMP%\fightingarts-client-check-…\saves\FA Test`, copia complementos de `run/mods` quando presentes, e inicia o cliente nessa pasta. Deixe a sessão rodar sem interagir com a janela. O parâmetro `-ClientRun client2` escolhe o perfil `Dev2` para o **mesmo teste integrado**.

```powershell
node .\tools\verify-assets.js
.\gradlew.bat build
.\gradlew.bat prepareClientRun
$mundo = 'C:\caminho\mundo-de-teste'
.\tools\testing\run-client-check.ps1 -WorldPath $mundo -Fixture VisualCheck
.\tools\testing\run-client-check.ps1 -WorldPath $mundo -Fixture AwakenedSkillsCheck -ClientRun client2
.\tools\testing\run-client-check.ps1 -WorldPath $mundo -Fixture EnxadaCheck
.\tools\testing\run-client-check.ps1 -WorldPath $mundo -Fixture MatterCheck
.\tools\testing\run-server-check.ps1
```

[Runner integrado](../../tools/testing/run-client-check.ps1) exige saída zero, `FA-REVIEW PASS` e ausência de `FA-…FAIL` em `check-output.log`. Prints estão em `screenshots/` ao lado do log, no caminho impresso pelo runner. `-OutputRoot` direciona a cópia, o log e as capturas para uma unidade com espaço disponível. [Runner dedicado](../../tools/testing/run-server-check.ps1) cria mundo temporário, aceita EULA nessa pasta, liga em loopback com porta automática e encerra ao receber `ServerStartedEvent`. Seu oráculo exige saída zero, `FA-DEDICATED PASS` e ausência de `[FATAL]` e `Failed to create mod instance`. Cliente e servidor usam o mod da revisão do checkout. O relatório dedicado fica em `%TEMP%\fightingarts-server-check-…\check-output.log`.

Para preparar um cenário manual, use modo Survival e cheats, chão livre, uma parede de pedra e alvos com vida suficiente para medir dano. Ponha espadas de diamante, ouro e ferro no kit, da esquerda para a direita, e deixe a offhand vazia. Use um slot da hotbar vazio para F. Comece cada cenário com o equipamento e as fases indicadas. Os comandos de debug em [SantoryuSkills.registerDebugCommand](../../src/main/java/fightingarts/SantoryuSkills.java) exigem jogador operador de nível 2.

| Comando | Efeito |
| --- | --- |
| `/fightingarts debug reset` | Energia para 200, zera as sete recargas e libera as cinco cargas simples, com atualização de NBT/snapshot. A fase e a barra de despertar mantêm seus valores. |
| `/fightingarts debug awakening` | Seta 65 acertos e sincroniza 100% de carga. Ainda é preciso entrar no comum e cumprir os gates de V. |

## Níveis de evidência

| Nível | O que comprova | Como registrar |
| --- | --- | --- |
| Build e assets | Gradle compila/empacota, verificador compara keyframes com a fonte e checa partições, rig e PNG. | Comando, revisão e saída. |
| Cliente integrado | Assertiva real nessa cópia, com input simulado pelo jogo, snapshots e servidor local. | Fixture, marcador, stack trace quando falhar e captura com o frame. Anote ajustes de ambiente e migração de fixture. |
| Dedicado | Carregamento do lado físico servidor, início e parada. | Marcador e código de saída. Regras sob rede/PvP exigem outra sessão. |
| Dois clientes | Observador real, ordenação e latência, entrada tardia, proteção, PvP e render remoto. | Usuário reservou esta rodada. Registre as duas perspectivas, posições e logs quando houver validação. |

Inspeção de código, assertiva e avaliação visual são evidências distintas. Uma captura confirma a cena e o frame observados. Um `RemotePlayer` local ou uma emissão simulada testa amostragem e seleção, com alcance menor que um cliente conectado.

## Fixtures aceitas

| Fixture | Cobertura |
| --- | --- |
| [EnxadaCheck](../../tools/testing/EnxadaCheck.java) | Equipamento de uma mão, entradas, ataques em paralelo, HUD simples/comum/desperta, consumo na esquerda, céu e luz dentro/fora do raio, movimento e degraus, habilidades, recargas e cancelamento. |
| [VisualCheck](../../tools/testing/VisualCheck.java) (padrão) | Entrada comum e upgrade, leap e superfícies, proteção de pouso com leitura transitória de chão, clique aéreo, dash, corte e stun medido a partir do impacto, giro em FP, shake e cortes animados, cooldown/energia, mão cheia, bloqueio de descarte/colocação/mineração, restauração e remoção de espada. |
| [GeometryCheck](../../tools/testing/GeometryCheck.java) | Classe auxiliar, sem opção própria no runner. Visual chama geometria da Fenda, cortes simultâneos e FP. Awakening chama storm/soot, Defense prova pose da boca e Continuity chama FP. |
| [AwakeningCheck](../../tools/testing/AwakeningCheck.java) | Gates, onda e alcance, relógio da câmera, primeira pessoa limpa, transição e cancelamento. 48 vistas do ator em oito ângulos e seis estágios, além da cena real, raios e aura de mãos. |
| [AwakenedSkillsCheck](../../tools/testing/AwakenedSkillsCheck.java) | Dash/onda e parede, eco e camadas, vento/raios, leap, corrida e recontato, Visão e ameaça, Dragão com mira e penetração, e amostragem remota de salto. |
| [MatterCheck](../../tools/testing/MatterCheck.java) | Kit e bainha vista de frente, perfil, cima e três quartos, gancho de mais de 30 blocos com reutilização imediata, salto de três blocos na puxada, soltura com impulso, dupla pressão para estilingue, alternância de mão, duas âncoras, travessia e salto de quatro blocos por jogador simulado, guarda pela mão livre, combo no tick de retorno, retorno por impacto, débito gradual, giro e cortes, fogo próprio, arremesso e stun com gravidade, reconstrução de pedra e mato, esquiva de flecha, Anjo e Domínio. Capturas do painel e dos medidores em FP/F5, esfera ligada e apagada, piscada do olho, Anjo sob nuvens e tela preta do Domínio. A foto do inventário usa itens da fixture. A seleção de efeito segue o fluxo real. |
| [StyleWeaponCheck](../../tools/testing/StyleWeaponCheck.java) | Fire Aspect e Sharpness das armas dos estilos, incluindo a proteção contra encantamento da hotbar oculta. |
| [DefenseCheck](../../tools/testing/DefenseCheck.java) | Guarda/parry, cinco cargas simples, frente/costas, consumo de energia, boca preservada e estados de nado. |
| [ConsumablesCheck](../../tools/testing/ConsumablesCheck.java) | Q real, duração de 22 ticks em comida/poção de 32, cancelamento, uso em todos os modos, offhand e seleção preservadas, carga e alcance do leap simples, upgrade no ar. |
| [CombatContinuityCheck](../../tools/testing/CombatContinuityCheck.java) | Golpe FP confirmado, 64/65 acertos, salvar/restaurar modos e saldo despertado sem desconectar fisicamente, 1,5× energia, expiração, HUD, Dragão a 125 e troca de dimensão no comum ativo e durante a entrada. |
| [WaterSightCheck](../../tools/testing/WaterSightCheck.java) | Afundar sem estado de nado, silhuetas submersas e alcance ocluso abaixo/acima de 25 em ambiente real, Visão em queda. |

## Matriz de reprodução

Para um estilo novo, use também [Prevenção de erros](PREVENCAO-DE-ERROS.md) para selecionar os cenários da ficha. Quando alterar uma peça compartilhada, rode a fixture do Akker e a do Santoryu que passa por essa mesma peça. Para ambiente, combine `AwakeningCheck` e `EnxadaCheck`, compare um frame no início, no pico e no fim, e verifique um observador além do raio. Um efeito local no cliente deve ter valor zero fora da área e após o fade.

`MatterCheck` também mede os **124 ticks** do Corta-Tudo e **330 ticks** da Matéria, confirma o dano após o arremesso do combo e verifica a preparação do Anjo. A tecla **4** aciona o gancho no Simples e abre a prévia da reconstrução no Despertar Matéria. A fixture compara o tick de chegada dos grupos e captura a cobertura branca antes, durante e depois do fade. No teleporte, verifica a distância máxima, a preservação da vista local e a propagação da orientação da cabeça. A cópia de teste recebe Regeneração VIII para suportar a sobrecarga durante a coleta das capturas.

| Sintoma e passos | Resultado esperado | Código e evidência | Lacuna |
| --- | --- | --- | --- |
| Entrada comum no chão toca queda. Faça X parado e em seguida X do simples na queda real. | Entrada plana sem `fall_ground`. Upgrade aéreo cai e aterrissa com cinemática. | `StyleService.toggle/tick`, `AnimationRenderer`. Visual/Consumables. | Colisão de câmera em local fechado. |
| Pulo reinicia subida. Durante leap em subida/descida aguarde 10 ticks e aperte 1. Pouse parado e depois repita saindo da borda. | Um impulso, um dash, Y preservado, preparo zero. Proteção de 10 ticks no pouso parado e liberação antecipada quando a altura confirma novo salto. | `SantoryuSkills.use/dash/tick`, efeito 7. Visual compara posição e Y e simula um tick com `onGround=false` no pouso. | Repetir sob latência. |
| Trocar de dimensão reaplica a posição da cinemática no mundo anterior. Atravesse durante o comum ativo e depois durante a entrada. | Comum ativo permanece. A entrada em curso é cancelada e o jogador mantém a posição de destino. | `StyleService.dimension`, `SantoryuSkills.dimension`. Continuity usa Nether e Overworld reais numa sessão integrada. | Outros portais de mods e observadores conectados. |
| O slash some cedo ou atravessa parede. Use 1 despertado com alvos no dash, adiante e atrás da parede. | Onda acerta além do dash uma vez e encerra no primeiro bloco. | `advanceWave`, `SkillEffects.renderWave`. AwakenedSkills. | Borda, chunks ausentes, espectador fora da área do caster e parede fina em ângulo. |
| Leap mira errado em teto/água. Segure 4 sob teto baixo, mire topo/céu, teste laje, escada, margem e água aberta. | Prévia usa forma/limites do solver, reduz ápice e conserva contorno. Na água mantém saída e controles previstos sem nado. | `LeapTrajectory.aim/fit/openLaunch`, mixins de água. Visual testa topo/céu/teto. A rodada de água confirma afundar, subir e lançar com olhos submersos. | Repetir em escada, laje, vazio, corrente e retorno à água. |
| Clique aéreo sem alvo toca preparo ou não toca nada. Clique no vazio e repita num mob durante skill 4. | Vazio toca combo normal. Acerto confirmado usa `hit_falling` direto. Câmera livre, pouso e próxima ação normais. | `MinecraftAttackMixin`, `leapStrike`, `confirmHit`. Visual simula clique de ataque. | Jogador como alvo e rede. |
| Ataque aceito não aparece em FP/agachado ou corta o outro braço. Faça 1–2 e reinicie o 1, inclusive sob pausa de quadro. | Pose chega ao impacto, mesmo braço reinicia e braço anterior pode continuar. | `AnimationRenderer.FirstPersonStrikes` e `GeometryCheck.checkFirstPersonAttacks`. Continuity verifica sequência viva. | Skins slim e outros renderizadores com FPS baixo. |
| Observador vê perna diferente ou transição brusca. Encadeie corrida, dois saltos/pousos rápidos e ataque. | Perna alterna no pulador e no observador, rotação de braços mistura nos dois sentidos. | `StyleService.jump`, `AirJump`, `smoothJumpRotation`. AwakenedSkills tem simulação remota. | Dois clientes reais, inclusive começar a rastrear no meio. |
| A passada para na entrada simples ou ao embainhar. Entre no simples caminhando. Saia caminhando do simples, do comum e do despertado. Repita correndo e pare ou volte a andar durante a transição. | As pernas acompanham a locomoção nos quatro casos enquanto tronco, braços e arma mantêm a ação da transição. | [Passada durante as transições](ANIMACAO-E-ASSETS.md#passada-durante-as-transições). Confira em F5 com cada estilo. | Confira a continuidade para um observador. |
| Lâminas de Matéria giradas ou fora da altura dos pulsos. Saia do modo de ataque com o par equipado. | Lâminas paralelas apontam para trás. De cima aparece a espessura. De perfil, a face larga fica na vertical e o cabo aparece à frente do pulso. | `MatterWeaponRig`. `MatterCheck` registra frente, perfil, cima e três quartos para comparar com a pose `positions` do Blockbench. | Repita com outra skin durante locomoção e para um observador conectado. |
| Pouso falso ou mão animada por `fall_ground`. Teste salto plano, queda abaixo e acima de dois blocos, parado e mantendo direção, e re-pulo rápido. | Só a queda válida inicia o pouso normal em F5. Em movimento, entra a variante de caminhada. Em FP, mão e arma seguem a pose habitual durante o pouso. | [Base de pouso do Santoryu](ANIMACAO-E-ASSETS.md#base-de-pouso-fall_ground). Meça altura desde o ápice e observe a pose após o contato. | Compare o mesmo pouso com um observador real. |
| Gasto duplo ou pedido inválido. Dispare tecla duas vezes e teste pouca energia/recarga/offhand/NaN. | Estado aprovado só uma vez, pedido inválido mantém recurso. | `SantoryuSkills.use`, Visual em `testSkillGuards`, Continuity para custo de 125. | Pressão/soltura sob lag real. |
| Tirar arma deixa HUD ou movimento presos. Remova espada durante 3 ou durante V e depois tente minerar/mudar de perspectiva. | `OFF`, controle e HUD restaurados, skill cancelada, mineração vanilla volta. | `StyleService.tick`, `StyleClient.restore`. Visual e Awakening. | Repetir em corrida/Visão, troca de dimensão e login. |
| Corte falha em canto, chão quebra ao mirar mob ou fluido é aceito. Prepare parede dupla, desnível, água e alvo no centro. | Mancha cobre formas atingidas, mira direta exclui terreno, água fica fora, eco quebra em 2/10 camadas de 3 ticks. | `MoonSlashSurface.project`, `struckAimedTarget`, `tickEcho`. Visual/Geometry e AwakenedSkills. | Proteção de terceiros e troca de bloco durante delay em servidor real. |
| Mob ou jogador ainda ataca no stun. Prepare arco e creeper, aplique Fenda e conte 30 ticks desde contato. | Movimento e ataque/uso travados, recuperação no servidor e visual correto. | `SERVER_STUNS`, `CLIENT_STUNS`, `CombatRestrictions`, mixins de stun. Visual mede a duração no relógio do impacto e verifica bloqueio e retomada do arco, do dano e do pavio. | Repetir combate no dedicado. |
| Parry aceita costas ou usa carga duas vezes. Segure RMB, receba pancada frontal/traseira, tente reabrir a janela rapidamente. | 35 energia ou uma carga, frente apenas, desarme de 20 ticks e recuperação independente. | `StyleDefense.block/setHeld`. Defense e Geometry. | PvP e projéteis de mod. |
| Q não funciona ou exibe ombro. Comida no slot 2, poção no 5 e seleção vazia no 8. | Clique começa, soltar cedo cancela, efeito e recipiente corretos, offhand real vazia. A mão enquadra como punho e mastiga mais devagar. | `CombatConsumables`, `ConsumableClient`, `renderConsumable`. Consumables e fotos FP. | Skins slim/normal, mão dominante e visual remoto. |
| Corrida não reatinge, dragão mira errado ou atravessa parede. Em 5, recontate após 1 s. Lance 7 e curve depois da subida, inclusive no leap. | Reataque com dano/empurrão até 7. Dragão responde à mira em voo, perde dano por giro e por alvo atingido e para em parede. Leap dá emissão imediata. | `tickRush`, `advanceDragon`. AwakenedSkills. | Acerto em alvo parcialmente obstruído e impulso em jogadores conectados. |
| Visão fica presa ou quebra física. Abra caindo, ao lado de água e barreira, com mob portando item. Alterne RMB e 6. | Queda continua, alvo submerso aparece, 25 ocluso/30 livre, olho branco, HUD volta com fade, silhueta sem quadrado do item. | `scanTargets`, `BlindSight`, `endVision`. WaterSight/AwakenedSkills. | Modelos de terceiros, comparação visual por escala da GUI e regressão em materiais com formas incompletas. |
| Despertar perde barra, mantém V ou trava após reconectar. Use 64/65 hits, V, desligue e volte, espere expirar. | 65 exigidos, barra vira temporizador sem V, mantém saldo salvo, volta ao comum e solta fumaça. | `consumeAwakening`, `restoreMode`, `expireAwakening`. Continuity/Awakening. | Desconectar do servidor dedicado de verdade e máquina de observador. |

### Paridade entre estilos

Rode os cenários com cada kit em uma cópia do mundo. Inclua as duas variantes despertadas da Matéria nos testes de fase.

A fixture [SharedBaseCheck](../../tools/testing/SharedBaseCheck.java) verifica os três kits no servidor integrado. Ela mede energia por ataque básico, dano exibido contra armadura, bloqueio de montaria, componentes da velocidade na entrada comum, movimento vertical na água, seleção de pose aérea por perspectiva e recuperação após simular logout durante a cinemática.

```powershell
.\tools\testing\run-client-check.ps1 -WorldPath $mundo -Fixture SharedBaseCheck
```

| Cenário | Resultado esperado |
| --- | --- |
| Acertar com combo básico no Comum, longe do teto de energia | +2 por evento de dano positivo. Compare o número exibido com a perda de vida mais absorção em um alvo com armadura. Teste também um alvo lateral da varredura do Santoryu. |
| Subir e afundar em água com F5 e em FP | Sem nado vanilla em ambas as perspectivas. Use salto ou queda para o corpo sem apoio em F5 e a locomoção habitual das mãos em FP. |
| Usar barco ao sacar, em combate e ao embainhar. Tentar F/X dentro de um barco | A montagem é bloqueada em combate e F/X exige que o jogador desça. |
| Tentar ataque, skill, guarda ou Q enquanto agarrado ou enterrado | O servidor recusa antes de iniciar a ação, consumir carga ou energia ou iniciar recarga. |
| Usar Q e observar em primeira pessoa e em F5. Soltar a guarda logo após iniciá-la ou após o loop | O consumível acompanha a pose da esquerda. A guarda baixa a partir do instante da soltura e libera a locomoção visual. |
| Retirar o chão durante a entrada do Comum. Entrar ou fazer upgrade com impulso e em queda | Y e colisão continuam. O impulso horizontal é zerado e a perspectiva retorna no tempo da ficha. |
| Caminhar, correr, parar e saltar durante o saque simples e as três saídas | As pernas mantêm o ciclo por jogador enquanto o tronco e a arma fazem a transição. Confira a alternância em re-pulo e com observador. |
| Andar agachado em FP, saltar e pousar de um ponto com mais de dois blocos de queda | `fp_idle` durante locomoção agachada. Use o pouso parado ou andando em F5, com a oscilação compartilhada da câmera. |
| Desconectar na cinemática de despertar, durante a elevação quando houver, e reconectar | Volta ao chão quando o ponto estiver livre. Sem impulso de queda, recupera os 65 acertos e a energia debitada e retorna em Comum. Repita com o despertar concluído para verificar a conservação do tempo restante. |

### Água sem nado

Num mundo descartável crie uma piscina de quatro blocos de profundidade, cinco de largura e um corredor longo em água parada, com espaço livre em cima. Use Survival, três espadas de ferro, offhand e hotbar selecionada vazias. Ative o simples com F dentro da piscina. Solte os controles e verifique descida natural. Segure agachar até submergir a câmera e depois segure Espaço até subir, observando em F5 que o corpo continua ereto. Afunde de novo. Mire ligeiramente para cima pelo corredor, segure 4 e solte. Deve sair debaixo d'água com uma única aceleração e gastar uma carga. Para comparar coordenadas, use F3 na saída e alguns ticks depois. Repita perto da borda e retorne à água depois de pousar. A sessão integrada usou a piscina de `WaterSightCheck.prepare`. As etapas de Espaço e 4 foram acrescentadas só na instrumentação temporária, conforme [Evidências](EVIDENCIAS.md#validações-observadas-na-revisão).

## Capturas e sessão com dois clientes

Para análise visual, guarde antes, impacto e recuperação. Comece com FP e F5 no mesmo local. No giro, enquadre as duas mãos antes de 0,67 s, no giro e no dash do tick 43. Nas entradas, confira chão/ar, perspectiva restaurada, título no alto e HUD que desce/sobe. No despertar, confira os seis estágios em oito ângulos e um observador perto/longe. Em água e obstáculos, guarde a prévia, condição no lançamento, posição final e oclusões. Para avaliação de HUD, use duas escalas de GUI, observe eye ativo, textura/alpha e retomada do painel.

No teste reservado ao usuário, rode `.\gradlew.bat runClient` e `.\gradlew.bat runClient2` em terminais distintos, com saves e opções separados em `run/` e `run-client2/`. O segundo perfil recebe `--username Dev2`. Use uma cópia do mundo em LAN, ou um servidor de teste configurado para os dois clientes e um mundo descartável. `runServer` inicia o servidor de desenvolvimento sem GUI, mas o runner dedicado encerra automaticamente, então não serve como sessão de dois jogadores. Use a mesma build/versão e guarde logs caso a conexão falhe. O histórico registra tentativa de conexão sem sucesso, e a rodada real permanece pendente.

1. Um jogador entra na área só depois de começar a cinemática ou levantar guarda. Confira relógio da pose, item em uso, efeito do céu dentro/fora de 30 e a fase recebida.
2. Acompanhe uma onda antes do alvo e ao redor da parede, fora do alcance de rastreio do caster quando possível. Marque ângulos F5 e perspectiva do outro cliente.
3. Faça corrida/reataque, defesa/parry e stun em PvP com permissões conhecidas. Compare dano, consumo, tempo de reação e posições de ambos.
4. Faça saltos repetidos, interrupção por 1/7, mudança de dimensão, login e remoção de arma com ação pendente. Valide recuperação de controles, HUD e sincronização.

## Histórico e revisão auditada

O [relatório do modo comum](../QA_SANTORYU.md) descreve a etapa entre `d5eaf62` e `c9548df`, com 48 clipes na época. [PROGRESS](../../PROGRESS.md) retém os ensaios anteriores de 47 clipes e os valores históricos. Para a revisão atual, consulte [Evidências da auditoria](EVIDENCIAS.md).
