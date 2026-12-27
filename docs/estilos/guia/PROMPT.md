# Texto para colar em outra IA

Abra o projeto do mod na outra IA (Codex, Claude Code, OpenCode, Antigravity ou parecida, que consiga ler arquivos e rodar comandos). Escreva a ideia do estilo no lugar marcado e cole tudo.

```text
Você vai criar um estilo de luta novo para o mod de Minecraft Fighting Arts, que está nesta pasta.

O ESTILO QUE EU QUERO:
<<< escreva aqui: a arma, a ideia, as cores, as skills que você já imaginou, no que ele é bom e no que é ruim >>>

COMO TRABALHAR:
1. Leia inteiro docs/estilos/guia/00-LEIA-PRIMEIRO.md. Depois faça os passos 01 a 12, na ordem, lendo cada arquivo inteiro antes de começar o passo.
2. No passo 01, preencha a ficha com o que eu disse e me mostre. Se faltar uma escolha grande, pergunte tudo de uma vez. Espere meu ok e só então continue.
3. Trabalhe na branch estilo-<id>. Nunca envie nada para a main e nunca mude os outros estilos.
4. Crie o estilo com tools/estilos/novo_estilo.py. Não registre nada na mão.
5. Depois de cada mudança de pose, rode animar.py e ver_poses.py e olhe as imagens antes de continuar.
6. No fim de cada passo, marque a lista "Pronto quando" e só siga se tudo estiver marcado. Faça um commit por passo.
7. Se um comando der erro, leia a mensagem inteira e o arquivo 11. Não apague teste, não invente outro caminho e não esconda o erro.
8. Se você não conseguiu testar alguma coisa, diga. Não escreva que testou.
9. No fim, entregue o texto do passo 12 e me pergunte se pode ir para a main.

Fale comigo em português simples.
```

Se a IA não consegue rodar comandos (só conversa), mande para ela os arquivos `docs/estilos/guia/*.md`, `tools/estilos/modelo/` e a ficha. Ela escreve os arquivos e você roda os comandos do passo 2 e do passo 10.
