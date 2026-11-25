# Mina

- **Papel:** Fundidora do forno de todos. Não gosta de pergunta sobre de onde veio.
- **Camada:** A
- **Comunidade:** brasa_velha
- **ID:** mina · diálogo `mina`

## Como a conversa começa

1. só se: a marca "comparou_com_mina" está ligada → [depois](#depois)
2. só se: "Os quatro da carroça" está em pressao → [turno_errado](#turno_errado)
3. sempre → [forno](#forno)

## forno

Se for falar, fala olhando o fogo. Eu olho o fogo.

1. "Como se pesa um turno?"
   - só se: não (a marca "mina_falou_oficio" está ligada)
   - vai para [oficio](#oficio)
2. "O cão do Nonô gosta de você."
   - só se: a marca "caolho_festa" está ligada
   - vai para [cao](#cao)
3. "Era do Tavo, este forno?"
   - só se: não (a marca "mina_falou_tavo" está ligada)
   - vai para [tavo](#tavo)
4. "Você é daqui mesmo?"
   - vai para [corta](#corta)
5. "Preciso comparar umas coisas com você. Sobre a carroça."
   - só se: a opinião de Mina sobre o jogador é 15 ou mais e o jogador sabe "Eram quatro as crianças que vieram na carroça." (eram_quatro)
   - escolha relevante: muda o mundo em gente, caderno, conversas
   - vai para [comparar](#comparar)
6. "Deixo você com o fogo."
   - encerra a conversa

## oficio

Carvão a mais esfria, a menos queima. O braço aprende; a cabeça só atrapalha.

> faz: a marca "mina_falou_oficio" fica ligada; a opinião de Mina sobre o jogador sobe 4

→ a conversa termina.

## cao

Ele gosta de quem cheira a oficina. Nonô diz que ele não conhece ninguém, e é verdade.

> faz: a opinião de Mina sobre o jogador sobe 1

→ a conversa termina.

## tavo

Era. Ele me deu o fogo e ensinou a não sair dele de noite. Morreu sem reclamar do turno.

> faz: a marca "mina_falou_tavo" fica ligada; a opinião de Mina sobre o jogador sobe 4

→ a conversa termina.

## corta

Daqui é onde eu estou. O carvão não espera.

1. "Tavo dizia que você chegou pequena."
   - vai para [corta_dois](#corta_dois)
2. "Tem razão."
   - encerra a conversa

> se o jogador sair da conversa aqui, faz: a opinião de Mina sobre o jogador cai 1

## corta_dois

Com a geada. Mais não sei, e se soubesse eu tinha turno.

> faz: a opinião de Mina sobre o jogador cai 2

→ a conversa termina.

## turno_errado

Dalva já contou, foi? Errei duas vezes. Acontece com quem dorme pouco.

1. "Dormiu mal?"
   - vai para [corta](#corta)
2. "Acontece com todo mundo."
   - encerra a conversa

## comparar

Se é do que eu penso, fala baixo. E fala primeiro você.

1. "Foi Avel quem trouxe vocês. Eram quatro."
   - vai para [quatro](#quatro)
2. "Deixa. Não é hora."
   - vai para [nao_hora](#nao_hora)

## nao_hora

Hora nunca é. Vai, que o turno vai.

→ a conversa termina.

## quatro

Quatro. Eu contava no escuro, de pequena, e dava sempre quatro. A terceira ficou com o Tavo, e essa sou eu.

> faz: a marca "comparou_com_mina" fica ligada; o jogador aprende "Eram quatro as crianças que vieram na carroça." (eram_quatro) (verificou); o jogador aprende "Mina diz que a porta que a recebeu foi a do Tavo, o fundidor." (terceira_foi_para) (alguém afirmou); Mina guarda na memória "confiou" (sobre o jogador); a opinião de Mina sobre o jogador sobe 6

1. "Você tem uma marca atrás da orelha."
   - vai para [mancha](#mancha)
2. "Obrigado por contar."
   - encerra a conversa

## mancha

Tenho. Agora olha a sua, e não diz nada em voz alta.

> faz: o jogador aprende "Mina tem atrás da orelha a mesma mancha do aprendiz." (mesma_mancha) (verificou)

1. "É igual."
   - vai para [igual](#igual)

## igual

Pois é. Eu sempre soube que não era só minha. Volta ao seu ferro, e eu ao meu.

→ a conversa termina.

## depois

O que a gente comparou fica entre o fogo e a gente. O resto é turno.

1. "Passo depois."
   - encerra a conversa

