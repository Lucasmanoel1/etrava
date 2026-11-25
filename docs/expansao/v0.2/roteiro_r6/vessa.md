# Vessa

- **Papel:** Guarda do Posto, paga pelos Cantões. Conta as pessoas que chegam pela estrada antes de contar as moedas.
- **Camada:** B
- **Comunidade:** posto
- **ID:** vessa · diálogo `vessa`

## Como a conversa começa

1. só se: Vessa está no grupo do jogador e a variável "vessa_dias_sem_pagar" é 3 ou mais → [sai_sem_paga](#sai_sem_paga)
2. só se: Vessa está no grupo do jogador e (Vessa sabe "O aprendiz da oficina matou um homem que já tinha largado a faca." (jogador_executou) ou Vessa sabe "O aprendiz da oficina levantou a mão para gente daqui." (jogador_agrediu)) → [sai_sangue](#sai_sangue)
3. só se: Vessa está no grupo do jogador e Vessa sabe "O aprendiz da oficina andou pegando o que não é dele." (jogador_roubou) → [sai_roubo](#sai_roubo)
4. só se: é a partir do dia 31 e Vessa está no grupo do jogador → [viagem](#viagem)
5. só se: é a partir do dia 31 e "Vessa em Brasa-Velha" está em depois_assembleia → [decidindo](#decidindo)
6. só se: é a partir do dia 31 e "Vessa em Brasa-Velha" está em fica_na_guarda → [guarda_cidade](#guarda_cidade)
7. só se: é a partir do dia 31 e "Vessa em Brasa-Velha" está em reconhecida → [reconhecida](#reconhecida)
8. só se: é a partir do dia 31 e "Vessa em Brasa-Velha" está em em_brasa → [em_brasa](#em_brasa)
9. só se: é a partir do dia 31 e "Vessa em Brasa-Velha" está em posto ou volta_ao_posto → [posto2](#posto2)
10. só se: "O trabalho no Posto" está em defendido → [obrigada](#obrigada)
11. só se: "O trabalho no Posto" está em roubado → [roubado](#roubado)
12. sempre → [oi](#oi)

## oi

Veio pela estrada do oeste. Sozinho. Sem carga. Anotado.

1. "Anotado onde?"
   - vai para [onde](#onde)
2. "Algum perigo por aqui?"
   - vai para [perigo](#perigo)
3. "Até."
   - encerra a conversa

## onde

Aqui. Conto quem chega e quem vai. Faz um mês que as contas não fecham.

> faz: o jogador aprende "Vessa conta quem chega pela estrada e quem vai. Diz que as contas não fecham há um mês." (vessa_conta) (alguém afirmou)

→ a conversa termina.

## perigo

Sempre tem. De dia, menos.

> desvia para [rastros](#rastros) só se: "O trabalho no Posto" está em rastros ou ataque

## rastros

Fogueira apagada na curva, e gente que não passou pelo Posto. Quem não passa pelo Posto não quer ser contado.

> faz: o jogador aprende "Vessa achou fogueira apagada e rastro de gente na curva da estrada." (rastros_na_curva) (alguém afirmou)

→ a conversa termina.

## obrigada

Pela outra noite. Não conta ao Ibbo que eu disse obrigada.

→ a conversa termina.

## roubado

Levaram dois fardos e um pedaço do meu braço. O braço volta.

→ a conversa termina.

## posto2

Entrou gente nova pela estrada do leste. Pagando papel que ontem não existia. Anotado.

1. "Vou a Brasa-Velha. Vem?"
   - só se: "Vessa em Brasa-Velha" está em posto e não (Vessa está no grupo do jogador)
   - faz: a marca "vessa_foi_de_graca" fica ligada
   - faz: Vessa entra no grupo do jogador
   - escolha relevante: muda o mundo em gente, lugar
   - vai para [aceita_cidade](#aceita_cidade)
2. "Preciso de uma lança. Duas moedas por dia."
   - só se: a opinião de Vessa sobre o jogador é 10 ou mais e o jogador tem ao menos 2 de dinheiro e não (Vessa está no grupo do jogador)
   - faz: Vessa entra no grupo do jogador
   - escolha relevante: muda o mundo em gente, lugar
   - vai para [aceita_paga](#aceita_paga)
3. "Preciso de uma lança. Duas moedas por dia."
   - só se: a opinião de Vessa sobre o jogador é 9 ou menos e não (Vessa está no grupo do jogador)
   - vai para [nao_conhece](#nao_conhece)
4. "Brasa-Velha. Já foi lá?"
   - vai para [ja_foi](#ja_foi)
5. "Até."
   - encerra a conversa

## aceita_cidade

Brasa-Velha. Um dia de estrada. Vou, se você andar no meio dela.

→ a conversa termina.

## aceita_paga

Duas por dia, na manhã. Atrasou, eu conto o atraso.

→ a conversa termina.

## nao_conhece

Eu te conto há pouco tempo. Pra andar junto, preciso de conta mais longa.

→ a conversa termina.

## ja_foi

Passei. Faz anos. Tinha quatro fornos acesos, e um só dono do carvão.

→ a conversa termina.

## em_brasa

Seis ruas, um portão e uma chaminé. Já contei tudo. Falta contar quem.

1. "O que faz aqui?"
   - vai para [o_que_faz](#o_que_faz)
2. "Por que saiu da milícia?"
   - vai para [nao_conta](#nao_conta)
3. "Conhece alguém daqui?"
   - vai para [conhece](#conhece)
4. "Até."
   - encerra a conversa

## o_que_faz

Vigio o que me pagam para vigiar. Aqui pagam em dia, por enquanto. É o que eu procuro.

> faz: o jogador aprende "Vessa serviu na milícia de Torek e saiu." (vessa_saiu_da_milicia) (alguém afirmou)

→ a conversa termina.

## nao_conta

Saí. Cabe numa frase, e a frase acaba aí.

> faz: o jogador aprende "Vessa serviu na milícia de Torek e saiu." (vessa_saiu_da_milicia) (alguém afirmou)

→ a conversa termina.

## conhece

Um homem no portão. Conta em voz alta, como sempre contou.

> faz: o jogador aprende "Vessa diz que Garran já contava em voz alta quando serviam juntos." (garran_serviu_com_vessa) (alguém afirmou)

→ a conversa termina.

## reconhecida

Ele me viu no portão e disse meu nome antes de eu abrir a boca. Eu respondi com o dele.

1. "Vocês se conhecem."
   - vai para [conhece_garran](#conhece_garran)
2. "Viu o que houve na estrada do cobre?"
   - só se: a marca "incidente_a" está ligada ou a marca "incidente_b" está ligada ou a marca "incidente_c" está ligada
   - vai para [incidente_ela](#incidente_ela)
3. "Até."
   - encerra a conversa

## conhece_garran

Servimos juntos, anos atrás. Ele guardava os números. Eu, a porta.

> faz: o jogador aprende "Vessa e Garran serviram juntos, anos atrás." (garran_serviu_com_vessa) (alguém afirmou)

→ a conversa termina.

## incidente_ela

Vi. Conto do jeito que vi, sem tirar nem pôr. Quem quiser ouvir, que pergunte.

> faz: o jogador aprende "Vessa diz que viu o que houve na estrada do cobre e conta do jeito que viu." (vessa_sabe_incidente) (alguém afirmou)

1. "Fica na cidade, então."
   - faz: a marca "vessa_fica_cidade" fica ligada
   - faz: a opinião de Vessa sobre o jogador sobe 3
   - escolha relevante: muda o mundo em gente, lugar
   - vai para [fica](#fica)
2. "Cada um com a sua conta."
   - encerra a conversa

## fica

Fico. Seis ruas sem vigia dão trabalho a quem sabe contar.

→ a conversa termina.

## decidindo

Passou a assembleia. Hoje eu decido onde durmo. Amanhã eu conto se acertei.

→ a conversa termina.

## guarda_cidade

Fiz da porta o meu lugar. Quem entra, eu conto. Quem sai, também.

1. "Boa guarda."
   - vai para [obrigada_cidade](#obrigada_cidade)
2. "Até."
   - encerra a conversa

## obrigada_cidade

Boa é a que ninguém repara. Eu ainda reparo em mim.

→ a conversa termina.

## viagem

Estou contando. Pode falar.

1. "Como está o braço?"
   - vai para [braco](#braco)
2. "Por que saiu da milícia?"
   - vai para [nao_conta_viagem](#nao_conta_viagem)
3. "Fica na cidade, em Brasa-Velha?"
   - só se: o jogador está em Brasa-Velha e "Vessa em Brasa-Velha" está em reconhecida ou depois_assembleia
   - faz: a marca "vessa_fica_cidade" fica ligada
   - faz: Vessa sai do grupo do jogador
   - escolha relevante: muda o mundo em gente, lugar
   - vai para [fica](#fica)
4. "Por hoje é só. Pode ir."
   - faz: Vessa sai do grupo do jogador
   - escolha relevante: muda o mundo em gente, lugar
   - vai para [dispensa](#dispensa)
5. "Vamos."
   - encerra a conversa

## braco

Dói quando o tempo muda. O tempo muda sempre.

→ a conversa termina.

## nao_conta_viagem

Saí. Isso eu te digo de graça. O resto não vende.

> faz: o jogador aprende "Vessa serviu na milícia de Torek e saiu." (vessa_saiu_da_milicia) (alguém afirmou)

→ a conversa termina.

## dispensa

Tá. Se me procurar, estou onde a conta fecha.

→ a conversa termina.

## sai_sem_paga

Três dias sem a minha parte. Eu contei. Vou-me embora.

→ a conversa termina.

## sai_sangue

Eu vi. Não ando com quem faz isso. Fica com a tua conta.

→ a conversa termina.

## sai_roubo

Eu vi a mão. Daqui para a frente você anda sozinho.

→ a conversa termina.

