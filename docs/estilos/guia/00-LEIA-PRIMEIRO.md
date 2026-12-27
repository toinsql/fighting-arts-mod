# Criar um estilo de luta: leia primeiro

Este guia é para uma IA (ou pessoa) que nunca viu este mod. Siga na ordem, sem pular. Você não começa do zero: um comando cria um estilo inteiro que já compila e já luta, e você troca as peças.

## O caminho

| Passo | Arquivo | O que sai dele |
| --- | --- | --- |
| 1 | [01-FICHA.md](01-FICHA.md) | O estilo descrito, com números |
| 2 | [02-GERAR-O-ESQUELETO.md](02-GERAR-O-ESQUELETO.md) | Um estilo que compila e funciona |
| 3 | [03-ANIMACOES.md](03-ANIMACOES.md) | Guarda, golpes e skills com a cara do estilo |
| 4 | [04-ARMA-E-PRIMEIRA-PESSOA.md](04-ARMA-E-PRIMEIRA-PESSOA.md) | Arma certa na mão, guardada e em primeira pessoa |
| 5 | [05-SKILLS.md](05-SKILLS.md) | O que cada tecla faz |
| 6 | [06-SKILLS-DA-ESGRIMA.md](06-SKILLS-DA-ESGRIMA.md) | Exemplos prontos para copiar ideias |
| 7 | [07-EFEITOS-E-VISUAL.md](07-EFEITOS-E-VISUAL.md) | Efeitos, impacto, som, cores da tela, ícones |
| 8 | [08-DESPERTAR-E-ENTRADAS.md](08-DESPERTAR-E-ENTRADAS.md) | Cenas de entrada e despertar |
| 9 | [09-EQUILIBRIO-E-COMBOS.md](09-EQUILIBRIO-E-COMBOS.md) | Números justos contra os outros estilos |
| 10 | [10-TESTES.md](10-TESTES.md) | Prova de que funciona |
| 11 | [11-ERROS-QUE-JA-ACONTECERAM.md](11-ERROS-QUE-JA-ACONTECERAM.md) | O que não repetir |
| 12 | [12-CONFERENCIA-FINAL.md](12-CONFERENCIA-FINAL.md) | Lista para marcar antes de entregar |

O texto para colar em outra IA está em [PROMPT.md](PROMPT.md).

## Regras que valem sempre

1. **Trabalhe numa branch** `estilo-<id>`. Nunca mande nada para a `main`. Quem libera a `main` é o Toin.
2. **Não mude os outros estilos.** Você só edita os arquivos do seu estilo. Nos arquivos comuns, o gerador já fez tudo.
3. **O servidor manda.** Dano, energia, recarga e alcance ficam em `src/main/java/fightingarts/<Nome>Skills.java` e `<Nome>.java`. O cliente (`client/`) só desenha.
4. **Golpe e skill mexem só tronco e braços.** As pernas ficam no próprio ciclo, parado ou andando. As exceções são salto, mergulho e cenas de entrada.
5. **Não invente o estilo.** A ideia vem da ficha que o Toin preencheu. Se faltar uma escolha grande, pergunte. Se for detalhe, escolha e anote.
6. **Não diga que testou o que não testou.** Compilar não prova que ficou bonito: olhe as imagens.
7. Não crie arquivo de textura, som ou shader novo se der para usar o que existe. O passo 7 lista o que existe.

## Palavras deste guia

- **id**: o nome do estilo em minúsculas, como `lanca`. **Nome**: `Lanca`. **MAIÚSCULO**: `LANCA`. Quando o guia escreve `<Nome>Skills.java`, no seu estilo é `LancaSkills.java`.
- **tick**: 1/20 de segundo. 20 ticks = 1 segundo. O clipe conta em segundos, o servidor em ticks: `segundos = ticks / 20`.
- **age**: quantos ticks passaram desde que a skill começou.
- **unidade**: 1/16 de bloco. O jogador tem 32 de altura.
- **Simples, Comum, Despertado**: os três modos, teclas F, X e V. As skills são as teclas 1 a 7.
- **TROCAR**: marca nos arquivos gerados que mostra onde é a sua vez. Decida e apague a palavra.

## O que instalar

Java 21, Python 3.10 ou mais novo, e duas bibliotecas: `python -m pip install numpy pillow`. Os comandos são rodados na pasta do projeto, a que tem `build.gradle`. No Windows use `gradlew.bat` onde aparecer `./gradlew`, e `py` se `python` não existir.
