# Fighting Arts

Mod de estilos de luta para Minecraft Java 1.21.1, NeoForge 21.1.265 e Java 21. Os estilos jogáveis são Três Espadas (Santoryu), Akker e Lâminas de Matéria. [Santoryu](docs/estilos/SANTORYU.md) · [Akker](docs/estilos/ENXADA.md) · [Lâminas de Matéria](docs/estilos/MATERIA.md)

## Compilar e executar

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

O mod fica em `build/libs/`. Para equipar o Santoryu, coloque três espadas no painel de armas acima da mão secundária e deixe a offhand vazia. F em um slot vazio da hotbar entra no simples, X entra no comum ou faz upgrade, e V desperta do comum no chão quando houver carga completa. A [ficha do Santoryu](docs/estilos/SANTORYU.md) detalha modos, controles, condições, habilidades e recursos.

## Controles de combate

Com um estilo ativo, **Alt esquerdo** faz um dash na direção de WASD ou da mira horizontal. O dash funciona no chão e uma vez por salto ou queda, com recarga compartilhada. A tecla pode ser remapeada nos controles do Minecraft. Golpes de assinatura como o Vendaval e o raio manual do Anjo param a cena e passam uma série de desenhos em preto e branco. O combate continua no servidor. Em **Mods → Fighting Arts → Config**, ajuste o perfil, a câmera, os fotogramas e o pós-processamento de combate. A opção **Fotogramas de impacto sem piscar** troca as piscadas por um desenho parado.

## Desenvolver um novo estilo

O jeito mais fácil é o [guia passo a passo](docs/estilos/guia/00-LEIA-PRIMEIRO.md), que cria um estilo jogável com um comando. O [texto para colar em outra IA](docs/estilos/guia/PROMPT.md) já aponta para ele.

Para começar em uma conversa, copie o [prompt preenchível](docs/estilos/PROMPT-NOVO-ESTILO.md). O [índice técnico](docs/estilos/README.md) aponta para o [guia de integração](docs/estilos/NOVO-ESTILO.md), a [base compartilhada](docs/estilos/BASE-COMPARTILHADA.md) e a [prevenção de erros](docs/estilos/PREVENCAO-DE-ERROS.md).
