# Evidências da auditoria

Referência da auditoria inicial `694f728e39cc1c36315d6f5392fd3a224b093f86`, branch `main`, 27/11/2026. Os resultados da primeira rodada ficam abaixo e as correções posteriores têm uma seção própria. Veja a [proveniência](README.md#proveniência) e o [protocolo reproduzível](TESTES-E-REGRESSOES.md).

## Validações observadas na revisão

| Comando ou cenário | Resultado observado |
| --- | --- |
| `.\gradlew.bat build` | Sucesso com Java 21. Sem arquivos em `src/test` detectados pela tarefa Gradle. |
| `node tools/verify-assets.js` | PASS com Node 24.21.0. 52 clipes, 156 entradas, máscaras full/upper/legs, 15 grupos, 348 cubos, quatro locators e textura RGBA. |
| Exportação em pasta temporária | 52 clipes/156 entradas. Diff semântico em dois registros de `fp_skill3`. Veja [a comparação](ANIMACAO-E-ASSETS.md#fontes-de-autoria-e-exportação). |
| Comparações de geometria e arte | As dimensões dos 71 cubos do Dragão correspondem entre fonte e geometria distribuída. A Fenda de 192×48 tem RGB diferente e matriz alfa byte a byte igual a `336c46b`. Essas comparações têm alcance estrutural. |
| Dedicado | `FA-DEDICATED PASS` e encerramento com sucesso. Diretório `fightingarts-server-check-19436c5c7ecf4d3daf54f1c5617dc47d` em `%TEMP%`. Nenhum cliente conectado. |
| CombatContinuityCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-bfdb2969259b47f7944bc19cb2bfd9f4`. Revistos os 65 hits, custo do Dragão, expiração e retomada persistida simulada. Em `awakened-duration-hud.png`, sete linhas, barra sem V e katanas com chamas. |
| WaterSightCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-2bb347850eef4a9798d2626bd6179e12`. Afundar sem nadar, silhueta submersa, fronteira oclusa de 25 e física durante entrada da Visão. Em `sight-underwater.png`, olho branco e silhuetas visíveis na água. |
| AwakenedSkillsCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-c2e79d7f3b744d97aa333ec736180215`. Onda/dano/parede, eco, vento/raios/leap, corrida, Visão e Dragão. Em `awakened-traveling-wave.png`, aparecem os três traços à frente depois da Investida. |
| AwakeningCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-2b0e765465054ff88f2ede2d9f6f8262`. 63 capturas, das quais 48 ao redor de ator fixo. `FA-STORM PASS` confirma parâmetros de raio/fuligem, múltiplas superfícies e posicionamento de partículas. |
| DefenseCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-4564b89a5a7c49558165b8ca38112072`. Guarda, parry e cinco cargas, três modos e restauração do estado de nado ao sair. |
| ConsumablesCheck | `FA-REVIEW PASS`, diretório `fightingarts-client-check-ee4330944d334e7b868543b94f0285f4`. Q em todos os modos, ingestão e cancelamento, uma carga para leap simples e gravidade no upgrade. |
| VisualCheck, primeira tentativa | Leap plano aprovado nos marcadores parciais, seguido de `FA-VFX FAIL stun active after impact` em `fightingarts-client-check-445da17e0da04e4bbeecb0e6863c388e`. A primeira tentativa não chegou às assertivas seguintes. |
| VisualCheck, repetição | `FA-VFX FAIL falling attack protected for half second after landing` em `fightingarts-client-check-a9eaac8007af404680f90c3efa8a2c06`. A repetição parou antes do cenário de stun. |
| Relógio do pouso em isolamento | `FA-AUDIT-TIMING FAIL protected at landing age=2` em `fightingarts-client-check-2ad5794d41c4449e9ad3ccb4122b5927`. Fixture temporária em piso plano, com pedido real de leap. A proteção já estava ausente dois ticks depois do primeiro pouso observado, antes da janela nominal de 10. |
| Relógio do stun em isolamento | Em `fightingarts-client-check-a4249ef0022f415891c366ffab314844`, o pouso seguinte manteve proteção nos ticks 0–9 e a liberou no 10. No mesmo ensaio, a Fenda acertou, mas `stunned(target)` já era falso no tick 29 do dano confirmado. |
| Diagnóstico do estado de stun | `fightingarts-client-check-03ce95e60e3946ab82d219b7c3debd39`. Cliente e servidor consultaram a mesma entrada para duas instâncias distintas de entidade com ID igual, com os relógios separados por um tick no momento da observação. Stun ativo no 28 e ausente no 29. Pouso protegido nos ticks 0–9. O marcador final aprova a coleta diagnóstica. |
| Subida e leap submerso | `FA-WATER RISE PASS`, `FA-WATER LEAP PASS` e `FA-REVIEW PASS` em `fightingarts-client-check-b8ff0c1c15684d149be659d75a9dfed3`. Cópia temporária de WaterSight com etapas adicionais de Espaço e 4. Leap simples aceito com os olhos na água, Y de 97,2 para aproximadamente 103,72 na amostra após o lançamento. A [receita manual](TESTES-E-REGRESSOES.md#água-sem-nado) reproduz a sequência. |

Os diretórios de fixture são locais. Para encontrar logs em outra máquina, rode os mesmos comandos do [protocolo](TESTES-E-REGRESSOES.md#executar) e use as pastas impressas no fim. Versões carregadas pelo cliente estão em [Animação](ANIMACAO-E-ASSETS.md#mods-opcionais-e-fontes-externas).

As fontes locais mantiveram os mesmos hashes entre leitura e verificação. Prefixos SHA-256: `santoryu_cespada.bbmodel` `3e8b105c`, `santoryu.bbmodel` `13c812bb`, `rift_dragon.bbmodel` `d81e6f40` e `rift_dragon.geo.json` `8a0e1031`. Na rodada inicial, o diff após o commit de referência continha apenas Markdown, além do log de crash anteriormente não rastreado.

## Diferenças entre história, implementação e aprovação

| Assunto | Pedido mais recente ou contexto | Runtime de referência | Evidência e ação para o próximo estilo |
| --- | --- | --- | --- |
| Clipes | Textos de 47 clipes, depois QA de 48. Pedido de atualizar as animações reais. | 52 clipes com 156 entradas. `fp_skill3` tinha ajustes de item diferentes entre autoria e asset distribuído. | O export temporário apontou o diff. A rodada de correção reconciliou as faixas e passou a verificar o conteúdo dos keyframes. |
| Simples e defesa | Simples começou sem habilidades, teve três cargas e recebeu leap e cinco cargas. O leap do simples ficou cinco blocos abaixo do comum. | `StyleMode.allowsSkill(4)`, `SIMPLE_CHARGES=5`, 15/20/25 em `LeapTrajectory.aim`. Cobrança compartilhada entre defesa e movimento. | Consumables/Defense medem o recurso. A documentação antiga permanece histórica. |
| V e regen | Despertar com duração, 65 acertos e taxa revista de 2× para 1,5×. | `AWAKENING_REQUIRED_HITS=65`, seis mil ticks ativos e regen três por segundo, saindo com fumaça. | Continuity com aprovação e HUD capturada. Sessão com reconexão física permanece pendente. |
| Guardas de mundo | Proposta de quebrar ao segurar ataque substituída por bloqueio. Q passou a consumir comida/poção. | `CombatRestrictions` bloqueia mineração e `SantoryuSkills.cuttingBlock` autoriza só a fratura agendada. `CombatConsumables` disputa Q sem jogar o item no chão. | Visual e Consumables cobrem rotas do input. Proteções externas precisam de teste próprio. |
| Corte, eco e arte | Camadas sem progresso de mineração, superfície coerente, sem chão ao mirar mob. Cor preta final. | Máscara alfa compartilhada por `MoonSlashSurface` e fratura. Dano e sombras continuam separados. | Antes do commit de referência, execuções da árvore de trabalho tiveram aprovação (`…6d95317397b0417b926b8b7256b47f06`) e falha na asserção de 1,2 s do stun (`…1127b245015a4f789b3ab1f33cfb4154`). Na primeira execução auditada, a falha foi logo após o impacto. Consulte a matriz para reproduzir o cenário. |
| Viagem do slash | Onda das três armas deve continuar até bloco. | `advanceWave` também encerra ao sair de área carregada ou borda. `WAVE_IMPACT` termina com o último segmento e fade. | Fixture de onda e parede, inspeção das três lâminas. Testar observador longe de caster e chunks de borda. |
| Água e Visão | Sem nado, mergulho preservado, leap em terreno variado, alvos submersos e alcance ocluso 5 abaixo do claro. | Nadando desabilitado, física aquática fora do leap, voo do leap independe de fluido. 30 livre/25 ocluso. Mantém Y na entrada. | WaterSight e verificação suplementar do lançamento submerso aprovados. Interações com corrente e transições sob rede exigem exercício próprio. |
| Identidade visual | Proposta inicial de itens vanilla e 16 px universal substituída. Pedidos finais preservaram HUD, espadas, cores próprias e escala adequada. | Ícones remodelados, mono menta no corte FP da skill 3, olho branco menor, título no alto. Ver [mapa da arte](../SANTORYU_ART.md). | Leitura dos PNGs e render em jogo. Aperfeiçoamento do recorte alpha e escala de GUI em várias resoluções continuam cenários de QA. |
| Compatibilidade | Correções de primeira pessoa, olho fechado e salto que outros jogadores observam. | Render FP próprio, integração opcional com Punchy/Punchy Moves via mixins, snapshot de perna `AirJump`. | Simulação de `RemotePlayer` e capturas locais. Sessão em dois clientes reais reservada ao usuário. |

## Correções após a auditoria

- A proteção pós-pouso permanece por 10 ticks. A liberação antecipada exige um novo movimento aéreo que eleve o jogador pelo menos 0,125 bloco acima do pouso. `use` rejeita um plano ausente antes de consumir recursos.
- As entidades do cliente e servidor usam mapas de stun independentes por identidade. A fixture mede o tempo desde o dano real no servidor. Quando muda o nível, o cliente limpa efeitos, snapshots de skills, alvos da Visão e pousos pendentes.
- Ao trocar de dimensão, o modo já ativo é republicado com a posição do destino. A mudança cancela uma cinemática em curso e descarta ações e efeitos ligados ao nível anterior.
- `fp_skill3` e sua faixa superior foram sincronizados com o Blockbench. O export temporário em `verify-assets.js` permite detectar uma divergência em qualquer canal das 156 faixas.
- `VisualCheck` passou em `fightingarts-client-check-b682fa18c0cb4a619fa2b9d928a52679`. Inclui leitura transitória de chão no segundo tick após pousar, 30 ticks de stun medidos a partir do dano, retomada do arco e do pavio do creeper e captura do giro em `vendaval-spin-fp.png`.
- `CombatContinuityCheck` passou em `fightingarts-client-check-c6c9376c346c4052a6c1f760f808fdc7`. A ida ao Nether manteve o modo comum ativo. A volta durante `DRAWING` encerrou a entrada, preservou as coordenadas de destino e liberou os controles. O cliente descartou os snapshots antigos e recebeu o novo estado.
- O servidor dedicado iniciou e encerrou com `FA-DEDICATED PASS` em `fightingarts-server-check-d905e69103284396833be5fff9cd8b7e`.
- O verificador aceitou as 156 faixas empacotadas e rejeitou um keyframe alterado de `fp_skill3` em uma cópia temporária do modelo com a mesma duração. Foram conferidos 125 links locais nas oito páginas do guia.

| Outras suítes integradas | Diretório com `FA-REVIEW PASS` em `%TEMP%` |
| --- | --- |
| `AwakenedSkillsCheck` | `fightingarts-client-check-adf46f75dd5a476aa623e5442c5c8644` |
| `ConsumablesCheck` | `fightingarts-client-check-fafab175f40b43bf84393ad42f02b130` |
| `DefenseCheck` | `fightingarts-client-check-2fc81c14caa3437eb9251ab3b5ba664c` |
| `AwakeningCheck` | `fightingarts-client-check-d16fd0205380476c89088fe4fef9835b` |
| `WaterSightCheck` | `fightingarts-client-check-d967e34b414145c181f2bf3d9b3d5ffa` |

## Revisão do Akker

A revisão de 28/11/2026 recuperou 36 registros de mensagens do usuário nos seis turnos da conversa, incluindo os turnos interrompidos e as mensagens enviadas durante o trabalho. A ficha inicial do objetivo foi lida como referência. Nas correções, prevaleceu o último pedido confirmado para cada assunto. [Read Codex goal objective](thread://01a21f3c-3d81-7760-a19a-9f8eb69fb504?hostId=local)

| Assunto solicitado | Onde foi aplicado ou registrado |
| --- | --- |
| Tempos originais do Blockbench, cinemática comum com título e efeito ao fim, período após o clipe, eixo do braço, pegada FP/F5 e troca da enxada durante entrada | `EnxadaAnimationTiming`, `EnxadaAnimation`, `EnxadaCinematic` e o [pipeline das poses](ANIMACAO-E-ASSETS.md#do-quadro-chave-à-pose). |
| Camadas de combo e skill, segundo combo, transições suaves, continuidade das pernas, pouso e gesto eventual | `EnxadaAnimation` e os helpers de `AnimationRenderer`. A máscara de canais, a escolha de prioridades e os casos de teste ficam em [Animação e equipamento](PREVENCAO-DE-ERROS.md#animação-e-equipamento). |
| Consumir com a esquerda, impedir postura de nado, simples com cargas e ação perto da hotbar, HUD lateral alinhada e texturas recortadas | `CombatConsumables`, `ConsumableClient`, `CombatSwimmingMixin`, `AttackHotbar`, `SkillHud.panelLayout` e `HudTile`, trocados depois por `CombatHud`. [Base compartilhada](BASE-COMPARTILHADA.md) |
| Céu escuro com luz do mundo escura, título e emblema despertados, zoom tardio sustentado e descida sincronizada à cena | `AwakeningAtmosphere` é compartilhado. Cor, raio e relógio ficam em cada provedor. A direção e os marcos da Enxada ficam em `EnxadaAwakening` e `EnxadaCinematic`. [Cinemática, HUD e arte](PREVENCAO-DE-ERROS.md#cinemática-hud-e-arte) |
| Corte segue a mira, sangramento sem empurrão, bloqueio de ações no agarre, contato único, física de deslize e degraus | Regras reutilizáveis quando a ficha pedir o comportamento, com exemplos do Akker e oráculos em [Receitas de combate](COMBATE-E-MOVIMENTO.md#receitas-acrescentadas-pelo-akker). |
| Raízes com trajetória conectada, múltiplos alvos em níveis distintos, volume em torno da vítima, restauração do terreno, alvo persistente, névoa opaca, escaramuça na borda e invocações | A implementação mantém regras e arte próprias do Akker. Os mecanismos e erros reutilizáveis entram como casos condicionais em [Combate, movimento e alvos](PREVENCAO-DE-ERROS.md#combate-movimento-e-alvos). |

Comparação semântica em export temporário. As 150 faixas do Akker, o rig e a tabela de tempos correspondem ao `.bbmodel` salvo. O Santoryu tem 156 faixas e seis diferenças, correspondentes a `walk_left` e `walk_right` nas partições full, upper e legs. A fonte atual tem 0,83333 s e o JSON empacotado tem 1 s nesses clipes. A divergência precede a base de atmosfera e HUD. O verificador que compara a fonte do Santoryu reporta `duration fa_walk_right`.

Em 29/11/2026, a revisão da conversa acrescentou dois contratos aos guias. A [base de pouso](ANIMACAO-E-ASSETS.md#base-de-pouso-fall_ground) usa o limiar do Santoryu e preserva a pose normal da mão em primeira pessoa. A [passada durante as transições](ANIMACAO-E-ASSETS.md#passada-durante-as-transições) vale para a entrada do simples e para a saída dos três modos. A inspeção desta revisão encontrou uma camada explícita de pernas nas saídas do Akker. A cobertura dos quatro cenários em todos os estilos fica como verificação separada na matriz. [Conversa do Akker](thread://01a21f3c-3d81-7760-a19a-9f8eb69fb504?hostId=local)

### Verificação da base compartilhada

| Verificação | Resultado observado |
| --- | --- |
| Build e documentação | Build concluído. Validação de 193 links locais e âncoras em 15 Markdown, com zero erros. |
| Servidor dedicado | Inicialização e encerramento com `FA-DEDICATED PASS` em `fightingarts-server-check-316f1038c0a94508b29d5d57ea4b3ee4`. |
| Santoryu | `AwakeningCheck` passou em `fightingarts-client-check-66c79d4676d04c748e648e057a46a7eb`. A luz escurece no raio, conserva o valor original fora e se normaliza ao fim. A captura `awaken-06-front-clearing.png` mostra céu, fogo e terreno. |
| Akker | `EnxadaCheck` passou na repetição `fightingarts-client-check-66f683e217034e92b8be12a478411ff0`. Dentro e fora da área passaram nas asserções de luz. `enxada-despertar-raio.png` registra o terreno escurecido e o emblema. Na primeira rodada `fightingarts-client-check-19b88b0eef144f21bda82674dbf64b1c`, a luz passou e o teste avançou até uma falha no golpe de quatro impactos. A repetição no mesmo mundo-base passou sem alteração na habilidade. |

## Evolução da base e testes de rede

- `StyleId` e o snapshot distinguem Santoryu, Akker e Matéria. Seleção e roteamento ainda têm ramos por estilo. Ao adicionar outro kit, concentre a lógica correspondente nos pontos comuns. [Passos de integração](ARQUITETURA.md#como-introduzir-o-próximo-estilo)
- `MoonSlashSurface.Ink` usa o alfa da textura da Fenda na geometria. Se o próximo efeito exigir arte e máscara independentes, preserve a equivalência de UV e recorte entre servidor e cliente.
- O protocolo de dois clientes reais permanece reservado ao usuário. Inclui PvP, reconexão física e o ponto de vista de um observador sob latência. [Matriz de regressões](TESTES-E-REGRESSOES.md#matriz-de-reprodução)

## Revisão da bainha da Matéria

Em 30/11/2026, a pose `positions` de `laminamateria.bbmodel` foi lida do projeto aberto no Blockbench. Os centros, as pontas, os pomos e as normais das duas lâminas coincidiram com a transformação em coordenadas de modelo do Minecraft. A fixture `MatterCheck` completa retornou `FA-REVIEW PASS` e salvou 30 capturas numa única sessão em `F:\Fighting Arts Testes Codex\fightingarts-client-check-2fe94f13f1f64d0c8591011828b1e7ac`. As quatro imagens `materia-embainhada*.png` mostram a pose de frente, de perfil, de cima e em três quartos.

### Animações e efeitos da Matéria

A exportação temporária gerou 53 clipes e 159 faixas. A animação, o rig e a tabela de duração coincidiram byte a byte com os assets empacotados. O build e a rodada completa de `MatterCheck` passaram, com 45 capturas em `F:\Fighting Arts Testes Codex\fightingarts-client-check-b174a9827d10439e90b93df6dd41b6c2`. A rodada verificou a duração dos dois despertares, os efeitos da retomada no Comum e no upgrade, o início do bando branco no fim do clipe do Despertar Matéria e o alcance a um único alvo do golpe básico despertado. A Regeneração VIII pertence à fixture.

A rodada de balanceamento retornou `FA-REVIEW PASS` com 48 capturas em `F:\Fighting Arts Testes Codex\fightingarts-client-check-bf365b6b578148658ec972c15f0ca447`. A fixture confirmou a corrente presa no lado esquerdo em primeira pessoa, o impulso ao soltar o gancho, o sentido do giro, o corte diagonal e a gravidade com impulso durante o stun. Verificou também o dano dos dois círculos de despertar, o medidor zerado na entrada da Matéria, as ramificações da reconstrução e a náusea no retorno do domínio. A sessão registrou vistas de perto dos olhos nas duas formas despertadas e no Anjo.

## Paridade entre os três estilos

Em 04/12/2026, a rodada integrada em cópia do mundo confirmou +2 de energia por golpe básico no Comum, indicador de dano igual à perda de vida de alvo com armadura, movimento vertical em água e bloqueio de montaria nos três kits. O logout simulado durante a cinemática devolveu a carga e a energia debitada e restaurou posição e modo Comum, inclusive durante a elevação do Akker e da Matéria. A repetição da tentativa de forçar nado passou no cliente e no servidor nas fases exercitadas, com as duas variantes despertadas da Matéria. [Matriz de paridade](TESTES-E-REGRESSOES.md#paridade-entre-estilos)

A última execução de SharedBaseCheck também confirmou o bloqueio dos clipes aéreos em primeira pessoa enquanto o jogador está submerso e a habilitação em terceira pessoa sem apoio. Na entrada comum, os três estilos zeraram X/Z e preservaram Y.

A rodada de guarda passou em Simples, Comum e Despertado após iniciar a fixture com o modo desligado. A primeira tentativa herdou a configuração de combate do mundo copiado e parou na preparação. A fixture limpa o kit anterior e espera o modo desligar antes de equipar o Santoryu.

O verificador de assets encontrou os clipes laterais do Santoryu com duração diferente na fonte local e no pacote versionado. A fonte tem 0,83333 s para `walk_right` e `walk_left` e o pacote tem 1 s. A revisão da base de gameplay não alterou os clipes.

## Preparação do próximo estilo · 07/12/2026

A revisão começou em `e4c4ae2` com alterações locais de feedback, defesa, dash, fila e mensagens de morte. Os resultados desta seção se referem ao checkout com essas alterações. O [Wrapper](../../gradle/wrapper/gradle-wrapper.properties), o build e os artefatos resolvidos confirmaram Minecraft 1.21.1, NeoForge 21.1.265 e Java 21. `tasks --all` mostrou :runClient, :runClient2, :runServer e :prepareClientRun. O :test veio sem fontes. As fixtures em Java rodam sobre Minecraft real por meio dos runners.

| Área | Decisão a partir do código atual |
| --- | --- |
| Registro, equipamento e controles | Reutilizar `StyleId`, `StyleWeapons`, `StyleService`, os gates e as rotas de rede. Kits com 3, 1 e 2 armas já exercitam políticas distintas. |
| Ataque e defesa | A elegibilidade de alvo aparecia em Santoryu, Akker, Matéria e na mira da Matéria. Ela passou a `CombatTargets`. Os volumes, feixes, oclusão específica, dano e janelas seguem as regras de cada kit. |
| Recursos, combos e movimento | `SantoryuSkills` ainda hospeda energia, cargas e stun comuns. Migrar seu estado agora mexeria em persistência, snapshots e consumidores em todos os kits. Dash, fila, defesa, consumíveis e física de entrada já têm pontos comuns exercitados pelas fixtures. |
| Animações, impacto e apresentação | Usar os manifests de clipes e relógios exportados, as camadas existentes de poses e os eventos compartilhados de dano e contato. Os dois despertares da Matéria, as poses do Akker, a Visão e as demais mecânicas exclusivas conservam seus provedores. |
| Persistência, rede e ciclo de vida | Preservar IDs, ordem de codec, attachments, NBT e handlers dos respectivos estados. Cancelamento e painel têm asserts locais. Sincronia sob latência e observador conectado dependem da sessão com dois clientes. |

Os contratos declarativos existentes são os clipes, rig, relógios e estágios de apresentação exportados. Nas habilidades, colisão, autoridade e efeitos atrasados variam por ação. A auditoria encontrou ganho concreto ao declarar a seleção de fixtures em [style-suites.json](../../tools/testing/style-suites.json).

### Linha de base

- `SharedBaseCheck` passou para os três kits antes da extração em `fightingarts-client-check-623edc721d104f9388f21ade6d0895c1`.
- `VisualCheck` parou na inclinação do tronco ao andar para a esquerda, em `fightingarts-client-check-2adcc3c7f47741f0aa0430700136d9b3`. A fixture lia a pose em cache do último render durante o tick.
- `EnxadaCheck` parou após enviar o segundo ataque, esperando o combo 2, em `fightingarts-client-check-1f8d45fb48174438b1fdad352d86e86f`. O primeiro ataque feito pelo cliente passou. A repetição do caso usa o primeiro tick de enfileiramento no relógio do servidor e exige o primeiro tick de recuperação, dentro da mesma janela.

Na rodada posterior, `VisualCheck` passou ao amostrar a pose do mesmo renderizador a cada tick do trecho lateral. A validação preservou o limiar de inclinação, as duas direções e os encaixes das três armas. `EnxadaCheck` passou com a sequência do segundo golpe cronometrada no servidor. `CombatContinuityCheck` passou com mudança real de dimensão e restauração do controle no cliente integrado. [Relatório da matriz](<F:/Fighting Arts Testes Codex/fightingarts-suite-c56a7814940c448aa622ca577074e96d/report.json>)

### Fontes dos assets

`node tools/verify-assets.js --packaged` passou com 52 clipes no Santoryu, 50 no Akker e 66 na Matéria. A comparação contra os arquivos locais foi mais específica. O Santoryu reproduziu as seis diferenças de duração registradas acima. No Akker oito faixas de `run2`, `fall_ground` e `fall_ground_walk_transition` divergiram em keyframes. Na Matéria as 198 faixas e o rig coincidiram. A tabela local exportada omitiu `skillslash` e `fp_skillslash`, que estão no pacote a 1,5 s. Os assets distribuídos foram preservados como referência de comportamento.

### MCTest e MCDev MCP

A [documentação do MCTest](https://mctest.coolerpromc.com/guide/getting-started) lista 1.21.1. O metadado e o JAR do artefato NeoForge 1.21.1 retornaram HTTP 404 no Maven do projeto. O código da [branch 1.21.1](https://github.com/CoolerProYT/MC-Test/tree/8f15a59bd236270778938bea3d918f48390f0f15) declara Java 21 e NeoForge 21.1.218 e compilou em pasta temporária com `-Pneoforge_version=21.1.265`. O [protocolo direto](https://mctest.coolerpromc.com/reference/protocol) permite sair, entrar de novo, consultar o jogador e capturar uma tela. A suíte local usa o acesso Java das fixtures para assertivas específicas sobre o relógio e os snapshots do mod.

Com o JAR local 1.21.1.1, `run-mctest-check.ps1` confirmou a versão do loader e a presença do Fighting Arts, abriu uma cópia de mundo, consultou o jogador, voltou ao título, reconectou, conferiu jogador e dimensão, salvou uma captura e encerrou o cliente. A dependência fica na pasta descartável da execução. [Relatório WebSocket](<F:/Fighting Arts Testes Codex/fightingarts-mctest-3bba8c2fe39b4c22b2b2ca6e1edb0276/report.json>)

[MCDev MCP](https://github.com/use-ai-for-mc/mcdev-mcp) oferece consulta de fontes e captura de sequência. O ModDevGradle já resolveu os fontes de Minecraft e NeoForge usados aqui. As fixtures capturam estados do render nos marcos de combate. O MCP fica como opção de investigação para casos que precisem de uma sequência contínua.

### Prova da skill e da fixture

Uma revisão independente partiu da skill e de uma ficha curta de técnica, antes de consultar `NextStyleCheck`. Ela encontrou o kit Akker, o caminho de entrada no Comum, o gate, o relógio do servidor, a validação de alvo e o runner. A comparação indicou duas assertivas que precisavam ficar explícitas. A fixture passou a conferir o modo Comum e a retirar a arma no segundo tick da preparação. O cenário usa quatro alvos em jogo, dos quais um é elegível. O código específico da técnica é uma preparação de seis ticks, custo de sete, recuperação de 14 ticks e filtro frontal. Equipamento, ativação, recurso, contato, dano, indicador e encerramento passam pelos sistemas existentes. O teste da técnica chama o caminho de servidor diretamente. As fixtures dos estilos exercitam os seus controles jogáveis.

O [relatório focal](<F:/Fighting Arts Testes Codex/fightingarts-suite-b4e4814effb14fc6a0fe79939bbb8e64/report.json>) registrou build, assets, JAR, dedicado, repetição da paridade, primeiro cenário do protótipo e as duas mutações. A introdução de dano duplicado disparou `FA-NEXT-STYLE FAIL double-hit`. A remoção da oclusão disparou `FA-NEXT-STYLE FAIL ignore-wall`. O validador da skill aceitou a estrutura e o frontmatter.

A [folha de referência](<F:/Fighting Arts Testes Codex/fightingarts-suite-b4e4814effb14fc6a0fe79939bbb8e64/revisao-visual-referencias.png>) reúne seis frames. Nesta revisão foram observados a entrada do Santoryu em F5 e o equipamento e HUD do Akker em FP. As referências históricas mostram asas e círculo da Matéria, o contraste entre pico e dissipação do contato pesado em FP e o dash em F5. O conjunto combina capturas de datas diferentes, sem afirmar a continuidade dos efeitos entre elas.

A [sequência atual do Vendaval](<F:/Fighting Arts Testes Codex/fightingarts-suite-c56a7814940c448aa622ca577074e96d/revisao-vendaval.png>) reúne preparação, fotograma de impacto e recuperação em FP e F5. Os dois impactos mostram a paleta verde e escura sobre a cena com o HUD legível. A cor do mundo retorna na recuperação. O rastro ainda é visível na amostra de recuperação em F5.

A [folha de marcos do VisualCheck](<F:/Fighting Arts Testes Codex/fightingarts-suite-c56a7814940c448aa622ca577074e96d/revisao-marcos-e-cancelamento.png>) mostra o preparo em FP, o cruzamento visível no impacto e o rastro mais tênue 22 ticks depois. A tomada de cancelamento mostra a hotbar vanilla e o item na mão. A fixture verifica no mesmo cenário que a habilidade terminou, a trava de movimento foi liberada e o modo de ataque se encerrou.

`CombatFeedbackCheck` passou com 13 capturas, oito leituras do framebuffer congelado e os cenários de paleta, repetição, dash e fila. O p95 medido na tomada de 854 × 480 foi 15,21 ms com o passe desligado e 15,92 ms com ele ligado. Essa medida descreve a tomada da fixture. `DeathMessageCheck` passou na mesma suíte. [Relatório da matriz](<F:/Fighting Arts Testes Codex/fightingarts-suite-c56a7814940c448aa622ca577074e96d/report.json>)

`MatterCheck` passou nessa matriz com os casos de kit, transições, dano, gancho, dois despertares, reconstrução, Domínio e HUD. O relatório contém o inventário bruto de 127 capturas da fixture para inspeção seletiva.

Na repetição, a fixture da técnica passou com remoção da arma durante o preparo, morte real do jogador durante dash ativo e observação após o tick previsto de impacto. `WaterSightCheck` passou após aguardar a saída do modo salvo antes de preparar o kit de teste. [Repetição da fixture e da água](<F:/Fighting Arts Testes Codex/fightingarts-suite-46d56651ab7e4dd5958c96e13a231202/report.json>)

`AwakenedSkillsCheck` passou após duas correções na fixture. As cores e o comportamento de clique mantido são verificados no relógio do cliente, após receber as projeções. A checagem da perna líder lê o playback próprio da Matéria em vez do cache do Akker e mantém a simulação do salto remoto para os três estilos. [Repetição das habilidades despertadas](<F:/Fighting Arts Testes Codex/fightingarts-suite-f7f8d06c65c544349cc950c045b3a54f/report.json>)

Em 08/12/2026, a reprodução de `ConsumablesCheck` encontrou Saturação com duração infinita no save original. O servidor passou de 8 a 20 pontos de fome no tick seguinte à preparação e escolheu a poção do slot 5, apesar da maçã no slot 2. A fixture agora limpa efeitos herdados apenas no jogador do mundo copiado, antes de definir a fome, e sincroniza o slot inicial pelo pacote vanilla. [Log da reprodução](<F:/Fighting Arts Testes Codex/fightingarts-suite-0e6a0dcb8d2f4e6c90e7d859d8cfde19/ConsumablesCheck/check-output.log>)

A repetição passou com Q nos três modos, cancelamento do primeiro uso, efeito da poção, salto com carga e upgrade no ar. O último resultado de cada um dos 14 casos integrados do manifesto é aprovado, considerando a matriz e as repetições dirigidas. As duas mutações têm rejeição confirmada. O dedicado passou na inicialização e no encerramento, com verificação do isolamento dos comandos. A sincronização entre dois clientes e uma medição de desempenho representativa continuam reservadas para a revisão em ambiente de jogo. [Repetição final de consumíveis](<F:/Fighting Arts Testes Codex/fightingarts-suite-9db264cd6d3c4cc8a876ce93fe7d4bde/report.json>)

Os comandos executados incluíram `gradlew.bat tasks --all`, `gradlew.bat :build :prepareClientRun --offline`, `node tools/verify-assets.js --packaged`, o comparador com os três modelos locais, `run-style-suite.ps1 -WorldPath $mundo -Full`, repetições com `-Fixture`, a prova com `-MutationProof` e `run-mctest-check.ps1 -WorldPath $mundo -MCTestJar $jar`. O build e as fixtures usaram as versões confirmadas no Wrapper e no loader.

### Arquivos do trabalho

| Área | Arquivos |
| --- | --- |
| Integração | `.gitignore`, `AGENTS.md`, `.agents/skills/combat-style-creation/SKILL.md` e os guias `README.md`, `NOVO-ESTILO.md`, `PROMPT-NOVO-ESTILO.md`, `BASE-COMPARTILHADA.md`, `ANIMACAO-E-ASSETS.md`, `MATERIA.md`, `TESTES-E-REGRESSOES.md` e `EVIDENCIAS.md` em `docs/estilos`. |
| Combate | `CombatTargets.java`, `CombatBuffer.java`, `StyleService.java`, `SantoryuSkills.java`, `EnxadaSkills.java`, `MatterSkills.java` e `MatterTargeting.java`. |
| Fixtures | `NextStyleCheck.java`, `FixtureCommands.java`, `VisualCheck.java`, `AwakenedSkillsCheck.java`, `EnxadaCheck.java`, `ConsumablesCheck.java` e `WaterSightCheck.java` em `tools/testing`. |
| Runners e validação | `tools/verify-assets.js` e, em `tools/testing`, `README.md`, `style-suites.json`, `run-style-suite.ps1`, `run-client-check.ps1`, `run-server-check.ps1`, `verify-production-jar.js`, `run-mctest-check.ps1`, `mctest-check.mjs` e `new-frame-sheet.ps1`. |
