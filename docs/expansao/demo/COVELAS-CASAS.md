# As nove casas de Covelas (D-243): contrato e espinha

Primeira onda de `CASAS-ABERTAS.md`. Os donos já existem, com conversa, rotina e arcos. A casa mostra o que a conversa deles não conta.

## Contrato
- Área `vila_casa_<nome>`, mapa `vila_casa_<nome>.tmj`, casa `vl_<nome>` em `casas.yaml`. Porta: `vila/casa_<nome>` (ponto que já existe).
- **Na vila:** entrada nova `casa_<nome>` (spawn, 1,3 m ao sul da porta) e ponto novo `casa_<nome>_fora` (1,8 m ao lado da porta, 0,6 m à frente), onde o dono fica quando está do lado de fora. Nada muda em terreno, objeto ou colisão.
- **Pontos de cada interior** (além de `porta`): a coluna "pontos" abaixo, com esses nomes exatos.
- **Móveis:** os da vila (`lareira`, `bancada`, `caixote`, `barril`, `bau`, `cama`, `mesa`, `mesa_longa`, `banco`, `ervas`, `sacos`, `feno`) e seis novos (`content/props/vila_casas.yaml`): `vl_armario`, `vl_cadeira_balanco`, `vl_roca`, `vl_berco`, `vl_ferramentas`, `vl_potes`. Nenhum `fn_`, `ln_` ou `bv_`.
- **Rotina:** todo bloco com `hidden: true` numa casa, todo `comer` e todo `de_cama` à porta de casa passa para dentro. Quem trabalhava ou se sentava à porta continua fora, em `casa_<nome>_fora`. Horas não mudam.

## As casas
| Casa | m (largura × fundo) | Quem | Pontos | Paredes, piso |
|---|---|---|---|---|
| doran | 9 × 8 | ferreiro | cama, mesa, fogo, bancada, bau | oficina, piso_tabua |
| anselmo | 7 × 7 | anselmo | cama, cadeira, mesa, potes | curandeira, piso_tabua |
| lauro | 8 × 7 | lauro | cama, mesa, bau, armario | taverna, piso_tabua |
| ciro | 7 × 6 | ciro | cama, mesa, goteira, bancada | moinho, piso_pedra |
| firmino | 7 × 8 | firmino | cama, mesa, pas, caixote | moinho, piso_pedra |
| gil | 8 × 8 | gil | cama, mesa, soleira, sacos | oficina, piso_tabua |
| celi | 8 × 8 | aldea | cama, mesa, roca, cestos | curandeira, piso_tabua_clara |
| bento | 10 × 8 | bento, pipo | cama, cama_pipo, mesa, ferramentas, esconderijo | oficina, piso_tabua |
| vazia | 8 × 7 | aldea (só 13–14 h) | berco, lareira, centro, janela | curandeira, piso_tabua_clara |

## Espinha: do que vive, o que falta, o que esconde
- **Doran.** Vive do ferro, e em casa não há quase nenhum: tudo é madeira. Falta conversa: duas canecas, uma sempre limpa, para o Avel, que vem pouco. Esconde uma fileira de brinquedos de ferro que fez e não deu a ninguém. Recebe das 18 às 21 h (é quando bebe na taverna: quase nunca está) e do meio-dia às 13 h não está; na prática, a casa só abre a conhecidos. Seco, frases curtas, de ferro e fogo.
- **Anselmo.** Guarda tudo: potes com coisa que ninguém sabe o que é, cada um com uma etiqueta errada. Falta memória, e ele ri disso. Esconde que as etiquetas são os nomes de quem já morreu. Abre a todos. Fala torta, engraçada, às vezes certeira.
- **Lauro.** A casa mais arrumada da vila, com coisas que eram dos outros: uma sela sem cavalo, um chapéu que não é o dele. Falta amigo. Esconde um par de dados chumbados (sugerir: um dado que cai sempre igual; não confirmar trapaça na conversa). Recebe visita como quem recebe freguês. Debochado, aposta tudo em voz alta.
- **Ciro.** Vende os móveis para jogar: marcas claras no chão onde ficavam as coisas. Falta quase tudo. Esconde a bota do pai, a única coisa que não apostou. Tem vergonha da casa e fala antes que reparem. Jura que é a última vez.
- **Firmino.** A casa do coveiro é a mais viva: flores, ordem, comida boa. Falta barulho. Esconde a própria lápide, pronta, sem a data. Educado, manso, humor de quem enterra gente.
- **Gil.** Superstição em cada canto: ferradura, sal na soleira, vassoura virada. Falta o pai. Esconde o papel da divisa rasgado ao meio; a metade que ele tem não prova nada (não dizer quem está certo). Não deixa entrar com o pé esquerdo.
- **Celi.** Viúva. A roca, cestos, a cama feita só de um lado. Falta o Damião, e ela não diz. Esconde a conta das maçãs riscada na parede atrás da cama, que não fecha há meses. Fala viva, de quem não quer pena. **Não citar o nó de cobre.**
- **Bento e Pipo.** Casa de pai e filho sem mulher: tudo grande demais ou pequeno demais. Falta quem cozinhe. O Pipo guarda debaixo da cama comida para um bicho; **quem lê entende que há um cachorro, mas ninguém diz, nem diz que ele rouba fruta** (é o arco H1). Bento manda, cansado; o menino responde com o que não foi perguntado. Pipo é criança: nada de palavrão dele nem para ele.
- **A casa vazia.** Ninguém mora ali. A casa foi dos pais de Damião. Está varrida. Um berço, a lareira sem cinza, um pano limpo na janela. Celi vai lá todo dia às 13 h, varre e volta; não conta a ninguém. Porta sem tranca. Se ela encontra o jogador, não grita: pergunta o que ele viu. Não explicar nada: só o chão limpo.

## Não fazer
Nada de V2/V3, de missão, de nome fora do glossário, de fato novo. Ninguém agradece a visita. Nenhuma casa pode trocar de dono sem alguém notar.
