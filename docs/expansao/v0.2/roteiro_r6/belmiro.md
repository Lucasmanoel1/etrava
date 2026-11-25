# Belmiro

- **Papel:** O prático: dente, osso, febre, queimadura. Reclama de quem não paga.
- **Camada:** A
- **Comunidade:** brasa_velha
- **ID:** belmiro · diálogo `belmiro`

## Como a conversa começa

1. só se: a marca "braco_perdido" está ligada → [braco](#braco)
2. só se: a marca "jogador_trouxe_sal" está ligada → [agradece](#agradece)
3. sempre → [mesa](#mesa)

## mesa

Dente, osso, febre ou queimadura. Se for saudade, vai à taverna, que lá cobram menos.

1. "Trouxe sal. Do bom, de pasta."
   - só se: o jogador tem Sal medicinal e não (a marca "jogador_trouxe_sal" está ligada) e "O sal que falta" está em pote_baixo ou queimado ou queimado_outro ou sem_sal
   - faz: o jogador perde Sal medicinal
   - faz: a marca "jogador_trouxe_sal" fica ligada
   - faz: Belmiro aprende "O aprendiz trouxe sal para o prático, e o prático reclamou do preço mesmo assim." (jogador_deu_sal_a_belmiro) (testemunhou)
   - faz: a opinião de Belmiro sobre o jogador sobe 8
   - escolha relevante: muda o mundo em lugar, gente
   - vai para [recebe](#recebe)
2. "Está com pouco sal?"
   - só se: "O sal que falta" está em pote_baixo ou queimado ou queimado_outro ou sem_sal
   - vai para [pote](#pote)
3. "Quem está de cama aí?"
   - só se: "O sal que falta" está em queimado ou queimado_outro ou sem_sal
   - vai para [de_cama](#de_cama)
4. "Me vê esta mão."
   - vai para [cobra](#cobra)
5. "Passei só para dizer oi."
   - encerra a conversa

## cobra

Vejo. Pago em moeda ou em coisa que preste, que gratidão não fecha ferida.

→ a conversa termina.

## pote

Pouco é o que tem no pote. Eu conto em colher, e é feio contar em colher quando a conta é de gente.

→ a conversa termina.

## de_cama

Queimou o braço no fole, como todo mundo que acha que fole é bicho manso. A pasta segura, mas pasta sem sal é só gordura e esperança.

→ a conversa termina.

## recebe

Hm. Pesa mais do que eu esperava e não vem com conversa de família. Fica com o meu agradecimento, que vale menos que moeda e sai mais caro.

→ a conversa termina.

## agradece

Aquele sal rendeu, e eu não gosto de dever. Se algum dia você sangrar, eu cobro só metade.

→ a conversa termina.

## braco

Não me pergunta. Tem coisa que eu faço e me deixa com sono, e isso é problema meu.

→ a conversa termina.

