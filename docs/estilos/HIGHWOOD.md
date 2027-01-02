# Arco da Mata Alta • Highwood Bow

Use um arco vanilla no primeiro espaço do estilo e a aljava no segundo. A receita usa uma linha (S) e cinco couros (L).

```text
S L
L L
 LL
```

Mesmo em combate, clique com o botão direito sobre a aljava com flechas no cursor para inserir. Fora do combate, com o cursor vazio, retire a pilha mais antiga. A aljava guarda seis pilhas com os componentes originais. Pilhas idênticas se completam antes de abrir uma nova. Os disparos usam primeiro a pilha mais antiga. Infinidade exige munição elegível e o leque sempre consome uma flecha física por trajetória.

- **F** entra no Simples com as mãos livres. **X** entra no Comum, inclusive a partir do Simples. **V** desperta com 65 acertos. Duração padrão de cinco minutos e limite de 200 de energia.
- Segure o botão esquerdo para puxar. Solte a partir do tick 4. O ciclo de animação começa no tick 10 e a força chega ao máximo no 16. Após soltar, outro toque em qualquer botão pede a próxima flecha. O botão direito mira. **G** defende e pode ser remapeado. **Q** usa o consumível. A esquiva permite continuar a puxada.
- Ao puxar a corda, o campo de visão fecha um pouco. No perfil padrão com pós-processamento, as bordas perdem nitidez e a mira fica limpa. No ar, a primeira puxada reduz o deslocamento por até 20 ticks. Soltar, cancelar ou pousar encerra a suspensão. Aterrisse para recuperar o efeito. O tempo de carga, o dano de queda acumulado e o ritmo dos outros jogadores continuam iguais.
- **1** arma ou desarma o leque. **2** abre a seleção enquanto estiver pressionado. Solte na opção para alterná-la ou no centro para limpar a ordem. **3** arma ou desarma o ricochete. Um tiro único combina todos os elementos. O leque distribui a sequência circularmente. Falha no pagamento preserva a seleção.
- Toque **4** para lançar o gancho. Segure até abrir o seletor para definir o comprimento, de adaptativo a 50 blocos. Qualquer jogador pode olhar para uma corda próxima e usar o botão direito para subir nela. **W/S** sobem e descem. **Shift** solta e **Espaço** solta com salto de aproximadamente três blocos. A flecha viaja até tocar o bloco e fica presa. A tração suspende a gravidade por sete ticks. Durante a escalada, a posição acompanha o ponto de apoio da corda.
- **5** lança Chuva de Flechas, **6** ativa a marca e **7** prepara a Suprema. Os discos têm anel de madeira com folha. A aljava, a flecha escolhida e a munição ficam no canto inferior direito, junto da energia.

| Habilidade | Energia | Tempo e recarga |
| --- | --- | --- |
| 1 | 30 | 3 ou 8 flechas. 15 s ao disparar |
| 2 | 25 por elemento por flecha | 12 s para cada elemento usado |
| 3 | 40 | 3 ou 12 reflexões. 8 s ao disparar |
| 4 | 15 ou uma carga no Simples | 1 s ao lançar, mesmo errando. 3 ou 12 cordas por dono |
| 5 | 75 mais modificadores pagos por emissão | Começa no tick 45, dura 240 ticks. Recarga de 30 s no fim |
| 6 | 100 | 30 s de marca, depois 60 s de recarga |
| 7 | 125 | No tick 60 termina o preparo, ocorre o disparo e começa a recarga de 30 s. O recuo, a pose de recuperação e as explosões posteriores não prolongam o bloqueio |

O leque elemental de oito flechas exige 230 de energia, ou 270 com ricochete. Com o teto de 200, o servidor recusa esses disparos e preserva seleção e munição. Limpe os elementos para disparar o leque de oito. Acertos e abates diretos da chuva não devolvem energia.

## Decisões de ajuste

- Disparo cheio a 4,35 blocos por tick. No ar, conserva 99,4% da velocidade e perde 0,04 de velocidade vertical por tick. A previsão usa a posição interpolada sem somar a velocidade do jogador ao lançamento. Leque com intervalo de 6° ou 4°. Uma unidade de desgaste por disparo aceito, sujeita aos encantamentos.
- A marca inicia com alvo visível em até 64 blocos. Ao sair desse alcance em relação ao projétil, a busca favorece candidatos próximos e à frente. A simulação procura desvios locais de até cinco blocos e preserva o primeiro segmento refletido. A marca não garante contorno de todo obstáculo.
- Gancho definido ao soltar a tecla antes do seletor. Limiar de oito atualizações. Alcance de interação de 3,5 blocos, passo de 0,17 por tick, separação de 1,85. Tração após impacto de 0,9 por tick nos primeiros sete ticks com fator 1,7 no Desperto. Depois, a tensão preserva o balanço com velocidade limitada a 2,1. A corda usa integração de Verlet, colisão com o terreno e 100 ticks de amortecimento ao soltar. Cordas duram 12.000 ticks e são descartadas ao descarregar a âncora ou o mundo.
- Chuva em grupos de 12 a cada quatro ticks, até 720 flechas em disco de raio 15. Cada flecha é uma entidade. O servidor agrupa os rastros por observador e tick. Na falta de energia, as flechas continuam sem modificadores. Permanecem no chão por até dois segundos. Somente ataques básicos e leques retiram munição da aljava.
- A Suprema percorre 60 passos no tick de disparo. O aumento solicitado elevou o dano direto de 40 para 64. A cada três blocos gera uma explosão de raio 4,25 com 12 de dano, limitada a uma por alvo no rastro. Movimento e giro ficam a 42% no preparo, recuo horizontal inicial de 0,805.
- Choque térmico de 6. Fogo por 10 ou 20 s, incêndio de raio 5, fumaça de 2 por segundo sem acumular colunas. Gelo por 10 ou 20 s. Tempestade de raio 6 com aviso de 14 ticks, cristal que emerge do chão com 6 de dano e lentidão por 65 ticks. Vento com velocidade vertical inicial 1,19 ou 1,5, sensível a teto, água e movimento. A queda despertada recebe fator 1,75 uma vez.
- Raios adicionais em seis pontos a cinco blocos, atordoamento de 30 ticks, ramificações visíveis de até cinco blocos sem revisitas. Explosão de força 4 ou 7, mais 1,5 com fogo. Estilhaços são visuais. Teias de raio 1 ou 3 duram 600 ticks. Oito aranhas por 200 ticks, alcance de busca 8 e ataque de 3 por segundo. A limpeza de células registra posição e prazo em SavedData. Em reinício permanece a limpeza, sem reativar invocações ou o dano do dono desconectado.
- Contatos normais usam formas de colisão. Rajadas, área de dano, tempestade e ramificações verificam visibilidade. O gelo apaga fogo no raio mesmo com cobertura. A Suprema atravessa terreno. A colocação e a remoção usam as permissões e os eventos de proteção do servidor.

## Ativos e animação

Fonte `arco.bbmodel` com SHA-256 `00F1AB704778479605B31A7504C02DE9F67A590C1368447D14511E99179875B4`. O perfil Arco descarta trilhas de ataque em queda, nomes de preenchimento e referências de primeira pessoa. A locomoção aplica os deltas do Santoryu sobre `fp_idle` do arco. O saque passa para a mão em 0,33 s, volta às costas em 0,25 s na saída. A recuperação usa 19 ticks e sincroniza `fp_flecha` ao corpo. O Despertar usa os ticks 17, 52, 87 e 109 para os tiros, a ave e os impactos. A câmera retorna no tick 195. A onda usa a regra compartilhada e os seis impactos são visuais.

A ave começa a cair em 4,12 s e pousa em 4,37 s. As seis flechas descem a partir de 5,14 s e chegam em 5,46 s. A aproximação da mira dura cerca de sete ticks até 58% do campo de visão. Em primeira pessoa, os braços repousam à direita e voltam ao centro ao mirar ou disparar. O arco repousa entre as costas e a aljava. As ativações sobrepõem o gesto de busca de `flecha` à pose da habilidade. Após `hit_final` (43 ticks), a busca começa automaticamente se houver munição. Os dois botões antecipam o gesto. A flecha só aparece na mão na fase de retirada.

Flow MCP, projeto HighwoodHUD, gerou os ícones 2048×2048 com transparência. Os anéis saem de `tools/art/hud_art.py`. O projeto aberto no Edge gerou o conjunto HighwoodMaterials com referências dos ícones e da aljava. O script tools/highwood-materials.ps1 amostra quatro materiais de 16×16 e uma moldura de 32×32. A lateral direita é o espelho da esquerda. Os originais entram diretamente na GUI. O estudo HighwoodStudy 01 orientou a arte nativa de 16 px da aljava em `tools/highwood-art.cjs`. O atlas highwood_materials de 64 px inclui o texel branco usado pelas peças sem textura. Os efeitos reutilizam fogo, gelo e teia do Minecraft e texturas de efeitos do mod. Não é necessário instalar um pacote externo.

## Verificação local

A partir da raiz, em PowerShell, com JDK 21 e cache do Gradle disponível.

```powershell
$model = "$HOME/OneDrive/Documentos/animações/arco.bbmodel"
node tools/verify-assets.js $model arco
.\gradlew.bat --offline :build :prepareClientRun
node tools/testing/verify-production-jar.js
.\tools\testing\verify-highwood.ps1
$out = (New-Item -ItemType Directory -Force build/highwood).FullName
.\tools\testing\run-client-check.ps1 -WorldPath '.\run\saves\New World' -Fixture HighwoodBowCheck -OutputRoot $out
$dir = (Get-ChildItem $out -Directory -Filter 'fightingarts-client-check-*' | Sort-Object CreationTime -Descending | Select-Object -First 1).FullName
.\tools\testing\highwood-sheets.ps1 -Run $dir
```

A comparação com o modelo verifica rig, tempos e canais exportados. O primeiro teste de JAR exclui classes e comandos de teste. O segundo compara os 13 recursos no arquivo, as assinaturas do Flow, as dimensões, a amostra de transparência e paleta e os 16 pares de mensagens em 37 entradas por idioma. O cliente integrado usa apenas uma cópia do mundo. Cada execução deixa `check-output.log` e `screenshots` em `build/highwood/fightingarts-client-check-*`. O número final em cada PNG é o tick efetivo do teste.

## Validação de 16/12/2026

O Gradle e as verificações de modelo e de produção passaram com 34 clipes e 13 recursos conferidos no JAR. Se faltarem dependências no cache, execute `.\gradlew.bat :build :prepareClientRun` com acesso à rede antes da verificação offline.

- Artefato `build/libs/fighting-arts-0.1.0.jar`, SHA-256 `A04713A94700217A7477982B8AB312E78FC6056EF297B640B3378CFE4D017D6A`.
- O cliente integrado registrou `FA-REVIEW PASS Highwood Bow` em uma cópia de New World. A pasta `build/highwood/fightingarts-client-check-69c274feffe543b38b58395364193d2e/` contém `check-output.log`, 81 capturas em `screenshots/` e a seleção `revision.png`. Alguns quadros intermediários não foram capturados.
- O teste cobriu 48 casos elementais, movimento das aranhas, dano do gelo, 720 flechas de chuva sem recarga por acerto direto, custos, recusa sem consumo e abastecimento pelo clique no slot da aljava em modo de ataque.
- O gancho passou pela sequência de voo, impacto no bloco, tração sem gravidade e soltura. O teste conferiu o impulso vertical e a restauração da gravidade ao saltar, sem medir o ápice exato. As capturas T1244 e T1252 mostram a linha presa ao mesmo bloco durante a tração e depois da soltura.
- A revisão visual incluiu o arco guardado, a diferença entre repouso e mira, os efeitos diante das nuvens e o seletor. Os materiais e a moldura vieram do projeto aberto no Flow pelo Edge, com `highwood_flow.png` e `highwood_quiver.png` como referências.
- O teste automatiza ações, simula o segundo ocupante e usa uma câmera local. Controles físicos, áudio sob latência e sincronização em duas máquinas continuam no roteiro manual abaixo.

## Histórico da rodada de 14/12/2026

- Gradle, perfil Arco e as duas verificações do JAR passaram. O modelo corresponde aos 34 clipes e ao rig exportados. O artefato de produção é `build/libs/fighting-arts-0.1.0.jar` (SHA-256 `02279D709C3CDAE8C0F5CA2AFE28EFAF10E2143C05D1508C49CB9D35BF88829F`).
- `HighwoodBowCheck` passou em cópia do mundo. Conferiu a receita, seis pilhas serializadas, encantamentos, rejeições sem perda, gasto físico de 3 e 8 flechas, três acertos no mesmo alvo, queda, terreno, atribuição e 48 casos elementais. Verificou os seis setores da roda e o centro, troca de alvo por distância, reflexão, tração imediata, dois ocupantes e recuperação automática.
- A chuva criou 720 flechas com colisão individual em 12 segundos. Naquela versão a chuva ainda recuperava energia por acerto. A Suprema acertou através da parede no tick 60 e reduziu a vida de 500 para 436, depois para 424. O recuo medido foi de 3,00 blocos sem obstáculo e de 1,20 com a parede.
- As 86 capturas e o log estão em `build/highwood/fightingarts-client-check-e40ad548ce0c40689e8cdc393080b850/`. Consulte `archery.png` para montagem e leque, `native.png` para a GUI sem redimensionar, `movement.png` para as poses, `combat.png` para a Suprema, chuva, seletor e gancho e `awakening.png` para o Despertar. Cada quadro original fica em `screenshots/`.
- O teste usa chamadas diretas de ações e de ciclo de vida, relógios acelerados para expiração, um segundo ocupante simulado e câmera de observador local. O roteiro abaixo cobre a sessão de rede real, os controles físicos e a validação dos sons sob latência. A mira inicial em primeira pessoa usa a projeção do último quadro da mão para compensar a diferença entre o campo de visão do item e o do mundo. A previsão física continua no ponto de disparo do servidor.
- Para compilar o trabalho local, foi preciso completar a sobrecarga de `KungFuWater.cloud` que recebe o raio. O caminho com dois argumentos conserva 1,28. Esta rodada exercitou apenas o Arco.

## Roteiro de dois clientes

1. Use uma cópia do mundo, a mesma compilação nas duas máquinas, um cliente em português e outro em inglês. Equipe A e mantenha B fora do modo. Faça B chegar no meio de uma puxada, durante o Despertar e após um lançamento de gancho. Compare aljava, transferência para a mão, flecha, corda e retorno da câmera.
2. A lança uma corda de sete blocos numa parede alta e solta com Shift. B prende na parte inferior com o botão direito. A entra acima. Aproximem-se com W/S, tentem cruzar, soltem em ordens opostas e removam a âncora. Confiram posição, queda e desaparecimento nos dois clientes.
3. Com latência habitual e depois elevada, disparem antes e depois do fim dos 30 s de marca. Usem a chuva até acabar a energia e confiram a continuidade, o primeiro disparo no tick 45 e os relógios. Alternem guarda G, mira, Q e clique para prender à corda durante a puxada. Verifiquem ausência de disparos duplicados, retorno do cursor e seleção preservada.
4. Com PvP desligado, depois na mesma equipe sem fogo amigo, comparem contato, fumaça, raio, teia e queda. Repitam com animal domesticado e em área protegida. Ativem PvP entre adversários e repitam, incluindo obstáculo na corrente elétrica.
5. Façam uma eliminação direta e outras por fogo, fumaça, queda, aranha e rastro após A iniciar outra ação. Confiram vítima, autor e causa nos dois idiomas. Comparem com uma morte ambiental sem vínculo. Confiram também o salto com Espaço. Repitam após troca de dimensão, morte, reconexão e remoção da aljava para verificar a limpeza.

## Mestre

Araúna ensina este estilo (`difficulty` 0.5). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `HighwoodArts`.

| Missão | Libera | Prova |
| --- | --- | --- |
| Corda e Couro | o estado Simples |  |
| Alvo Que Não Respira | a defesa |  |
| O Que Se Move Entre os Troncos | skill 4 |  |
| De Galho em Galho | o estado Comum |  |
| A Revoada | skill 1 | ondas |
| As Quatro Estações | skill 2 |  |
| Folha Seca, Folha Molhada | skill 3 |  |
| Caça e Caçador | o despertar | batalha |
| Seiva | skill 5 |  |
| Rastro | skill 6 |  |
| O Coração da Árvore | skill 7 | batalha |
| A Outra Sentinela | o título de mestre |  |
