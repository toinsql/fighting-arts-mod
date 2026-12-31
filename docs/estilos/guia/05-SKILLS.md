# 5. Skills

Arquivo: `src/main/java/fightingarts/<Nome>Skills.java`. A metade de cima ("AS SKILLS. Mexa aqui") é sua. A de baixo ("O MOTOR") já cuida de energia, recarga, combo, fila de teclas, rede e limpeza.

## 5.1 O que acontece quando a tecla é apertada

```text
<Nome>Client.keys   cliente avisa só o número da tecla
<Nome>Skills.input  servidor confere: modo certo, vivo, energia, recarga, não está defendendo
begin               gasta energia, marca recarga, avisa todo mundo (Status)
advance             todo tick chama a sua skill com age = 0, 1, 2...
a sua skill         no tick certo: procura alvos, hit(...), fx(...), sound(...)
end                 acabou
```

## 5.2 A tabela de números

Fica em `<Nome>.java`. Você muda os números lá e o teste, o clipe da HUD e a recarga acompanham.

```java
new Move(35, 150)                       // energia 35, recarga 150 ticks = 7,5 s
static final int THRUST_AT = 11;        // acerta no tick 11 = 0,55 s
THRUST_POWER = {3.6, 5}                 // 3,6 vezes o dano da arma. Desperta: 5
TICKS {22, 22}                          // a skill inteira dura 22 ticks {normal, desperta}
```

`TICKS` tem que ser maior que o último tick em que ela acerta.

## 5.3 As sete receitas que já vêm prontas

| Tecla | Método | Tipo | Use quando a ficha diz |
| --- | --- | --- | --- |
| 1 | `wave` | projétil que voa sozinho | corte que voa, bola, lâmina de vento |
| 2 | `thrust` | carrega e pega tudo numa linha | estocada, raio, tiro reto |
| 3 | `blast` | em volta do jogador | batida no chão, giro, explosão |
| 4 | `leap`, `dive` | salto mirado e mergulho | todo estilo tem |
| 5 | `flurry` | vários golpes andando | rajada, sequência |
| 6 | `chant` | apoio e controle, sem dano | dormir, curar, prender |
| 7 | `finish` | prepara e estoura grande | golpe final |

Para trocar o que uma tecla faz, mude o **corpo** do método ou troque qual método o `advance` chama. Não mude o número das teclas.

## 5.4 As ferramentas

| Chamada | Faz |
| --- | --- |
| `around(p, centro, raio)` | lista quem está em volta |
| `line(p, de, ate, grossura)` | lista quem está no caminho |
| `clip(p, a, b)` | até onde dá para ir sem bater em bloco |
| `BasicArea.reached(p, golpe, avanço, done)` | alvos do golpe comum, inclusive dentro de mato |
| `hit(p, e, dano, "2")` | dá o dano. Devolve `false` se não pegou (defendeu, aliado, imune). O texto é o fim da mensagem de morte |
| `shove(e, vetor)` | empurra |
| `gather(e, lugar)` | tira o empurrão do dano e segura o alvo ali. Use em **todo golpe que não é o último** de uma sequência |
| `stun(p, e, ticks, true)` | atordoa. `true` = ainda pode ser empurrado. Só os 2 primeiros da sequência seguram |
| `slow(e, ticks, nivel)` | lentidão |
| `still(p)` | o jogador não anda neste tick |
| `propel(p, vetor)` | joga o próprio jogador |
| `fx(p, Effect.X, duração, n, de, ate)` | manda desenhar. `Vec3.ZERO` em `de` = segue o jogador |
| `sound(p, lugar, SoundEvents.X, volume, tom)` | som. Tom menor = mais grave |
| `CombatFeedback.frame(p, Kind.X, ponto, direção)` | fotogramas de impacto. `signature` no lugar de `frame` só no maior golpe |
| `done.clear()` | permite acertar o mesmo alvo de novo no golpe seguinte |

## 5.5 Escrever uma skill nova, passo a passo

Exemplo: tecla 3 vira um puxão. Todo mundo na frente vem para perto.

```java
private void blast(ServerPlayer p, int age, double power) {
    if (age != BLAST_AT) return;                                  // 1. só no tick do golpe
    Vec3 way = Vec3.directionFromRotation(0, p.getYRot());        // 2. direção
    fx(p, Effect.BLAST, 24, 0, p.position(), new Vec3(BLAST_RADIUS, 0, 0));   // 3. desenho
    sound(p, p.position(), SoundEvents.TRIDENT_RETURN, 1, .7f);   // 4. som
    for (var e : line(p, p.getEyePosition(), clip(p, p.getEyePosition(), p.getEyePosition().add(way.scale(8))).getLocation(), 1.6)) {
        if (!hit(p, e, power * BLAST_POWER[awake ? 1 : 0], "3")) continue;    // 5. dano, sempre com o if
        shove(e, p.position().subtract(e.position()).multiply(1, 0, 1).scale(.22).add(0, .2, 0));   // 6. o que faz com o alvo
        stun(p, e, 12, true);
    }
}
```

Depois:

1. Ajuste o clipe `skill3` nas poses para combinar com um puxão (passo 3).
2. Ajuste o desenho em `<Nome>Fx.blast` (passo 7).
3. Se você inventou um texto novo em `hit(..., "puxao")`, ponha `death.attack.fightingarts.<id>_puxao` em `src/main/resources/assets/fightingarts/lang/pt_br.json` e `en_us.json`, com `%1$s` = quem morreu e `%2$s` = quem matou.
4. Se a skill deixou de dar o que o teste espera (por exemplo parou de dar dano), arrume o passo dela em `tools/testing/<Nome>Check.java`.

## 5.6 Combo entre skills

Já funciona sozinho: skill que **acertou** pode virar outra a partir de `leaveAt`, a que **errou** vai até o fim. Tecla apertada até 0,4 s antes espera a vez. Você só mexe em:

- `leaveAt` em `<Nome>.java`: o tick em que cada skill libera a próxima. Regra: último impacto + 2 a 4.
- `fliesAlone`: skills que podem emendar mesmo sem acertar (projétil e apoio).

## 5.7 Coisas que duram além da skill

Área no chão, marca no inimigo, invocação. Guarde num campo da classe, avance dentro de `tick` (roda sempre) e **limpe em `leave`** (sai do estilo, morre, desconecta, troca de dimensão, perde a arma) e em `reset`. Se não limpar em `leave`, fica para sempre no mundo.

Quem entra perto depois só recebe o `Status`. Se a coisa precisa aparecer para quem chega, ponha no `Status` e não só num `Fx`.

## 5.8 Pronto quando

- [ ] Cada tecla faz o que a ficha diz, nos dois modos.
- [ ] Todo `hit` está dentro de um `if`.
- [ ] O raio do desenho é o mesmo do dano.
- [ ] `<Nome>Check` passa ([10-TESTES.md](10-TESTES.md)).
