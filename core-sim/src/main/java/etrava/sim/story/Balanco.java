package etrava.sim.story;

import etrava.sim.api.SimEvent;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EpilogueDef;
import etrava.sim.world.World;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * R6-02: o balanço da estação. A partir do início do capítulo que declara {@code season.everyDays},
 * a cada N dias o mundo monta o texto do arquivo de balanço com a mesma regra de espaços do epílogo.
 * Quantos já saíram fica na variável do mundo {@link #VAR} (sem campo novo no save).
 */
public final class Balanco {
    /** Quantos balanços já saíram (variável do mundo, salva junto). */
    public static final String VAR = "balancos_entregues";
    /** O item e a chave do texto da carta do balanço (a carta de fora da comarca). */
    public static final String CARTA = "carta_balanco";

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Balanco(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /**
     * Chamado uma vez por dia. Se o balanço do capítulo atual está no dia, monta e entrega: tela
     * ({@link SimEvent.ChapterEnded}) se o jogador está na comarca, carta pendente se não.
     * Devolve true se o evento de tela interrompe o tempo.
     */
    public boolean dia(boolean naComarca, List<SimEvent> eventos) {
        ChapterDef cap = content.chapters().get(world.chapter);
        if (cap == null || cap.balancoACadaDias() <= 0) return false;
        EpilogueDef def = content.balanco(cap.id());
        if (def == null) return false;
        int entregues = (int) world.var(VAR);
        if (world.clock.day() < inicioDoCapitulo(cap) + (long) (entregues + 1) * dias(cap)) return false;

        world.vars.put(VAR, (double) (entregues + 1)); // antes do evento: o cliente lê daqui o título
        if (naComarca) {
            eventos.add(new SimEvent.ChapterEnded(List.copyOf(story.compor(def, false))));
            return true;
        }
        world.epilogues.put(CARTA, story.compor(def, true)); // o texto do dia do balanço, congelado
        Map<String, String> carta = new LinkedHashMap<>();
        carta.put("letterId", CARTA);
        carta.put("capId", cap.id());
        carta.put("dia", Integer.toString(world.clock.day()));
        world.pendingLetters.add(carta);
        return false;
    }

    /** N dias, na escala do ritmo (no contemplativo o capítulo anterior também durou o dobro). */
    private long dias(ChapterDef cap) {
        return Math.round(cap.balancoACadaDias() * Math.max(1.0, world.pace));
    }

    /** O último dia do capítulo anterior (a contagem dos balanços parte dele); 0 se não há. */
    private long inicioDoCapitulo(ChapterDef cap) {
        long fim = 0;
        for (ChapterDef c : content.chapters().values()) {
            if (c.id().equals(cap.id())) break;
            if (c.endsAfterDay() != null) fim = Math.round(c.endsAfterDay() * Math.max(1.0, world.pace));
        }
        return fim;
    }
}
