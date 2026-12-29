# Livro de Maestria

Pressione **M** fora de menus para ver o estilo equipado, mesmo fora de combate. A tela acompanha a troca de equipamento. A espiral mostra somente o próximo desbloqueio. O painel ao lado informa o objetivo e o progresso da missão.

## Equipamento

Use os espaços de armas do inventário para montar um conjunto de cada vez. Remova o conjunto anterior antes de trocar de estilo. Você pode carregar armas de outros estilos na mochila, mas o conjunto completo bloqueia o uso dessas armas nas duas mãos, mesmo no criativo e fora do combate. Itens sem estilo continuam disponíveis.

| Estilo | Conjunto |
| --- | --- |
| Santoryu | Três espadas comuns |
| Akker | Uma enxada |
| Lâminas de Matéria | Duas lâminas de matéria |
| Kung-Fu | Pergaminho de Kung-Fu |
| Arco da Mata Alta | Arco e aljava da Mata Alta |
| Esgrima | Uma lâmina de esgrima |

Uma espada de ferro sozinha serve para Esgrima. Três espadas comuns formam o Santoryu. Lâminas de Matéria e armas exclusivas de Esgrima, como a Bengala-Florete, ficam fora desse trio. Se um conjunto antigo misturar essas categorias, retire as armas e monte um conjunto válido.

## Modo admin

O comando pessoal `/fightingarts admin` exige permissão de nível 2. Também aceita `on` e `off`. O modo libera o uso de armas de outros estilos, mantém os medidores de energia e despertar em 100% e renova o tempo do despertar ativo. As regras de composição do kit, de recarga e de maestria continuam valendo. O modo termina ao desconectar ou perder a permissão. O comando não concede progresso de maestria.

## Trocas

Fora do modo de combate, interaja com um bibliotecário adulto disponível. Cada pergaminho custa um livro na mão principal e uma unidade do ingrediente na mão secundária. Use o pergaminho no ar. A leitura repetida preserva o item e o progresso. Guarde o pergaminho de Kung-Fu para equipá-lo.

| Estilo | Ingrediente | Técnicas |
| --- | --- | --- |
| Santoryu | Barra de ferro | 7 |
| Akker | Trigo | 8 |
| Lâminas de Matéria | Fragmento de ametista | 7 |
| Kung-Fu | Bambu | 6 |
| Arco da Mata Alta | Pena | 7 |
| Esgrima | Barra de ouro | 7 |

A maestria é individual e persiste na morte. Quem já tinha a técnica 5 ou superior mantém o despertar e as técnicas anteriores. O criativo ignora os requisitos de maestria. Equipamento, postura, energia e recarga continuam valendo. Use X para o modo comum, F para o simples e V para despertar. O Kung-Fu permite as quatro primeiras técnicas no modo comum.

## Treino

A leitura libera a técnica 1. Mantenha o estilo ativo durante a prova. O jogo precisa atribuir o abate ao jogador.

| Desbloqueio | Prova |
| --- | --- |
| Técnica 2 | Derrote 3 monstros |
| Técnica 3 | Derrote 5 monstros à noite |
| Técnica 4 | Derrote 6 monstros abaixo de Y 0 |
| Despertar | Faça 3 defesas perfeitas contra monstros |

Após a prova, encha a barra e pressione **V** no modo comum, com os pés no chão. No primeiro despertar, use os ataques básicos para cumprir o próximo objetivo. As versões comuns das quatro técnicas continuam disponíveis no modo comum. Cada missão a seguir exige o modo desperto e libera uma técnica por vez.

| Desbloqueio | Prova no modo desperto |
| --- | --- |
| Técnica 1 desperta | Derrote 2 monstros |
| Técnica 2 desperta | Derrote 4 monstros à noite |
| Técnica 3 desperta | Faça 2 defesas perfeitas contra monstros |
| Técnica 4 desperta | Derrote 5 monstros abaixo de Y 0 |
| Técnica 5 | Derrote 6 monstros |
| Técnica 6 | Derrote 6 monstros no Nether |
| Técnica 7 | Derrote 10 monstros |
| Técnica 8 de Akker | Derrote 8 monstros no Nether |

O número de técnicas aprendidas fica em 4 durante a prova e o despertar dos quatro golpes. O progresso de cada prova é salvo separadamente por estilo. As duas posturas de Kung-Fu compartilham o desbloqueio do mesmo número. As Lâminas de Matéria usam o identificador da técnica, mesmo quando a postura troca a tecla.

## Integração NeoForge

Use a API pública de `fightingarts.Mastery` na thread do servidor. Registre os eventos em `NeoForge.EVENT_BUS`. Um NPC próprio pode entregar `Mastery.scroll(style)` ou ensinar diretamente com `Mastery.learn(player, style)`. Cancele `Offer` antes da cobrança para desativar a troca padrão. Ajuste `Hint.key` para explicar onde encontrar o novo mestre. Forneça as traduções das chaves usadas pelo seu mod.

```java
@SubscribeEvent
public static void trade(Mastery.Offer e) {
    if (e.style == StyleId.KUNGFU) e.setCanceled(true);
}

@SubscribeEvent
public static void hint(Mastery.Hint e) {
    if (e.style == StyleId.KUNGFU) e.key = "dojo.find_master";
}

@SubscribeEvent
public static void mission(Mastery.SelectMission e) {
    if (e.style == StyleId.KUNGFU && e.stage == Mastery.Stage.BASIC && e.next == 2)
        e.mission = new Mastery.Mission("dojo.training", 3);
}
```

O campo `stage` distingue `BASIC` (técnicas comuns), `INITIATION` (prova do despertar, `next == 0`), `AWAKEN_TECHNIQUE` (versões despertas de 1 a 4) e `ADVANCED` (a partir da 5). Consulte `Mastery.awakened(player, style)` para saber se falta a prova (-1), se o jogador já a concluiu (0) ou qual foi o último golpe desperto (1 em diante).

Após cada treino validado pelo seu servidor, chame `Mastery.advance(player, StyleId.KUNGFU, "dojo.training", 1)`. A API recusa objetivos incorretos e quantidades não positivas. Cada chamada avança no máximo um nível. Consulte `rank`, `max` e `mission` para obter o estado atual. Mantenha a seleção de missão determinística e sem efeitos colaterais. Se uma condição externa mudar as instruções, chame `Mastery.sync(player)`. O progresso de uma chave não vale para outra.

## Verificação

Com Java 21, rode `bash gradlew :runQa -Pfixture=MasteryCheck` em ambiente gráfico. A fixture cria um mundo plano descartável. Procure `FA-MASTERY PASS`, `FA-EQUIPMENT PASS` e `FA-TRIAL PASS` no log e as capturas em `run/qa/screenshots`. Para validação manual, confira também morte, reconexão e dois jogadores com níveis diferentes.
