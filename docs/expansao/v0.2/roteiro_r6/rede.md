# Rede Saran

- **Papel:** Do entreposto do sal; caravaneira dos Cantões, prima de Ibbo.
- **Camada:** A
- **Comunidade:** cantoes
- **ID:** rede · diálogo `rede`

## Como a conversa começa

1. só se: a marca "sal_de_fora" está ligada → [ramil](#ramil)
2. sempre → [balcao](#balcao)

## balcao

Bom dia custa nada, e eu ainda assim desconto. Os Saran nunca deram nada de graça e nunca roubaram de ninguém.

1. "Está sem sal no balcão."
   - só se: a marca "entreposto_sem_sal" está ligada
   - vai para [sem_sal](#sem_sal)
2. "Soube que o sal sem selo anda por aí."
   - só se: não (a marca "denunciou_tisa" está ligada) e "O sal que falta" está em sem_sal
   - vai para [denuncia](#denuncia)
3. "A estrada anda cara?"
   - vai para [estrada](#estrada)
4. "Quanto custa o sal por aqui?"
   - vai para [preco](#preco)
5. "Só olhando."
   - encerra a conversa

## sem_sal

Pedi. Os Saran pedem sempre, o sal é que não vem sempre. A estrada tem humor próprio e eu não pago por ele.

→ a conversa termina.

## estrada

A estrada cobra duas vezes e manda a nota para mim. Se a carga chega inteira, meu pai ainda diz que foi sorte.

→ a conversa termina.

## preco

O de hoje, que é o de ontem com a fome de amanhã. Quer discutir? Eu gosto.

→ a conversa termina.

## denuncia

Sem selo, é? Diz o nome da carregadora, que eu anoto. Nome de família eu guardo bem.

1. "É a Tisa. Vende pela porta dos fundos."
   - faz: a marca "denunciou_tisa" fica ligada
   - faz: a opinião de Rede Saran sobre o jogador sobe 6
   - faz: Tisa sai por um tempo
   - faz: daqui a 240 h: Tisa passa a estar presente; a marca "tisa_voltou" fica ligada
   - escolha relevante: muda o mundo em lugar, gente
   - vai para [anotado](#anotado)
2. "Esquece. Foi só conversa."
   - encerra a conversa

## anotado

Anotado. Não é vingança, é registro: a casa Saran vende com selo ou não vende.

→ a conversa termina.

## ramil

O sal que tapou o buraco veio de um tal Ramil. Escuta o nome: parece nome de quem deve. O crédito dele aqui já está cortado, e família não esquece.

1. "Ele é quem, afinal?"
   - encerra a conversa
2. "Entendi."
   - encerra a conversa

