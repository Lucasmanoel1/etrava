package etrava.sim.world;

import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Lugar conhecido (ARQUITETURA §2.2, PLANO v0.2 M4): não há estado novo. Um lugar é conhecido
 * se é {@code start}, se o jogador sabe um dos fatos de {@code known} ou se já entrou numa área
 * do lugar (flag {@code visitou.local.<id>}, gravada pela {@link TrocaDeArea}).
 */
public final class Lugares {
    /** Flag da primeira visita a um lugar: {@code visitou.local.<locId>}. */
    public static final String VISITADO = "visitou.local.";

    private final ContentDb content;
    private final World world;

    public Lugares(ContentDb content, World world) {
        this.content = content;
        this.world = world;
    }

    /** O lugar está no mapa do jogador: {@code start}, um fato de {@code known} sabido, ou já visitado. */
    public boolean conhecido(String locId) {
        LocationDef def = content.locations().get(locId);
        if (def == null) return false;
        if (def.start() || world.flag(VISITADO + locId)) return true;
        for (String fato : def.knownFacts()) if (world.knows(fato)) return true;
        return false;
    }

    /** Lugares conhecidos, na ordem do conteúdo. */
    public Set<String> conhecidos() {
        Set<String> r = new LinkedHashSet<>();
        for (String id : content.locations().keySet()) if (conhecido(id)) r.add(id);
        return r;
    }

    /** Lugar a que pertence a área; null se a área não declara {@code location}. */
    public String daArea(String areaId) {
        ContentDb.AreaEntry entry = areaId == null ? null : content.areaEntry(areaId);
        return entry == null ? null : entry.location();
    }

    /** Lugar em que o jogador está (pela área carregada); null se a área não declara. */
    public String doJogador() { return daArea(world.areaId); }

    /** Comarca de um lugar; null se o lugar não existe. */
    public String comarca(String locId) {
        LocationDef def = locId == null ? null : content.locations().get(locId);
        return def == null ? null : def.comarca();
    }
}
