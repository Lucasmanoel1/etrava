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
    /** Flag: o fim da demo já saiu (etapa 7). */
    public static final String DEMO_ENCERRADA = "demo_encerrada";
    /** Chave do texto do fim da demo em {@code world.epilogues} (para rever depois). */
    public static final String FIM_DA_DEMO = "fim_demo";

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
        if (cap == null) return false;
        if (fimDaDemo(cap, eventos)) return true;
        if (cap.balancoACadaDias() <= 0) return false;
        EpilogueDef def = content.balanco(cap.id());
        if (def == null) return false;
        int entregues = (int) world.var(VAR);
        long devido = inicioDoCapitulo(cap) + (long) (entregues + 1) * dias(cap);
        if (world.clock.day() < devido) return false;
        // o balanço que cairia até o último dia da demo fica para o epílogo do fim da demo (etapa 7)
        long ultimo = ultimoDiaDaDemo(cap);
        if (ultimo > 0 && !world.flag(DEMO_ENCERRADA) && devido >= ultimo) return false;

        world.vars.put(VAR, (double) (entregues + 1));
        if (naComarca) {
            eventos.add(new SimEvent.ChapterEnded(List.copyOf(story.compor(def, false)), true));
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

    /**
     * Etapa 7 da demo: no fim do último dia da demo ({@code demoEnd.afterDay} × ritmo), monta o epílogo do
     * fim da demo e o entrega em tela, esteja o jogador onde estiver. Conta como o balanço daquela estação.
     */
    private boolean fimDaDemo(ChapterDef cap, List<SimEvent> eventos) {
        long ultimo = ultimoDiaDaDemo(cap);
        EpilogueDef def = content.fimDaDemo(cap.id());
        if (ultimo <= 0 || def == null || world.flag(DEMO_ENCERRADA) || world.clock.day() <= ultimo) return false;
        world.flags.put(DEMO_ENCERRADA, true);
        List<String> texto = List.copyOf(story.compor(def, false));
        world.epilogues.put(FIM_DA_DEMO, texto);
        if (cap.balancoACadaDias() > 0) // o próximo balanço vem uma estação depois deste
            world.vars.put(VAR, (double) Math.max((long) world.var(VAR), (world.clock.day() - inicioDoCapitulo(cap)) / dias(cap)));
        eventos.add(new SimEvent.DemoEnded(texto));
        return true;
    }

    /** O último dia da demo neste capítulo, na escala do ritmo; 0 se a demo não acaba nele. */
    private long ultimoDiaDaDemo(ChapterDef cap) {
        return cap.fimDaDemoDia() <= 0 ? 0 : Math.round(cap.fimDaDemoDia() * Math.max(1.0, world.pace));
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
