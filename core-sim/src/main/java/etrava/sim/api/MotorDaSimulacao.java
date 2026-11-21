package etrava.sim.api;

import etrava.sim.content.AreaDef;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder.Point;
import java.util.List;

/** O que só a {@link Simulation} faz e o tratamento de comandos do jogador precisa pedir a ela. */
interface MotorDaSimulacao {
    /** A área carregada agora. */
    AreaDef area();

    /** A grade de navegação da área carregada agora. */
    NavGrid nav();

    void stopPlayer();

    /** Salta o tempo; devolve true se algo interrompeu (só quando {@code interruptible}). */
    boolean skipTime(long ticks, boolean interruptible);

    /** Troca de área; devolve true se trocou. */
    boolean enterArea(String areaId, String spawn, List<SimEvent> events);

    void chronicle(String type, String ref, String text);

    /** Viaja até um lugar (comando {@code Travel}); devolve true se o tempo andou. */
    boolean travel(String destino, String mode, List<SimEvent> events);

    /** Depois de qualquer efeito: arcos e agendas conferem o que mudou. */
    void react(List<SimEvent> events, boolean snap);

    /** Ponto nomeado de uma área, com o centro dela como reserva. */
    Point spot(String areaId, String name);
}
