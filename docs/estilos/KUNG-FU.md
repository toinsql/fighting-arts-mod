# Kung-Fu · Três Dragões

O estilo usa o pergaminho `fightingarts:kungfu_scroll` na aba Combate do Criativo ou por `/give @s fightingarts:kungfu_scroll`. Equipe-o sozinho no primeiro encaixe de estilo. Esvazie as mãos. F abre o Simples, X entra no Comum ou evolui o Simples e V desperta com os 65 acertos da base. F ou X encerram a forma correspondente. R alterna Chute e Soco nas três formas quando o personagem está livre. A tecla é a mesma da seleção de variante da Matéria e pode ser remapeada.

Chute abre o estilo na primeira vez. O servidor guarda a última postura e as recargas por técnica. Mudar de postura preserva a recarga do pulo e permite usar a outra técnica do mesmo número. O HUD mostra no canto inferior direito a postura, a energia e a barra de despertar ou tempo restante. No Simples a guarda e o pulo dividem as cinco cargas.

## Até o primeiro golpe

Use clique esquerdo para alternar dois ataques. A recuperação dura 7 ticks (0,35 s, o primeiro tick após 0,33 s), com a fila de 3 ticks da base. O acerto sai no terceiro tick (pose de 0,125 s) e procura o primeiro alvo na direção da mira. Quem está junto dele também leva: o chute abre para os lados e o soco pega só uma faixa estreita à frente ([valores](COMBATE-E-MOVIMENTO.md#combo-varredura-e-ataque-em-queda)). O segundo ataque é o finalizador. Agachado usa o chute baixo. Na descida ou durante o pulo acrobata, o clique usa o chute em queda uma vez por voo, com alcance de 5 blocos e descida amortecida durante a recuperação. O básico causa 5 de dano ou 8 no Despertado. Cada básico confirmado recupera 2 de energia. Os multiplicadores das técnicas usam sempre 5 como referência.

A guarda, o parry, a esquiva direcional e o consumível em Q usam a base. Soltar um canal não exige nova autorização de ataque. Controle perdido, invalidação do kit, morte e troca de dimensão limpam as ações. As técnicas mantidas e o afogamento não devolvem energia por contato. O ganho por acerto de técnica pontual é o da base.

## Controles e valores

As colunas de tempo usam segundos. Os danos são nominais, antes de armadura e absorção.

| Tecla | Postura | Técnica | Energia | Recarga | Resultado |
| --- | --- | --- | ---: | ---: | --- |
| 1 | Ambas | Barragem | 15/s | 10 | Segure por até 10 s. Um impacto de 6 a cada 4 ticks. O atacante e os alvos atingidos ficam suspensos. Despertado usa água, lentidão e 10,5 por impacto. |
| 2 | Chute | Chave da maré | 65 | 12 | Salto de captura, giro de 1 s, queda por 10 e imobilização por 1,5 s. Despertado prende por 2 s e aperta por mais 10 antes de soltar. |
| 2 | Soco | Palma de ferro | 55 | 15 | Impacto de 10, lentidão, arrasto de 8 blocos em 10 ticks e mais 10 se bater na parede. Despertado aplica 15 por impacto e percorre 15 blocos em 7 ticks. |
| 4 | Ambas | Salto acrobático | 15 ou 1 carga | 5 | Aperte para lançar sem prévia. O impulso inicial usa a gravidade e o arrasto do salto compartilhado. Até 7 blocos por padrão e 2, 3 ou 4 s de voo. W avança. Shift solta a suspensão. Recarga no lançamento. |
| 3 | Chute | Calcanhar da maré | 50 | 10 | 10 e stun de 3 s no tick 4, o mais próximo de 0,21 s. |
| 3 | Soco | Onda azul | 35 | 6 | Projétil que explode ao primeiro obstáculo ou alvo e causa 12,5 no contato. |
| 5 | Chute | Afogamento | 75 | 15 | Alvos visíveis num raio de 15 recebem névoa aquática e 2 de dano de afogamento imediato e por segundo durante 20 s. Reaplicar renova o tempo. |
| 5 | Soco | Poça do dragão | 75 | 15 | Mire o terreno. Raio de 3,5 blocos por 7,5 s. Lentidão forte e um dragão a cada 1,5 s por 12,5 no alvo mais central. |
| 6 | Chute | Três dragões | 175 | 30 | Aperte para lançar até 24 blocos. O contorno só aparece enquanto a tecla estiver pressionada. Aperto de 12,5, lançamento de até 10 blocos e três impactos de 10. Sem alvo não há gasto. |
| 6 | Soco | Chuva de punhos | 5/gota | 20 | Mantenha para disparar uma gota de 3 a cada 2 ticks até soltar ou acabar a energia. |

O Simples libera 4. O Comum libera 1, 2 e 4. O Despertado libera as seis. A barragem usa o débito cumulativo de 15 pontos a cada 20 ticks. A primeira fração sai ao ativar. Durante a canalização a regeneração fica suspensa e a recarga começa ao soltar. A barragem usa um único volume à frente por batida, independente da variação das poses. Os impactos de assinatura são o arremesso, a palma, o calcanhar e o aperto dos três dragões. O contato confirmado usa o fotograma azul-marinho e ciano. Os eventos ambientais e periódicos mantêm sua identidade de dano.

## Autoria e apresentação

O arquivo fornecido `chunli.bbmodel` contém 51 clipes. Para conferir a distribuição, execute `node tools/verify-assets.js "caminho/chunli.bbmodel" kungfu`. O perfil `kungfu` do exportador gera as poses full, upper e legs e as tabelas de rig e tempo. O quadro zero de `skill4` fornece a pose do mortal. A rotação ocorre sobre o centro do corpo durante a subida. O agarrão gira no plano vertical. A câmera mantém o rumo e acompanha o giro em torno do eixo transversal com inclinação oposta à rotação do modelo. Ao passar por baixo do alvo, o pivô se afasta para o lado até 0,86 bloco, limitado pelas colisões. Durante os 20 ticks de contato, o servidor usa a altura dos olhos da vítima e a posição das canelas do clipe para prender o atacante. A rotação dos dois modelos usa a mesma cabeça interpolada como pivô. Um bloqueio de terreno que impeça o encaixe em mais de 0,6 bloco interrompe a técnica. A câmera anterior volta ao soltar o alvo.

A pose em primeira pessoa parte do `fp_idle` do Kung-Fu. Para cada braço, amostre a locomoção e o `fp_idle` do Santoryu no mesmo instante. Some apenas a diferença à guarda do Kung-Fu. Aplique a caminhada, corrida, salto, queda e queda longa com limites de 10 graus e 1,6 unidade por eixo para evitar que o movimento de espada atravesse a visão. O modelo inclui só `fp_hitcombo1` para os socos em primeira pessoa. Os dois golpes usam o braço esquerdo, com a direita na guarda. O chute tem uma perna renderizada em primeira pessoa.

Os ícones da HUD vieram do Flow. Os anéis de água e as ondas das pontas saem de `tools/art/hud_art.py`. O modo Comum tem três discos e o Despertado tem seis. A folha `kungfu_seals.png` tem 16 sprites em quatro colunas de 32 pixels. Chute e soco usam o pé e o punho da quarta linha. Os ideogramas estão nas imagens das técnicas. A gota identifica energia e cargas. O selo 武 e a onda circular identificam as duas apresentações. A montagem preserva os pixels com amostragem pelo vizinho mais próximo.

Cada dragão tem uma espinha de 32 segmentos e dez faces por seção, com crista, ventre, mandíbula, presas, chifres ramificados e bigodes. A cabeça acompanha a tangente da trajetória e não depende da direção do observador. A granulação vem do atlas de blocos ativo. A calcita acompanha a água e as escamas, e a lã branca dá variação aos volumes de fumaça. A camada emissiva do Kung-Fu testa e grava a profundidade antes das nuvens. Confira a subida em `clouds` contra o céu e a aproximação em `encircle`. A fumaça se espalha em dois rastros nos pés e sobe em volumes sobrepostos no choque com a parede. O arrasto dura 10 ticks por emissão e a nuvem de colisão dura 20 ticks. Confira `skid`, `wall`, `dust` e `plume` em sequência.

| Rota | Clipe | Relógio |
| --- | --- | --- |
| F | enter_mode_simple | 32 ticks, passada livre |
| X | enter_mode_common | Chutes a 0,17, 0,38 e 0,58 s. Centralização a 2,38 s, título a 2,75 s, controle no tick 85. |
| F → X | enter_mode_common2 | Clipe de 1,25 s mais 1,5 s de pausa, controle no tick 55. |
| V | enter_mode_full | Cabeça até 0,29 s, elevação de até 6 blocos, correntes e troca de título a 1,63 s. Descida de 2,25 a 2,38 s, onda no tick 48, órbita a 2,8 s e controle no tick 106. |
| Saída | exit_mode_simple ou exit_mode | 20 ticks |

O papel e o mapa vanilla guiaram os planos do pergaminho. Coração do mar, cristais de prismarinho e os ícones de conduto e golfinho guiaram a rampa azul e as silhuetas. A referência de movimento do MQDK orientou a separação entre antecipação, contato e retorno. Os efeitos usam malhas de água com seis faces por seção, contorno claro e ventre azul. O mundo mantém luz diurna e recebe clareamento local à noite no despertar. Os sons combinam variações de golpes, vento, água, pedra e a confirmação de impacto da base.

## Verificação

Use `tools/testing/run-client-check.ps1 -WorldPath 'run/saves/New World' -Fixture KungFuCheck` com o mundo fechado. `KungFuCheck` roda apenas na cópia, com equipamento salvo, entradas, ataques, custos, recargas, efeitos atrasados e capturas de controle e de assinatura. `SharedBaseCheck` inclui o quarto kit. `DeathMessageCheck` cobre as 12 identidades de morte em conjunto com os idiomas do mod.

Na sessão com dois clientes, confira a guarda e o parry durante a primeira batida da barragem, a vítima do agarrão em um desnível, a névoa do afogamento, a chegada tardia de um observador durante os dragões e a limpeza ao trocar de dimensão. Repita com PvP desligado e jogadores na mesma equipe.

### Revisão específica do Kung-Fu

Na revisão de controles, animações e apresentação, a prova de jogo é `KungFuCheck`. O teste verifica o básico enfileirado no tick 7, a barragem com 8 pontos debitados em 10 ticks e 150 pontos em 200 ticks, avanço em relação ao ápice durante W, órbita do agarrão, restauração da perspectiva e remoção do contorno ao soltar a tecla. A perna em primeira pessoa, o mortal e a expansão da fumaça têm capturas próprias. Compare as imagens em ordem de tick.

Compare `fp-idle`, `fp-walk`, `fp-jump` e `fp-fall` lado a lado com `fp-punch1` e `fp-punch2`. A mão de apoio deve acompanhar apenas a locomoção. Confira os discos na escala da partida e em `native-scale`. Compare `flight` com `dragons` para verificar a mudança do lançamento para a volta ao redor do alvo. Essas verificações visuais são manuais. A fixture não mede a latência entre dois clientes.

### Histórico da integração inicial

Em 14/12/2026, a suíte padrão executou em cópias de `run/saves/New World`. Para repetir uma prova individual, acrescente `-SkipDedicated -Fixture KungFuCheck` ou `-SkipDedicated -Fixture AwakenedSkillsCheck` ao comando acima. Os relatórios ficam em `build/fightingarts-suite-*/report.json` quando se usa `-OutputRoot build`.

| Prova | Resultado observado |
| --- | --- |
| Fonte e pacote | A reexportação do anexo bateu com os 51 clipes, o rig e as durações empacotadas. O build e o isolamento do JAR passaram. O dedicado iniciou e encerrou sem o comando de desenvolvimento. |
| Equipamento e controles | O servidor leu o pergaminho restaurado do NBT, recusou o segundo item e aceitou as duas rotas para o Comum. A troca por R e o clique final usaram as teclas do cliente. As demais técnicas foram acionadas na entrada do servidor. |
| Contato e defesa | Básicos de 5 e 8, fila de combo, ataques baixo e aéreo, bloqueio e parry de 35, golpe de assinatura no vazio sem fotograma e dois acertos do calcanhar com os desenhos dos fotogramas. O servidor recusou a repetição antecipada sem novo débito. |
| Chute | Dois contatos da barragem causaram 12 ou 21. O arremesso comum causou 10 e o despertado totalizou 20. O afogamento atingiu 4 no segundo pulso. Os três dragões elevaram o alvo e totalizaram 42,5. |
| Soco | Deslocamentos de 8 e 15 blocos, dano total de 30 na parede no Despertado, onda de 12,5, primeiro pulso da poça de 12,5 com lentidão e cobrança por gota até soltar. A barragem terminou sozinha aos 200 ticks. |
| Base e regressão | A linha de base teve falhas no dedicado, dash aéreo, entrada visual e terreno do corte. O registro do comando ficou restrito ao cliente de desenvolvimento. Os ensaios passaram a isolar o kit herdado, o início da queda e o terreno de projeção. A repetição do teste do observador incluiu a alternância das pernas do quarto estilo. |

A simulação de logout verifica a restituição de recursos durante a entrada. As capturas representam uma escala de interface e a iluminação de dia. O teste mede os dois primeiros pulsos do afogamento e o primeiro dragão da poça. Duração integral, clareamento noturno em diferentes distâncias e fluidez sob latência ainda pedem observação em jogo.

## Mestre

Mestre Tao ensina este estilo (`difficulty` 0.5). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `KungFuArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| O Pergaminho em Branco | o estado Simples |  |
| A Gota e a Pedra | a defesa |  |
| Contra a Correnteza | skill 4 | discípulo |
| A Garça Não Pousa | o estado Comum |  |
| A Outra Margem | os punhos |  |
| Chuva no Telhado | skill 1 | ondas |
| A Represa | skill 2 | discípulo |
| Redemoinho | skill 3 |  |
| O Espelho do Lago | o despertar | batalha |
| Onde a Luz Não Chega | skill 5 |  |
| Os Três Dragões | skill 6 | batalha |
| A Nascente | o título de mestre |  |
