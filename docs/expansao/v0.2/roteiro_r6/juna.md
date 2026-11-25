# Juna Calder

- **Papel:** Mestra dos fornos, a mais velha dos três. Mede gente como mede ferro.
- **Camada:** A
- **Comunidade:** brasa_velha
- **ID:** juna · diálogo `juna`

## Como a conversa começa

1. só se: "A rota de Torek" está em assembleia e não (a marca "juna_assembleia_dita" está ligada) → [assembleia](#assembleia)
2. só se: a marca "rota_tem_portao" está ligada → [sem_mesa](#sem_mesa)
3. só se: "A comitiva e o segredo de Avel" está em partiu → [recado](#recado)
4. sempre → [forno](#forno)

## forno

Doze fornos, um aceso. Aqui ninguém briga por fogo; briga por turno.

1. "Quem manda aqui?"
   - vai para [mesa](#mesa)
2. "O que se paga no turno?"
   - vai para [carvao](#carvao)
3. "O que há no sete?"
   - vai para [sete](#sete)
4. "O cão da Mina fez festa para mim."
   - só se: a marca "caolho_festa" está ligada
   - vai para [cao](#cao)
5. "Garran?"
   - vai para [garran](#garran)
6. "Até mais."
   - encerra a conversa

## mesa

Três mestres numa mesa. Dois discordam e eu desempato, ou o contrário, depende do dia.

> faz: o jogador aprende "Em Brasa-Velha, quem decide é a mesa dos três mestres dos fornos, e o resto vem atrás." (tres_mestres_decidem) (alguém afirmou)

→ a conversa termina.

## carvao

Primeiro o carvão, que o forno não espera. A moeda vem depois, se a estrada deixar.

> faz: o jogador aprende "O turno dos fornos de Brasa-Velha se paga em carvão antes de se pagar em moeda." (turno_paga_em_carvao) (alguém afirmou)

→ a conversa termina.

## sete

No sete não se cava. Não pergunta por quê, que eu também não perguntei.

> faz: o jogador aprende "Em Brasa-Velha dizem que no sete não se cava, e ninguém lembra quem mandou." (no_sete_nao_se_cava) (alguém afirmou)

→ a conversa termina.

## garran

Garran é ferro bom em mão errada. Ou o contrário. Ainda não bati o bastante.

→ a conversa termina.

## cao

O Caolho era do Tavo, que fundia aqui. Cheira óleo de oficina em tudo que chega, é só isso.

> faz: o jogador aprende "O Caolho era do Tavo, o fundidor que recebeu a carroça." (caolho_era_de_tavo) (alguém afirmou); o jogador aprende "O Caolho faz festa a quem cheira a óleo de oficina, como o Tavo cheirava." (cheiro_de_oleo) (alguém afirmou)

→ a conversa termina.

## recado

Se o rapaz vier, diga que a bancada é dele. Foi o que o Avel deixou, e eu guardo o que me deixam.

> faz: o jogador aprende "Juna guarda um recado de Avel: se o rapaz vier, a bancada é dele." (recado_de_avel) (alguém afirmou); Juna Calder aprende "Juna guarda um recado de Avel: se o rapaz vier, a bancada é dele." (recado_de_avel) (testemunhou)

1. "Quando eu o vir, eu digo."
   - vai para [forno](#forno)
2. "Até mais."
   - encerra a conversa

## sem_mesa

A mesa agora é de outro. Eu fico com o forno, que é o que sempre foi meu.

→ a conversa termina.

## assembleia

Vai falar ou ficar de braço cruzado, como metade do pátio? Eu ouço quem tem o que dizer antes de bater o ferro.

1. **[Proposta]** "A cidade pode guardar o próprio trecho da estrada."
   - só se: Vessa está no grupo do jogador ou a variável "treinou_gente" é 1 ou mais ou a marca "rota_cobra" está ligada
   - faz: a marca "contou_assembleia_guarda" fica ligada
   - faz: a marca "juna_assembleia_dita" fica ligada
   - faz: a opinião de Juna Calder sobre o jogador sobe 3
   - escolha relevante: muda o mundo em gente, conversas, lugar
   - vai para [guarda](#guarda)
2. **[Verdade]** "Eu vi o que houve. Vou contar como foi."
   - só se: a marca "incidente_a" está ligada ou a marca "incidente_b" está ligada ou a marca "incidente_c" está ligada
   - faz: a marca "contou_assembleia_incidente" fica ligada
   - faz: a marca "juna_assembleia_dita" fica ligada
   - faz: a opinião de Juna Calder sobre o jogador sobe 2
   - escolha relevante: muda o mundo em gente, conversas, lugar
   - vai para [contou](#contou)
3. **[Defesa]** "Os cobradores só fazem o que a conta manda."
   - só se: a marca "rota_cobra" está ligada
   - faz: a marca "defendeu_cobradores" fica ligada
   - faz: a marca "juna_assembleia_dita" fica ligada
   - faz: a opinião de Juna Calder sobre o jogador cai 2
   - escolha relevante: muda o mundo em gente, conversas, lugar
   - vai para [defendeu](#defendeu)
4. **[Mentira]** "Não vi nada que valha a pena contar."
   - faz: a marca "mentiu_assembleia" fica ligada
   - faz: a marca "juna_assembleia_dita" fica ligada
   - escolha relevante: muda o mundo em gente, conversas, lugar
   - vai para [mentiu](#mentiu)
5. "Deixo a mesa decidir."
   - faz: a marca "juna_assembleia_dita" fica ligada
   - vai para [calou](#calou)

## guarda

Guardar trecho é gente, turno e carvão. Eu sei medir os três, e sei que não sobra de nenhum.

→ a conversa termina.

## contou

Então foi assim. Pesado, mas é ferro que dá para bater.

→ a conversa termina.

## defendeu

Defendeu bem. Fico em dúvida se foi pela Rota ou pela conta, e ainda vou descobrir qual.

→ a conversa termina.

## mentiu

Hum. Ferro de terceira também brilha, de longe.

→ a conversa termina.

## calou

Quem cala deixa o martelo na mão dos outros. Tudo bem, também serve.

→ a conversa termina.

