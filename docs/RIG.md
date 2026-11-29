# Rig e encaixes do Santoryu

O [pipeline de animação](estilos/ANIMACAO-E-ASSETS.md) descreve fonte, exportador, comparação de keyframes e uso em jogo. O [rig distribuído](../src/main/resources/assets/fightingarts/styles/santoryu_rig.json) guarda 15 grupos, 348 cubos e a referência à textura RGBA 256×128 extraída do projeto `santoryu_cespada.bbmodel`.

| ID em `sword_attachments` | Osso animado | Ajuste de autoria |
| --- | --- | --- |
| `left_main` | `left_item` | `espada_left_item_AJUSTE` |
| `left_extra` | `left_item2` | `espada_left_item2_AJUSTE` |
| `right_main` | `right_item` | `espada_right_item_AJUSTE` |
| `mouth` | `right_item2` | `espada_right_item2_AJUSTE` |

Cada entrada contém `modelBone` e `adjustment`. Grupos guardam `name`, `origin`, `rotation`, `parent`. Cubos guardam `from`, `to`, `origin`, `rotation`, `parent`, `inflate`, `mirror`, `shade` e UVs por face. Preserve grupos vazios quando definirem pivôs. Os ajustes são filhos dos ossos dos itens, e a lâmina da boca segue a cabeça.

Use 16 unidades de modelo por bloco e preserve os valores XYZ da fonte no JSON. As conversões no renderer de câmera e no renderer de modelo são próprias do Fighting Arts. Confira a ordem braço → item → ajuste na [explicação de pose](estilos/ANIMACAO-E-ASSETS.md#do-quadro-chave-à-pose). O jogo usa a skin e as espadas reais do jogador ao compor o modelo. A [textura do rig](../src/main/resources/assets/fightingarts/textures/entity/steve_e_espada_minecraft.png) permanece como recurso do export.

O [verificador](../tools/verify-assets.js) confere 52 clipes, incluindo `fp_skill3`, em três faixas cada, além de pais, quatro locators e PNG RGBA. Passe o caminho do modelo-fonte como argumento ao rodá-lo em outro checkout.
