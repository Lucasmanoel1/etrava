package etrava.sim;

import etrava.sim.api.Simulation;
import etrava.sim.api.WorkerPolicy;
import etrava.sim.api.WorldView;
import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.time.GameClock;
import etrava.sim.world.ChronicleEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Monta o texto da crônica de referência (P1-00): mesma partida do {@code Simulate}, sem relógio de parede. */
final class Cronica {
    static final int DIAS = 30;

    private Cronica() {}

    static String gerar(ContentDb content, long semente, String politica) {
        return gerar(content, semente, politica, DIAS);
    }

    /** Também a política {@code viajante} (R7, ET-10), com número de dias livre; só para leitura, não é referência. */
    static String gerar(ContentDb content, long semente, String politica, int DIAS) {
        Simulation sim = Simulation.newGame(content, semente, null, Simulation.PACE_NORMAL);
        WorldView v = sim.view();
        if (politica.equals("trabalhador")) new WorkerPolicy(sim, "taverna").run(DIAS);
        else if (politica.equals("viajante")) new etrava.sim.api.TravelerPolicy(sim, "taverna").run(DIAS);
        else sim.fastForward(DIAS * v.clock().ticksPerDay());

        GameClock stamp = new GameClock(v.clock().ticksPerDay());
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "# ETRAVA crônica de referência — %s, semente %d, %d dias\n",
                politica, semente, DIAS));
        out.append("hash: ").append(sim.stateHash()).append('\n');
        for (ArcDef def : content.arcs().values()) {
            List<String> partes = new ArrayList<>();
            String primeiro = null;
            for (ChronicleEntry c : v.chronicle()) {
                if (!c.type().equals("arco") || !c.ref().startsWith(def.id() + ":")) continue;
                String estagio = c.ref().substring(def.id().length() + 1);
                if (primeiro == null) {
                    primeiro = estagio;
                    if (!estagio.equals(def.start())) partes.add(def.start() + " " + quando(stamp, GameClock.START_HOUR * stamp.ticksPerHour()));
                }
                partes.add(estagio + " " + quando(stamp, c.tick()));
            }
            if (primeiro == null) partes.add(def.start() + " " + quando(stamp, GameClock.START_HOUR * stamp.ticksPerHour()));
            String desfecho = sim.arcOutcome(def.id());
            out.append("arco ").append(def.id()).append(": ").append(String.join(" → ", partes))
                    .append(desfecho != null ? " → desfecho " + desfecho : " (em andamento)").append('\n');
        }
        for (ChronicleEntry c : v.chronicle()) {
            if (c.type().equals("dia")) continue;
            out.append("cronica: ").append(quando(stamp, c.tick())).append(" [").append(c.type()).append("] ")
                    .append(c.text()).append('\n');
        }
        return out.toString();
    }

    private static String quando(GameClock stamp, long tick) {
        stamp.setTick(tick);
        return String.format(Locale.ROOT, "d%d %02d:%02d", stamp.day(), stamp.hour(), stamp.minute());
    }
}
