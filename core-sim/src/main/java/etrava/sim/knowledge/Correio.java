package etrava.sim.knowledge;

import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.FactDef;
import etrava.sim.content.LocationDef;
import etrava.sim.content.NewsDef;
import etrava.sim.content.NpcDef;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.world.Lugares;
import etrava.sim.world.World;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O correio entre regiões (ARQUITETURA §7.4): um fato {@code spread: wide} aprendido por qualquer NPC da região
 * de origem entra em trânsito uma vez por par de regiões; o atraso é sorteado no fluxo {@code correio}; ao chegar,
 * um portador presente no destino o aprende, na versão da facção dele. Sem portador presente, a carta espera.
 * Chamado uma vez por dia. O estado fica em {@code world.correio} (cartas em trânsito e as já entregues, que
 * impedem um segundo envio).
 */
public final class Correio {
    public static final String FLUXO = "correio";
    public static final String TRANSITO = "transito", ENTREGUE = "entregue";

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Correio(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /** Uma vez por dia: despacha o que acabou de ser aprendido e entrega o que já deu o prazo. */
    public void dia(List<SimEvent> events) {
        if (content.news().isEmpty()) return;
        Lugares lugares = new Lugares(content, world);
        for (NewsDef n : content.news().values()) {
            if (!"wide".equals(n.spread())) continue;
            for (FactDef fato : content.facts().values()) {
                if (!"wide".equals(fato.spread()) || carta(fato.id(), n) != null) continue;
                KnowledgeEntry primeiro = primeiroDaRegiao(fato.id(), n.from(), lugares);
                if (primeiro == null) continue;
                int atraso = n.minDays() + world.fluxos.de(FLUXO).nextInt(n.maxDays() - n.minDays() + 1);
                Map<String, String> c = new LinkedHashMap<>();
                c.put("fato", fato.id());
                c.put("versao", primeiro.version());
                c.put("de", n.from());
                c.put("para", n.to());
                c.put("chegaDia", Integer.toString(primeiro.day() + atraso));
                c.put("estado", TRANSITO);
                world.correio.add(c);
            }
        }
        for (Map<String, String> c : world.correio) {
            if (!TRANSITO.equals(c.get("estado")) || world.clock.day() < Integer.parseInt(c.get("chegaDia"))) continue;
            NewsDef n = content.news().get(c.get("de") + "->" + c.get("para"));
            if (n == null) continue;
            for (String id : n.carrierList()) {
                ActorState p = world.npcs.get(id);
                if (p == null || !p.present() || !c.get("para").equals(regiaoDe(p, lugares))) continue;
                NpcDef def = content.npcs().get(id);
                FactDef fato = content.facts().get(c.get("fato"));
                String versao = c.get("versao");
                String daFaccao = fato == null || def == null || def.faction() == null || fato.interpretations() == null
                        ? null : fato.interpretations().get(def.faction());
                if (daFaccao != null && fato.hasVersion(daFaccao)) versao = daFaccao;
                story.learn(id, c.get("fato"), versao, "rumor", "correio:" + c.get("de"), events);
                c.put("estado", ENTREGUE);
                break;
            }
        }
    }

    private Map<String, String> carta(String fato, NewsDef n) {
        for (Map<String, String> c : world.correio)
            if (fato.equals(c.get("fato")) && n.from().equals(c.get("de")) && n.to().equals(c.get("para"))) return c;
        return null;
    }

    /** O registro mais antigo (dia de aprendizado) entre os NPCs da região; null se ninguém sabe. */
    private KnowledgeEntry primeiroDaRegiao(String fato, String regiao, Lugares lugares) {
        KnowledgeEntry melhor = null;
        for (ActorState a : world.npcs.values()) {
            KnowledgeEntry k = world.npcKnowledge(a.id).get(fato);
            if (k == null || (melhor != null && k.day() >= melhor.day())) continue;
            // F6-06: o que chegou pelo próprio correio não volta como notícia nova (sem eco entre as regiões)
            if (k.source() != null && k.source().startsWith("correio:")) continue;
            if (regiao.equals(regiaoDe(a, lugares))) melhor = k;
        }
        return melhor;
    }

    /** A região do NPC: a do lugar do conjunto de agenda em vigor; senão, a do lugar da área em que está. */
    private String regiaoDe(ActorState a, Lugares lugares) {
        String conjunto = world.npcScheduleSet.get(a.id);
        if (conjunto == null && content.npcs().get(a.id) != null) conjunto = content.npcs().get(a.id).scheduleStart();
        LocationDef loc = conjunto == null ? null : content.locations().get(conjunto);
        if (loc == null && a.areaId != null) {
            String lugar = lugares.daArea(a.areaId);
            loc = lugar == null ? null : content.locations().get(lugar);
        }
        return loc == null ? null : loc.region();
    }
}
