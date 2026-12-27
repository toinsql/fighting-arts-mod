# 9. Equilíbrio e combos

Pedido do Toin: **todo estilo pode ganhar de qualquer outro, cada um com seu lado bom e seu lado ruim, e com combos possíveis.**

## 9.1 As regras do jogo

- Energia: 200 no máximo. Cada golpe do clique devolve 2. Cada skill devolve 16 por acerto, no máximo 2 acertos por uso.
- O dano é "vezes a arma": `power * número`. Uma arma de diamante com o número padrão dá 7.
- Skill diferente que já pegou o mesmo alvo tira 12% da próxima, até o piso de 64%. Só os 2 primeiros atordoamentos seguram.
- No Simples só existe o salto, com 5 cargas.

## 9.2 Quanto cada estilo dá, medido no jogo

Dano em um inimigo sem armadura, com a arma do teste de cada estilo.

| Estilo | Comum | Desperto |
| --- | --- | --- |
| Santoryu | 1 = 25, 2 = 9, 3 = 32 | 7 = 65 |
| Enxada | 1 = 34, 2 = 15, 3 = 12 | 40, 21, 56 |
| Matéria | clique em 3 s = 31, 3 = 24 | |
| Kung Fu | 1 = 77, resto 10 a 49 | 1 = 134 |
| Esgrima | 1 = 12, 2 = 28, 3 = 18 | 7 = 55 com um golpe marcado, até 126 com seis (calculado) |

O 77 e o 134 do Kung Fu estão acima dos outros. **Não use como meta e não mexa nele** sem o Toin pedir.

## 9.3 Orçamento para o seu estilo

Em "vezes a arma". Comece aqui e só saia com motivo escrito na ficha.

| Peça | Dano num alvo | Energia | Recarga |
| --- | --- | --- | --- |
| Combo do clique inteiro | 3 a 3,6 | 0 | |
| Projétil | 1,8 a 2,6 | 20 a 40 | 3 a 8 s |
| Linha com preparo de 0,5 s | 3,5 a 4 | 45 a 55 | 10 a 14 s |
| Em volta | 2 a 2,8 | 40 a 50 | 8 a 12 s |
| Salto com mergulho | 2,2 | 20 | 4,5 s |
| Desperta, 1 a 3 | 1,3 a 1,4 vezes a normal | igual | igual |
| 5, sequência | 6 a 8,5 no total | 80 a 90 | 20 a 22 s |
| 6, apoio | 0 | 60 | 22 s |
| 7, final | 8 a 10 | 150 a 180 | 75 a 90 s |

**Trocas justas:** mais alcance, menos dano. Prende o alvo, menos dano. Preparo longo e parado, mais dano. Pega muita gente, menos em cada um. Sem recarga alta, não prende.

**A fraqueza** tem que estar nos números: arma lenta (`RECOVERY` maior), pouco alcance, pouca coisa contra quem foge, ou energia cara.

## 9.4 Combos

Escreva pelo menos dois em modo comum e um desperto. Um combo funciona quando:

1. a primeira skill **segura** o alvo (atordoa, levanta ou deixa lento);
2. a segunda alcança o alvo onde a primeira o deixou. Se a 1 empurra 5 blocos, a 2 não pode ter alcance de 3;
3. `leaveAt` da primeira libera antes do atordoamento acabar;
4. a energia dá: some os gastos. Duas skills comuns têm que caber em 200 com sobra.

Quem apanha precisa conseguir sair: a soma dos atordoamentos de um combo fica abaixo de 2 segundos.

## 9.5 Medir

`[shots:balance_<id>]` na mensagem do commit faz o jogo usar cada skill e escrever o dano no registro da execução, em linhas que começam com `[QA]`. Compare com a tabela do 9.2 e guarde os números na ficha do estilo.

A linha `BALANCE balance <id> AWAKENED 5: 44.8 damage` é a tecla 5 desperta num inimigo **que anda e é empurrado**. O `<Nome>Check` usa uma vaca parada. Se o Check passa e aqui o dano é bem menor (um pouco menor é a armadura do inimigo), os primeiros golpes estão jogando o alvo para longe dos outros: use `gather`.

## 9.6 Pronto quando

- [ ] Cada número está no orçamento, ou o motivo está escrito.
- [ ] Os combos da ficha viraram passos em `<Nome>Check` (copie "emendar 3 com 2").
- [ ] O estilo tem uma fraqueza que o adversário consegue usar.
