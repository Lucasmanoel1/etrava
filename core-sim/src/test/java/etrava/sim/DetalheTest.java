package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DetailDef;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** O mapa que se examina (D-227, RF-009, RF-184). */
class DetalheTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation em(String area, long semente) {
        Simulation sim = Simulation.newGame(content, semente, null);
        sim.stateWorld().dialogue = null;
        sim.submit(new Command.EnterArea(area, null));
        sim.step();
        assertEquals(area, sim.view().areaId());
        sim.stateWorld().dialogue = null;
        return sim;
    }

    /** Anda até o detalhe e devolve se a leitura abriu. */
    private static boolean examina(Simulation sim, String id) {
        sim.submit(new Command.Examine(id));
        sim.step();
        for (int i = 0; i < 4000 && sim.view().dialogue() == null && sim.stateWorld().pendingDetail != null; i++) sim.step();
        return sim.view().dialogue() != null && content.details().get(id).name().equals(sim.view().dialogue().npcName());
    }

    /** Fecha a conversa escolhendo ao acaso e devolve tudo o que se leu. */
    private static String le(Simulation sim, Random r) {
        StringBuilder tudo = new StringBuilder();
        for (int i = 0; i < 20 && sim.view().dialogue() != null; i++) {
            var d = sim.view().dialogue();
            assertFalse(d.text().isBlank(), d.npcName());
            tudo.append(d.text()).append('\n');
            sim.submit(d.choices().isEmpty() ? new Command.Advance() : new Command.Choose(r.nextInt(d.choices().size())));
            sim.step();
        }
        assertNull(sim.view().dialogue(), "a leitura acaba");
        return tudo.toString();
    }

    /** Da entrada da área se chega a pé a todos, e todos têm o que ler, por qualquer escolha. */
    @Test
    void seChegaATodosAPe() {
        List<String> falhas = new ArrayList<>();
        int n = 0;
        for (String area : content.areas().keySet()) {
            for (DetailDef d : content.details(area)) {
                n++;
                Simulation sim = em(area, 11);
                if (!examina(sim, d.id())) {
                    double[] p = d.ponto(content.areas().get(area));
                    falhas.add(String.format("%s (%s): parou a %.1f m", d.id(), area, Math.hypot(p[0] - sim.view().playerX(), p[1] - sim.view().playerY())));
                    continue;
                }
                le(sim, new Random(n));
                assertTrue(sim.stateWorld().flags.getOrDefault(d.marca(), false), d.id());
            }
        }
        assertTrue(falhas.isEmpty(), String.join("\n", falhas));
        assertTrue(n >= 100, "detalhes: " + n);
    }

    /** RF-184: a segunda camada só aparece para quem observa bem, e fica a pista de que ela existe. */
    @Test
    void aSegundaCamadaPedeObservacao() {
        String fundo = content.details().get("cofre_rota").deep().path("text").asText();
        Simulation sim = em("bv_rota", 3);
        sim.stateWorld().skills.put("observacao", 5.0);
        assertTrue(examina(sim, "cofre_rota"));
        String raso = le(sim, new Random(1));
        assertFalse(raso.contains(fundo));
        assertTrue(raso.contains(content.text("detalhe.pista", "?")));
        assertFalse(sim.view().knowledge().stream().anyMatch(k -> k.fact().equals("garran_tira_da_conta")));
        sim.stateWorld().skills.put("observacao", 40.0);
        assertTrue(examina(sim, "cofre_rota"));
        String tudo = le(sim, new Random(1));
        assertTrue(tudo.contains(fundo));
        assertFalse(tudo.contains(content.text("detalhe.pista", "?")));
        assertEquals("olhos", sim.view().knowledge().stream().filter(k -> k.fact().equals("garran_tira_da_conta")).findFirst().orElseThrow().source());
    }

    /** Olhar treina, mas só na primeira vez: não se fica bom encarando o mesmo poço. */
    @Test
    void soTreinaNaPrimeiraVez() {
        Simulation sim = em("bv_casa_fornos", 3);
        double antes = sim.stateWorld().skills.getOrDefault("observacao", 0.0);
        assertTrue(examina(sim, "mesa_mestres"));
        le(sim, new Random(1));
        double depois = sim.stateWorld().skills.getOrDefault("observacao", 0.0);
        assertTrue(depois > antes);
        assertTrue(examina(sim, "mesa_mestres"));
        le(sim, new Random(1));
        assertEquals(depois, sim.stateWorld().skills.get("observacao"), 1e-9);
    }

    /** O fio do cavalo: batente, mato e pedra pequena, sem ninguém dizer que há um fio. */
    @Test
    void oCavaloVoltaParaAPedra() {
        Simulation sim = em("vila", 5);
        sim.stateWorld().skills.put("observacao", 40.0);
        assertTrue(examina(sim, "batente_casa_vazia"));
        le(sim, new Random(1));
        assertTrue(examina(sim, "cavalinho"));
        assertEquals(2, sim.view().dialogue().choices().size());
        sim.submit(new Command.Choose(0));
        sim.step();
        le(sim, new Random(1));
        assertTrue(examina(sim, "lapide_crianca"));
        sim.submit(new Command.Choose(0));
        sim.step();
        le(sim, new Random(1));
        assertTrue(sim.stateWorld().flags.get("devolveu_o_cavalo"));
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.text().contains("cavalo de madeira")));
    }

    /** Lutando ou longe da área, nada se examina. */
    @Test
    void deOutraAreaNaoSeExamina() {
        Simulation sim = em("vila", 5);
        sim.submit(new Command.Examine("cofre_rota"));
        sim.step();
        assertNull(sim.stateWorld().pendingDetail);
        assertNull(sim.view().dialogue());
    }

    /** O texto acompanha a hora; um campo trocado na condição não passa calado. */
    @Test
    void oPocoSabeQueHorasSao() {
        for (int hora : new int[] {10, 22}) {
            Simulation sim = em("vila", 5);
            while (sim.view().clock().hour() != hora) {
                sim.submit(new Command.Wait(1));
                sim.step();
                sim.stateWorld().dialogue = null;
            }
            assertTrue(examina(sim, "poco_vila"));
            assertEquals(hora == 22, le(sim, new Random(1)).startsWith("De noite"), "hora " + hora);
        }
        var errado = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        errado.putObject("time").put("from", 21);
        assertThrows(IllegalArgumentException.class, () -> etrava.sim.rules.Rules.condition(errado));
    }
}
