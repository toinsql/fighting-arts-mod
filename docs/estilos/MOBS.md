# Estilos de luta para mobs

A IA roda no servidor. A seleção de alvo continua com a criatura. Quando o alvo está vivo, é atacável e está a menos de 32 blocos, um Goal com prioridade -10 assume movimento, olhar e salto. Ele devolve o controle ao perder o alvo. Criaturas com IA própria fora do GoalSelector podem precisar de integração específica.

O servidor sorteia o estilo na primeira entrada elegível e salva a escolha no mob. O valor `off` impede um novo sorteio ao recarregar o chunk. A energia, cargas, efeitos e recargas da IA duram enquanto a entidade está carregada. A escolha manual pode ser feita no nascimento.

```mcfunction
/summon minecraft:husk ~ ~ ~ {NeoForgeData:{fightingarts_style:"kungfu"}}
```

## Regras do servidor

Procure `fightingarts-server.toml` nos arquivos de configuração do servidor ou em `serverconfig` do mundo. O arquivo é gerado pelo NeoForge. Os tempos abaixo estão em ticks, com 20 ticks por segundo na velocidade normal.

| Opção | Padrão | Uso |
| --- | ---: | --- |
| enabled | true | Ativa a IA |
| spawnChance | 0.12 | Probabilidade por mob elegível, de 0 a 1 |
| damageScale | 1.0 | Multiplicador do dano base das técnicas dos mobs |
| defenseChance | 0.56 | Chance de considerar guarda ao perceber ameaça |
| parryPrecision | 0.36 | Chance de sincronizar a guarda com o impacto anunciado de outro lutador |
| awakeningHealth | 0.55 | Fração de vida para despertar sob pressão |
| awakeningCharge | 5 | Acertos necessários, com dois pontos por parry |
| awakeningTicks | 500 | Duração do despertar |
| dashCooldown | 38 | Intervalo entre esquivas |
| energyPerSecond | 12 | Recuperação em combate fora da guarda e dos golpes |
| skillMasks | 255 | Máscara por estilo, um bit por tecla de 1 a 8 |

Em `[skillMasks]`, use por exemplo `santoryu = 15` para liberar as teclas 1 a 4, ou `kungfu = 0` para manter apenas o básico, defesa, esquiva e despertar. Variantes da mesma tecla recebem a mesma permissão. Cada técnica mantém sua própria recarga.

O lutador pode antecipar o despertar quando o rival está vulnerável ou abaixo de 35% de vida. Precisa de carga e de uma janela para preparar a transformação. A defesa frontal custa 35, a janela de parry dura dois ticks e o desarme dura 26. A esquiva procura espaço livre e chão. Atordoamento e restrições de movimento interrompem o combate. O mod respeita a imunidade de controle de `#fightingarts:unshaken` e exclui seus membros do sorteio.

## Datapacks

Adicione tipos em `data/fightingarts/tags/entity_type/fighters/<estilo>.json`. Se houver várias tags, o sorteio tem peso igual entre os estilos disponíveis. Recarregue o datapack e invoque uma criatura nova. Use `replace` para substituir uma lista inteira.

```json
{
  "replace": false,
  "values": [
    {"id": "meumod:duelista", "required": false}
  ]
}
```

| Estilo | Tipos elegíveis por padrão |
| --- | --- |
| kungfu | zombie, husk |
| santoryu | wither_skeleton, zombified_piglin |
| enxada | drowned, illagerinvasion:basher |
| materia | zombie_villager |
| highwood | skeleton, stray |
| esgrima | vindicator, illagerinvasion:marauder |

## Integração Java

Use a thread do servidor. `MobStyles.assign(mob, StyleId.ESGRIMA)` define e salva o estilo. `MobStyles.assign(mob, null)` desativa para aquela criatura. `MobStyles.style(mob)` consulta a atribuição carregada. Registre o listener no barramento do jogo.

```java
NeoForge.EVENT_BUS.addListener((MobStyles.Decision e) -> {
    if (!e.mob.getTags().contains("sentinela")) return;
    e.scores.computeIfPresent("guard", (id, score) -> score * 1.6);
    if (e.energy < 60) e.scores.remove("dash");
    if (e.awakened) e.scores.computeIfPresent("silencio", (id, score) -> 200.0);
});
```

O evento também expõe `target` e `style`. A maior pontuação positiva ganha. Remova entradas para vetar opções. Chaves novas são ignoradas. Se nenhuma opção for válida, o mob procura posição. Altere somente as pontuações dentro do evento. Para trocar a atribuição durante a luta, agende a alteração fora da iteração dos objetivos.

Consulte [MobTechnique.java](../../src/main/java/fightingarts/MobTechnique.java) para os identificadores, custos, alcance, preparo e recarga. As opções adicionais são `guard`, `dash` e `awaken`.

## Diferenças em relação ao jogador

As seis listas têm 52 ações incluindo básicos. São adaptações para o corpo e a IA do mob, com gestos vanilla, efeitos de partículas e dano do próprio atacante. O arco usa flechas físicas. As outras técnicas usam mira antecipada, alcance, visibilidade e pulsos contra o alvo selecionado. Movimentos longos e cinemáticas são condensados. O gancho e o retorno viram impulsos, o ricochete vira um segundo disparo e o corvo vira uma sequência de impactos. O domínio e as raízes aplicam controle temporário. Os mobs não recebem inventário de jogador, câmera, modelos corporais de jogador, invocações permanentes ou edição de terreno.

## Testes

Rode `bash gradlew :runQa -Pfixture=MobKitCheck` para a matriz de habilidades e `bash gradlew :runQa -Pfixture=MobDuelCheck` para o duelo. A arena usa um mundo plano descartável, 120 PV por lutador e alvos mútuos. Com `FA_RECORD=1`, o teste reduz a taxa de ticks, acompanha os dois lutadores, salva quadros em `run/qa/screenshots` e registra vida, energia e ações em `FA-FRAME`. No GitHub, confira a linha `FA-REVIEW PASS` em cada run.log.
