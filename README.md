# Fighting Arts

Mod de estilos de luta para Minecraft Java 1.21.1, NeoForge 21.1.265 e Java 21. Os seis estilos têm pergaminhos e maestria própria. [Santoryu](docs/estilos/SANTORYU.md) · [Akker](docs/estilos/ENXADA.md) · [Lâminas de Matéria](docs/estilos/MATERIA.md)

## Primeiros passos no survival

Equipe um kit completo e abra o **Livro de Maestria** com **M** para ver o treino daquele estilo. Para obter o pergaminho, leve um livro na mão principal e o ingrediente da tabela de trocas na outra até um bibliotecário adulto. Interaja com ele fora do combate e use o pergaminho recebido. Equipe o kit do estilo e pressione **X** para treinar com a primeira técnica. O modo simples usa a técnica 4, liberada no quarto nível. Depois, conclua a prova do despertar e desperte os quatro golpes em sequência para iniciar o treino da técnica 5.

Veja a [tabela de trocas, missões e integração com outros mods](docs/MAESTRIA.md).

## Compilar e executar

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

O mod fica em `build/libs/`. Para equipar o Santoryu, coloque três espadas no painel de armas acima da mão secundária e deixe a offhand vazia. F em um slot vazio da hotbar entra no simples, X entra no comum ou faz upgrade, e V desperta do comum no chão após a prova, com carga completa. A [ficha do Santoryu](docs/estilos/SANTORYU.md) detalha modos, controles, condições, habilidades e recursos.

## Equipamento e administração

Para trocar de estilo, retire as armas do conjunto anterior. O bloqueio de armas de outros estilos também vale fora do combate. Operadores de nível 2 ou superior podem usar `/fightingarts admin` para alternar o modo de teste pessoal, que libera essas armas e mantém energia e despertar cheios.

## Controles de combate

Com um estilo ativo, **Alt esquerdo** faz um dash na direção de WASD ou da mira horizontal. O dash funciona no chão e uma vez por salto ou queda, com recarga compartilhada. A tecla pode ser remapeada nos controles do Minecraft. Golpes de assinatura como o Vendaval e o raio manual do Anjo congelam a cena durante o fotograma bicolor. O combate continua no servidor. Em **Mods → Fighting Arts → Config**, ajuste o perfil, a câmera, os fotogramas e o pós-processamento de combate.

## Desenvolver um novo estilo

O jeito mais fácil é o [guia passo a passo](docs/estilos/guia/00-LEIA-PRIMEIRO.md), que cria um estilo jogável com um comando. O [texto para colar em outra IA](docs/estilos/guia/PROMPT.md) já aponta para ele.

Para começar em uma conversa, copie o [prompt preenchível](docs/estilos/PROMPT-NOVO-ESTILO.md). O [índice técnico](docs/estilos/README.md) aponta para o [guia de integração](docs/estilos/NOVO-ESTILO.md), a [base compartilhada](docs/estilos/BASE-COMPARTILHADA.md) e a [prevenção de erros](docs/estilos/PREVENCAO-DE-ERROS.md).
