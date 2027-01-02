# Nunchaku · Corrente das Almas

Tudo foi gravado dentro do jogo, com som. Código na branch `estilo-nunchaku`. Ficha completa em `docs/estilos/NUNCHAKU.md` daquela branch.

- **Comece por aqui:** `videos/00-tudo-junto.mp4`
- **Para jogar:** `fighting-arts-nunchaku.jar` (NeoForge 1.21.1)

## Vídeos

`fp` é a visão do jogador, `side` é de lado e `f5` é de frente.

| Arquivo | O que mostra |
| --- | --- |
| `a0_cliques` | Combo de três cliques |
| `a1_moinho` | Tecla 1: segura e o nunchaku gira dos lados e na frente |
| `a2_ciclone` | Tecla 2: quem encosta gira junto e é jogado longe |
| `a3_pisao` | Tecla 3: bastão no chão e anel de impacto |
| `a4_helicoptero` | Tecla 4: voa parado e mergulha com o clique |
| `a5_ecos` | Três cliques guardam três ecos, e o pisão solta os fantasmas |
| `b0_despertar` | A cena do despertar |
| `b1_moinho` | 1 desperta: cortes circulares que crescem |
| `b2_ciclone` | 2 desperta: três tombos cada vez mais no centro |
| `b3_pisoes` | 3 desperta: fantasmas pisam em volta e cai um pé gigante |
| `b5_minhoca` | 5: a minhoca morde, carrega e joga no chão |
| `b6_clones` | 6: some e deixa quatro clones falsos |
| `b7_ultimo_elo` | 7: duas minhocas viram um nunchaku gigante |

## Fotos

Três folhas com tudo lado a lado: `fotos/folha-entrada.png` (termina na pose do caderno), `fotos/folha-comum.png` e `fotos/folha-desperto.png`. As fotos soltas estão nas pastas. `fotos/processo` tem as primeiras versões.

## Testado

- `NunchakuCheck`, 63 passos dentro do jogo: dano, energia, recarga, alcance, combo, voo, clones, minhoca, final e morte.
- 17 testes da base comum e de outros estilos, no GitHub. Todos passaram.
- Dano de cada tecla contra um inimigo que anda.

## Não testado

- Dois jogadores de verdade no mesmo servidor.
- O modpack inteiro.
- Computador fraco.
- Se é divertido de jogar.
