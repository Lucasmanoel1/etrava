package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.world.ActorState;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Dois NPCs no mesmo ponto (dois blocos de agenda iguais): na área carregada, um anda para o lado. */
class SeparacaoTest {
    private static final ContentDb CONTENT = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    private static List<ActorState> visiveis(Simulation sim) {
        List<ActorState> l = new ArrayList<>();
        for (ActorState n : sim.stateWorld().npcs.values())
            if ("vila".equals(n.areaId) && n.present() && !n.hidden) l.add(n);
        return l;
    }

    private static double menorDistancia(List<ActorState> l) {
        double menor = Double.MAX_VALUE;
        for (int i = 0; i < l.size(); i++)
            for (int j = i + 1; j < l.size(); j++)
                menor = Math.min(menor, Math.hypot(l.get(i).x - l.get(j).x, l.get(i).y - l.get(j).y));
        return menor;
    }

    @Test
    void doisNoMesmoLugarSeAfastam() {
        Simulation sim = Simulation.newGame(CONTENT, 4, "vila");
        sim.fastForward(10 * sim.stateWorld().clock.ticksPerHour()); // meio da manhã: a praça cheia
        List<ActorState> l = visiveis(sim);
        assertTrue(l.size() >= 2, "gente na vila: " + l.size());
        ActorState a = l.get(0), b = l.get(1);
        b.x = a.x;
        b.y = a.y;
        b.path.clear();
        b.moving = false;
        for (int i = 0; i < 300; i++) sim.step(); // poucos segundos de jogo
        assertTrue(Math.hypot(a.x - b.x, a.y - b.y) >= 0.4, a.id + " e " + b.id + " continuam empilhados");
    }

    @Test
    void umDiaNaVilaSemNinguemEmpilhado() {
        Simulation sim = Simulation.newGame(CONTENT, 7, "vila");
        long passos = 0, empilhados = 0;
        for (int h = 0; h < 24; h++) {
            sim.fastForward(sim.stateWorld().clock.ticksPerHour());
            for (int i = 0; i < 300; i++) sim.step(); // dá tempo de chegar e de se afastar
            List<ActorState> l = visiveis(sim);
            l.removeIf(n -> n.moving);
            passos++;
            if (menorDistancia(l) < 0.4) empilhados++;
        }
        assertTrue(empilhados == 0, empilhados + " de " + passos + " horas com dois NPCs no mesmo lugar");
    }
}
