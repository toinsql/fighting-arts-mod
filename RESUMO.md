# Boxe · Punho da Fênix

- **Código:** branch `estilo-boxe`, commit `4e6ece8`. A entrada na `main` depende de você.
- **Jogar:** `fighting-arts-0.1.0-boxe.jar` (Minecraft 1.21.1, NeoForge).
- **Arma:** `/give @s fightingarts:boxe_arma`, no primeiro encaixe de estilo. Receita: 4 couros, lã vermelha, pó de blaze e 2 linhas. F no Simples, X no Comum, V desperta.
- **Vídeos** (com som) em `videos/`, **fotos** em `fotos/`. Ficha completa: `docs/estilos/BOXE.md`, na branch do código.

## Teclas

| Tecla | Comum | Desperto |
| --- | --- | --- |
| Clique | jab, cruzado e soco para cima | os mesmos, com as luvas em brasa |
| 1 | Shoryuken: sobe girando e leva o alvo | dentro de uma coluna de fogo, cinco golpes |
| 2 | Barragem: sete socos pesados e um direto | cada soco solta um corte de fogo que voa 14 blocos |
| 3 | Joelhada na cara: atordoa 1,5 s, náusea de 9 s | duas joelhadas e a Palma de Fogo |
| 4 | Investida costurando, imune a projétil; termina em soco. Clique no meio: gancho saltado | deixa rastro de fogo |
| 5 | | Hadouken: a bola leva quem encontra e estoura |
| 6 | | Soco no Ar: o ar racha, para, e estoura em feixe, brasas que quicam e chão quente; quem estava perto voa longe |
| 7 | | Voo da Fênix: ela agarra, sobe e despenca com todos |

## Mecânicas do estilo

- **Brasa:** cada ação que acerta acende uma de cinco brasas. Com as cinco, a próxima skill sai em chamas: 25% a mais de dano.
- **Pé Firme:** no meio de uma skill ele ignora 80% do empurrão.
- **Renascer:** por 12 s depois da Fênix, se ele fosse morrer, renasce com 40% da vida numa explosão.

**Forte em** dano de perto, atordoar e não ser empurrado. **Sofre com** alcance curto, pouca mobilidade e o Shoryuken errado, que o deixa aberto.

## Testado

- Compilou, e o `.jar` daqui é o do commit acima.
- `BoxeCheck`, 52 passos: custo, dano e tempo de cada tecla, combos, erro, brasas, Fênix, renascer e perda das luvas.
- Testes comuns, todos passaram: NextStyle, SharedBase, DeathMessage, Esgrima, MobTechnique, AwakenedSkills, HitArea, CombatFeedback, CombatContinuity e StyleWeapon. O StyleWeapon deu PASS, mas o jogo do teste não fechou sozinho.
- Fotos e vídeos de todas as skills, em primeira e terceira pessoa, mais entrada e despertar.
- Dano medido num alvo: 3 s de clique 22,4 (desperto 32). Teclas 1, 2 e 3: 20,6, 18,9 e 19,3 (despertas 28,8, 26,9 e 28,9). Teclas 5, 6 e 7: 47,8, 33,3 e 67.

## Não testado

- Dois jogadores de verdade, o modpack inteiro e PC fraco.
- Os sons foram gerados e tocam nos vídeos, mas ninguém os ouviu com ouvido humano ainda.
- Foto da HUD no modo Simples (a comum e a desperta foram vistas).
- VisualCheck, MatterCheck, DefenseCheck e WaterSightCheck já falhavam antes deste estilo, e o KungFuCheck oscila. Não rodei esses.

## Escolhas que fiz sozinho

- Nome "Punho da Fênix", a receita e as três mecânicas acima.
- Tecla 3 desperta: a "palma de fogo" do caderno virou o fim da joelhada.
- Tecla 4: corrida costurando como boxeador, em vez de um dash reto.
- Não há salto nem golpe no ar: é o estilo que menos anda.
- Mestre, missões e chefe ficaram para a outra sessão, como você pediu.
