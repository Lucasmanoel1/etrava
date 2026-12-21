package etrava.sim.story;

import etrava.sim.api.SimEvent;
import etrava.sim.content.AfflictionDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.PracticeDef;
import etrava.sim.economy.Economy;
import etrava.sim.world.ActorState;
import etrava.sim.world.Lugares;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;

/**
 * Práticas (S1-04): o que uma prática exige, o que faz e em quem cai o custo. Quem pratica é sempre o jogador; o
 * tempo quem gasta é {@code AcoesDoJogador}. O custo nunca some: sem ninguém para recebê-lo, fica com quem fez.
 * Quem recebe não sabe de onde veio; quem está olhando só sabe que viu o jogador fazer (ato {@link #ATO}).
 */
public final class Practices {
    /** Ato (deeds.yaml) de quem é visto praticando (S2). */
    public static final String ATO = "pratica_vista";
    /** Fluxo de sorteio do redirecionamento para um lugar. */
    public static final String FLUXO = "praticas";
    private static final String LUGAR = "location:";

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Afflictions afflictions;

    Practices(ContentDb content, World world, Story story, Afflictions afflictions) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.afflictions = afflictions;
    }

    /** O alvo como NPC, ou null se a prática é no próprio jogador. */
    public static String alvoNpc(String target) {
        return target == null || Afflictions.PLAYER.equals(target) ? null : target;
    }

    /** Por que não dá para praticar agora (chave de texto), ou null se dá. */
    public String recusa(String id, String target, Economy economy) {
        PracticeDef p = content.practices().get(id);
        if (p == null || !world.practices.contains(id)) return "pratica.desconhecida";
        String npc = alvoNpc(target);
        if (npc != null && !aqui(world.npcs.get(npc))) return "pratica.sem_alvo";
        PracticeDef.Needs n = p.needs();
        if (n == null) return null;
        if (n.skill() != null && n.skill().min() != null && economy.skill(n.skill().name()) < n.skill().min())
            return "pratica.sem_habilidade";
        return n.item() != null && economy.count(n.item()) < n.itemQty() ? "pratica.sem_item" : null;
    }

    /** Depois do tempo gasto: consome o material, faz o efeito e cobra o custo. */
    public void concluir(String id, String target, boolean redirecionar, Economy economy, List<SimEvent> events) {
        PracticeDef p = content.practices().get(id);
        String npc = alvoNpc(target);
        boolean desvia = p.redirect() != null && economy.count(p.redirect().with().item()) > 0
                && (redirecionar || "redirected".equals(p.cost().bearer()));
        PracticeDef.Needs n = p.needs();
        // o objeto de transferência não se gasta; o resto é material
        if (n != null && n.item() != null
                && (p.redirect() == null || !n.item().equals(p.redirect().with().item()))) economy.take(n.item(), n.itemQty());
        story.applyAll(p.effects(), npc, "pratica:" + id, events);
        if (p.cost() != null) cobrar(p, npc, desvia, events);
        story.deed(ATO);
    }

    private void cobrar(PracticeDef p, String npc, boolean desvia, List<SimEvent> events) {
        double total = p.cost().amount();
        if (desvia) {
            String vitima = destino(p.redirect().to(), npc);
            if (vitima != null) {
                double volta = total * p.redirect().leakOrZero();
                cair(vitima, p, total - volta, events);
                cair(Afflictions.PLAYER, p, volta, events);
                return;
            }
        } else if ("target".equals(p.cost().bearer()) && npc != null) {
            cair(npc, p, total, events);
            return;
        } else if ("bystanders".equals(p.cost().bearer())) {
            List<String> perto = new ArrayList<>();
            for (ActorState a : world.npcs.values()) if (aqui(a) && !a.id.equals(npc)) perto.add(a.id);
            for (String id : perto) cair(id, p, total / perto.size(), events); // repartido: a soma é o custo
            if (!perto.isEmpty()) return;
        }
        cair(Afflictions.PLAYER, p, total, events);
    }

    /** Quem recebe o custo desviado, ou null se não há ninguém. */
    private String destino(String to, String npc) {
        if ("chosen".equals(to)) return npc;
        if (to.startsWith(LUGAR)) {
            Lugares lugares = new Lugares(content, world);
            List<String> gente = new ArrayList<>();
            for (ActorState a : world.npcs.values())
                if (a.present() && a.areaId != null && to.substring(LUGAR.length()).equals(lugares.daArea(a.areaId)))
                    gente.add(a.id);
            java.util.Collections.sort(gente);
            return gente.isEmpty() ? null : gente.get(world.fluxos.de(FLUXO).nextInt(gente.size()));
        }
        String melhor = null; // nearest: quem dorme atrás de uma parede também conta
        double menor = Double.MAX_VALUE;
        for (ActorState a : world.npcs.values()) {
            if (!aqui(a) || a.id.equals(npc)) continue;
            double d = Math.hypot(a.x - world.player.x, a.y - world.player.y);
            if (d < menor || (d == menor && a.id.compareTo(melhor) < 0)) {
                menor = d;
                melhor = a.id;
            }
        }
        return melhor;
    }

    private boolean aqui(ActorState a) {
        return a != null && a.present() && world.areaId.equals(a.areaId);
    }

    private void cair(String owner, PracticeDef p, double qty, List<SimEvent> events) {
        if (qty <= 0) return;
        for (AfflictionDef a : content.afflictions().values()) {
            if (!p.cost().kind().equals(a.from())) continue;
            events.add(new SimEvent.CostLanded(owner, a.id(), qty, p.id()));
            afflictions.add(owner, a.id(), qty, events);
            return;
        }
        org.slf4j.LoggerFactory.getLogger(Practices.class).warn("prática '{}': nenhuma aflição vem de '{}'", p.id(), p.cost().kind());
    }
}
