package etrava.sim.knowledge;

import etrava.sim.content.ContentDb;
import etrava.sim.content.FactDef;
import etrava.sim.content.NpcDef;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;

/** Rumores entre NPCs: quem conta o quê a quem, e quando a história chega torta. */
public final class Rumores {
    /** Chance de um NPC passar um rumor a outro a cada hora juntos, e de ele sair distorcido. */
    public static final double RUMOR_CHANCE = 0.5, DISTORT_CHANCE = 0.15;
    /** Parentes e amigos contam mais um ao outro; rivais, menos (RF-086). */
    public static final double CLOSE_FACTOR = 1.5, RIVAL_FACTOR = 0.4;
    public static final String SLEEPING = "dormir";

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Rumores(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /**
     * Uma vez por hora de jogo: NPCs que estão juntos (e acordados) contam uns aos
     * outros o que sabem. Às vezes a história chega torta (RF-122).
     */
    public void spreadRumors() {
        List<ActorState> npcs = new ArrayList<>(world.npcs.values());
        for (int i = 0; i < npcs.size(); i++) {
            for (int j = i + 1; j < npcs.size(); j++) {
                ActorState a = npcs.get(i), b = npcs.get(j);
                if (!a.present() || !b.present() || !together(a, b)
                        || SLEEPING.equals(a.activity) || SLEEPING.equals(b.activity)) continue;
                tell(a, b);
                tell(b, a);
            }
        }
    }

    /** Perto o bastante para conversar (e para reparar um no outro). */
    public static boolean together(ActorState a, ActorState b) {
        return a.areaId != null && a.areaId.equals(b.areaId) && Math.hypot(a.x - b.x, a.y - b.y) <= Story.GROUP_RANGE;
    }

    private void tell(ActorState speaker, ActorState listener) {
        NpcDef speakerDef = content.npcs().get(speaker.id);
        String bond = speakerDef == null ? null : speakerDef.relationWith(listener.id);
        double chance = RUMOR_CHANCE * (bond == null ? 1 : bond.equals("rivalidade") ? RIVAL_FACTOR : CLOSE_FACTOR);
        if (!world.fluxos.de("rumores").chance(chance)) return;
        List<KnowledgeEntry> news = new ArrayList<>();
        for (KnowledgeEntry k : world.npcKnowledge(speaker.id).values()) {
            FactDef fact = content.facts().get(k.fact());
            if (fact != null && fact.spreads() && !story.knows(listener.id, k.fact())) news.add(k);
        }
        if (news.isEmpty()) return;
        KnowledgeEntry told = news.get(world.fluxos.de("rumores").nextInt(news.size()));
        FactDef fact = content.facts().get(told.fact());
        String version = told.version();
        if (fact.versionList().size() > 1 && world.fluxos.de("rumores").chance(DISTORT_CHANCE)) {
            version = fact.versionList().get(world.fluxos.de("rumores").nextInt(fact.versionList().size())).id();
        }
        story.learn(listener.id, told.fact(), version, "rumor", "npc:" + speaker.id, null);
    }
}
