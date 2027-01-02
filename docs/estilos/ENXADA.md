# Akker

Akker significa “campo cultivado” em neerlandês.

Equipe uma enxada vanilla no primeiro encaixe de armas. Deixe a mão secundária vazia. **F** entra ou sai do simples com o slot selecionado da hotbar vazio. **X** entra ou sai do comum ou sobe do simples para o comum. **V** usa 65 acertos para despertar por cinco minutos. No despertado, F e X podem encerrar o estilo. Clique esquerdo ataca, botão direito guarda e segurar **Q** leva o consumível da hotbar à mão esquerda durante o uso. Em combate, o jogador continua ereto na água.

A enxada fica horizontal na lombar enquanto embainhada. Em `enter_mode_simple` e `enter_mode_common`, a arma passa para a mão direita em **0,21 s**. Os 50 clipes vêm de `enxada.bbmodel`. As entradas usam as durações do projeto de 0,79 s no simples, 3,67 s no comum, 3,25 s no upgrade e 8 s no despertado. A primeira pessoa usa o braço direito, seus clipes específicos e adaptações das faixas de terceira pessoa quando necessário. O gesto eventual é `fp_random_right`.

O comum e o upgrade usam a câmera de entrada do Santoryu. As flores e o nome aparecem quando o clipe termina. A câmera permanece por mais 1,25 s antes de devolver o controle.

As pernas alternam qual fica à frente a cada salto após tocar o chão. O clipe de pouso usa a regra do Santoryu, com queda de pelo menos dois blocos do ponto mais alto até o chão. A pose de pouso aparece somente em terceira pessoa. A animação de andar ou correr nas pernas continua durante o saque simples e ao embainhar nos três modos. A câmera usa a oscilação de pouso compartilhada do Santoryu. Em primeira pessoa, o braço baixa para sacar e para embainhar no modo simples. A entrada direta no Comum arremessa a enxada entre **2,13 s** e **2,83 s**. Na passagem do Simples para o Comum, a enxada sai da mão em **1,71 s** e volta em **2,42 s**. A câmera enquadra a trajetória de cada clipe.

O ataque usa o dano vanilla da enxada mais **5 pontos**, antes da mitigação. O primeiro golpe corta de lado, da direita para a esquerda, e acerta todos no arco. O segundo desce à frente e pega uma faixa estreita e mais longa ([valores](COMBATE-E-MOVIMENTO.md#combo-varredura-e-ataque-em-queda)). Há **0,5 s** entre ataques aceitos e uma janela de **0,8 s** para o segundo golpe. Os combos rodam por cima da habilidade em andamento e usam posição e rotação do braço direito. Ao atacar agachado, torso e cabeça recebem só rotação. A guarda e o deslize simples compartilham as cinco cargas, com recuperação individual de 15 s.

## Habilidades

| Tecla | Modo e gesto | Custo e recarga | Efeito |
| --- | --- | --- | --- |
| **1** | Comum e despertado. Segure para correr. | 10 energia/s, 15 s após encerrar. | Corrida ×2,5 com subida de um bloco. Primeiro contato ×2,5 dano e sangramento de 2 PV/s por 10 s sem empurrão. No despertado, `skill1` roda a ×1,25, prende o usuário no lugar, impede ações da vítima durante o agarre e a lança com ápice de 8 blocos e avanço nominal de 6. Após cair, sangra 3 PV/s por 10 s. |
| **2** | Comum e despertado. Toque. | 30 energia, 10 s. | Corte de 65° e 3 blocos alinhado à mira, inclusive para cima e para baixo. Dano ×2,5. No despertado, dano ×3,5 e uma onda que abre até 15 blocos, com deduplicação de alvos. |
| **3** | Comum e despertado. Toque no chão. | 50 energia, 15 s. | `attack_falling` no pulo. `hit_falling` no impacto bem-sucedido, após 0,4 s, com dano ×2, atordoamento e náusea por 3 s. No despertado, seguem três golpes mais rápidos. Trepadeiras com espinhos envolvem a vítima em volume e aplicam lentidão e cinco pulsos de 3 PV ao longo de 15 s. |
| **4** | Todos os modos. Segure para deslizar. Use Espaço para pular. | Simples usa uma carga ao iniciar e a cada 10 s contínuos. Comum e despertado usam 5 energia/s. Recarga de 5 s após encerrar. | Velocidade ×1,5, ×3 ou ×4. Sobe degraus mesmo ao sair da terra arada. O salto tem ápice nominal de 5 blocos e permite mudar de rumo sem perder o impulso ao superar um obstáculo. A trilha estreita conecta os trechos e dura 5 s. Brotos com volume aparecem no despertado. |
| **5** | Despertado. Toque. | 75 energia, 20 s. | `skill5` anima o braço direito alinhado à mira. Raízes finas seguem o relevo em trajetos sinuosos até todos os alvos iniciais no raio de dez blocos. As vinhas têm volume, irrompem do chão sob a vítima com terra e folhas e se enrolam nela. Um bloco compatível abaixo do alvo é removido, sobe até 5 blocos e retorna com o estado original. A vítima sobe até 10 blocos conforme o teto. |
| **6** | Despertado. Segure para mirar e solte para enterrar. | 50 energia ao confirmar, 20 s. | Contorno vermelho para a seleção até 10 blocos. O primeiro tick de terreno após o marco de 0,38 s de `skill6` abre o buraco. A vítima tem silhueta marrom sob o solo e segue a posição apontada pela mira durante 5 s, com **0,2 PV por bloco horizontal percorrido** entre superfícies válidas. Ressurge com impulso de 1 bloco. |
| **7** | Despertado. Segure para mirar até 20 blocos e solte. | 125 energia, 35 s. | A névoa e a grama crescem em um raio de 20 blocos por 15 s e se dissipam na saída. Vista de fora, a névoa esconde o interior. Vista de dentro, encobre o céu e o sol. O usuário reaparece na borda, corre a ×1,5, sobe degraus de um bloco e alterna os dois clipes de golpe. Ataques normais ficam bloqueados durante a habilidade. Cada contato com o alvo dá ×2,8 de dano, sem ganho de energia pelo ataque. Um bloqueio da vítima ou um acerto dela no usuário encerra a tentativa e leva o usuário para outro ponto da borda. |
| **8** | Despertado. Toque para invocar ou melhorar. | Uma alma por uso. Invocar custa 15 de energia e aprimorar custa 5. Recarga individual de 15 s para invocar. | Os cinco espantalhos começam no nível 1. Com cinco ativos, cada novo uso sobe o nível de um deles, começando pelos de menor nível. Cada nível acrescenta uma defesa. Os espantalhos seguem o dono, teleportam para interceptar golpes e desaparecem após 120 s de inatividade. Abates de mobs em modo de ataque acumulam almas. O saldo é salvo ao embainhar e pode ser usado ao despertar. As almas restantes somem quando o despertar termina. |

Energia máxima de 200. A taxa passiva normal de 2 energia/s sobe para 3 a até 4 blocos de plantas. No despertado, a taxa passa de 3 para 4,5. A HUD usa anéis de madeira com vinha e o vermelho das almas no despertado. No simples aparecem o disco 4 e, no canto, as cargas e o saldo de almas. No comum e no despertado, o canto mostra energia, despertar, esquiva e almas. O número embaixo do espantalho é o custo em energia da ação disponível.

## Despertar

`enter_mode_full` dura 8 s. A câmera é frontal, com marcações de abertura, recuo e tremores. O céu escurece com a base do Santoryu e as primeiras manchas aparecem em 1,58 s. O marrom quase preto começa aos 3,08 s, junto com a subida até oito blocos, que termina em 4,79 s no espaço livre. Os galhos surgem de 3,63 a 4,79 s pelos lados e atrás. A caveira surge em 4,79 s, abre a boca em 5,13 s e sustenta o raio preto e o tremor forte de 5,25 s até 7 s. A câmera se aproxima de 6,5 s a 7 s e conserva a distância durante a descida. A onda de dano usa a força e o raio do Santoryu e dispara uma vez, aos 5,25 s. Aos 7 s, a caveira se desfaz, as vinhas começam a baixar e o jogador começa a descida, que termina aos 8 s. O controle volta aos 9,25 s e as vinhas terminam de sumir um segundo depois.

## Validação e autoria

A fixture EnxadaCheck verifica o estilo em uma cópia do mundo. O modelo do espantalho tem fonte editável. As escolhas próprias de arte e habilidade estão nesta ficha. O que reaproveitar no próximo estilo está na base compartilhada. [Fixture EnxadaCheck](../../tools/testing/EnxadaCheck.java) · [Modelo do espantalho](../../tools/assets/enxada_scarecrow.bbmodel) · [Base compartilhada](BASE-COMPARTILHADA.md)

O comando abaixo reexporta os clipes e pivôs de uma versão atualizada do projeto.

```powershell
node .\tools\export-santoryu.js 'C:\caminho\enxada.bbmodel' 'src/main/resources/assets/fightingarts/animations' enxada
```

## Mestre

Velho Bram ensina este estilo (`difficulty` 0.42). Na força total quem luta é O Espantalho. As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `EnxadaArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| A Ferramenta Certa | o estado Simples |  |
| Terra Dura | a defesa |  |
| Praga na Lavoura | skill 4 |  |
| A Cerca Aguenta | o estado Comum | discípulo |
| Gado Solto | skill 1 | ondas |
| Tempo de Ceifa | skill 2 |  |
| Sangria | skill 3 |  |
| Uma Tarde de Trabalho | o despertar | batalha |
| O Que Está Embaixo | skill 5 |  |
| Sete Palmos | skill 6 |  |
| Companhia no Campo | skill 8 |  |
| O Espantalho Sem Dono | skill 7 | batalha |
| Dono da Terra | o título de mestre |  |
