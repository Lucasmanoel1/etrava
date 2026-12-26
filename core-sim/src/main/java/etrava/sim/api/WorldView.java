package etrava.sim.api;

import etrava.sim.time.GameClock;
import etrava.sim.world.ChronicleEntry;
import java.util.List;

/** Vista somente leitura do estado, para a apresentação. */
public interface WorldView {
    long seed();
    GameClock clock();
    String areaId();
    ActorView player();
    /** NPCs visíveis na área carregada. */
    List<? extends ActorView> actors();
    /** Figurantes de fluxo da área carregada (F3-03); não são NPCs e não vão para o save. */
    List<? extends FiguranteView> figurantes();
    double playerX();
    double playerY();
    /** Direção para onde o jogador está virado, em radianos no plano do mundo. */
    double playerFacing();
    boolean playerMoving();
    boolean hasDestination();
    double destinationX();
    double destinationY();
    boolean flag(String name);
    double var(String name);
    /** Crônica interna do mundo — só para depuração e relatórios (RF-143). */
    List<ChronicleEntry> chronicle();
    /** Conversa com o jogador em andamento, ou null. */
    DialogueView dialogue();
    /** O caderno: tudo o que o personagem ouviu, viu ou leu, na ordem em que soube. */
    List<etrava.sim.world.KnowledgeEntry> knowledge();
    java.util.Set<String> markedFacts();
    boolean knows(String factId);
    /** Opinião do NPC sobre o jogador, de -100 a 100. */
    int opinion(String npcId);
    /** O que um NPC sabe (depuração). */
    java.util.Map<String, etrava.sim.world.KnowledgeEntry> npcKnowledge(String npcId);
    /** Qualquer NPC do mundo, esteja onde estiver; null se não existir. */
    ActorView npc(String id);
    /** Estado de cada arco de mundo (depuração e relatórios). */
    java.util.Map<String, etrava.sim.world.ArcState> arcs();
    /** Variante atual de um prop com chave; null = ainda no estado inicial. */
    String propState(String key);
    /** O que um NPC lembra (depuração). */
    List<etrava.sim.world.MemoryEntry> memories(String npcId);
    /** Texto do epílogo do capítulo; vazio enquanto ele não terminou. */
    List<String> epilogue();
    /** Texto guardado no mundo para um documento (a carta do Cap. I, a do balanço: congelados ao sair); null se não houver. */
    List<String> documentText(String itemId);
    /** present | away | departed | dead; null se o NPC não existir. */
    String npcStatus(String id);
    /** Área em que o NPC está agora; null se não existir. */
    String npcArea(String id);
    /** Dinheiro na moeda do lugar em que o jogador está (o acessor de sempre). */
    int money();
    /** A moeda do lugar em que o jogador está (id de currencies.yaml). */
    String moedaLocal();
    /** Dinheiro por moeda: id → quantia. */
    java.util.Map<String, Integer> moedas();
    /** Mochila: item → quantidade (sem o que está equipado). */
    java.util.Map<String, Integer> inventory();
    /** Encaixe → item equipado. */
    java.util.Map<String, String> equipment();
    /** Habilidade → valor de 0 a 100. */
    java.util.Map<String, Double> skills();
    /** Fome de 0 a 100. */
    double hunger();
    /** Comércio ou contêiner aberto, ou null. Preços e listas: {@code Simulation.tradeView()}. */
    etrava.sim.world.TradeSession trade();
    /** Multiplicador de preço de uma categoria ou marca (1 = normal). */
    double priceMod(String tag);
    /** Vida do jogador; o máximo vem de {@code Simulation.combat().maxHealth()}. */
    double health();
    /** Fôlego do jogador. */
    double stamina();
    /** Inimigos na área carregada. */
    List<etrava.sim.world.EnemyState> enemies();
    /** Inimigo que o jogador está atacando, ou null. */
    String attackTarget();
    /** Objetos de briga caídos no chão da área (D-250). */
    List<Improviso> improvisos();
    /** Um objeto de briga no chão: id próprio, item (categoria {@code improviso}) e lugar. */
    record Improviso(String id, String item, double x, double y) {}
    /** O personagem morreu (RF-341). */
    boolean dead();
    /** Práticas que o jogador sabe (S1). */
    java.util.Set<String> practices();
    /** Aflições de alguém ("player" ou NPC): aflição → quantidade; vazio se não tem (S1). */
    java.util.Map<String, Double> afflictions(String owner);
    /** Lugares que o jogador conhece (start, fato de {@code known} sabido ou visitado), na ordem do conteúdo. */
    java.util.Set<String> knownLocations();
    /** Reputação guardada por grupo (F4-01): id → −100..100, na ordem do conteúdo. */
    java.util.Map<String, Integer> grupos();
    /** NPCs no grupo do jogador, na ordem em que entraram (R4-02). */
    List<String> party();
    /** Vida do aliado; 0 se ele não está no grupo. */
    double allyHealth(String npcId);
    /** {@code de_pe} | {@code caido} | {@code morto}; null se não é aliado. */
    String allyState(String npcId);
}
