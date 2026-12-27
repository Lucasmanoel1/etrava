package etrava.sim.api;

/** O que a simulação avisa à apresentação a cada tick. Canal de mão única. */
public sealed interface SimEvent {

    /** O jogador chegou ao destino do último MoveTo. */
    record PlayerArrived(double x, double y) implements SimEvent {}

    /** O destino pedido era inalcançável; o jogador vai até o ponto mais próximo. */
    record DestinationAdjusted(double x, double y) implements SimEvent {}

    /**
     * O tempo saltou (esperar ou dormir).
     *
     * @param slept       true se foi sono; false se foi espera
     * @param interrupted true se algo interrompeu antes da hora prevista
     */
    record TimeSkipped(long fromTick, long toTick, boolean slept, boolean interrupted) implements SimEvent {}

    /** O caderno ganhou uma entrada nova. */
    record FactLearned(String factId, String version) implements SimEvent {}

    /** A porta de uma casa respondeu e não abriu (D-239); {@code npcId} nulo = ninguém falou, só se ouve ou se vê. */
    record PortaRespondeu(String casaId, String npcId, String text) implements SimEvent {}

    /** O morador pôs o jogador para fora (D-239); {@code semRancor}: a visita só passou da hora. */
    record PostoParaFora(String casaId, String npcId, String text, boolean semRancor) implements SimEvent {}

    record DialogueOpened(String npcId) implements SimEvent {}

    record DialogueClosed(String npcId) implements SimEvent {}

    /** Fala de uma conversa ambiente (ou resmungo de um NPC), para legenda sobre quem fala (RF-088). */
    record AmbientLine(String ambientId, String npcId, String text) implements SimEvent {}

    /** O jogador mudou de área; a apresentação precisa recarregar o cenário. */
    record AreaChanged(String fromArea, String toArea) implements SimEvent {}

    /**
     * Primeira vez num lugar nomeado (RF-007): vai para o caderno e para o mapa.
     *
     * @param location ID do lugar (content/world/locations.yaml)
     * @param areaId   área por onde se entrou
     */
    record PlaceDiscovered(String location, String areaId) implements SimEvent {}

    /** Um fato revelou um lugar: ele passa a existir no mapa da região sem o jogador ter ido lá. */
    record PlaceKnown(String location, String byFact) implements SimEvent {}

    // ---- viagem (0.2)

    /** O jogador chegou a uma saída de viagem: a apresentação abre a tela de viagem com estes destinos. */
    record TravelOffered(String exitSpot, java.util.List<String> destinos) implements SimEvent {}

    /**
     * A viagem andou (passo de uma hora).
     *
     * @param leg        trecho atual da rota (0 = o primeiro)
     * @param hoursDone  horas já andadas na viagem
     * @param hoursTotal horas previstas da viagem inteira
     * @param line       linha curta do que se vê na estrada, ou null
     */
    record TravelProgress(int leg, double hoursDone, double hoursTotal, String line) implements SimEvent {}

    /** A viagem terminou: chegou ao lugar ou foi interrompida no caminho. */
    record TravelEnded(String location, boolean interrupted) implements SimEvent {}

    // ---- caravanas (0.2, R3-01)

    /** Uma caravana saiu de um lugar. */
    record CaravanDeparted(String id, String de) implements SimEvent {}

    /**
     * Uma caravana chegou (intacta ou roubada); a carga entra no estoque pelo R3-02.
     *
     * @param em    lugar de chegada
     * @param carga marca → fração da carga normal que chegou (de 0 a 1)
     */
    record CaravanArrived(String id, String em, java.util.Map<String, Double> carga) implements SimEvent {}

    /** Houve assalto: {@code resultado} é {@code roubada} ou {@code perdida}. */
    record CaravanRobbed(String id, String resultado) implements SimEvent {}

    /**
     * Uma carta pendente chegou às mãos do jogador (R3-06): pela primeira caravana que chega aonde ele
     * está ({@code porQuem} = o primeiro membro dela) ou, sem caravana em 10 dias, por um viajante de
     * passagem ({@code porQuem} = null).
     */
    record LetterArrived(String capId, String porQuem) implements SimEvent {}

    /** Um objeto do cenário mudou de variante (a árvore brotou, foi cortada…). */
    record PropChanged(String key, String state) implements SimEvent {}

    /** O capítulo terminou: a apresentação mostra o epílogo (RF-163). O jogo continua depois. */
    record ChapterEnded(java.util.List<String> epilogue, boolean balanco) implements SimEvent {
        /** Fim de capítulo (epílogo). O balanço da estação (R6-02) usa {@code balanco = true}. */
        public ChapterEnded(java.util.List<String> epilogue) { this(epilogue, false); }
    }

    /** Etapa 7 da demo: o dia 60 acabou; a apresentação mostra o epílogo do Ato II e a tela do fim da demo. */
    record DemoEnded(java.util.List<String> epilogue) implements SimEvent {}

    /** Abriu um comércio ou um contêiner; o relógio fica parado até fechar (RF-324). */
    record TradeOpened(String partnerId, boolean container) implements SimEvent {}

    record TradeClosed(String partnerId) implements SimEvent {}

    /** Um item gastou até a marca de 50 % ou de 100 % (F4-04). */
    record ItemWorn(String itemId, int marca) implements SimEvent {}

    /** O jogador fez uma peça numa receita (F4-05). */
    record Crafted(String recipeId, String itemId, int qty) implements SimEvent {}

    /** O jogador comeu, bebeu ou usou um item. */
    record ItemUsed(String itemId) implements SimEvent {}

    /** Alguém viu o jogador fazer o que não devia. */
    record DeedSeen(String deedId, int witnesses) implements SimEvent {}

    /**
     * Um trabalho terminou (ou foi interrompido).
     *
     * @param heard texto da novidade que quem deu o trabalho contou, ou null
     * @param menos por que a paga veio menor que a cheia, na ordem em que pesou; vazia se nada tirou
     */
    record JobFinished(String jobId, double hours, int pay, boolean interrupted, String giver, String heard,
            java.util.List<Menos> menos) implements SimEvent {}

    /**
     * Um motivo de paga menor: {@code fome}, {@code imprevisto}, {@code cota}, {@code falta} ou o nome do estágio de
     * uma aflição que rende menos ({@code exausto}, {@code mao_ferida}). {@code moedas} é o que saiu, quando o desconto
     * é em moedas (cota e falta); senão 0.
     */
    record Menos(String motivo, int moedas) {}

    /** O trabalho não pôde começar (fora de hora, quem dá o trabalho não está, já foi feito hoje). */
    record JobRefused(String jobId) implements SimEvent {}

    // ---- combate e perigo (M6)

    /**
     * Um golpe. {@code attacker}/{@code target} são "jogador" ou o ID de um inimigo (ou de um NPC agredido).
     *
     * @param damage 0 = errou (ou esquivou)
     */
    record Hit(String attacker, String target, double damage, boolean heavy) implements SimEvent {}

    /** Inimigos apareceram na área (um encontro começou). */
    record EnemiesAppeared(String encounterId, int count) implements SimEvent {}

    /**
     * Um inimigo mudou de situação: fugiu, rendeu, morreu, poupado, saqueado, executado, desistiu, foi_embora, caiu, levantou,
     * e no golpe (D-251, antes do {@link Hit} dele): guardou, aparou, guarda_quebrada, brecha.
     *
     * @param line fala dele nesse momento, ou null
     */
    record EnemyChanged(String enemyId, String what, String line) implements SimEvent {}

    /** D-250: começou uma briga (e não uma luta de vida ou morte). */
    record BrawlStarted(String encounterId) implements SimEvent {}

    /** D-259: o jogador largou uma briga no meio; a sala viu, e isso corre. */
    record BrawlFled(String encounterId) implements SimEvent {}

    /** D-250: o que o jogador tem na mão mudou no meio da briga: {@code arma} | {@code punho} | {@code agarrou} | {@code quebrou}. */
    record HandChanged(String what, String itemId) implements SimEvent {}

    /** O jogador pegou o que um inimigo levava. */
    record Looted(String enemyId, java.util.List<String> items, int money) implements SimEvent {}

    /** Não dá para fazer isso agora (em combate, sem fôlego, recarga). {@code reason}: chave de texto da interface. */
    record Refused(String reason) implements SimEvent {}

    /**
     * Derrota não letal (RF-340): o personagem acorda horas depois, talvez roubado, e o mundo andou.
     *
     * @param itemsLost itens levados (IDs)
     * @param finder    NPC que o encontrou, ou null
     */
    record PlayerDefeated(long fromTick, long toTick, int moneyLost, java.util.List<String> itemsLost,
            String wakeArea, String finder, String by) implements SimEvent {}

    /** Morte de verdade (RF-341): a apresentação mostra o que aconteceu com o mundo e oferece carregar. */
    record PlayerDied(String by, java.util.List<String> summary) implements SimEvent {}

    /** O jogador se rendeu; os saqueadores levaram isto. */
    record PlayerSurrendered(int moneyLost) implements SimEvent {}

    /** O aluguel venceu hoje (F4-03). */
    record RentDue(String id, int price) implements SimEvent {}

    /** O aluguel está atrasado há {@code atraso} dias (F4-03). */
    record RentWarning(String id, int atraso) implements SimEvent {}

    /** O jogador foi despejado: o baú foi para a rua (F4-03). */
    record Evicted(String id) implements SimEvent {}

    /** A reputação do jogador num grupo mudou (F4-01). */
    record GroupChanged(String id, int de, int para) implements SimEvent {}

    /** O turno foi cumprido: a produção alcançou a cota (F4-02). */
    record ShiftDone(String shift, double produzido, int quota, int multa) implements SimEvent {}

    /** O turno terminou abaixo da cota; a multa saiu da paga (F4-02). */
    record QuotaMissed(String shift, double produzido, int quota, int multa) implements SimEvent {}

    /** O jogador faltou ao turno do dia; a multa virou dívida na companhia (F4-02). */
    /** A companhia descontou da paga a dívida de faltas (D-231). */
    record DebtPaid(int valor) implements SimEvent {}
    record ShiftMissed(String shift, int dia, int multa) implements SimEvent {}

    // ---- grupo (0.2, R4-02)

    /** O grupo mudou: {@code entrou} = true quando o NPC entrou; false quando saiu. */
    record PartyChanged(String npc, boolean entrou) implements SimEvent {}

    /** Um aliado caiu (vida zerada, mas vivo). */
    record AllyDown(String npc) implements SimEvent {}

    /** Um aliado caído se levantou. */
    record AllyUp(String npc) implements SimEvent {}

    /** Um aliado morreu (só em contexto letal). */
    record AllyDied(String npc) implements SimEvent {}

    /** Uma aflição mudou de estágio (S1-05); {@code tag} nulo = acabou. Sem fato sobre a origem. */
    record AfflictionChanged(String owner, String id, String tag, double qty) implements SimEvent {}

    /** Um custo de prática caiu em alguém (S1-04); {@code from} é a prática. A vítima não sabe de quem veio. */
    record CostLanded(String owner, String id, double qty, String from) implements SimEvent {}

    /** Mentira (D-226): os copos sacodem e batem na mesa. */
    record DiceRolled() implements SimEvent {}

    /** Mentira: os copos subiram; {@code won}: o outro perde o dado. */
    record DiceShown(boolean won) implements SimEvent {}

    /** Mentira: a partida acabou e o dinheiro trocou de mão. */
    record GameSettled(String npc, int money) implements SimEvent {}
}
