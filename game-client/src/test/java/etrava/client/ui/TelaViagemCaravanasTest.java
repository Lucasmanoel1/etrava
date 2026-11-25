package etrava.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.client.ui.telas.TelaViagem;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.time.GameClock;
import etrava.sim.world.CaravanState;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** R3-07: a lista "caravanas que saem daqui" da tela de viagem, em palavras e nunca em hora exata. */
class TelaViagemCaravanasTest {
    private static final Path CONTENT = Path.of(System.getProperty("etrava.content"));

    private static ContentDb conteudoComCaravana(int primeiroDia, int hora) {
        ContentDb db = ContentDb.load(CONTENT);
        db.caravans().clear(); // só a caravana de teste (a do sal, R6-06, sai do Posto)
        db.caravans().put("c_teste", new CaravanDef("c_teste", "Caravana do sal", "x", "r", List.of("pedra_mansa", "posto_encruzilhada"),
                new CaravanDef.Cycle(primeiroDia, hora, 6), List.of(), 0, List.of(), null, new CaravanDef.Join(5, null)));
        return db;
    }

    private static GameClock relogio(int dia, int hora) {
        GameClock c = new GameClock(GameClock.DEFAULT_TICKS_PER_DAY);
        c.setTick((dia - 1L) * c.ticksPerDay() + hora * c.ticksPerHour());
        return c;
    }

    private static List<TelaViagem.CaravanaSaindo> daqui(ContentDb db, GameClock c, String lugar) {
        return TelaViagem.caravanasDaqui(db, new TreeMap<String, CaravanState>(), c, lugar);
    }

    @Test
    void amanhaCedoHojeEmDias() {
        ContentDb db = conteudoComCaravana(2, 5);
        assertEquals("viagem.caravana.amanha_cedo", daqui(db, relogio(1, 10), "pedra_mansa").get(0).chaveQuando());
        assertEquals("viagem.caravana.hoje", daqui(db, relogio(2, 1), "pedra_mansa").get(0).chaveQuando());
        var tres = daqui(db, relogio(1, 10), "pedra_mansa");
        assertEquals("viagem.caravana.amanha_cedo", tres.get(0).chaveQuando());
        var longe = daqui(conteudoComCaravana(4, 5), relogio(1, 10), "pedra_mansa").get(0);
        assertEquals("viagem.caravana.dias", longe.chaveQuando());
        assertEquals(3, longe.dias());
    }

    @Test
    void soVaiJuntoComUmaHoraOuMenos() {
        ContentDb db = conteudoComCaravana(1, 12);
        var longe = daqui(db, relogio(1, 8), "pedra_mansa").get(0);
        assertFalse(longe.podeIr());
        assertEquals(3, longe.horasParaEsperar()); // espera até faltar menos de uma hora
        var perto = daqui(db, relogio(1, 11), "pedra_mansa").get(0);
        assertTrue(perto.podeIr());
        assertEquals("viagem.caravana.ja", perto.chaveQuando());
        assertEquals(0, perto.horasParaEsperar());
    }

    @Test
    void soDoLugarDeOndeSaiEOutroExtremoSoQuandoParada() {
        ContentDb db = conteudoComCaravana(2, 5);
        assertTrue(daqui(db, relogio(1, 10), "posto_encruzilhada").isEmpty(), "nunca saiu de lá: não sai de lá");
        assertTrue(daqui(db, relogio(1, 10), "vila_que_nao_existe").isEmpty());
        Map<String, CaravanState> estados = new TreeMap<>();
        CaravanState s = new CaravanState();
        s.fase = CaravanState.VIAJANDO;
        s.lugar = "pedra_mansa";
        estados.put("c_teste", s);
        assertTrue(TelaViagem.caravanasDaqui(db, estados, relogio(1, 10), "pedra_mansa").isEmpty());
        s.fase = CaravanState.PARADA;
        s.lugar = "posto_encruzilhada";
        s.saiNoTick = relogio(1, 16).tick();
        var la = TelaViagem.caravanasDaqui(db, estados, relogio(1, 10), "posto_encruzilhada");
        assertEquals(1, la.size());
        assertEquals("pedra_mansa", la.get(0).destino());
    }
}
