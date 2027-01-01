# 8. Entradas, despertar e saídas

| Cena | Clipe | Tecla | Duração boa |
| --- | --- | --- | --- |
| Simples | `enter_mode_simple` | F | 0,9 s, sem câmera |
| Comum | `enter_mode_common` | X, vindo do nada | 2,5 a 3 s |
| Comum vindo do Simples | `enter_mode_common2` | X | 1,5 s |
| Despertar | `enter_mode_full` | V com a barra cheia | 4 a 4,6 s |
| Guardar do Simples | `exit_mode_simple` | F | 1,1 s |
| Guardar | `exit_mode` | X | 1,6 a 1,8 s |

O código, a câmera e a proteção do jogador durante a cena já existem. Você faz a pose, o som e o brilho.

## 8.1 A história da cena, em quatro batidas

1. **Calma** (até 35% do tempo): o jogador faz um gesto que mostra a personalidade. A Esgrima se curva com a bengala.
2. **Tensão** (35 a 65%): encolhe, segura, treme um pouco.
3. **Estouro**: a pose muda em 0,1 a 0,15 s. É o `impact` no despertar e o `draw` nas entradas.
4. **Pose final** (0,4 a 0,6 s parado), e volta para `GUARD`.

## 8.2 O que mudar

1. Poses em `tools/art/<id>_poses.py`, na parte "entradas e saidas".
2. `TIMING` no mesmo arquivo: `length` igual ao clipe, `draw` quando a mão pega a arma, `impact` no estouro do despertar.
3. Efeitos em `<Nome>Skills.scene`. Os sons do despertar (o que cresce antes e o estouro) ficam em `StyleVoices.scene`, com um `case` do seu estilo. `IMPACT` já é calculado do `TIMING`.
4. Câmera em `<Nome>Client.camera`: ângulo, distância e altura. Mude só se a pose final sair do quadro.
5. Cor do céu no despertar: `NIGHT` em `<Nome>Client.java`.

O nome e o emblema aparecem sozinhos no fim (`<Nome>Client.title`), com os textos `fightingarts.<id>.name` e `fightingarts.<id>.awake`.

## 8.3 O que o despertar já faz sozinho

Enche a barra com cerca de 65 acertos, dura 5 minutos, solta uma onda que empurra quem está perto no `IMPACT`, abre as teclas 5, 6 e 7 e troca as skills 1, 2 e 3 pela versão desperta (`awake`).

## 8.4 Pronto quando

- [ ] As quatro batidas existem no despertar.
- [ ] A arma nunca aparece em dois lugares, nem some.
- [ ] O estouro da tela, do som e da pose caem juntos (fotos no tick `IMPACT`).
