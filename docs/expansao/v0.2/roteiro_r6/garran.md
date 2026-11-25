# Garran, o Meia-Conta

- **Papel:** Chefe dos cobradores da Rota no portão. Anota tudo.
- **Camada:** A
- **Comunidade:** rota
- **ID:** garran · diálogo `garran`

## Como a conversa começa

1. só se: "Vessa em Brasa-Velha" está em reconhecida ou depois_assembleia e não (a marca "garran_viu_vessa" está ligada) → [reconhece](#reconhece)
2. só se: a marca "rota_saiu" está ligada → [de_partida](#de_partida)
3. só se: a marca "rota_cobra" está ligada e é entre 17h00 e 23h00 e não (o dia guardado em "pagou_rota_dia" ainda não passou) → [portao](#portao)
4. só se: a marca "rota_cobra" está ligada → [balcao](#balcao)
5. sempre → [antes](#antes)

## antes

Um, dois, três de carroça. Quatro a pé. O senhor faz cinco. Bem-vindo, cinco.

1. "Cinco de quê?"
   - vai para [de_que](#de_que)
2. "Só passando."
   - encerra a conversa

## de_que

De gente que passou hoje. Eu anoto. Quem anota não precisa lembrar, e quem não lembra dorme.

→ a conversa termina.

## balcao

Livro aberto, pena molhada. Diga.

1. "Quanto custa passar?"
   - vai para [preco](#preco)
2. "Quem é Torek Vann?"
   - vai para [torek](#torek)
3. "Dizem que a conta não fecha."
   - só se: a marca "incidente_c" está ligada
   - vai para [tira_da_conta](#tira_da_conta)
4. "Nada. Passando."
   - encerra a conversa

## preco

A pé, dois. Carroça, cinco. Boi, um e meio, que boi come por dois. Recibo em tudo.

1. "E se eu não pagar?"
   - vai para [seco](#seco)
2. "Entendi."
   - encerra a conversa

## seco

Então não anoto, e o que não está anotado não passou. Pode ficar deste lado, ninguém cobra pra ficar.

→ a conversa termina.

## torek

Torek é telhado. Não se discute telhado, se conta: tanta telha, tanta chuva.

1. "Mas ele é gente boa?"
   - vai para [seco_torek](#seco_torek)
2. "Hm."
   - encerra a conversa

## seco_torek

Pergunta de quem não está debaixo dele. Próximo.

→ a conversa termina.

## tira_da_conta

Entrou quarenta e dois, foi pro livro quarenta e dois. Quer ver a coluna? Eu mostro, é de graça.

> faz: o jogador aprende "Garran garante que o livro da Rota fecha: o que entra é o que vai pro papel, e mostra o número." (garran_nega_a_conta) (alguém afirmou)

1. "Mostra."
   - vai para [coluna](#coluna)
2. "Não precisa."
   - encerra a conversa

## coluna

Duas colunas, iguais. Se a de lá for diferente, o erro é da de lá.

→ a conversa termina.

## portao

Um a pé. Entra na conta: dois. Recibo na mão.

1. "Pago."
   - só se: o jogador tem ao menos 2 de dinheiro
   - faz: o jogador perde 2 de dinheiro
   - faz: o jogador recebe Recibo da Rota
   - faz: a variável "pagou_rota_dia" guarda o dia de hoje
   - faz: o jogador aprende "A Rota conta carroça por carroça e gente a pé por cabeça, e cobra pela soma." (rota_cobra_por_cabeca) (testemunhou)
   - vai para [pago](#pago)
2. "Não tenho agora."
   - só se: não (o jogador tem ao menos 2 de dinheiro)
   - vai para [sem_moeda](#sem_moeda)
3. "Por que dois?"
   - vai para [porque](#porque)
4. "Passo depois."
   - encerra a conversa

## pago

Dois. Anotado. Guarde o papel, que amanhã perguntam.

→ a conversa termina.

## sem_moeda

Então fica anotado como devido, e quem deve não anda no escuro. Amanhã cedo, no balcão.

→ a conversa termina.

## porque

Porque a estrada tem guarda e guarda come. Dois por cabeça, e não é por sua cara.

1. "E o Torek, aceita o troco?"
   - vai para [seco_torek](#seco_torek)
2. "Pago."
   - só se: o jogador tem ao menos 2 de dinheiro
   - faz: o jogador perde 2 de dinheiro
   - faz: o jogador recebe Recibo da Rota
   - faz: a variável "pagou_rota_dia" guarda o dia de hoje
   - faz: o jogador aprende "A Rota conta carroça por carroça e gente a pé por cabeça, e cobra pela soma." (rota_cobra_por_cabeca) (testemunhou)
   - vai para [pago](#pago)
3. "Até."
   - encerra a conversa

## reconhece

Vessa. Três invernos de portão lado a lado, e ela ainda conta de dois em dois.

> faz: a marca "garran_viu_vessa" fica ligada; o jogador aprende "Vessa e Garran serviram juntos, anos atrás." (garran_serviu_com_vessa) (alguém afirmou)

1. "Vocês se conhecem."
   - vai para [se_conhecem](#se_conhecem)
2. "Por que ela saiu de lá?"
   - vai para [saiu](#saiu)
3. "Deixa ela em paz."
   - vai para [em_paz](#em_paz)
4. "Hm."
   - encerra a conversa

## se_conhecem

Conheço a letra dela no livro de guarda. Ela conhece a minha. É quase conversar.

→ a conversa termina.

## saiu

Pergunta a ela. Eu só anotei a data.

1. "E a data?"
   - vai para [data](#data)
2. "Esquece."
   - encerra a conversa

## data

Anotei. Não vou dizer. Próxima pergunta.

→ a conversa termina.

## em_paz

Estou de livro aberto, não de faca. Ela passa, eu conto. Só isso.

> faz: a opinião de Garran, o Meia-Conta sobre o jogador cai 2

→ a conversa termina.

## de_partida

Última página no livro daqui. Amanhã a conta fecha em outro lugar, e eu fecho com ela.

→ a conversa termina.

