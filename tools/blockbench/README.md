# Fighting Arts Animation

O plugin carrega as bases do Santoryu no Blockbench Desktop 5.2 ou mais recente. O mod **Fighting Arts Animation Preview** roda no cliente Minecraft Java 1.21.1 com NeoForge 21.1 e Java 21. Ele pode ser instalado separadamente do Fighting Arts.

O menu **Fighting Arts** fica na barra superior do Blockbench. Conforme os plugins instalados, ele reúne **Bases e prévias**, **Idle Rebase**, **Inverter animação** e **Copiar peça com novo pai**. As seções **Bases e prévias** e **Idle Rebase** incluem uma opção **Como usar**.

## Instalação e primeiro teste

1. No Blockbench, abra **File → Plugins** e use o botão **Load Plugin from File** para carregar `fighting_arts_animation.js`.
2. Coloque `animation-preview-neoforge-1.21.1-1.0.0.jar` na pasta `mods` da instância Minecraft. O JAR fica em `animation-preview/build/libs` após rodar `./gradlew :animation-preview:build`.
3. Abra um mundo no Minecraft. No Blockbench, abra o rig, entre em **Animate** e selecione `fp_walk`. Use **Fighting Arts → Bases e prévias → Testar no Minecraft…**. Quando o Blockbench pedir acesso à pasta `.fightingarts-animation-preview`, autorize essa pasta para o envio local.
4. Em **Reprodução**, escolha tocar desde o cursor ou congelar nele. **F5** alterna as perspectivas no jogo. No teclado numérico, **5** pausa ou retoma, **4** reinicia e **6** encerra. Os comandos locais equivalentes são `/animation_preview pause`, `/animation_preview replay` e `/animation_preview stop`. Também estão disponíveis `/animation_preview first` e `/animation_preview third`.

Com **Reenviar ao editar ou trocar de clipe**, o Blockbench atualiza o Minecraft depois das edições confirmadas e mantém a perspectiva em uso. Envie de novo com a opção **Congelar no cursor** para inspecionar outro instante exato. Com **Incluir clipes sobrepostos**, a captura inclui os clipes marcados para tocar conjuntamente no Blockbench.

## Bases corporais

**Copiar base corporal** copia `walk`, `run`, `walk_right`, `walk_left`, `walk_back`, `idle_crouch`, `idle_crouch2` ou `walk_crouch` para o clipe existente selecionado. O destino precisa dos grupos `right_leg`, `left_leg` e `torso`. Cabeça e braços são opcionais, e todos os grupos podem ser remapeados.

| Grupo | Faixas disponíveis |
| --- | --- |
| `right_leg`, `left_leg` | Rotação e posição |
| `torso` | Posição |
| `head` | Rotação e posição |
| `right_arm`, `left_arm` | Rotação e posição por adição relativa |

Nos braços, o plugin copia somente os keyframes da base, com seus tempos relativos e interpolações. Em cada keyframe, soma à pose do destino a diferença em relação ao primeiro keyframe da base. Se o braço começa em 30° e o segundo keyframe da base varia +1,5°, uma pose fixa no destino vai de 30° a 31,5°. Um keyframe já existente no mesmo tempo recebe o novo valor e a interpolação da base. Os keyframes em outros tempos ficam no clipe. **Intensidade do movimento relativo dos braços** e os seletores de faixa controlam essa cópia nos três modos de composição do corpo.

Defina início, duração por ciclo, repetições, intensidade, faixas, eixos e extensão do clipe. **Substituir no intervalo** troca os keyframes daquele trecho e mantém os keyframes externos. Os segmentos de interpolação adjacentes passam a usar os novos keyframes. **Substituir faixa inteira** limpa os keyframes da faixa selecionada quando todos os eixos forem selecionados. Com eixos parciais, o plugin mantém os keyframes externos e amostra os eixos preservados no trecho. **Somar à pose existente** amostra as curvas e soma a posição e a rotação. Na escala, multiplica o valor original. A cópia integral de eixos mantém os tipos de interpolação e ajusta as alças Bézier à nova duração. **Ctrl+Z** desfaz a aplicação inteira.

Para reaproveitar as bases editadas no projeto aberto, mude **Origem** para **Projeto atual**. A biblioteca entra como reserva quando o clipe correspondente estiver ausente.

## Bases e câmera em primeira pessoa

**Copiar base em primeira pessoa** reaproveita os clipes `fp_*` do arquivo original, incluindo `fp_idle`, `fp_walk`, `fp_run`, `fp_jump`, `fp_fall` e `fp_fall_loop`. As bases adicionais `fp_walk_left`, `fp_walk_right`, `fp_walk_back`, `fp_idle_crouch`, `fp_idle_crouch2`, `fp_walk_crouch`, `fp_fall_ground` e `fp_fall_ground_walk_transition` partem da pose de `fp_idle` e transferem o movimento dos braços dos clipes corporais correspondentes com intensidade reduzida. Elas existem como opções na biblioteca do plugin. Braços são obrigatórios para a cópia. Os grupos de item são opcionais e têm controles separados de posição, rotação e escala.

**Adaptar para primeira pessoa** trabalha no clipe selecionado. O modo automático procura um `fp_*` correspondente e usa `fp_idle` para nomes sem par. Você também pode escolher uma referência da biblioteca ou do projeto aberto. O plugin traz a pose inicial da referência para os braços e reaplica as diferenças de posição e rotação do seu clipe nos keyframes originais, com duas intensidades ajustáveis. Uma faixa vazia pode receber um único keyframe de pose. A adaptação funciona com pelo menos um grupo de braço e permite remapear os nomes.

Os controles **Adaptar os encaixes dos itens** e **Estabilizar o movimento do corpo e do torso** vêm ligados. O primeiro usa a pose de empunhadura da referência e preserva movimentos relativos dos itens. O segundo fixa as faixas animadas de posição e rotação dos pais `body` e `torso` para que o enquadramento acompanhe a referência. As expressões MoLang continuam animáveis. Para calcular a pose inicial, o plugin avalia a expressão no tempo do primeiro keyframe. **Ctrl+Z** restaura o clipe em uma etapa.

Em **Configurar câmera**, ajuste a posição do olho, giro, inclinação, campo de visão e o quanto a câmera segue a cabeça. A opção **Exibir somente braços e seus grupos filhos** é compartilhada pela prévia no editor e pelo Minecraft. Use **Alternar câmera em primeira pessoa** para sair desse enquadramento no editor.

Escolha **Nenhuma base** em **Adaptar para primeira pessoa** para partir da pose inicial do próprio clipe. Nesse modo, as intensidades ajustam somente o movimento existente dos braços. Com ambas em 100%, o comando funciona como prévia em primeira pessoa.

A prévia envia os cubos visíveis e exportáveis, as texturas e as poses amostradas pelo Blockbench a 24, 30 ou 60 quadros por segundo. O Minecraft renderiza o rig e os itens modelados no projeto. O enquadramento também depende da proporção da janela. A iluminação vem do jogo. Efeitos, sons, scripts de animação em tempo real e malhas que não sejam cubos ficam fora deste fluxo. A reprodução é acionada pelo envio do clipe, enquanto o jogador pode se mover no mundo. Tudo é renderizado no cliente local.

## Reutilizar uma idle com outra pose

Instale `fighting_arts_idle_rebase.js` pelo botão **Load Plugin from File**. Esse plugin funciona de forma independente. Ao selecionar um clipe existente em **Animate**, abra **Fighting Arts → Idle Rebase**.

1. Abra a idle original e escolha **Salvar movimento relativo**. Dê um nome à base de movimento.
2. No clipe de destino, ajuste o primeiro keyframe de cada faixa para a pose desejada. Se preferir reaproveitar essa configuração depois, use **Salvar pose inicial**.
3. Selecione **Aplicar movimento relativo**. Escolha o movimento salvo e use os primeiros keyframes do destino ou uma pose salva. O destino também pode ser o mesmo clipe que você capturou antes de mudar a pose.

Cada osso usa o primeiro keyframe da própria faixa de posição, rotação ou escala. Uma rotação que vai de 10° a 14°, por exemplo, vai de 30° a 34° se a nova pose começar em 30°. A escala pode manter a proporção original ou usar a diferença de valores. O plugin mantém a interpolação de origem e adapta as alças Bézier à intensidade e à duração escolhidas. **Ctrl+Z** desfaz a aplicação em uma etapa.

As bases ficam na biblioteca local do perfil do Blockbench e continuam disponíveis após fechar o aplicativo. Você também pode usar diretamente outro clipe do projeto como origem. Faixas com expressões MoLang na origem ou na pose inicial ficam fora do cálculo numérico. Em outro rig, a correspondência usa nomes de grupos únicos quando os identificadores são diferentes.

## Inverter uma animação inteira

Instale `fighting_arts_reverse_animation.js` pelo botão **Load Plugin from File**. Em **Animate**, selecione o clipe e clique em **Fighting Arts → Inverter animação**. O plugin espelha os tempos ao longo da duração do próprio clipe e leva o cursor ao início. Por exemplo, em um clipe de 2 segundos, um keyframe aos 0,4 segundos passa para 1,6 segundos. Use **Ctrl+Z** para desfazer.

O comando inclui todos os ossos e faixas do clipe. Ele troca as alças de entrada e saída das curvas Bézier e ajusta os degraus (*step*) para a reprodução invertida. Trechos que misturam degraus e curvas podem receber keyframes de apoio perto das transições. Keyframes de som, partículas e eventos disparam nos tempos espelhados, com o conteúdo original de cada evento.

## Copiar uma peça com novo pai

Instale `fighting_arts_world_copy.js` pelo botão **Load Plugin from File**. Em **Animate**, selecione um clipe e um grupo, cubo ou malha de um modelo com grupos animáveis. Abra **Fighting Arts → Copiar peça com novo pai** e escolha um grupo de destino ou **Sem pai (raiz do modelo)**.

- **Copiar somente os keyframes originais** mantém a quantidade de chaves de cada faixa, seus tempos, interpolações e pontos de entrada e saída. No grupo que mudou de pai, os valores de transformação são recalculados nos tempos das chaves, incluindo o resultado de expressões MoLang. As curvas dos filhos são copiadas diretamente. Se a peça estiver dentro de um grupo animado e carecer de chaves próprias, o plugin usa as chaves do grupo animado mais próximo. No Santoryu, por exemplo, o grupo visual da espada direita é animado por `right_item`. Desmarque **Usar as chaves do grupo pai se a peça não tiver chaves próprias** para usar a pose no cursor nesse caso. O movimento herdado entre chaves pode variar quando o pai muda.
- **Recriar trajetória por amostragem** compensa também o movimento herdado ao longo do clipe. A taxa de amostragem controla a precisão e pode gerar chaves adicionais.
- **Usar a pose no momento da soltura** começa no tempo indicado, preenchido inicialmente pelo cursor. Use **Sem pai** para soltar uma espada e crie os próximos keyframes no grupo copiado para animar a queda ou o voo. A geometria original e a cópia ficam presentes no modelo. Alterne a visibilidade no momento da soltura com o recurso que seu formato ou jogo usa.

O modo de cópia trabalha dentro dos clipes existentes. **Ctrl+Z** desfaz a criação e as chaves da cópia em uma etapa. Formatos de armadura com malhas vinculadas a ossos, ramos com IK e combinações que geram cisalhamento ficam fora desta operação.
