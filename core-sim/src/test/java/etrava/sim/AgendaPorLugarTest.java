package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Effect;
import etrava.sim.world.ActorState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** R1-04: conjuntos de agenda por lugar e o efeito npcSchedule. */
class AgendaPorLugarTest {
    private static final String NPC = "zz_andarilho";

    @TempDir static Path temp;
    private static ContentDb content;

    @BeforeAll
    static void montar() throws Exception {
        Path real = Path.of(System.getProperty("etrava.content", "../content"));
        Path alternativo = temp.resolve("content");
        try (Stream<Path> s = Files.walk(real)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = alternativo.resolve(real.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        // um NPC de dois conjuntos: o padrão fica no poço; o "pomar" passa o dia no pomar
        Files.writeString(alternativo.resolve("npcs/" + NPC + ".yaml"), """
                id: zz_andarilho
                name: Andarilho de teste
                layer: C
                sprite: personagem.lina
                schedule:
                  - {from: "06:00", to: "18:00", do: lavar, at: vila/poco}
                  - {from: "18:00", to: "06:00", do: lavar, at: vila/poco}
                schedules:
                  pomar:
                    - {from: "06:00", to: "18:00", do: colher, at: vila/pomar}
                    - {from: "18:00", to: "06:00", do: colher, at: vila/pomar}
                """);
        content = ContentDb.load(alternativo);
    }

    private static Simulation novo() {
        return Simulation.newGame(content, 7, "vila");
    }

    private static ActorState npc(Simulation sim) {
        return sim.stateWorld().npcs.get(NPC);
    }

    private static Point ponto(String spot) {
        return content.area("vila").spots().get(spot);
    }

    @Test
    void npcDeTesteTemOsDoisConjuntos() {
        NpcDef def = content.npcs().get(NPC);
        assertNotNull(def, "o NPC de teste não carregou");
        assertEquals(List.of(NpcDef.DEFAULT_SCHEDULE, "pomar"), List.copyOf(def.scheduleSets().keySet()));
        assertEquals("vila/poco", def.blocks(NpcDef.DEFAULT_SCHEDULE).get(0).at());
        assertEquals("vila/pomar", def.blocks("pomar").get(0).at());
        assertEquals("vila/poco", def.blocks("nao_existe").get(0).at(), "conjunto desconhecido cai no padrão");
    }

    @Test
    void semTrocaFicaNoPadraoENaoGravaNada() {
        Simulation sim = novo();
        sim.fastForward(2L * sim.view().clock().ticksPerDay());
        ActorState a = npc(sim);
        assertEquals("vila/poco", a.target);
        assertEquals(ponto("poco").x(), a.x, 1e-6);
        assertEquals(ponto("poco").y(), a.y, 1e-6);
        assertFalse(sim.stateWorld().npcScheduleSet.containsKey(NPC), "o padrão não vai para o mapa");
    }

    @Test
    void trocaDeConjuntoLevaAoPontoDoOutro() {
        Simulation sim = novo();
        assertEquals("vila/poco", npc(sim).target);

        sim.applyNow(List.of(new Effect.NpcSchedule(NPC, "pomar")));
        assertEquals("pomar", sim.stateWorld().npcScheduleSet.get(NPC));
        assertEquals("vila/pomar", npc(sim).target, "a agenda suja é recalculada na hora");

        sim.fastForward(sim.view().clock().ticksPerHour());
        ActorState a = npc(sim);
        assertEquals("vila", a.areaId);
        assertEquals(ponto("pomar").x(), a.x, 1e-6);
        assertEquals(ponto("pomar").y(), a.y, 1e-6);
        assertEquals("colher", a.activity);

        // e volta ao padrão pelo mesmo efeito
        sim.applyNow(List.of(new Effect.NpcSchedule(NPC, NpcDef.DEFAULT_SCHEDULE)));
        sim.fastForward(sim.view().clock().ticksPerHour());
        assertEquals("vila/poco", npc(sim).target);
        assertEquals(ponto("poco").x(), npc(sim).x, 1e-6);
    }

    @Test
    void conjuntoInexistenteEIgnorado() {
        Simulation sim = novo();
        sim.applyNow(List.of(new Effect.NpcSchedule(NPC, "nao_existe")));
        assertNull(sim.stateWorld().npcScheduleSet.get(NPC));
        sim.applyNow(List.of(new Effect.NpcSchedule("zz_ninguem", "pomar")));
        assertFalse(sim.stateWorld().npcScheduleSet.containsKey("zz_ninguem"));
        sim.fastForward(sim.view().clock().ticksPerHour());
        assertEquals("vila/poco", npc(sim).target);
    }

    @Test
    void salvarECarregarMantemOConjunto() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(new Effect.NpcSchedule(NPC, "pomar")));
        sim.fastForward(sim.view().clock().ticksPerHour());
        Path arquivo = temp.resolve("agenda.sav");
        sim.save(arquivo, "agora");

        Simulation carregado = Simulation.load(content, arquivo);
        assertEquals("pomar", carregado.stateWorld().npcScheduleSet.get(NPC));
        carregado.fastForward(carregado.view().clock().ticksPerDay());
        ActorState a = npc(carregado);
        assertEquals("vila/pomar", a.target);
        assertEquals(ponto("pomar").x(), a.x, 1e-6);
        assertEquals(sim.stateWorld().npcScheduleSet, carregado.stateWorld().npcScheduleSet);
    }
}
