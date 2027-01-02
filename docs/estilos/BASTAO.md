# Bastão · Coração da Serra

O Bastão da Serra (`fightingarts:bastao_arma`) vai sozinho no primeiro encaixe de estilo. F abre o Simples, X o Comum e V desperta, com as mãos vazias. O elemento é terra, e toda pedra que aparece é o bloco de verdade daquele chão.

Ele bate um pouco mais longe que uma espada, vive no ar e levanta cobertura para os amigos. Sofre contra quem fica longe: fora a 2 e a 5, tudo dele é de perto.

O bastão fechado cabe na mão. Ele abre, estica, fecha e engorda conforme o golpe, e isso está na trilha de cada clipe (`staff` em `styles/bastao_timing.json`).

## A Crosta

| O quê | Como |
| --- | --- |
| Ganhar | O terceiro clique, a 3 e o mergulho batem no chão e arrancam um **anel** dele. Cabem três. Desperto, o clique e o mergulho arrancam dois |
| Segurar | Cada anel segura 26% de um golpe recebido e quebra |
| Gastar | Com três anéis, a próxima skill (1, 2, 3, 5 ou 7) gasta todos e sai **Pesada**: 25% mais dano e o efeito daquele chão |
| Perder | Os anéis caem depois de 25 s |

| Chão | A skill Pesada também |
| --- | --- |
| Pedra e ardósia | joga mais alto e atordoa meio segundo |
| Terra e grama | cura 1 coração dele e dos aliados por alvo |
| Areia | cega e deixa lento |
| Gelo e neve | quase para o alvo |
| Madeira | devolve energia |
| Nether | põe fogo |

## Controles e valores

Dano em vezes o dano da arma. Tempos em segundos. Os números moram em `Bastao.java`.

| Tecla | Técnica | Energia | Recarga | Resultado |
| --- | --- | ---: | ---: | --- |
| Clique | Um lado, o outro, e no chão | 0 | | 0,85, 0,9 e 1,4. Alcance 4,1 blocos, e 4,4 no terceiro |
| 1 | Giro no Mastro | 40 | 9 | Finca o bastão e chuta girando em volta: 0,7, 0,7 e um coice de 1,3 que o lança para a frente. Agachado ele fica. Desperto: mais uma volta, cada uma com um anel de colunas mais longe, e o coice vale 1,6 |
| 2 | Quique | 24 | 1,2, contados de quando o bastão volta | Joga no chão, quica no alvo e volta: 1,3. Sem o bastão ele não ataca. Desperto: passa por até cinco, 0,9 cada, e a terra segura todos até ele pegar o bastão. Aí a terra fecha: 1,5 |
| 3 | Bate-Estaca | 45 | 10 | Pula em cima do alvo e abre o bastão nele: 2,7, e 1,2 em volta. Desperto: enterra o alvo, 1,5, e a terra explode embaixo, 2,1 |
| 4 | Salto com Vara | 20 ou 1 carga | 4,5 | Na queda o bastão vira hélice e ele plana para onde olha. Agachar solta. O clique mergulha: 2,2. Dá para usar 2, 3 e 5 planando |
| 5 | Pedreira | 85 | 20 | Só desperto. Seis blocos pulam do chão e ele rebate: cinco de 0,9 e um grande de 2,7 |
| 6 | Obra | 60 | 22 | Só desperto. Olhando para a frente, paredão de 7 por 5 com escada, e 0,9 em quem estiver ali. Olhando para baixo, torre de 16 blocos que sobe com ele e com quem estiver junto. Agachado, escudo de seis placas nele e três em cada aliado: cada placa segura 38% de um golpe. Apertar de novo agachado atira as placas, 0,5 cada |
| 7 | Coluna do Mundo | 180 | 90 | Só desperto. O bastão cresce até 15 blocos com ele em cima, e tomba para onde ele olhar: 8,5 em toda a linha e em 4,6 blocos na ponta. Lá em cima ele leva 40% do dano |

Os blocos da 6 duram 12 s, quebram na mão sem dar item e voltam para o chão sozinhos, também depois de uma queda do servidor (`BastaoWorks`). Quem estava em cima desce sem se machucar. Só entram onde havia ar ou mato, e respeitam área protegida.

## Combos

1. **Comum:** clique, clique, clique, 3, 1. A 3 deixa todo mundo perto e a 1 gira no meio deles.
2. **No ar:** 4, plana, 2, clique. Joga o bastão de cima, pega de volta e mergulha.
3. **Desperto:** três cliques, 3, e a 7 Pesada na linha de quem ainda está no ar.

## Criaturas

O saqueador pode nascer com ele. A lista é `STAFF`, em `MobTechnique.java`: bastonada, mastro, quique, estaca e salto.

## Autoria

As poses e a trilha do bastão em `tools/art/bastao_poses.py`, os ícones, o item e a pele do bastão em `tools/art/bastao_art.py`, os sons em `tools/art/sons/bastao.py`. No cliente: `BastaoModel` é o bastão, `BastaoStage` são as pedras, `BastaoFx` são as luzes e a poeira. Como mudar cada parte: [guia](guia/00-LEIA-PRIMEIRO.md).

## Mestre

Gonçalo Serra, O Eremita da Montanha, ensina este estilo (`difficulty` 0.66). As regras gerais estão em [Mestres, missões e dojos](guia/13-MESTRES.md); os golpes ficam em `BastaoArts`, o desenho em `client/BastaoLook` e o lugar em `BastaoDojo`.

O duelo é com o eremita. Na força total luta **a Serra**, um colosso de blocos de verdade montado em `BastaoLook`: arranca o chão, joga pedras e varre a arena com o braço. O coração aceso no peito bate, e cada **batida** é um anel que se pula. As colunas que ela ergue servem de abrigo.

| Missão | Libera | Prova |
| --- | --- | --- |
| Um Pau É um Pau | o estado Simples | |
| Socar o Pilão | a defesa | |
| Carregar Pedra | skill 4 | |
| O Gavião não Bate Asa | o estado Comum | |
| A Ponte Estreita | skill 1 | discípulo |
| Degelo | skill 2 | ondas |
| Uma Cerca para Ninguém | skill 3 | |
| O Silêncio Acaba | o despertar | batalha |
| No Compasso | skill 5 | |
| Um Teto na Chuva | skill 6 | |
| Quando a Serra Acorda | skill 7 | batalha |
| O Novo Zelador | o título de mestre | |
