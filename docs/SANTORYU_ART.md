# Mapa de arte do Santoryu

Use [Animação e assets](estilos/ANIMACAO-E-ASSETS.md#arte-em-jogo-e-verificação) para a direção vigente e o procedimento com ImageGen. Os nomes abaixo são relativos a [textures](../src/main/resources/assets/fightingarts/textures/).

| Recurso | Como entra no jogo |
| --- | --- |
| `gui/santoryu_skill_icons.png` | 64×16, quatro células 16×16 para as skills 1–4. As outras usam `rush`, `sight`, `rift_dragon` e `sight_closed` em PNGs 16×16. `SkillHud.skillIcon` recorta a célula, com sombra de recarga e número desenhados pelo jogo. |
| `gui/santoryu_skills.png` | 1254×1254, grade 4×4, amostragem sem suavizar. 4–5 são katanas laterais, 6 vertical, 8 fogo do Vendaval, 9 fumaça. Outras células preservam arte anterior. Os ícones vigentes vêm do atlas separado. |
| `gui/santoryu_hud_*.png`, molduras e preenchimentos | Metais escuros por célula de 96×40 em `santoryu_hud_materials`, ornamentos separados, barras recortadas proporcionalmente da esquerda para a direita. O código mantém a moldura fixa e interpola energia/despertar. |
| `gui/style_symbol.png` e `gui/style_symbol_awakened.png` | 1254² e 256². Emblema normal na hotbar e nos títulos, emblema alternativo na entrada despertada. `StyleClient.titleTop` ancora no alto. |
| `effect/awakening_atlas.png` | 256², 4×4 com células 64². Grupos de chamas com linha de base consistente, faíscas/flash nas últimas células. Planos cruzados e deslocados por altura usam quadros para dar volume. |
| `effect/awakening_clouds.png`, `awakening_soot.png` | Nuvem cinza 192² em quatro células, fuligem 64² recortada sobre superfícies. Raios atmosféricos seguem malha animada sincronizada. |
| `effect/aim_ribbon.png`, `moon_fissure.png` | Prévia vermelha 96×24, faixa amostrada no centro da forma para a trajetória e anel na chegada. Fenda preta 192×48 usa a mesma máscara alfa para superfície e fratura. |
| `effect/awakened_wave.png`, `awakened_filament.png`, `slash_wake.png`, `slash_edge.png`, `spin_spark.png` | Fitas/partículas que recebem tints em runtime. Três lâminas na onda, gesto de carga convergente, giro por pivô comum, três cortes locais menta com entrada animada e fade. |
| `effect/rift_scales.png` e `rift_*` | Escamas 64×64 do modelo do Dragão, sprites de rastro, partículas e impacto. |

[SkillMesh](../src/main/java/fightingarts/client/SkillMesh.java) monta fitas por pontos com UV contínuo. [ScreenSlashes](../src/main/java/fightingarts/client/ScreenSlashes.java) anima corpo e borda com a mesma cor na primeira pessoa. A [Fenda](estilos/COMBATE-E-MOVIMENTO.md#fenda-de-superfície-stun-e-eco) projeta e recorta polígonos em faces reais, enquanto a marca de mob usa os vértices animados. [BlindSight](../src/main/java/fightingarts/client/BlindSight.java) compõe profundidade/cor e máscaras com os [shaders](../src/main/resources/assets/fightingarts/shaders/core/) para revelar oclusões, preservar alfa de item e ler dano. No ativo, barra, olho fechado e ícones auxiliares são brancos.

Antes de substituir um bitmap, renderize em FP/F5, escala de GUI pequena/grande e com fundo claro/escuro. Preserve UV, margens e recorte, inclusive no meio da animação. Consulte a [matriz](estilos/TESTES-E-REGRESSOES.md#capturas-e-sessão-com-dois-clientes) para cenas.
