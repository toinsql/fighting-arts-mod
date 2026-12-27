# Prompt para criar um estilo completo

Para um caminho mais simples, com um texto curto, use o [prompt do guia](guia/PROMPT.md). Este aqui serve para quem já tem um `.bbmodel` de animação ou uma ficha muito detalhada.

Copie o bloco inteiro e edite só a ficha. Preencha o que define seu estilo. Nos outros campos, deixe `base` para herdar o comportamento do Fighting Arts ou `não se aplica` quando aquela parte não existir. Mantenha a opção de arma que for usar e duplique o bloco de habilidade para cada skill.

```markdown
Implemente um novo estilo de luta jogável no Fighting Arts a partir da ficha abaixo. Integre o equipamento, os modos, os ataques, as habilidades e a apresentação numa única entrega.

Use $combat-style-creation em .agents/skills/combat-style-creation/SKILL.md para integrar e validar a ficha. Siga os contratos do repositório indicados pela skill. Onde eu escrever base, herde o comportamento do Fighting Arts.

Use o .bbmodel de animação anexado nesta mensagem, quando houver. Sem esse anexo, mantenha as animações vanilla e os marcos de gameplay no servidor. Decida detalhes reversíveis, rode a suíte e devolva os resultados da ficha. Eu faço a sessão real com dois clientes.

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
