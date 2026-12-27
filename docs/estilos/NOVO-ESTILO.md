# Começar um estilo novo

**Caminho recomendado:** o [guia passo a passo](guia/00-LEIA-PRIMEIRO.md), com gerador e modelos prontos. Esta página explica os pontos técnicos por trás dele.

Use a [skill de integração](../../.agents/skills/combat-style-creation/SKILL.md) com a ficha preenchida no [prompt](PROMPT-NOVO-ESTILO.md). Este guia mapeia os pontos técnicos e traz dois exemplos de implementação.

**Entrega obrigatória:** implemente e valide as [mensagens de morte do estilo](BASE-COMPARTILHADA.md#mensagens-de-morte-obrigatórias) para o ataque básico e cada habilidade que cause dano, incluindo seus efeitos atrasados e as traduções.

## Ordem de integração

1. Resolva o equipamento. Para arma criada, registre o item e seus assets, com obtenção conforme a ficha. Para arma existente, localize ID/tag, confirme o item no jogo e faça do equipamento a condição do estilo. Num estilo desarmado, torne o kit vazio válido e resolva os punhos sem assumir localizadores de espada. Preserve os slots salvos e estabeleça prioridade ao resolver dois kits que possam coincidir.
2. Adote as [regras comuns de jogo](BASE-COMPARTILHADA.md#regras-comuns-de-jogo) e execute a [matriz de paridade](TESTES-E-REGRESSOES.md#paridade-entre-estilos) com o novo kit. Integre ID, `StyleState`, codec e restos de fase em `StyleService`. Use os mesmos caminhos de entrada, guarda, consumíveis, cargas e cancelamento definidos pela ficha. Quando surgir outro kit, concentre a seleção, validação e resolução de armas na mesma rota. [Arquitetura](ARQUITETURA.md)
3. Escolha o caminho visual pelo anexo inicial. Com `.bbmodel`, use clipes desse estilo, valide tempo e pivôs e componha locomoção, golpes, gestos e guarda por canal. Reuse a [base de pouso do Santoryu](ANIMACAO-E-ASSETS.md#base-de-pouso-fall_ground). Sem o modelo de animação, mantenha o render vanilla e estabeleça os tempos de gameplay no servidor. Teste primeiro entrada, saída, pouso e um combo FP/F5 para detectar montagem incorreta antes das skills. [Animação](ANIMACAO-E-ASSETS.md)
4. Complete as habilidades da ficha. Valide custo e recarga, impacto, terreno, direção e seleção no servidor. Deixe a base de movimento trabalhar em paralelo com as poses que podem coexistir. Marque duração, fase ativa, cancelamento e retorno do controle. Use as [receitas de combate](COMBATE-E-MOVIMENTO.md).
5. Complete HUD e cenários. Reuse a âncora e a abertura da HUD, aplique o tema por peças, confira o recurso do simples e renderize o emblema do despertar. Use `AwakeningAtmosphere` quando houver escurecimento. Confira objeto, arma, combo e VFX em jogo com as verificações da [prevenção](PREVENCAO-DE-ERROS.md).
6. Execute a [suíte e a matriz](TESTES-E-REGRESSOES.md) para o novo kit e para Santoryu, Akker e Matéria quando alterar infraestrutura comum.

## Modelo preenchível

| Decisão | Preencha |
| --- | --- |
| Identidade | ID estável, nome/localização, dependências opcionais |
| Armas e encaixes | Item criado ou ID/tag existente, referência, quantidade e ordem, mão e encaixe FP/F5/bainha, pivô, troca e localizadores |
| Modos e fases | Entrada direta/upgrade, requisitos, duração, âncora ou física, saída/expiração, estado salvo |
| Controles | Tecla e prioridade vanilla, pressionar/segurar/soltar, câmera, guarda, consumo |
| Recursos | Capacidade, ganho, custo, momento do débito, recarga, persistência |
| Clipes | Fonte anexada no início ou animação vanilla, IDs full/upper/legs, marcos FP/TP, hierarquia, máscaras e blend |
| Hitboxes | Gatilho, pose ou direção de referência, forma, alcance, cadência, deduplicação |
| Permissões | PvP/equipes, LOS, borda/chunks, bloco protegido, fluido, seleção de alvo |
| Efeitos | Origem/ancoragem, textura e UV, som, quem recebe, duração e recuperação. Para despertar, cor, raio, escurecimento do terreno, emblema e relógio da cena |
| Sincronização | Pedido, snapshot, eventos, autoridade do relógio, previsão, observador tardio |
| Interrupções | Entrada inválida, arma removida, outro golpe, menu, soltar, stun, morte/logout/dimensão e limpeza |
| Aceitação | Resultado testável, mundo/equipamento, marcadores, frames FP/F5/observador, falhas conhecidas |

## Exemplo 1 · Investida com onda de corte

**Ficha preenchida.** Santoryu despertado, três espadas e mão secundária vazia, tecla 1, 25 de energia e recarga de 200 ticks. Preparo móvel de 15 ticks, ou zero após a janela aérea do leap. `attack_falling` → `hit_falling`, com equivalentes FP. Dash até 11 blocos, dano das três armas ×1,35×1,25 e recuperação de 25 ticks. Onda replica o dano do dash, com som/trilha independentes e sem repetir UUIDs já acertados.

1. Em ação equivalente a `SantoryuSkills.use`, valide modo, kit, atributos, recarga e custo. Registre início e identificador. Dê pose de preparo sem tornar a mira indisponível.
2. No impacto equivalente a `dash`, calcule direção horizontal, limite pela caixa e pelo terreno e publique trajeto real. Aplique dano no volume e preserve Y para sair de um leap. A marca de execução impede o segundo dash.
3. Crie `Wave` no ponto final elevado com o olhar completo. Guarde nível, dano congelado, velocidade (~1,33 bloco/tick) e alvos já atingidos. Em `advanceWave`, recorte cada passo, aplique hits autorizados e encerre na parede, borda, chunk indisponível ou troca de mundo. Defina se um lançamento sobrevive à recuperação.
4. Ligue `Effect` perto dos segmentos e `SkillEffects.renderWave`. Comece por uma faixa e acrescente os perfis das armas. No exemplo, as mãos cruzam os cortes e a boca deixa o traço plano mais alto. A textura do rastro segue o jogador. A onda avança e termina em fade no contato.
5. Em mundo copiado, use os comandos de debug de [Testes](TESTES-E-REGRESSOES.md). Ponha alvos no dash, depois dele e atrás de parede. Com diamante, ouro e ferro sem modificadores extras a soma é 17 e um alvo de 200 PV sem mitigação deve ficar com aproximadamente 171,31 PV após um acerto despertado. Confira custo bruto uma vez, ausência de hit duplicado, corte alto/baixo, borda/chunk e espectador perto da onda. `AwakenedSkillsCheck` exercita dano além do dash e parada na parede.

Troque o resolvedor de armas e o dano antes dos perfis visuais. Para uma lança, use um perfil e clipe de estocada, com largura compatível. Ajuste preparo e impacto independentemente da velocidade da onda. Para um golpe desarmado, escolha emissão no punho e alcance do avanço sem depender do localizador de espada.

## Exemplo 2 · Leap interrompível

**Ficha preenchida.** Salto da Garça Rubra, 4 mantido para prévia e soltura para pedir. Alcances 15/20/25, altura nominal 10/10/20, recarga de 60 ticks e gasto de uma carga ou 20 energia. Sem hitbox de dano. Câmera livre. O servidor conserva os limites de equipamento e combate, recalcula o arco e lança uma vez. O tempo de pouso vem da física.

1. Implemente estado local de mira e ação de release. Envie intenção. Chame `LeapTrajectory.aim` nos dois lados usando alcance, ápice, gravidade e caixa. Preserve busca de topo e arco reduzido sob teto.
2. Resolva o lance no servidor dentro dos gates. Registre `leapStart` e `leapLanded` e aplique `Plan.velocity` uma vez. Entregue pacote de início para o controlador e evite empurrão equivalente adicional. Em água, confira movimento real junto da prévia.
3. No render, selecione salto/queda e transição de pouso. O exemplo preserva rotações de descanso de torso e braços na pose da skill. Escolha parada ou caminhada pelo pouso real. Configure proteção de 10 ticks contra preparo de queda ou documente valor novo. Ao herdar o marcador, teste uma leitura transitória de chão e um novo pulo dentro da janela de proteção. [Testes e regressões](TESTES-E-REGRESSOES.md)
4. Permita ação compatível, preservando Y. No exemplo, `leapStrike` e `confirmHit` disparam o golpe em queda direto se houve dano. Clique vazio mantém combo normal. A Investida zera preparo após 10 ticks no ar, e o Dragão sai imediato com metade do dano e recarga de 75 s. Limpe marcadores ao sair do combate ou mudar de nível.
5. Mire no aberto, topo, céu, borda, água, escada e sob teto. Compare trajetória, posição final, clipe e câmera. Interrompa com 1 durante subida/descida e conte deslocamentos e Y. Teste clique com/sem alvo e Dragão, e observe retomada de caminhada e próximo salto.

Troque altura, alcance, custo, clipes, fumaça e som de pouso para o seu estilo. Uma evasão desarmada pode reutilizar solver e prévia e escolher outra política de dano de queda. Separe input, impulso e pose. O solver do exemplo está descrito no [guia de combate](COMBATE-E-MOVIMENTO.md#leap-balístico-e-suas-interrupções).
