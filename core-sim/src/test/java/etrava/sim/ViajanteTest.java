package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.api.TravelerPolicy;
import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** R7-02: a política {@code viajante} (o roteiro do ET-10) sai, vive em Brasa-Velha, volta e não passa fome. */
class ViajanteTest {
    private static final int DIAS = 40;
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private record Jogo(Simulation sim, TravelerPolicy politica, String lugarNoDia20, String lugarNoFim) {}

    private static Jogo jogar(long semente) {
        Simulation sim = Simulation.newGame(content, semente, null, Simulation.PACE_NORMAL);
        TravelerPolicy p = new TravelerPolicy(sim, "taverna");
        p.run(19); // até o começo do dia 20
        String no20 = lugarDe(sim);
        p.run(DIAS - 19);
        return new Jogo(sim, p, no20, lugarDe(sim));
    }

    private static String lugarDe(Simulation sim) {
        ContentDb.AreaEntry e = content.areaEntry(sim.view().areaId());
        return e == null ? null : e.location();
    }

    @Test
    void saiVive20DiasEmBrasaVelhaEVolta() {
        Jogo j = jogar(1);
        TravelerPolicy p = j.politica();
        System.out.println("saida=" + p.diaDaSaida() + " chegada=" + p.diaDaChegada() + " volta=" + p.diaDaVolta()
                + " no20=" + j.lugarNoDia20() + " fim=" + j.lugarNoFim() + " fome=" + p.maxHunger() + " notas=" + p.notas());
        assertTrue(p.diaDaSaida() >= 12 && p.diaDaSaida() <= 16, "sai entre os dias 12 e 16: " + p.diaDaSaida());
        assertEquals("brasa_velha", j.lugarNoDia20(), "no dia 20 está em Brasa-Velha");
        assertTrue(p.diaDaVolta() > 0 && p.diaDaVolta() <= 34, "volta até o dia 34: " + p.diaDaVolta());
        assertTrue(java.util.Set.of("pedra_mansa", "posto_encruzilhada").contains(j.lugarNoFim()),
                "no fim está de volta aos lugares de partida: " + j.lugarNoFim());
        assertTrue(p.maxHunger() < 100, "não morre de fome: " + p.maxHunger());
        assertTrue(!j.sim().view().dead());
        assertEquals(List.of(), derrotas(j.sim()), "o cão do entreposto não pega o robô");
    }

    /** Derrotas do jogador na crônica (dia, texto); deve ser vazio. */
    private static List<String> derrotas(Simulation sim) {
        List<String> r = new ArrayList<>();
        for (var c : sim.view().chronicle()) if (c.type().equals("jogador.derrotado")) r.add(c.text() + " @" + c.tick());
        return r;
    }

    @Test
    void mesmoHashEmDuasRodadas() {
        assertEquals(jogar(3).sim().stateHash(), jogar(3).sim().stateHash());
    }

    @Test
    void todasAsSementesSaemVoltamESeAlimentam() {
        List<String> falhas = new ArrayList<>();
        for (long s = 1; s <= 20; s++) {
            Jogo jg = jogar(s);
            Simulation sim = jg.sim();
            TravelerPolicy p = jg.politica();
            System.out.println("semente " + s + ": saida=" + p.diaDaSaida() + " chegada=" + p.diaDaChegada()
                    + " volta=" + p.diaDaVolta() + " fome=" + p.maxHunger());
            if (p.diaDaSaida() < 12 || p.diaDaSaida() > 16) falhas.add("semente " + s + " saiu no dia " + p.diaDaSaida());
            var d = derrotas(sim);
            if (!d.isEmpty()) falhas.add("semente " + s + " derrotas " + d);
            if (p.maxHunger() >= 100) falhas.add("semente " + s + " chegou a fome " + p.maxHunger());
            if (p.diaDaVolta() < 0 || p.diaDaVolta() > 34) falhas.add("semente " + s + " voltou no dia " + p.diaDaVolta());
        }
        assertTrue(falhas.isEmpty(), String.join("; ", falhas));
    }
}
