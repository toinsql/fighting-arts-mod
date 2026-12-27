# 6. Como as skills da Esgrima foram feitas

Para copiar ideias. Servidor em `src/main/java/fightingarts/EsgrimaSkills.java`, números em `Esgrima.java`, desenhos em `client/fx/EsgrimaFx.java`, ligação em `client/EsgrimaVfx.java`, poses em `tools/art/esgrima_poses.py`. **Leia, não edite.**

| Tecla | Servidor | Desenho | Clipe | Ideia que dá para reaproveitar |
| --- | --- | --- | --- | --- |
| Clique | `blow`, `strike`, `note`, `open` | `thrust`, `sweep`, `click`, `notes`, `slit` | `hit1` a `hit3` | Cada acerto deixa uma marca. O terceiro golpe gasta as marcas |
| 1 Arremesso | `sheath`, `drop`, `home`, `recall` | `stick`, `beacon`, `caught`, `dash` | `throw`, `catch` | Arma jogada que fica no chão e dá vantagem a quem busca |
| 2 Círculo | `pierce` | `circle`, `pierce` | `pierce` | Preparo visível, depois linha instantânea. É a receita `thrust` |
| 3 Corte | `cut`, classe `Wave` | `wave` | `cut`, `cut_awake` | Projétil. É a receita `wave` |
| 4 Salto | `crash` | `launch`, `landing`, `dive` | `leap`, `dive`, `dive_land` | Igual no modelo |
| 5 Alma gigante | `requiem` | `client/EsgrimaGiant.java`, `reap` | `requiem` | Um gigante que repete o braço do jogador |
| 6 Cantiga | `lullaby` | `lull`, `sleep` | `lullaby` | Pulsos com notas afinadas. É a receita `chant` |
| 7 Silêncio | `finish`, `silence`, `shatter`, `quiet` | `hush`, `silence`, `shatter` | `hush`, `finale` | Área em câmera lenta |

## 6.1 Marca no inimigo (clique)

`note(p, e, 1)` guarda num mapa quantas marcas o alvo tem e até quando, manda `Effect.NOTE` com o alvo e toca uma nota mais aguda a cada marca. `open(p, power, force)` percorre o mapa, dá dano por marca e apaga. No cliente, `EsgrimaVfx.NOTES` guarda a marca e `paint` a desenha enquanto existir.

Para o seu estilo: mapa `Map<LivingEntity, Integer>` em `<Nome>Skills`, limpo em `leave`. O seu `Fx` não tem campo de alvo: mande o id do alvo no `n` e use `MC.level.getEntity(f.n())` no `<Nome>Vfx`.

## 6.2 A alma gigante (tecla 5)

São três partes que andam juntas:

1. **O clipe** `requiem`: movimentos largos, devagar para começar e rápidos para cair. O gigante faz o que o jogador faz, então o clipe do jogador já é a animação do gigante.
2. **O desenho** `EsgrimaGiant.draw`: pega os ossos do jogador com `EsgrimaAnimation.bones`, multiplica o tamanho, põe atrás dele e monta corpo, chapéu e espada com caixas (`Pen.box`) e fumaça. Em primeira pessoa mostra só os braços que passam na frente.
3. **O dano** `requiem(p, age, power)`: três impactos em `REQUIEM_AT = {13, 22, 33}`. Os dois primeiros pegam meio círculo de 9 blocos e **juntam** todo mundo na linha da frente. O terceiro é uma linha de 16 blocos que levanta e congela. Cada um manda `Effect.REAP` com o número do golpe e toca um som 3 ticks **antes**, para o golpe parecer pesado.

Para uma invocação sua: comece pelo dano e pelo efeito no chão (receita `flurry` com alcance maior). Só depois desenhe o corpo. Se precisar dos ossos, copie o método `bones` de `EsgrimaAnimation` para o seu `<Nome>Animation`.

## 6.3 A área em câmera lenta (tecla 7)

A câmera lenta já é uma peça pronta e comum: `src/main/java/fightingarts/SlowField.java`. Quem está dentro vive 1 tick a cada 6, no servidor e no cliente. Tela azul, som grave e mouse lento já vêm juntos (`client/SlowView.java`).

Abrir, no servidor, dentro da sua skill:

```java
Vec3 center = p.position().add(0, 1, 0);
long now = p.level().getGameTime(), until = now + 200;
SlowField.open(new SlowField.Field(p.getUUID(), p.level().dimension(), center, Esgrima.HUSH_RADIUS, until));
PacketDistributor.sendToPlayersInDimension(p.serverLevel(), new Esgrima.Area(p.getUUID(), center, now, until));
```

Fechar, quando acabar **e também em `leave`**:

```java
if (SlowField.close(p.getUUID())) PacketDistributor.sendToAllPlayers(new Esgrima.Area(p.getUUID(), center, now, -1));
```

- O raio é sempre `Esgrima.HUSH_RADIUS` (12): o aviso não leva o raio e o cliente usa esse número.
- A bola colorida, a parede com pautas e o relógio no chão são desenhados sozinhos (`EsgrimaFx.silence`), com a cara da Esgrima. Para ter a sua cara, desenhe por cima no seu `paint`, ou peça ao Toin para separar essa peça.
- Quem abriu a área fica livre em todas as áreas. Dois donos não se afetam.
- A Esgrima escolhe os alvos em `chosen` durante a área e só dá o dano no fim, em `shatter`: base 6 mais 2 por golpe marcado, até 6 golpes. Por isso gasta 180 de energia e volta em 90 s.
- Teste sempre: morrer, tirar a arma e fechar o mundo com a área aberta. O tempo tem que voltar.

## 6.4 O que faz as versões despertas parecerem outras

| Tecla | Normal | Desperta |
| --- | --- | --- |
| 1 | joga a bainha | joga com gelo, e apertar de novo leva o jogador até ela |
| 2 | 15 blocos, 4,0 | 24 blocos, 5,5, congela |
| 3 | uma onda de 2,6 | três em leque de 1,8, com três cortes no clipe |

A cor muda (`air` e `ink` em `EsgrimaFx`), o jeito muda, e o dano num alvo só sobe pouco. O ganho vem do alcance e do controle.
