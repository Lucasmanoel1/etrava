package etrava.sim.casa;

import etrava.sim.api.SimEvent;
import etrava.sim.content.CasaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.story.Story;
import etrava.sim.time.GameClock;
import etrava.sim.world.ActorState;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.TrocaDeArea;
import etrava.sim.world.World;
import java.util.List;

/**
 * As casas de gente (D-239): quem atende a porta, quem deixa entrar, até onde a visita vai e quando ela acaba.
 * O estado mora em flags e variáveis do mundo ({@code casa.*}), então vai no save sem campo novo; o que é da visita em
 * curso some quando ela termina.
 */
public final class Casas {
    /** Flag posta por conteúdo ({@code casa.convidado.<id>}): a porta abre para o jogador, goste-se dele ou não. */
    public static final String CONVIDADO = "casa.convidado.";
    private static final String RESPONDEU = "casa.respondeu.", FORA = "casa.fora.";
    private static final String ENTROU = "casa.entrou", AVISOS = "casa.avisos", PRAZO = "casa.prazo", APRECO = "casa.apreco",
            INTRUSO = "casa.intruso", DESPEDIDA = "casa.despedida", VISITA = "casa.visita.";
    /** A partir daqui para baixo, nem quem abre a todos abre. */
    static final int MALQUISTO = -20;
    /** Quanto a estima dos moradores pode cair numa visita antes de ela acabar na hora (roubo, agressão). */
    static final int QUEDA = 10;
    /** Opinião que se perde ao ser posto para fora. */
    static final int VERGONHA = -6;
    private static final int SEGUNDOS_DO_AVISO = 6, SEGUNDOS_DA_DESPEDIDA = 12;

    /** Até onde (m) o dono que está na rua ainda responde pela porta. */
    static final double AO_PE_DA_PORTA = 4;

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final TrocaDeArea troca;

    public Casas(ContentDb content, World world, Story story, TrocaDeArea troca) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.troca = troca;
    }

    // ---------------------------------------------------------------- a porta

    /** O jogador chegou a uma saída: true se ela é a porta de uma casa que não vai abrir (e já respondeu). */
    public boolean barra(ContentDb.Exit exit, List<SimEvent> events) {
        CasaDef casa = content.casaDaPorta(world.areaId, exit.spot());
        if (casa == null) return false;
        if (world.flag(RESPONDEU + casa.id())) return true; // já respondeu: só de novo quando ele se afastar
        String situacao = situacao(casa);
        if (situacao == null) return false;
        world.flags.put(RESPONDEU + casa.id(), true);
        world.player.path.clear();
        world.player.moving = false;
        world.hasDestination = false;
        ActorState quem = "ninguem".equals(situacao) || "dormindo".equals(situacao) ? null : quemAtende(casa);
        events.add(new SimEvent.PortaRespondeu(casa.id(), quem == null ? null : quem.id, fala(casa, situacao)));
        return true;
    }

    /** Por que a porta não abre agora (chave de {@link CasaDef#SITUACOES}); null = abre. */
    public String situacao(CasaDef casa) {
        ActorState dono = quemAtende(casa);
        if (dono == null) {
            if (casa.area() == null) return casa.recebe(world.clock.hour()) ? "nao" : "dormindo"; // só a voz atrás da porta
            for (String id : casa.gente()) if (emCasa(casa, id)) return "dormindo";
            return casa.destrancada() ? null : "ninguem";
        }
        if (world.var(FORA + casa.id()) >= world.clock.day()) return "fora";
        if (!casa.recebe(world.clock.hour())) return "tarde";
        if (world.flag(CONVIDADO + casa.id())) return null;
        int estima = world.opinion(dono.id);
        return switch (casa.abre()) {
            case CasaDef.TODOS -> estima > MALQUISTO ? null : "nao";
            case CasaDef.CONHECIDOS -> estima >= casa.opiniaoMinima() ? null : "nao";
            default -> "nao";
        };
    }

    /** O jogador acabou de passar pela porta. */
    public void entrou(List<SimEvent> events) {
        CasaDef casa = content.casaDaArea(world.areaId);
        if (casa == null) return;
        comecarVisita(casa);
        ActorState dono = quemAtende(casa);
        if (dono == null) world.flags.put(INTRUSO, true);
        else dizer(casa, "entra", dono, events);
    }

    // ---------------------------------------------------------------- a visita

    /** Todo passo, com o mundo andando. */
    public void passo(List<SimEvent> events) {
        esquecerPortas();
        CasaDef casa = content.casaDaArea(world.areaId);
        if (casa == null) {
            if (world.vars.containsKey(ENTROU)) acabarVisita();
            return;
        }
        // chegou sem passar pela porta (console, save antigo), ou direto de outra casa: a conta da outra não vale aqui
        if (!world.vars.containsKey(ENTROU) || !world.flag(VISITA + casa.id())) comecarVisita(casa);
        ActorState dono = anfitriao(casa);
        if (dono == null) return;
        long agora = world.clock.tick();
        if (world.flag(INTRUSO)) { // chegou em casa e deu com ele
            world.flags.remove(INTRUSO);
            dizer(casa, "quem", dono, events);
            events.add(new SimEvent.DeedSeen("invasao", story.deed("invasao")));
            world.vars.put(APRECO, apreco(casa)); // o susto já foi cobrado
            world.vars.put(AVISOS, 1.0);
            world.vars.put(DESPEDIDA, 0.0);
            world.vars.put(PRAZO, (double) agora + SEGUNDOS_DO_AVISO * GameClock.TICKS_PER_SECOND);
            return;
        }
        if (world.var(APRECO) - apreco(casa) >= QUEDA) {
            expulsar(casa, dono, false, events);
            return;
        }
        boolean dentro = casa.noReservado(world.player.x, world.player.y);
        if (world.vars.containsKey(PRAZO)) {
            if (agora >= world.var(PRAZO)) expulsar(casa, dono, world.var(DESPEDIDA) == 1, events);
            else if (world.var(DESPEDIDA) == 2 && !dentro) world.vars.remove(PRAZO); // recuou a tempo
        } else if (dentro) {
            if (world.var(AVISOS) >= 1) {
                expulsar(casa, dono, false, events);
                return;
            }
            dizer(casa, "aviso", dono, events);
            world.vars.put(AVISOS, 1.0);
            world.vars.put(DESPEDIDA, 2.0);
            world.vars.put(PRAZO, (double) agora + SEGUNDOS_DO_AVISO * GameClock.TICKS_PER_SECOND);
        } else if (!casa.recebe(world.clock.hour())
                || agora - world.var(ENTROU) > casa.horasDeVisita() * world.clock.ticksPerHour()) {
            dizer(casa, "hora", dono, events);
            world.vars.put(DESPEDIDA, 1.0);
            world.vars.put(PRAZO, (double) agora + SEGUNDOS_DA_DESPEDIDA * GameClock.TICKS_PER_SECOND);
        }
    }

    private void comecarVisita(CasaDef casa) {
        acabarVisita();
        world.flags.put(VISITA + casa.id(), true);
        world.vars.put(ENTROU, (double) world.clock.tick());
        world.vars.put(APRECO, apreco(casa));
    }

    private void acabarVisita() {
        for (String v : List.of(ENTROU, AVISOS, PRAZO, APRECO, DESPEDIDA)) world.vars.remove(v);
        world.flags.remove(INTRUSO);
        world.flags.keySet().removeIf(k -> k.startsWith(VISITA));
    }

    /** Põe o jogador na calçada. {@code semRancor}: a visita só passou da hora. */
    private void expulsar(CasaDef casa, ActorState dono, boolean semRancor, List<SimEvent> events) {
        ContentDb.AreaEntry entrada = content.areaEntry(casa.area());
        ContentDb.Exit saida = entrada.exitList().stream().filter(x -> casa.areaDaPorta().equals(x.to())).findFirst().orElse(null);
        if (saida == null) return;
        String texto = fala(casa, semRancor ? "hora" : "basta");
        if (!semRancor) {
            story.addOpinion(dono.id, VERGONHA);
            story.remember(dono.id, "expulsou", Story.PLAYER);
            world.vars.put(FORA + casa.id(), (double) world.clock.day() + casa.diasDeCastigo() - 1);
            world.chronicle.add(new ChronicleEntry(world.clock.tick(), "jogador.expulso", casa.id(), "Posto para fora: " + casa.nome()));
        }
        troca.enterArea(saida.to(), saida.spawn(), events);
        acabarVisita();
        events.add(new SimEvent.PostoParaFora(casa.id(), dono.id, texto, semRancor));
    }

    /** A porta esquece que já respondeu quando o jogador se afasta dela. */
    private void esquecerPortas() {
        for (CasaDef casa : content.casas().values()) {
            if (!world.flags.containsKey(RESPONDEU + casa.id())) continue;
            Point p = casa.areaDaPorta().equals(world.areaId) ? troca.area().spots().get(casa.pontoDaPorta()) : null;
            if (p == null || Math.hypot(p.x() - world.player.x, p.y() - world.player.y) > 2 * etrava.sim.api.Simulation.EXIT_RANGE)
                world.flags.remove(RESPONDEU + casa.id());
        }
    }

    // ---------------------------------------------------------------- gente

    /** Quem fala pela casa agora: o primeiro morador em casa e acordado; null = ninguém. */
    private ActorState anfitriao(CasaDef casa) {
        for (String id : casa.gente())
            if (emCasa(casa, id) && !Story.SLEEPING.equals(world.npcs.get(id).activity)) return world.npcs.get(id);
        return null;
    }

    /** À porta, vale também o morador acordado que está do lado de fora, ao pé dela (D-243). */
    private ActorState quemAtende(CasaDef casa) {
        ActorState dentro = anfitriao(casa);
        if (dentro != null || casa.area() == null) return dentro;
        Point p = content.area(casa.areaDaPorta()).spots().get(casa.pontoDaPorta());
        for (String id : casa.gente()) {
            ActorState npc = world.npcs.get(id);
            if (p != null && npc != null && npc.present() && !npc.hidden && casa.areaDaPorta().equals(npc.areaId)
                    && !Story.SLEEPING.equals(npc.activity) && Math.hypot(p.x() - npc.x, p.y() - npc.y) <= AO_PE_DA_PORTA) return npc;
        }
        return null;
    }

    private boolean emCasa(CasaDef casa, String id) {
        ActorState npc = world.npcs.get(id);
        return casa.area() != null && npc != null && npc.present() && !npc.hidden && casa.area().equals(npc.areaId);
    }

    private double apreco(CasaDef casa) {
        double soma = 0;
        for (String id : casa.gente()) soma += world.opinion(id);
        return soma;
    }

    private void dizer(CasaDef casa, String situacao, ActorState dono, List<SimEvent> events) {
        String texto = fala(casa, situacao);
        if (!texto.isBlank()) events.add(new SimEvent.AmbientLine(null, dono.id, texto));
    }

    /** A fala muda com a hora do jogo, sem sorteio (não mexe no gerador nem no save). */
    private String fala(CasaDef casa, String situacao) {
        List<String> l = casa.falasDe(situacao);
        if (l.isEmpty()) return content.text("casa." + situacao, "");
        return l.get((int) Math.floorMod(world.clock.tick() / Math.max(1, world.clock.ticksPerHour()), (long) l.size()));
    }
}
