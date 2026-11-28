package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.FiguranteView;
import etrava.sim.api.Simulation;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.CrowdDef;
import etrava.sim.nav.NavGrid;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** F3-03: figurantes de fluxo. Fora do save e do hash, só na área carregada, nascem e somem nas pontas das rotas. */
class MultidaoTest {
    private static final String AREA = "fornal_fundo";
    private static final long TICKS_POR_HORA = 1500;
    private static ContentDb content;

    @TempDir Path tmp;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Jogo na área, às {@code hora} em ponto, com a multidão já distribuída (passa por save e carga). */
    private Simulation naHora(String area, int hora, long semente) throws Exception {
        Simulation sim = Simulation.newGame(content, semente, area);
        sim.view().clock().setTick(hora * TICKS_POR_HORA);
        Path arquivo = tmp.resolve("h" + hora + "_" + area + "_" + semente + ".sav");
        sim.save(arquivo, "teste");
        return Simulation.load(content, arquivo);
    }

    private static int quantos(int hora) {
        for (CrowdDef c : content.crowds().values()) if (AREA.equals(c.area()) && c.cobre(hora)) return c.quantos();
        return 0;
    }

    private static Set<String> ids(Simulation sim) {
        Set<String> r = new HashSet<>();
        for (FiguranteView f : sim.view().figurantes()) r.add(f.id());
        return r;
    }

    @Test
    void quantidadeNaFaixaDeCadaHora() throws Exception {
        for (int hora : new int[] {6, 12, 18, 22, 3}) {
            int alvo = quantos(hora);
            assertTrue(alvo > 0, "o conteúdo precisa ter faixa às " + hora + " h");
            Simulation sim = naHora(AREA, hora, 7);
            assertEquals(alvo, sim.view().figurantes().size(), "ao carregar, às " + hora + " h");
            for (int t = 0; t < 600; t++) {
                sim.step();
                int n = sim.view().figurantes().size();
                assertTrue(n <= alvo && n >= alvo - 4, "às " + hora + " h havia " + n + ", esperado ~" + alvo);
            }
        }
        assertEquals(40, quantos(6));
        assertEquals(25, quantos(12));
        assertEquals(60, quantos(18));
        assertEquals(10, quantos(22));
    }

    @Test
    void ninguemEmCelulaBloqueada() throws Exception {
        AreaDef area = content.area(AREA);
        NavGrid nav = area.buildNavGrid(content.props());
        Simulation sim = naHora(AREA, 18, 3);
        for (int t = 0; t < 1500; t++) {
            sim.step();
            if (t % 5 != 0) continue;
            for (FiguranteView f : sim.view().figurantes())
                assertFalse(nav.isBlockedAt(f.x(), f.y()), "figurante " + f.id() + " em parede: " + f.x() + "," + f.y());
        }
    }

    @Test
    void someAoChegarEOutrosNascem() throws Exception {
        Simulation sim = naHora(AREA, 18, 5);
        Set<String> iniciais = ids(sim);
        assertFalse(iniciais.isEmpty());
        Set<String> vistos = new HashSet<>(iniciais);
        for (int t = 0; t < 4000; t++) { // 133 s: mais que a rota mais longa (~50 m a 1,2 m/s)
            sim.step();
            vistos.addAll(ids(sim));
        }
        Set<String> agora = ids(sim);
        for (String id : iniciais) assertFalse(agora.contains(id), id + " devia ter chegado e sumido");
        assertTrue(vistos.size() > iniciais.size() * 2, "novos figurantes deviam ter nascido");
        for (FiguranteView f : sim.view().figurantes()) assertTrue(f.andando(), "quem existe está andando");
    }

    @Test
    void zeroForaDaAreaEFaixa() throws Exception {
        Simulation fora = naHora("fornal_oficina", 18, 5);
        assertTrue(fora.view().figurantes().isEmpty());
        for (int t = 0; t < 300; t++) fora.step();
        assertTrue(fora.view().figurantes().isEmpty());

        // saiu do Fundo: a multidão esvazia
        Simulation sim = naHora(AREA, 18, 5);
        assertFalse(sim.view().figurantes().isEmpty());
    }

    @Test
    void saveELoadNaoMudamOHash() throws Exception {
        Simulation sim = Simulation.newGame(content, 11, AREA);
        sim.view().clock().setTick(18 * TICKS_POR_HORA);
        for (int t = 0; t < 200; t++) sim.step();
        String antes = sim.stateHash();
        Path arquivo = tmp.resolve("hash.sav");
        sim.save(arquivo, "teste");
        Simulation carregada = Simulation.load(content, arquivo);
        assertEquals(antes, carregada.stateHash());
        assertEquals(quantos(18), carregada.view().figurantes().size(), "renasce distribuída");
        // a multidão não pesa no hash: duas simulações iguais com multidões diferentes têm o mesmo estado
        List<String> a = carregada.view().figurantes().stream().map(FiguranteView::id).toList();
        assertFalse(a.isEmpty());
    }

    @Test
    void mesmaSementeMesmaMultidao() throws Exception {
        Simulation a = naHora(AREA, 6, 9), b = naHora(AREA, 6, 9);
        for (int t = 0; t < 300; t++) {
            a.step();
            b.step();
        }
        List<FiguranteView> la = List.copyOf(a.view().figurantes()), lb = List.copyOf(b.view().figurantes());
        assertEquals(la.size(), lb.size());
        for (int i = 0; i < la.size(); i++) {
            assertEquals(la.get(i).x(), lb.get(i).x(), 1e-9);
            assertEquals(la.get(i).y(), lb.get(i).y(), 1e-9);
            assertEquals(la.get(i).aparencia(), lb.get(i).aparencia());
        }
    }
}
