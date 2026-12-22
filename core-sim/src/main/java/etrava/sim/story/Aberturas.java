package etrava.sim.story;

import etrava.sim.content.ContentDb;
import etrava.sim.content.OpeningsDef;
import etrava.sim.content.OpeningsDef.Line;
import etrava.sim.rng.SplitMix64;
import etrava.sim.world.World;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * O baralho de aberturas de cada NPC: nenhuma fala volta antes de saírem todas as que valem agora. O que já
 * saiu mora em {@link World#falasDitas}; o sorteio é efêmero e não mexe em nenhum outro.
 */
final class Aberturas {
    private static final String NO = "#";
    /** Havendo fala do momento (chuva, doença, hora), a chance de ela passar na frente das comuns. */
    private static final double CHANCE_DO_MOMENTO = 0.5;

    private final ContentDb content;
    private final World world;
    private final Story story;

    Aberturas(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /** Marca a fala de história como ouvida; devolve true se já tinha sido. */
    boolean jaOuviu(String npcId, String nodeId) {
        return !ditas(npcId).add(NO + nodeId);
    }

    /** A próxima abertura do NPC, ou null se ele não tem nenhuma que valha agora. */
    Line proxima(String npcId) {
        OpeningsDef def = content.openings().get(npcId);
        if (def == null) return null;
        List<Line> valem = def.lines(World.CAPITULO_INICIAL.equals(world.chapter) ? 1 : 2).stream()
                .filter(l -> story.test(l.when(), npcId)).toList();
        if (valem.stream().anyMatch(Line::only)) valem = valem.stream().filter(Line::only).toList();
        Set<String> ditas = ditas(npcId);
        // D-228: o que a pessoa tem a dizer sobre algo que o jogador fez passa na frente, e só uma vez
        Line agora = valem.stream().filter(l -> l.now() && !ditas.contains(l.key())).findFirst().orElse(null);
        if (agora != null) {
            ditas.add(agora.key());
            return agora;
        }
        valem = valem.stream().filter(l -> !l.now()).toList();
        if (valem.isEmpty()) return null;
        List<Line> restam = valem.stream().filter(l -> !ditas.contains(l.key())).toList();
        if (restam.isEmpty()) { // baralho no fim: embaralha de novo, sem repetir a última
            String ultima = null;
            for (String d : ditas) if (!d.startsWith(NO)) ultima = d;
            String fora = valem.size() > 1 ? ultima : null;
            for (Line l : valem) if (!l.key().equals(fora)) ditas.remove(l.key());
            restam = valem.stream().filter(l -> !ditas.contains(l.key())).toList();
        }
        SplitMix64 sorte = world.fluxos.efemero("abertura:" + npcId + ":" + ditas.size() + ":" + world.clock.tick());
        List<Line> doMomento = restam.stream().filter(l -> !l.free()).toList();
        List<Line> comuns = restam.stream().filter(Line::free).toList();
        boolean momento = !doMomento.isEmpty() && (comuns.isEmpty() || sorte.nextDouble() < CHANCE_DO_MOMENTO);
        List<Line> monte = momento ? doMomento : comuns;
        Line l = monte.get(sorte.nextInt(monte.size()));
        ditas.add(l.key());
        return l;
    }

    /** Quantas falas ele já disse ao jogador: alterna as redações das escolhas de uma conversa para a outra. */
    int conversas(String npcId) {
        Set<String> d = world.falasDitas.get(npcId);
        return d == null ? 0 : Math.max(0, d.size() - 1); // a fala do nó de início já conta: a 1ª conversa é a 0
    }

    private Set<String> ditas(String npcId) {
        return world.falasDitas.computeIfAbsent(npcId, k -> new LinkedHashSet<>());
    }
}
