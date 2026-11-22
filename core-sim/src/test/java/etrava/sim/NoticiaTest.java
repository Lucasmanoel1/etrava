package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.caravan.Caravanas;
import etrava.sim.content.ContentDb;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R3-03 (ET-08): a notícia viaja com gente. O fato é plantado só num membro da caravana, no lugar A; os
 * moradores de B ({@code zz_morador_*}, parados na praça) não o sabem antes de a caravana chegar, e a troca
 * de rumor que já existe ({@code Rumores}, sem mudança) o espalha até 2 dias depois.
 */
class NoticiaTest {
    private static final List<String> MEMBROS = List.of("zz_viajante_1", "zz_viajante_2");
    private static final List<String> MORADORES = List.of("zz_morador_1", "zz_morador_2", "zz_morador_3", "zz_morador_4");
    private static final String FATO = Caravanas.FATO_ASSALTO;

    @TempDir static Path temp;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        try (Stream<Path> s = Files.walk(origem)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(NoticiaTest.class.getResource("/noticia").toURI());
        for (String f : List.of("world/routes/noticia.yaml", "world/caravans/noticia.yaml", "facts/noticia.yaml")) {
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        for (String m : MEMBROS) escreverNpc(copia, m, "away");
        for (String m : MORADORES) escreverNpc(copia, m, "present");
        mundo = ContentDb.load(copia);
    }

    private static void escreverNpc(Path copia, String id, String status) throws Exception {
        Files.writeString(copia.resolve("npcs/" + id + ".yaml"), """
                id: %s
                name: Gente de teste
                layer: C
                sprite: personagem.viajante
                status: %s
                schedule:
                  - {from: "00:00", to: "23:59", do: esperar, at: vila/praca}
                schedules:
                  lugar_a:
                    - {from: "00:00", to: "23:59", do: descansar, at: vila/praca}
                  lugar_b:
                    - {from: "00:00", to: "23:59", do: descansar, at: vila/praca}
                """.formatted(id, status));
    }

    private static int sabem(World w) {
        int n = 0;
        for (String m : MORADORES) if (w.npcKnowledge(m).containsKey(FATO)) n++;
        return n;
    }

    @Test
    void conteudoDeTesteSemProblemas() {
        assertTrue(mundo.problems().isEmpty(), mundo.problems().toString());
        assertNotNull(mundo.facts().get(FATO));
    }

    @Test
    void aNoticiaChegaComQuemAleva() {
        StringBuilder relato = new StringBuilder();
        for (long semente : new long[] {1, 2, 3, 4, 5}) {
            Simulation sim = Simulation.newGame(mundo, semente, null, Simulation.PACE_NORMAL);
            World w = sim.stateWorld();
            long tph = w.clock.ticksPerHour(), tpd = w.clock.ticksPerDay();
            Story story = new Story(sim.content(), w, (tick, interrompe, efeitos) -> {});
            assertTrue(story.learn(MEMBROS.get(0), FATO, null, "witnessed", "viu", null));
            assertEquals(0, sabem(w));

            long chegada = -1, primeiro = -1, fim = -1;
            long limite = 2 * tpd + 12 * tph; // a chegada é no dia 2, 11:00
            while (w.clock.tick() < limite) {
                sim.fastForward(tph);
                long t = w.clock.tick();
                boolean chegou = MEMBROS.stream().allMatch(m -> w.npcs.get(m).present());
                if (chegada < 0 && chegou) {
                    chegada = t;
                    fim = t + 2 * tpd;
                    // posição: no ponto do bloco ativo do lugar, na mesma hora (E8)
                    for (String m : MEMBROS) {
                        ActorState a = w.npcs.get(m);
                        assertEquals("vila", a.areaId, m);
                        assertTrue(a.path.isEmpty(), m);
                        assertEquals("descansar", a.activity, m);
                    }
                }
                if (chegada < 0) assertEquals(0, sabem(w), "ninguém de B sabe antes da chegada, tick " + t);
                if (chegada >= 0 && primeiro < 0 && sabem(w) > 0) primeiro = t;
                if (chegada >= 0 && t >= fim) break;
            }
            assertTrue(chegada > 0, "a caravana chegou");
            while (w.clock.tick() < fim) sim.fastForward(tph);
            int total = sabem(w);
            relato.append("semente ").append(semente).append(": chegada tick ").append(chegada)
                    .append(", primeiro morador de B que sabe tick ").append(primeiro)
                    .append(" (+").append((primeiro - chegada) / tph).append(" h), sabem ").append(total)
                    .append("/").append(MORADORES.size()).append(" em 2 dias\n");
            assertTrue(primeiro >= chegada, "só depois da chegada");
            assertTrue(total >= 3, "semente " + semente + ": sabem " + total);
        }
        System.out.print(relato);
    }

    @Test
    void assaltoDaAoMembroOFatoComCerteza() throws Exception {
        // caravana assaltada sempre (perTrip 1): o membro o sabe, com certeza witnessed, ao chegar
        Path copia = temp.resolve("assalto");
        try (Stream<Path> s = Files.walk(temp.resolve("content"))) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(temp.resolve("content").relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path arq = copia.resolve("world/caravans/noticia.yaml");
        Files.writeString(arq, Files.readString(arq).replace("perTrip: 0.0", "perTrip: 1.0"));
        ContentDb roubo = ContentDb.load(copia);
        boolean viuRoubada = false;
        for (long semente = 1; semente <= 20 && !viuRoubada; semente++) {
            Simulation sim = Simulation.newGame(roubo, semente, null, Simulation.PACE_NORMAL);
            World w = sim.stateWorld();
            assertFalse(w.npcKnowledge(MEMBROS.get(0)).containsKey(FATO));
            sim.fastForward(2 * w.clock.ticksPerDay() + 12 * w.clock.ticksPerHour());
            if (w.caravans.get("caravana_noticia").roubadas > 0) {
                for (String m : MEMBROS) {
                    var k = w.npcKnowledge(m).get(FATO);
                    assertNotNull(k, m);
                    assertEquals("witnessed", k.certainty());
                }
                viuRoubada = true;
            }
        }
        assertTrue(viuRoubada, "com 100 % de risco houve assalto");
    }
}
