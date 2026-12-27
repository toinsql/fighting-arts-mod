# 4. Arma, guardar e primeira pessoa

## 4.1 O desenho do item

Em `tools/art/<id>_art.py`, `ARMA` é um quadro de 16 linhas por 16 letras. Cada letra é uma cor de `CORES`, ponto é vazio.

- Cabo embaixo na **esquerda**, ponta em cima na **direita**, sempre na diagonal.
- Contorno escuro (`o`) em volta, luz (`b`) de um lado, sombra (`d`) do outro.

Rode `python tools/art/<id>_art.py` e abra `src/main/resources/assets/fightingarts/textures/item/<id>_arma.png`.

O jogo mede a imagem sozinho (`ScabbardModel`): acha o cabo, a ponta e o comprimento. Por isso a mão segura no lugar certo em qualquer arma desenhada na diagonal. Se a mão ficou no lugar errado, ajuste no `<Nome>Model.java`:

| Constante | O que faz |
| --- | --- |
| `BIG` | Tamanho na mão. 1 = espada do jogo. O gerador põe 1.4 na lança. Para uma faca use .8 |
| `GRIP` | Onde a mão segura. Positivo = mais perto da ponta. Mude de .1 em .1 |
| `SHEATH` | Existe bainha. Tem que ser igual a `BAINHA` no arquivo de poses |

Modelo 3D próprio (como a bengala da Esgrima) é opcional: veja `cane()` em `tools/art/esgrima_art.py`.

## 4.2 A arma gira com o braço

A arma é filha do osso `right_item`, que é filho do braço. Se você só mudar `r` e `sword` nas poses, ela acompanha. **Nunca** gire a arma no Java para consertar uma pose: conserte a pose.

## 4.3 Guardar e sacar

| Caso | O que acontece |
| --- | --- |
| `BAINHA = True` | A bainha fica na cintura. `guardar(0)` é a ponta na boca, `guardar(1)` é fechada. A lâmina entra de verdade em qualquer espada |
| `COSTAS = True` | A arma pendurada aparece nas costas. `guardar(1)` é a mão no cabo |
| os dois `False` | Pendurada na cintura |

Para mudar o lugar em que a arma descansa: `pendurar(lugar do cabo, para onde a ponta aponta)`, no começo do arquivo de poses.

`TIMING` diz **quando** a arma troca de lugar: `draw` = a partir daqui na mão, `sheath` = até aqui na mão. O instante tem que ser aquele em que a mão está no cabo (`guardar(1)`), senão a arma pula de um lugar para o outro. Confira com:

```bash
python tools/estilos/ver_poses.py lanca enter_mode_simple exit_mode_simple --passo 0.04
```

## 4.4 Duas mãos

Na pose, `junto=1` prende a mão esquerda na mesma arma. `SEGUNDA_MAO[0]` diz a distância: 7 na frente da direita (lança), -3 atrás (espada grande). Se o braço não alcança, a mão desliza pelo cabo.

- O tronco fica de lado, com o ombro esquerdo na frente (`body` com giro **negativo**). Com giro positivo o braço esquerdo não chega.
- Mantenha a mão direita a no máximo 12 unidades do peito.
- Correndo, solte a mão esquerda. Fica mais leve e evita braço cruzado.

## 4.5 Primeira pessoa

`F(mão, ponta, mão esquerda)` fala do ponto de vista do olho: x para a direita, y para cima, z para **longe**. Na imagem é a linha **olhos**, e o retângulo é a tela.

- **Parado** (`FI`): mão baixa na direita, z 12, a arma sobe e pende para o meio. Não tape o centro da tela, onde fica a mira.
- **Golpe:** a mão cruza a tela. Entre z 9 e z 18. Menor que 7 o braço vira uma parede na cara.
- **Nada some no meio do golpe.** Se a linha olhos tem mais de 0,3 s vazios no meio de um ataque, traga a mão para dentro.
- Os segundos são os mesmos do clipe de terceira pessoa. O golpe tem que cair no mesmo instante.
- O Java já prende a arma no centro da mão (`<Nome>Animation.hand`). Se ela parecer do lado da mão, o problema é o `GRIP`, não a pose.

## 4.6 Pronto quando

- [ ] Item reconhecível com 16 pixels.
- [ ] A mão segura o cabo, não a lâmina e não o ar.
- [ ] Guardar e sacar sem pulo entre dois quadros.
- [ ] Primeira pessoa: guarda, três golpes e cada skill olhados na linha olhos.
