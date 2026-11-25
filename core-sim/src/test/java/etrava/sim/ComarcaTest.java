package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.travel.Viagem;
import etrava.sim.world.TrocaDeArea;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** R7-01: Brasa-Velha, o vau e a estrada do cobre são a comarca {@code cobre}; sair da comarca põe {@code esteve_fora}. */
class ComarcaTest {
    private static ContentDb real;

    @BeforeAll
    static void montar() {
        real = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    @Test
    void lugaresDoCobreSaoOutraComarca() {
        assertEquals(List.of(), real.problems());
        for (String id : List.of("brasa_velha", "vau_do_cobre", "estrada_do_cobre"))
            assertEquals("cobre", real.locations().get(id).comarca(), id);
        assertEquals(ChapterDef.COMARCA_CAP1, real.locations().get("posto_encruzilhada").comarca());
    }

    @Test
    void viajarABrasaVelhaAbreOCap2EPoeEsteveFora() {
        Simulation sim = Simulation.newGame(real, 3, null);
        sim.stepPaused();
        assertFalse(sim.stateWorld().flag(TrocaDeArea.ESTEVE_FORA));
        assertFalse(sim.stateWorld().vars.containsKey(TrocaDeArea.SAIU_DA_COMARCA));
        String posto = real.areaEntries().values().stream()
                .filter(e -> "posto_encruzilhada".equals(e.location())).map(ContentDb.AreaEntry::id).findFirst().orElseThrow();
        sim.submit(new Command.EnterArea(posto, null));
        sim.step();
        assertFalse(sim.stateWorld().flag(TrocaDeArea.ESTEVE_FORA), "o Posto é da comarca do Cap. I");
        sim.applyNow(List.of(new Effect.Learn("player", "brasa_velha_funde_cobre", null, "heard")));
        sim.stepPaused();
        sim.submit(new Command.Travel("brasa_velha", Viagem.A_PE));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.TravelEnded), "a viagem terminou");
        var w = sim.stateWorld();
        assertEquals(ChapterDef.CAP2, w.playerChapter);
        assertTrue(w.flag(TrocaDeArea.ESTEVE_FORA));
        assertNotNull(w.vars.get(TrocaDeArea.SAIU_DA_COMARCA));
        assertEquals("brasa_velha", real.areaEntries().get(sim.view().areaId()).location());
    }
}
