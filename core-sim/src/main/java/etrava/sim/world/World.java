package etrava.sim.world;

import etrava.sim.api.ActorView;
import etrava.sim.api.WorldView;
import etrava.sim.rng.Fluxos;
import etrava.sim.time.GameClock;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.TreeMap;

/**
 * Raiz do estado da simulação (SPEC 3.5). Tudo o que muda durante o jogo mora
 * aqui e é gravado no save; a {@code Simulation} só guarda o que dá para
 * recalcular (grade de navegação, listas de conveniência).
 */
public final class World implements WorldView {
    public static final String PLAYER_SPRITE = "personagem.aprendiz";

    public final long seed;
    public final Fluxos fluxos;
    public final GameClock clock;
    public final ActorState player = new ActorState("jogador", PLAYER_SPRITE);
    /** Todos os NPCs do mundo, na ordem do conteúdo. */
    public final Map<String, ActorState> npcs = new LinkedHashMap<>();
    public final Map<String, Boolean> flags = new TreeMap<>();
    public final Map<String, Double> vars = new TreeMap<>();
    /** Efeitos futuros, mantidos em ordem de (tick, seq). */
    public final List<Scheduled> scheduled = new ArrayList<>();
    public final List<ChronicleEntry> chronicle = new ArrayList<>();
    /** Lugares conhecidos, para {@link #knownLocations()}; montado pela {@link TrocaDeArea}. Não vai para o save. */
    public Lugares lugares;
    public long nextSeq;

    /** O que o jogador sabe; pode haver várias entradas do mesmo fato (fontes e versões diferentes). */
    public final List<KnowledgeEntry> playerKnowledge = new ArrayList<>();
    /** Fatos que o jogador marcou no caderno como de interesse. */
    public final Set<String> marked = new TreeSet<>();
    /** O que cada NPC sabe: NPC → fato → entrada (um NPC acredita numa versão só). */
    public final Map<String, Map<String, KnowledgeEntry>> npcKnowledge = new LinkedHashMap<>();
    /** NPC → falas de abertura já ditas e, com "#", nós de início já ouvidos; na ordem em que saíram. */
    public final Map<String, Set<String>> falasDitas = new TreeMap<>();
    /** Opinião de cada NPC sobre o jogador, de -100 a 100. */
    public final Map<String, Integer> opinions = new TreeMap<>();

    /** Estado dos arcos de mundo, na ordem do conteúdo. */
    public final Map<String, ArcState> arcs = new LinkedHashMap<>();
    /** Variante atual dos props com chave; só os que já mudaram (os demais estão no estado inicial). */
    public final Map<String, String> props = new TreeMap<>();
    /** Lembranças de cada NPC, da mais antiga para a mais nova (RF-084). */
    public final Map<String, List<MemoryEntry>> memories = new TreeMap<>();
    /** Multiplicador dos prazos dos arcos: 1 = Normal, 2 = Contemplativo (RF-145). */
    public double pace = 1.0;
    /** Nome que o jogador deu ao personagem no novo jogo; vazio = "o aprendiz". */
    public String playerName = "";
    /** Epílogo de cada capítulo já encerrado: capítulo → linhas (save 8). */
    public final Map<String, List<String>> epilogues = new TreeMap<>();
    /**
     * Texto do epílogo do Cap. I, depois de montado; vazio enquanto o capítulo corre.
     * É uma vista de {@code epilogues.get("cap1")}: escrever aqui escreve lá.
     */
    public final List<String> epilogue = new AbstractList<>() {
        private List<String> lido() { return epilogues.getOrDefault(CAPITULO_INICIAL, List.of()); }
        private List<String> escrito() { return epilogues.computeIfAbsent(CAPITULO_INICIAL, k -> new ArrayList<>()); }
        @Override public String get(int i) { return lido().get(i); }
        @Override public int size() { return lido().size(); }
        @Override public String set(int i, String s) { return escrito().set(i, s); }
        @Override public void add(int i, String s) { escrito().add(i, s); }
        @Override public String remove(int i) { return escrito().remove(i); }
    };

    // ---- capítulos e viagem (save 8, R1-01)
    public static final String CAPITULO_INICIAL = "cap1";
    /** Capítulo do mundo. */
    public String chapter = CAPITULO_INICIAL;
    /** Capítulo do jogador (pode estar atrás do mundo, longe da comarca). */
    public String playerChapter = CAPITULO_INICIAL;
    /** Id da origem da partida (content/origins); vai no save 9. */
    public String origin = ORIGEM_PADRAO;
    public static final String ORIGEM_PADRAO = "pedra_mansa";
    /** Cartas de fim de capítulo ainda não entregues: {@code letterId}, {@code capId}, {@code fromNpc} (pode ser nulo). */
    public final List<Map<String, String>> pendingLetters = new ArrayList<>();
    /** Correio entre regiões: cartas em trânsito e já entregues ({@code fato, versao, de, para, chegaDia, estado}). */
    public final List<Map<String, String>> correio = new ArrayList<>();
    /** Viagem em andamento; nulo fora de viagem. */
    public Journey journey;
    /** NPC → conjunto de agenda ativo; ausente = o conjunto inicial do NPC. */
    public final Map<String, String> npcScheduleSet = new TreeMap<>();
    /** Estado das caravanas (R3-01); ausente = ainda não saiu do primeiro extremo. Ordem estável. */
    public final Map<String, CaravanState> caravans = new TreeMap<>();
    /** Preço por lugar (R3-02): lugar → marca → fator. Ausente = 1. A camada global é {@link #priceMods}. */
    public final Map<String, Map<String, Double>> priceModsLugar = new TreeMap<>();

    // ---- vida do personagem (M5): dinheiro, mochila, corpo, habilidades, fome
    /** Dinheiro por moeda (content/world/currencies.yaml): moeda → quantia. Ordem estável. */
    public final Map<String, Integer> moedas = new TreeMap<>();
    /** A moeda de quando nada diz outra: a de Covelas. */
    public static final String MOEDA_PADRAO = "cobre";
    /** Área → moeda da região do lugar da área; ligada pela troca de área. */
    public java.util.function.Function<String, String> moedaDaArea = a -> MOEDA_PADRAO;
    /** Item → quantidade na mochila (fora o que está equipado). */
    public final Map<String, Integer> inventory = new TreeMap<>();
    /** Encaixe (mainHand, offHand, body, head, accessory) → item. */
    public final Map<String, String> equipment = new TreeMap<>();
    /** Habilidade → valor de 0 a 100 (RF-180). */
    public final Map<String, Double> skills = new TreeMap<>();
    /** Fome de 0 (satisfeito) a 100 (faminto). Sobe com o tempo; cai ao comer. */
    public double hunger;
    /** Tipo de item → desgaste de 0 a 100 (F4-04, D-180); ausente = 0. */
    public final Map<String, Double> desgaste = new TreeMap<>();
    /** Aflições (S1-02): dono ({@code player} ou id de NPC) → aflição → quantidade. Ordem estável; sem entradas zeradas. */
    public final Map<String, Map<String, Double>> afflictions = new TreeMap<>();
    /** NPC → conjunto de agenda que ele tinha antes de uma aflição o pôr de cama (S1-05); some ao recuperar. */
    public final Map<String, String> afflictionPrevSet = new TreeMap<>();
    /** Práticas que o jogador conhece (S1-02). Ordem estável. */
    public final Set<String> practices = new TreeSet<>();
    /** Trabalho → último dia em que foi feito (um por dia). */
    public final Map<String, Integer> jobDay = new TreeMap<>();

    // ---- economia (M5)
    /** Categoria ou marca → multiplicador de preço (RF-262/263). Ausente = 1. */
    public final Map<String, Double> priceMods = new TreeMap<>();
    public final Map<String, MerchantState> merchants = new TreeMap<>();
    /** Contêiner → item → quantidade. */
    public final Map<String, Map<String, Integer>> containers = new TreeMap<>();
    /** Contêiner → último dia em que o dono repôs. */
    public final Map<String, Integer> containerRestock = new TreeMap<>();
    /** Contêiner até o qual o jogador está indo (null = nenhum). */
    public String pendingContainer;
    /** Detalhe do mapa que o jogador vai examinar ao chegar perto (D-227). Não vai para o save. */
    public String pendingDetail;
    /** Trabalho ou comércio pedido por um diálogo; começa quando a conversa acaba. Não vai para o save. */
    public String pendingJob, pendingTrade;
    /** Trabalho parado por um imprevisto (D-226): segue assim que a conversa fechar. Não vai para o save. */
    public TrabalhoParado trabalhoParado;

    /** @param inicio tick em que o serviço começou; {@code faltam}: ticks que ainda faltam; {@code faminto}: começou faminto */
    public record TrabalhoParado(String job, long inicio, long faltam, boolean faminto) {}
    /** Prática pedida por uma conversa (S1-04): começa quando ela fechar. Alvo nulo = o próprio jogador. */
    public String pendingPractice, pendingPracticeTarget;
    /** Cena pedida no meio de uma conversa (abre quando ela fechar) e sono pedido na cama (D-231). */
    public String pendingScene, pendingSceneArea;
    public boolean pendingSleep;
    /** Horas a passar quando a conversa fechar (efeito {@code pass}, D-242); não vai para o save. */
    public double pendingHours;
    /** Comércio ou contêiner aberto; não vai para o save. */
    public TradeSession trade;

    // ---- combate e perigo (M6)
    /** Vida e fôlego do jogador (RF-221). Os máximos dependem do Vigor: ver {@code Combat}. */
    public double health = 100, stamina = 100;
    /** Inimigos na área carregada, na ordem em que apareceram. */
    public final List<EnemyState> enemies = new ArrayList<>();
    /** D-250: o que dá para agarrar no chão durante uma briga. */
    public final List<Improviso> improvisos = new ArrayList<>();
    /** D-250: numa briga, o jogador sacou a arma equipada. */
    public boolean armaSacada;
    /** D-250: objeto de briga na mão (id do item) e quantos golpes ele ainda aguenta. */
    public String improvisoNaMao;
    public int improvisoGolpes;
    /** D-250: nesta briga o jogador já acertou alguém com a arma sacada (o ato só vale uma vez por briga). */
    public boolean puxouArma;
    public long nextEnemySeq;
    /** Encontro → tick em que aconteceu pela última vez. */
    public final Map<String, Long> encounterLast = new TreeMap<>();
    /** Inimigo que o jogador está atacando (null = nenhum) e se continua atacando (botão segurado, RF-220). */
    public String attackTarget;
    public boolean attackRepeat;
    /** Tick a partir do qual o jogador pode golpear de novo. */
    public long attackReadyTick;
    /** Tick do último golpe ou esquiva: o fôlego só volta um pouco depois. */
    public long exertTick = -1_000_000;
    /** Habilidade de combate → tick em que a recarga termina (RF-222). */
    public final Map<String, Long> cooldowns = new TreeMap<>();
    /** Esquiva: ticks que faltam e direção. Esquivando, o jogador não é atingido. */
    public int dodgeTicks;
    public double dodgeX, dodgeY;
    /** O personagem morreu (RF-341): nada mais anda até carregar um save. */
    public boolean dead;

    // ---- grupo (R4-02)
    /**
     * Máximo de companheiros no grupo. Constante, e não dado: a 0.2 admite um só ({@code party add} com o grupo
     * cheio vira {@code Refused("grupo.cheio")}). Os dados já são lista, então subir o limite é mudar este número.
     */
    public static final int MAX_GRUPO = 1;
    public static final String DE_PE = "de_pe", CAIDO = "caido", MORTO = "morto";

    /** Vida e estado de um aliado do grupo. */
    public static final class AllyState {
        public double vida;
        /** {@link #DE_PE} | {@link #CAIDO} | {@link #MORTO}. */
        public String estado;

        public AllyState(double vida, String estado) {
            this.vida = vida;
            this.estado = estado;
        }
    }

    /** Aluguéis da origem (F4-03): id → pago até o dia e avisos. */
    public final Map<String, etrava.sim.economy.Aluguel.Estado> aluguel = new java.util.LinkedHashMap<>();

    /** O {@code pagoAte} de partida de cada aluguel (não é salvo): o save só guarda o que saiu dele. */
    public final Map<String, Integer> aluguelInicio = new java.util.LinkedHashMap<>();

    /** Reputação por grupo (F4-01): id → −100..100. Começa no {@code start} de groups.yaml. */
    public final Map<String, Integer> grupos = new java.util.LinkedHashMap<>();

    /** O {@code start} de cada grupo (não é salvo; a simulação preenche): o save só guarda o que saiu dele. */
    public final Map<String, Integer> gruposInicio = new java.util.LinkedHashMap<>();

    @Override public Map<String, Integer> grupos() { return grupos; }

    /** Faltas por turno (F4-02): id do turno → quantas vezes faltou. Vazio = nenhuma. */
    public final Map<String, Integer> turno = new java.util.TreeMap<>();
    /** Dívidas por credor (F4-02): "companhia" → multas de falta somadas. Vazio = nenhuma. */
    public final Map<String, Integer> dividas = new java.util.TreeMap<>();
    /** Último dia já conferido pelo passo de dia do turno (0 = nunca). */
    public int turnoConferido;

    /** NPCs no grupo do jogador, na ordem em que entraram. */
    public final List<String> party = new ArrayList<>();
    /** Vida e estado de cada aliado do grupo. */
    public final Map<String, AllyState> allies = new TreeMap<>();
    /** Dias seguidos em que o companheiro ficou sem a paga (A2); ausente = 0. */
    public final Map<String, Integer> diasSemPagar = new TreeMap<>();

    /** O predicado único (A3): o NPC está no grupo do jogador? Agendas, troca de área, avanço e derrota o respeitam. */
    public boolean noGrupo(String npcId) { return npcId != null && party.contains(npcId); }

    /** Conversa ambiente em andamento (null = nenhuma), próxima fala e quando ela sai. */
    public String ambientId;
    public int ambientLine;
    public long ambientNextTick;
    /** Tick em que cada conversa ambiente tocou pela última vez. */
    public final Map<String, Long> ambientLast = new TreeMap<>();

    /** NPC que o jogador está indo agredir (null = ninguém). Não vai para o save. */
    public String pendingStrike;
    /** NPC com quem o jogador está indo falar (null = ninguém). */
    public String pendingTalk;
    /** Conversa com o jogador em andamento; não vai para o save. */
    public DialogueSession dialogue;

    /** Há conversa aberta que para o mundo? A cena de grupo (F4-06) não para: o tempo corre. */
    public boolean conversaParaMundo() { return dialogue != null && !dialogue.cena; }

    /** O NPC está sendo encenado por uma cena aberta (a agenda não mexe nele). */
    public boolean encenado(String npcId) { return dialogue != null && dialogue.encenados.contains(npcId); }

    public String areaId;
    public boolean hasDestination;
    public double destinationX;
    public double destinationY;
    /** Direção do movimento por teclado (WASD), em mundo; (0, 0) parado. */
    public double dirX, dirY;

    /** NPCs visíveis na área carregada; recalculado pela simulação. */
    public final List<ActorState> visible = new ArrayList<>();

    /** Figurantes de fluxo da área carregada; a {@code Multidao} é quem os move. Fora do save e do hash. */
    public List<? extends etrava.sim.api.FiguranteView> figurantes = List.of();

    public World(long seed, long ticksPerDay) {
        this.seed = seed;
        this.fluxos = new Fluxos(seed);
        this.clock = new GameClock(ticksPerDay);
    }

    @Override public long seed() { return seed; }
    @Override public GameClock clock() { return clock; }
    @Override public String areaId() { return areaId; }
    @Override public ActorView player() { return player; }
    @Override public List<ActorState> actors() { return visible; }
    @Override public List<? extends etrava.sim.api.FiguranteView> figurantes() { return figurantes; }
    @Override public double playerX() { return player.x; }
    @Override public double playerY() { return player.y; }
    @Override public double playerFacing() { return player.facing; }
    @Override public boolean playerMoving() { return player.moving; }
    @Override public boolean hasDestination() { return hasDestination; }
    @Override public double destinationX() { return destinationX; }
    @Override public double destinationY() { return destinationY; }
    @Override public boolean flag(String name) { return flags.getOrDefault(name, false); }
    @Override public double var(String name) { return vars.getOrDefault(name, 0.0); }
    @Override public List<ChronicleEntry> chronicle() { return chronicle; }
    @Override public ActorView npc(String id) { return npcs.get(id); }
    @Override public etrava.sim.api.DialogueView dialogue() { return dialogue; }
    @Override public List<KnowledgeEntry> knowledge() { return playerKnowledge; }
    @Override public Set<String> markedFacts() { return marked; }
    @Override public int opinion(String npcId) { return opinions.getOrDefault(npcId, 0); }
    @Override public Map<String, KnowledgeEntry> npcKnowledge(String npcId) {
        return npcKnowledge.getOrDefault(npcId, Map.of());
    }
    @Override public boolean knows(String factId) {
        return playerKnowledge.stream().anyMatch(k -> k.fact().equals(factId));
    }
    @Override public Map<String, ArcState> arcs() { return arcs; }
    @Override public String propState(String key) { return props.get(key); }
    @Override public List<MemoryEntry> memories(String npcId) { return memories.getOrDefault(npcId, List.of()); }
    @Override public List<String> epilogue() { return epilogue; }
    @Override public List<String> documentText(String itemId) {
        List<String> t = epilogues.get(itemId);
        return t == null || t.isEmpty() ? null : t;
    }
    @Override public String npcStatus(String id) {
        ActorState n = npcs.get(id);
        return n == null ? null : n.status;
    }
    @Override public String npcArea(String id) {
        ActorState n = npcs.get(id);
        return n == null ? null : n.areaId;
    }
    /** A moeda do lugar em que o jogador está agora. */
    @Override public String moedaLocal() {
        String m = moedaDaArea.apply(areaId);
        return m == null ? MOEDA_PADRAO : m;
    }
    /** Dinheiro na moeda do lugar. */
    public int dinheiro() { return dinheiro(moedaLocal()); }
    public int dinheiro(String moeda) { return moedas.getOrDefault(moeda, 0); }
    /** Soma (ou tira, se negativo) dinheiro na moeda do lugar. */
    public void somar(int delta) { somar(moedaLocal(), delta); }
    public void somar(String moeda, int delta) { moedas.merge(moeda, delta, Integer::sum); }
    @Override public int money() { return dinheiro(); }
    @Override public Map<String, Integer> moedas() { return moedas; }
    @Override public Map<String, Integer> inventory() { return inventory; }
    @Override public Map<String, String> equipment() { return equipment; }
    @Override public Map<String, Double> skills() { return skills; }
    @Override public double hunger() { return hunger; }
    @Override public TradeSession trade() { return trade; }
    @Override public double priceMod(String tag) { return priceMods.getOrDefault(tag, 1.0); }
    @Override public double health() { return health; }
    @Override public double stamina() { return stamina; }
    @Override public List<EnemyState> enemies() { return enemies; }
    @Override public List<Improviso> improvisos() { return improvisos; }
    @Override public String attackTarget() { return attackTarget; }
    @Override public boolean dead() { return dead; }
    @Override public Set<String> knownLocations() { return lugares == null ? Set.of() : lugares.conhecidos(); }
    @Override public Set<String> practices() { return practices; }
    @Override public Map<String, Double> afflictions(String owner) { return afflictions.getOrDefault(owner, Map.of()); }
    @Override public List<String> party() { return party; }
    @Override public double allyHealth(String npcId) {
        AllyState a = allies.get(npcId);
        return a == null ? 0 : a.vida;
    }
    @Override public String allyState(String npcId) {
        AllyState a = allies.get(npcId);
        return a == null ? null : a.estado;
    }
}
