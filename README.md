# Allen, o Alien (mod Fabric 1.21.1)

Companheire alien **não-binárie** (elu/delu) de 3 olhos, antenas 3D e biquíni, inspirade no *conceito* do mod mcfriend
(código, texturas e falas totalmente originais; o mcfriend é "All Rights Reserved").

## Compilar
Precisa de Java 21 e internet (baixa Minecraft/Fabric):

    gradle wrapper --gradle-version 8.10.2   # só na 1ª vez (não vim com gradlew)
    ./gradlew build        # jar em build/libs/allen-mod-1.0.0.jar
    ./gradlew runClient    # testar no jogo

Se o Gradle reclamar de versão, ajuste `fabric_version`/`loader_version` em `gradle.properties` (https://fabricmc.net/develop).
**O projeto não foi compilado no ambiente em que foi escrito** (sem acesso aos mapeamentos): se aparecer erro de compilação, ele é pequeno e pontual (nome de método de Yarn).

## Como usar
- Ovo gerador "Allen" (aba de ovos) ou `/summon allen:allen`. A primeira pessoa que interagir vira dono(a).
- **Carinho**: mão vazia, clique direito na **cabeça**. 3+ carinhos seguidos = apaixonade; 6+ = vergonha (bochechas!).
- **Menu**: mão vazia, clique direito no corpo (ficar/seguir, mochila, lenha, minério, colheita, casa, pedir abraço).
- **Mochila**: agache + clique direito. Dar comida = alimenta; dar outro item = guarda; armaduras são vestidas sozinhas.
- **Abraço**: acontece quando elu fica *muito* feliz (item raro: diamante, netherite, totem, elytra...) ou se você pedir. O abraço é... volumoso.
- **Nether**: elu se recusa (portais não funcionam com elu) e comenta por "rádio alien".
- **Laser**: pistola de raios na mão; item `allen:ray_gun` também craftável/usável por você.
- Comandos: `/allen bust size <0.3-1.8>`, `/allen bust perk <0-1>` (tamanho/firmeza do busto), `/allen emote <emoção>` e `/allen hug` (op).
- Falas editáveis em `data/allen/lines/pt_br.json`.

## Novidades v1.1
- Busto redondo (malha elipsoidal própria) e bumbum com física; clap ao pular; estrela de nascença entre as nádegas (sob o biquíni de baixo).
- Ações: rebolar, piscadinha, emburrar, pose, deitar na cama (4 poses), construir abrigo (21+ blocos iguais).
- Tapa nas costas/bumbum: antenas tremem + tsundere. Pat no bumbum (clique direito por trás).
- Golpe especial: butt slam (5 de dano, +17 com parede atrás).
- Abraço: câmera no meio do peito + efeito de afogamento sem dano.
- Comando: `/allen butt <0.3-1.8>`.

## v1.2
- Busto e bumbum bem maiores e mais cheios; `/allen bust size` e `/allen butt` aceitam até 18.
- Estrela de nascença agora é TEXTURA (`textures/entity/butt.png`) na pele, sob o biquíni.
- Som "Yipe!?" ao levar tapa; bumbum preso ao quadril (pose empinada mais natural).
- Manias espontâneas: dançar, espreguiçar, se abanar no calor, acenar, arrumar antenas, cheirar flores.
- Preso numa cerca: pede ajuda e rebola o bumbum de um lado pro outro.
