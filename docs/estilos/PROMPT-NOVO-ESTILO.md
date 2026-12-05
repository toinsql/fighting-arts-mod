# Prompt para criar um estilo completo

Copie o bloco inteiro e edite só a ficha. Preencha o que define seu estilo. Nos outros campos, deixe `base` para herdar o comportamento do Fighting Arts ou `não se aplica` quando aquela parte não existir. Mantenha a opção de arma que for usar e duplique o bloco de habilidade para cada skill.

```markdown
Implemente um novo estilo de luta jogável no Fighting Arts a partir da ficha abaixo. Integre o equipamento, os modos, os ataques, as habilidades e a apresentação numa única entrega.

## Arquivos que você deve ler

Os caminhos abaixo partem da raiz do repositório. Leia cada arquivo da primeira lista antes de editar código. Depois consulte os arquivos da segunda lista na etapa indicada.

### Antes de implementar

- `AGENTS.md` — instruções do repositório para integrar, preservar e testar estilos.
- `docs/estilos/README.md` — índice técnico da base e mapa das referências.
- `docs/estilos/NOVO-ESTILO.md` — ordem de integração, ficha técnica e exemplos completos.
- `docs/estilos/BASE-COMPARTILHADA.md` — regras e código que o estilo herda.
- `docs/estilos/PREVENCAO-DE-ERROS.md` — regressões conhecidas e como evitá-las.
- `docs/estilos/ARQUITETURA.md` — registro do estilo, kit, inventário, fases, física e sincronização.
- `docs/estilos/COMBATE-E-MOVIMENTO.md` — combos, hitboxes, mira, terreno, movimento e interrupções.
- `docs/estilos/ANIMACAO-E-ASSETS.md` — composição de poses, primeira e terceira pessoa, rig, HUD e efeitos.
- `docs/estilos/TESTES-E-REGRESSOES.md` — matriz de validação e escolha de fixtures.
- `docs/estilos/EVIDENCIAS.md` — correções confirmadas em jogo, divergências conhecidas e testes pendentes.
- `.agents/skills/minecraft-modding/SKILL.md` — fluxo de trabalho para implementar o mod no loader do projeto.

### Referências para cada etapa

- `docs/estilos/SANTORYU.md` e `docs/estilos/ENXADA.md` — leia as duas fichas para comparar como kits, modos e skills diferentes usam a mesma base.
- `docs/RIG.md` — consulte ao usar clipes próprios, pivôs ou encaixes de arma.
- `docs/SANTORYU_ART.md` — consulte ao integrar HUD, texturas e efeitos novos, como referência da organização dos assets.
- `.agents/skills/minecraft-imagegen/SKILL.md` — leia antes de gerar a arte raster pedida na ficha.
- `docs/TESTING.md`, `tools/testing/README.md` e `.agents/skills/minecraft-testing/SKILL.md` — leia os três antes de testar. Eles cobrem o ambiente de validação, a execução das fixtures e o fluxo de testes no Minecraft.

## Regras de integração

- Aplique as [regras comuns de jogo](BASE-COMPARTILHADA.md#regras-comuns-de-jogo) desde a primeira versão jogável. Rode a [matriz de paridade](TESTES-E-REGRESSOES.md#paridade-entre-estilos) junto dos testes da ficha.


- Reutilize o código compartilhado. Dê ao novo estilo uma identidade própria e preserve os estilos e mundos salvos existentes.
- Trate os campos em branco ou marcados como `base` como herança da base, quando houver uma regra compartilhada. Para decisões pequenas e reversíveis sem padrão, prossiga e registre a escolha. Pergunte se uma lacuna mudar a mecânica central.

## Animações e assets

- Se a primeira mensagem vier com um `.bbmodel` de animação para este estilo, use os clipes dele. Para ações sem clipe correspondente, mantenha a animação vanilla.
- Se a primeira mensagem vier sem um `.bbmodel` de animação, use as animações vanilla do Minecraft em todo o estilo. Defina os marcos de preparação, impacto, recuperação e cancelamento no código. Um modelo estático de arma, imagem ou vídeo continua valendo como referência visual.
- Preserve as regras compartilhadas de composição das poses. As pernas continuam a passada na entrada do simples e na saída dos três modos enquanto houver movimento. Para clipes próprios, use a base de queda real de `fall_ground` documentada em `docs/estilos/ANIMACAO-E-ASSETS.md`, com as variantes de pouso em terceira pessoa e a mão e a arma livres em primeira pessoa.
- Use `minecraft-imagegen` para os ícones, texturas e outros assets raster novos que a ficha pedir. Integre a arte no tamanho em que será vista no jogo e divida as peças que precisam se adaptar ao layout.

## Implementação e testes

- Use `minecraft-modding` e `minecraft-testing`. Valide dano, custo, recarga, impacto e cancelamento no servidor. Sincronize o necessário para HUD, efeitos e poses.
- Faça o build e rode as fixtures pertinentes numa cópia do mundo. Teste o caminho normal do jogador desde equipar a arma até sair do modo ataque. Confira ataques, skills, recursos, colisões, transições, visuais e restauração de câmera/HUD em FP e F5 conforme aplicável.
- Corrija as falhas e rode de novo os testes relevantes. Quando mudar a base compartilhada, verifique também Santoryu e Akker. Eu faço o teste real com dois clientes conectados.
- Na entrega, liste as mecânicas e os valores finais, as decisões assumidas e o que foi verificado em jogo.

## Ficha do novo estilo

### 1. Identidade e proposta

- **Nome e inspiração** · [nome, tema e referências]
- **Como deve jogar** · [sensação, ritmo e papel no survival]

### 2. Arma e kit

- **Kit** · [quantidade e ordem dos slots, combinações válidas ou desarmado]
- **Encaixes** · [mãos, bainha e posição em cada modo, se forem diferentes da base]

#### Opção A — Criar uma arma

- **Nome e aparência** · [referência anexada e detalhes do modelo/textura]
- **Atributos e obtenção** · [dano, velocidade, durabilidade e receita, drop ou outra forma de obter]

#### Opção B — Usar uma arma existente

- **Item de referência** · [nome, ID ou tag, mod de origem e imagem/modelo se ajudar a identificar]
- Identifique o item pela referência e use seu registro no kit.

### 3. Modos, entradas e saídas

- **Simples** · [como entra e sai, o que fica disponível e como funcionam as cargas]
- **Comum** · [entrada direta, transição a partir do simples, saída e ações disponíveis]
- **Despertado** · [requisitos, duração, expiração e comportamento ao voltar ao comum]
- **Recursos** · [capacidade e ganho de energia, carga de despertar e exceções à base]

### 4. Ataques, defesa e movimento

- **Ataque normal e combo** · [ordem, arma ou mão ativa por golpe, alcance e número de alvos]
- **Ataque em queda** · [condições, impacto e interações com movimento ou skills]
- **Guarda, parry e consumíveis** · [base ou regras próprias]
- **Movimento e controles** · [ações que podem coexistir e restrições próprias de terreno, água ou estado aéreo]

### 5. Skills

Repita este bloco para cada habilidade. Se uma skill muda de forma entre os modos, descreva a versão inicial e o que muda na outra.

#### Skill [número] — [nome]

- **Modo, tecla e input** · [simples/comum/despertado, apertar/segurar/soltar/alternar]
- **O que acontece** · [preparação, execução, impacto e recuperação na ordem]
- **Mira, movimento e alvo** · [direção, alcance, área, entidades ou blocos, colisões e limite de acertos]
- **Dano e efeitos de gameplay** · [fórmula e armas usadas, impulso, stun, duração ou outros efeitos]
- **Custo e recarga** · [energia/cargas, quando cobra e quando começa a recarga]
- **Condições e interrupções** · [chão, ar, água, controle de câmera, ações que cancelam ou coexistem]
- **Apresentação** · [clipe do anexo se aplicável, ícone, efeitos, sons e referências]

### 6. Cinemáticas e transformação

- **Entrada comum e upgrade do simples** · [base ou clipes, câmera e efeitos específicos de cada rota]
- **Entrada despertada** · [linha do tempo com marcos de câmera, pose, efeito, som, impacto e retorno do controle]
- **Atmosfera** · [cores, raio, duração e intensidade. Quando a cena escurecer o céu, use a mesma atmosfera para escurecer o mundo]
- **Apresentação do estilo** · [momento, posição e transição dos nomes e emblemas comum e despertado]

### 7. HUD, arte e áudio

- **HUD** · [base ou alterações na hotbar, painel, medidores e indicadores específicos]
- **Identidade visual** · [paleta, símbolos, texturas, trilhas e referências]
- **Áudio** · [sons de arma, habilidades, transformação ou referências]

### 8. Cenários que quero ver testados

- **Casos críticos** · [opcional. Equipamento, condição e resultado esperado para os pontos mais fáceis de interpretar errado]
```
