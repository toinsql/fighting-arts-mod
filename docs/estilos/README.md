# Estilos de luta no Fighting Arts

O Fighting Arts inclui Santoryu, Akker (Enxada), Lâminas de Matéria, Kung-Fu, Arco da Mata Alta e Esgrima, além das [seis escolas de armas](SEIS-ESCOLAS.md). O ambiente é Minecraft Java 1.21.1, NeoForge 21.1.265 e Java 21, com motor de animação próprio. O manifesto declara Minecraft `[1.21.1,1.21.2)` e NeoForge mínimo 21.1.0. Confira [Gradle](../../gradle.properties), [toolchain e tarefas](../../build.gradle) e [metadados](../../src/main/resources/META-INF/neoforge.mods.toml).

| Objetivo | Caminho de leitura |
| --- | --- |
| Criar um estilo do zero, passo a passo | [Guia](guia/00-LEIA-PRIMEIRO.md) → [Texto para colar em outra IA](guia/PROMPT.md) |
| Começar um estilo completo em uma conversa | [Prompt preenchível](PROMPT-NOVO-ESTILO.md) → [Novo estilo](NOVO-ESTILO.md) → [Base compartilhada](BASE-COMPARTILHADA.md) |
| Integrar um estilo ao código | [Arquitetura](ARQUITETURA.md) → [Base compartilhada](BASE-COMPARTILHADA.md) → [Testes](TESTES-E-REGRESSOES.md) |
| Jogar as 22 escolas do Atlas | [Guia jogável](ATLAS-JOGAVEL.md) · [Instância](avaliacao/Atlas.mrpack) · [Treino por lote](avaliacao/Treino-Atlas.zip) |
| Jogar com a enxada | [Enxada](ENXADA.md) |
| Jogar com as lâminas em dupla | [Lâminas de Matéria](MATERIA.md) |
| Jogar desarmado e alternar Chute e Soco | [Kung-Fu](KUNG-FU.md) |
| Jogar com arco e aljava | [Arco da Mata Alta](HIGHWOOD.md) |
| Jogar com uma espada longa e leve e sua bainha | [Esgrima](ESGRIMA.md) |
| Jogar com o estilo Pavio Curto | [Pavio Curto](VIELA.md) |
| Jogar com o estilo Escrita do Vazio | [Escrita do Vazio](NEVE.md) |
| Jogar com o estilo Órbita Gêmea | [Órbita Gêmea](SEDA.md) |
| Jogar com o estilo Vitral do Meio-Dia | [Vitral do Meio-Dia](FAROL.md) |
| Jogar com o estilo Falha de Basalto | [Falha de Basalto](QUILHA.md) |
| Jogar com o estilo Arpão de Ressaca | [Arpão de Ressaca](SONDA.md) |
| Adicionar uma habilidade | [Receitas de combate](COMBATE-E-MOVIMENTO.md) → [Ficha do Santoryu](SANTORYU.md) → [Modelo e exemplos](NOVO-ESTILO.md#modelo-preenchível) |
| Exportar uma animação | [Animação e assets](ANIMACAO-E-ASSETS.md) → [Rig](../RIG.md) → [Testes visuais](TESTES-E-REGRESSOES.md) |
| Evitar erros recorrentes | [Prevenção de erros](PREVENCAO-DE-ERROS.md) → [Matriz de testes](TESTES-E-REGRESSOES.md#matriz-de-reprodução) |

Os resultados da rodada, divergências e pendências estão em [Evidências](EVIDENCIAS.md).

Para implementar a partir de uma ficha, use [combat-style-creation](../../.agents/skills/combat-style-creation/SKILL.md). Para executar a matriz local em um comando, consulte [Testes e regressões](TESTES-E-REGRESSOES.md#executar).

## Proveniência

O histórico do Santoryu parte de `336c46b` e usa `694f728e39cc1c36315d6f5392fd3a224b093f86` como referência da primeira auditoria. As páginas vigentes incorporam os ajustes posteriores e a integração do Akker no workspace. Os resultados históricos conservam a revisão correspondente. [Evidências](EVIDENCIAS.md)

A [conversa Planejar skills do primeiro estilo](thread://01a1da98-3283-7ad1-93ac-d47c19e06413?hostId=local) foi consultada via `read_thread` com host `local` até a primeira página cronológica. Foram recuperados os itens antigos de 61 turnos concluídos em sete páginas. As páginas abaixo indicam quando um pedido foi substituído, quando o código diverge da intenção e quando a evidência vem de uma execução anterior.

A [conversa Read Codex goal objective](thread://01a21f3c-3d81-7760-a19a-9f8eb69fb504?hostId=local) contém a implementação da Enxada. A revisão leu os pedidos dos seis turnos, incluindo turnos interrompidos e mensagens enviadas durante a implementação, e comparou-os com o código, o objetivo inicial e a ficha do Akker.

O [README](../../README.md) e o [contexto](../../CONTEXT.md) encaminham para este índice. [PROGRESS](../../PROGRESS.md) e [QA Santoryu](../QA_SANTORYU.md) registram etapas anteriores. O arquivo local ignorado `C:\Projetos\Fighting Arts\CONTEXTO-PARA-OUTRA-IA.md` também foi examinado como histórico de autoria. Em outro computador, procure a cópia local do projeto e o arquivo pelo nome. As referências externas de animação têm seus caminhos e identificação em [Animação e assets](ANIMACAO-E-ASSETS.md).
