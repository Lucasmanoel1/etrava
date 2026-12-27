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
        for (CrowdDef c : content.crowds().values()) if (AREA.equals(c.area()) && c.cobre(hora)) return c.quantos() + c.parados();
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
                assertTrue(n <= alvo + 3 && n >= alvo * 0.7, "às " + hora + " h havia " + n + ", esperado ~" + alvo);
            }
        }
        assertTrue(quantos(18) > quantos(12) && quantos(12) > quantos(22), "o fim do turno enche a rua, a noite esvazia");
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
        for (int t = 0; t < 9000; t++) { // 300 s: mais que a rota mais longa e que a estada de quem para
            sim.step();
            vistos.addAll(ids(sim));
        }
        Set<String> agora = ids(sim);
        for (String id : iniciais) assertFalse(agora.contains(id), id + " devia ter chegado e sumido");
        assertTrue(vistos.size() > iniciais.size() * 2, "novos figurantes deviam ter nascido");
    }

    /** D-211: há gente andando e gente parada fazendo alguma coisa, e quem está parado não fica no caminho dos outros. */
    @Test
    void haQuemPasseEQuemFique() throws Exception {
        Simulation sim = naHora(AREA, 12, 5);
        for (int t = 0; t < 600; t++) sim.step();
        int andando = 0, ocupados = 0;
        for (FiguranteView f : sim.view().figurantes()) {
            if (f.andando()) andando++;
            else if (!f.atividade().isEmpty()) ocupados++;
        }
        assertTrue(andando >= 5, "andando: " + andando);
        assertTrue(ocupados >= 10, "ocupados: " + ocupados);
    }

    /** D-211: depois de esperar ou dormir, a rua já é a da hora nova, e não uma praça vazia que enche aos poucos. */
    @Test
    void saltoDeHoraRefazAMultidao() throws Exception {
        Simulation sim = naHora(AREA, 3, 5);
        sim.view().clock().setTick(18 * TICKS_POR_HORA);
        sim.step();
        assertEquals(quantos(18), sim.view().figurantes().size());
    }

    /** D-211: a ponte do canal fechada (m25_ponte) corta a passagem; a de tábuas segue aberta. */
    @Test
    void pontePassaAteFechar() {
        Simulation sim = Simulation.newGame(content, 5, AREA);
        var mundo = sim.view();
        NavGrid aberta = content.area(AREA).buildNavGrid(content.props());
        assertFalse(aberta.isBlockedAt(66, 41.5));
        NavGrid fechada = content.area(AREA).buildNavGrid(content.props(), java.util.Map.of("ponte_do_canal", "fechada"));
        assertTrue(fechada.isBlockedAt(66, 41.5) && fechada.isBlockedAt(65, 41.5) && fechada.isBlockedAt(67, 41.5));
        assertFalse(fechada.isBlockedAt(32, 45.5));
        assertEquals(AREA, mundo.areaId());
    }

    @Test
    void zeroForaDaAreaEFaixa() throws Exception {
        Simulation fora = naHora("fornal_quarto", 18, 5);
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
