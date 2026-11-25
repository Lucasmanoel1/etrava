# Oren, o homem de fora

- **Papel:** Um homem de fora. Pergunta por gente que veio de Mir, há muitos anos.
- **Camada:** A
- **ID:** estranho · diálogo `estranho`

## Como a conversa começa

1. só se: (o jogador está em Brasa-Velha ou o jogador está em O Cadinho) e "Os quatro da carroça" está em oren_leva_resposta → [bv_resposta](#bv_resposta)
2. só se: o jogador está em Brasa-Velha ou o jogador está em O Cadinho → [bv_chegada](#bv_chegada)
3. só se: "A comitiva e o segredo de Avel" está em confessa ou encontrado ou partiu ou averiguacao → [depois](#depois)
4. sempre → [oi](#oi)

## oi

Você é daqui? Procuro gente que veio de Mir. Faz tempo. Vinte e tantos anos.

1. "Que gente?"
   - vai para [quem](#quem)
2. "Avel, da oficina, chegou aqui com uma criança. Uns vinte e quatro anos atrás."
   - só se: o jogador sabe "Avel chegou a Pedra-Mansa há uns vinte e quatro anos, numa carroça, com uma criança de colo." (avel_chegou_com_crianca) e não (a marca "estranho_conversou_avel" está ligada)
   - faz: a marca "estranho_conversou_avel" fica ligada
   - escolha relevante: muda o mundo em gente, conversas
   - vai para [avel](#avel)
3. "Não conheço ninguém de Mir."
   - vai para [ninguem](#ninguem)

## ninguem

Ninguém conhece. É curioso como Mir não teve gente nenhuma.

→ a conversa termina.

## quem

Um técnico. Mexia com as máquinas de baixo. Saiu na noite do acidente, e dizem que levou umas crianças.

> faz: o jogador aprende "O homem de fora procura um técnico que saiu de Mir há vinte e poucos anos." (estranho_procura_tecnico) (alguém afirmou)

1. "Por que procura?"
   - vai para [porque](#porque)
2. "Boa sorte."
   - encerra a conversa

## porque

Uma das crianças podia ser meu filho. Me disseram que ele morreu na estrada. Ninguém me mostrou onde.

> faz: o jogador aprende "Oren, o homem de fora, perdeu um filho pequeno em Mir. Disseram a ele que o menino morreu na fuga; ele não acredita." (oren_procura_filho) (alguém afirmou)

1. "Tem os nomes de quem trabalhava lá?"
   - só se: não (o jogador tem Lista de nomes)
   - vai para [lista](#lista)
2. "Sinto muito."
   - encerra a conversa

## lista

Fica com uma cópia. Eu sei de cor; a lista é que não sabe de mim.

> faz: o jogador recebe Lista de nomes

→ a conversa termina.

## avel

Avel. Vinte e quatro anos.

1. "A criança sou eu."
   - vai para [sou_eu](#sou_eu)
2. "Não sei de mais nada."
   - vai para [obrigado](#obrigado)

## sou_eu

Meu menino tinha uma mancha escura atrás da orelha esquerda. Você tem?

1. "Não."
   - vai para [falta](#falta)
2. "Nunca vi atrás da minha orelha."
   - vai para [ninguem_ve](#ninguem_ve)

## falta

Então ainda falta um.

→ a conversa termina.

## ninguem_ve

Ninguém vê. Por isso a gente pergunta aos outros.

→ a conversa termina.

## obrigado

Já é mais do que me deram em três vilas.

→ a conversa termina.

## depois

Vou embora amanhã. Já perguntei tudo o que dava para perguntar.

1. "Achou o que procurava?"
   - vai para [achou](#achou)
2. "Boa estrada."
   - encerra a conversa

## achou

Achei uma resposta. Não sei se era para a minha pergunta.

→ a conversa termina.

## bv_chegada

Uma criança, trazida de noite, há vinte e poucos anos. Pequena. Não chorava.

1. "Aqui não passa muita criança de noite."
   - vai para [bv_nao_passa](#bv_nao_passa)
2. "O senhor procura alguém de verdade, então."
   - vai para [bv_procura](#bv_procura)
3. "E a lista?"
   - só se: o jogador tem Lista de nomes
   - vai para [bv_lista](#bv_lista)
4. "E o ferreiro de Pedra-Mansa?"
   - só se: "A comitiva e o segredo de Avel" está em confessa ou encontrado ou partiu ou averiguacao e a opinião de Oren, o homem de fora sobre o jogador é 40 ou mais
   - vai para [bv_avel](#bv_avel)
5. "E o ferreiro de Pedra-Mansa?"
   - só se: "A comitiva e o segredo de Avel" está em confessa ou encontrado ou partiu ou averiguacao e a opinião de Oren, o homem de fora sobre o jogador é 39 ou menos
   - vai para [bv_avel_calado](#bv_avel_calado)
6. "Boa noite."
   - encerra a conversa

## bv_nao_passa

Passa menos do que devia. Por isso lembram quando passou.

→ a conversa termina.

## bv_procura

Procuro uma resposta. Se vier com um filho junto, melhor, mas já não conto com isso.

> faz: o jogador aprende "Oren, o homem de fora, perdeu um filho pequeno em Mir. Disseram a ele que o menino morreu na fuga; ele não acredita." (oren_procura_filho) (alguém afirmou)

1. "Sinto muito."
   - vai para [bv_sente](#bv_sente)
2. "Boa sorte."
   - encerra a conversa

## bv_sente

Sente nada. Mas é bonito de ouvir.

→ a conversa termina.

## bv_lista

Não mostro a ninguém. Mostro a mim, de noite, e conto de novo.

→ a conversa termina.

## bv_avel_calado

Cada vila me conta o que acha que eu aguento. A de lá me contou pouco.

→ a conversa termina.

## bv_avel

> desvia para [bv_avel_achado](#bv_avel_achado) só se: "A comitiva e o segredo de Avel" está em encontrado

> desvia para [bv_avel_partiu](#bv_avel_partiu) só se: "A comitiva e o segredo de Avel" está em partiu

> desvia para [bv_avel_confessou](#bv_avel_confessou) só se: "A comitiva e o segredo de Avel" está em confessa

> desvia para [bv_avel_levado](#bv_avel_levado) só se: "A comitiva e o segredo de Avel" está em averiguacao

## bv_avel_achado

Conversamos uma noite, na oficina dele. Não disse que sim e não disse que não. Foi mais do que eu tive em vinte anos.

> faz: o jogador aprende "O homem de fora passou a noite na oficina de Avel. De manhã foi embora pela estrada." (estranho_achou_avel) (alguém afirmou)

→ a conversa termina.

## bv_avel_partiu

Cheguei tarde. A bancada estava arrumada. Quem arruma a bancada não foge, se despede.

> faz: o jogador aprende "Avel foi embora de Pedra-Mansa de noite, sem avisar ninguém." (avel_partiu) (alguém afirmou)

→ a conversa termina.

## bv_avel_confessou

Ele me disse que não me conhecia, e eu deixei. Tem homem que aguenta mais a verdade quando não precisa dizer.

→ a conversa termina.

## bv_avel_levado

Levaram o ferreiro antes de eu ter a minha conversa. Fiquei com a pergunta e sem ninguém para fazer a ela.

→ a conversa termina.

## bv_resposta

Me disseram uma coisa. Não repito antes de saber se é verdade. Amanhã eu sei, ou deixo de querer saber.

1. "Boa estrada."
   - vai para [bv_estrada](#bv_estrada)

## bv_estrada

É a única que eu sei fazer.

→ a conversa termina.

