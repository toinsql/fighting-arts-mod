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
| Consumir com a esquerda, impedir postura de nado, simples com cargas e ação perto da hotbar, HUD lateral alinhada e texturas recortadas | `CombatConsumables`, `ConsumableClient`, `CombatSwimmingMixin`, `AttackHotbar`, `SkillHud.panelLayout` e `HudTile`. [Base compartilhada](BASE-COMPARTILHADA.md) |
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
