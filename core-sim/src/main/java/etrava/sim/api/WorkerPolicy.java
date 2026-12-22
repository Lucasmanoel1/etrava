package etrava.sim.api;

import etrava.sim.content.ContentDb;
import etrava.sim.content.ItemDef;
import etrava.sim.content.JobDef;
import etrava.sim.content.MerchantDef;
import etrava.sim.economy.Economy;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Política de jogador headless {@code trabalhador} (SPEC 9): trabalha no que
 * houver, compra comida na taverna à tarde, come quando tem fome e dorme à noite.
 * Tudo por {@link Command}s, como um jogador faria — então a partida fica no
 * registro de comandos e pode ser reexecutada. Serve para provar que dá para
 * viver só trabalhando e comerciando (marco M5) e para o {@code gradlew simulate}.
 */
public final class WorkerPolicy {
    /** Come quando a fome passa disto. */
    public static final double EAT_AT = 50;
    /** Compra comida quando tem menos que isto de "comida guardada" (soma do quanto cada item sacia). */
    public static final int FOOD_RESERVE = 110;
    private static final int SHOP_FROM = 15, SLEEP_FROM = 22, WAKE_AT = 6;
    private int shopFrom = SHOP_FROM;
    private double eatAt = EAT_AT;

    private final Simulation sim;
    private final ContentDb content;
    private String shop;
    /** A maior fome vista entre uma decisão e outra (para os testes). */
    private double maxHunger;

    public WorkerPolicy(Simulation sim, String shop) {
        this.sim = sim;
        this.content = sim.content();
        this.shop = shop;
    }

    public double maxHunger() { return maxHunger; }

    /** Troca a loja onde compra comida (quem viaja compra onde estiver). */
    void shop(String novaLoja) { this.shop = novaLoja; }

    /** A partir de que hora compra comida e com que fome come (quem está longe de casa se prepara mais cedo). */
    void rotina(int comprarDesde, double comerCom) { this.shopFrom = comprarDesde; this.eatAt = comerCom; }

    /** Joga {@code days} dias de jogo. */
    public void run(int days) {
        long end = sim.view().clock().tick() + days * sim.view().clock().ticksPerDay();
        while (sim.view().clock().tick() < end) decide();
    }

    /** Uma decisão: comer, trabalhar, comprar, dormir ou esperar uma hora. */
    void decide() {
        WorldView v = sim.view();
        maxHunger = Math.max(maxHunger, v.hunger());
        if (v.trade() != null) {
            sim.submit(new Command.CloseTrade());
            sim.step();
            return;
        }
        eat();
        int hour = v.clock().hour();
        for (JobDef job : content.jobs().values()) {
            if (!dayJob(job) || job.porTrecho()) continue; // trabalho de viagem (guarda de caravana): o robô não viaja
            if (!sim.economy().canWork(job) && !goWhere(job.area(), job.giver())) continue;
            if (sim.economy().canWork(job)) {
                sim.submit(new Command.Work(job.id()));
                sim.step();
                resolverImprevisto(sim);
                return;
            }
        }
        if (hour >= shopFrom && hour < SLEEP_FROM && foodStored() < FOOD_RESERVE) {
            MerchantDef m = content.merchants().get(shop);
            if (m != null && !shopOpen()) goWhere(v.npcArea(m.npc()), m.npc());
            if (shopOpen()) {
                shop();
                return;
            }
        }
        if (hour >= SLEEP_FROM || hour < WAKE_AT - 1) {
            sim.submit(new Command.Sleep());
        } else {
            sim.submit(new Command.Wait(1));
        }
        sim.step();
    }

    /** D-226: um imprevisto parou o serviço; o robô escolhe a última saída de cada nó (a mais segura) e volta a trabalhar. */
    public static void resolverImprevisto(Simulation sim) {
        for (int i = 0; i < 20 && sim.view().dialogue() != null && sim.view().dialogue().narrada(); i++) {
            int n = sim.view().dialogue().choices().size();
            sim.submit(n == 0 ? new Command.Advance() : new Command.Choose(n - 1));
            sim.step();
        }
    }

    /** Come o que sacia menos, até a fome baixar. Comer não gasta tempo. */
    void eat() {
        while (sim.view().hunger() >= eatAt) {
            String food = sim.view().inventory().keySet().stream()
                    .map(id -> content.items().get(id)).filter(i -> i != null && i.food() > 0)
                    .min(Comparator.comparingInt(ItemDef::food)).map(ItemDef::id).orElse(null);
            if (food == null) return;
            sim.submit(new Command.UseItem(food));
            sim.stepPaused();
        }
    }

    private int foodStored() {
        int total = 0;
        for (Map.Entry<String, Integer> e : sim.view().inventory().entrySet()) {
            ItemDef item = content.items().get(e.getKey());
            if (item != null) total += item.food() * e.getValue();
        }
        return total;
    }

    /** O trabalhador só pega serviço de dia: a vigia noturna do Posto (H4) fica para quem quer briga. */
    private static boolean dayJob(JobDef job) {
        return job.from() != null && Integer.parseInt(job.from().substring(0, 2)) < 17;
    }

    /**
     * Vai para a área onde alguém está (atalho da simulação headless: o trajeto a pé não muda nada
     * que a política precise). Devolve true se agora está lá.
     */
    private boolean goWhere(String area, String npc) {
        WorldView v = sim.view();
        if (area == null || area.equals(v.areaId())) return area != null;
        if (npc != null && !area.equals(v.npcArea(npc))) return false; // quem dá o serviço não está lá
        if (!atalho(area, v.areaId())) return false; // lugar de fora da partida: só viajando
        sim.submit(new Command.EnterArea(area, null));
        sim.step();
        return area.equals(sim.view().areaId());
    }

    /**
     * O atalho vale dentro do lugar atual e entre os lugares de partida (a vila e o Posto, como no MVP);
     * lugar de fora (Brasa-Velha, a estrada do cobre) só se alcança viajando.
     */
    private boolean atalho(String destino, String daqui) {
        String l = lugar(destino);
        if (java.util.Objects.equals(l, lugar(daqui))) return true;
        var def = l == null ? null : content.locations().get(l);
        if (def != null && !def.start()) return false;
        var daquiDef = lugar(daqui) == null ? null : content.locations().get(lugar(daqui));
        return daquiDef == null || daquiDef.start(); // de um lugar de fora, só viajando de volta
    }

    private String lugar(String area) {
        ContentDb.AreaEntry e = area == null ? null : content.areaEntry(area);
        return e == null ? null : e.location();
    }

    private boolean shopOpen() {
        MerchantDef m = content.merchants().get(shop);
        return m != null && sim.economy().canTrade(m);
    }

    /** Compra o que der mais comida por moeda até ter reserva para um dia. */
    private void shop() {
        sim.submit(new Command.OpenTrade(shop));
        sim.step();
        for (int guard = 0; guard < 20 && foodStored() < FOOD_RESERVE; guard++) {
            TradeView t = sim.tradeView();
            if (t == null) break;
            TradeView.Offer best = bestFood(t.offers());
            if (best == null) break;
            sim.submit(new Command.Buy(best.item()));
            sim.stepPaused();
        }
        sim.submit(new Command.CloseTrade());
        sim.step();
    }

    private TradeView.Offer bestFood(List<TradeView.Offer> offers) {
        TradeView.Offer best = null;
        double bestRatio = 0;
        for (TradeView.Offer o : offers) {
            ItemDef item = content.items().get(o.item());
            if (!o.possible() || item == null || item.food() <= 0) continue;
            double ratio = item.food() / (double) o.price();
            if (ratio > bestRatio) {
                bestRatio = ratio;
                best = o;
            }
        }
        return best;
    }

    /** Atalho para quem só quer saber se a fome está sob controle. */
    public static boolean starving(WorldView v) {
        return v.hunger() >= Economy.STARVING;
    }
}
