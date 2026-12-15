package etrava.sim.caravan;

import etrava.sim.api.SimEvent;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.RouteDef;
import etrava.sim.economy.Economy;
import etrava.sim.rng.SplitMix64;
import etrava.sim.rules.Effect;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.CaravanState;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * As caravanas (ARQUITETURA 3.2): uma máquina de fases que anda no bloco de hora, com ou sem o jogador.
 * {@code esperando → viajando → parada → esperando (no outro extremo)}; um assalto por viagem, sorteado
 * na chegada, pode deixá-la {@code perdida} por dois ciclos. Único fluxo de sorteio: {@code caravana:<id>}.
 * Aqui só se mexe em fase, gente e eventos; a carga entregue vai ao comerciante por Economy.supplyFromCaravan (R3-02).
 */
public final class Caravanas {
    private static final Logger LOG = LoggerFactory.getLogger(Caravanas.class);

    /** Variável de 0 a 1 do quanto a rota está protegida (pedágio, arco B1). */
    public static final String PROTECAO = "protecao_da_rota";
    /** Um em cada tantos assaltos é perda total. */
    public static final double CHANCE_PERDIDA = 0.2;
    /** O que o assalto leva da carga, de 40 a 80 %. */
    public static final double PERDA_MIN = 0.4, PERDA_MAX = 0.8;
    /** Quanto cada guarda reduz o risco: {@code 1 / (1 + 0,25 × guardas)}. */
    public static final double PESO_GUARDA = 0.25;
    /** Quanto a proteção da rota reduz o risco: {@code 1 − 0,75 × proteção}. */
    public static final double PESO_PROTECAO = 0.75;

    /** O fato que os membros de uma caravana assaltada trazem (spreads: true; o dado real é do R6). */
    public static final String FATO_ASSALTO = "caravana_foi_roubada";

    public static final String INTACTA = "intacta", ROUBADA = "roubada", PERDIDA = "perdida";

    /** Para a crônica: tipo {@code caravana}, ref {@code <id>:<resultado>}. */
    @FunctionalInterface
    public interface Cronica {
        void anotar(String tipo, String ref, String texto);
    }

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Cronica cronica;

    public Caravanas(ContentDb content, World world, Story story, Cronica cronica) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.cronica = cronica;
    }

    /** Chance de assalto desta viagem agora: {@code perTrip × fatorProtecao × fatorGuardas}. */
    public double chanceDeAssalto(CaravanDef def) {
        double protecao = Math.max(0, Math.min(1, world.var(PROTECAO)));
        double fatorProtecao = 1 - PESO_PROTECAO * protecao;
        double fatorGuardas = 1 / (1 + PESO_GUARDA * Math.max(0, def.guards()));
        double base = def.risk() != null ? def.risk().perTrip() : 0;
        return base * fatorProtecao * fatorGuardas;
    }

    /** Uma vez por bloco de hora: cada caravana dá, no máximo, o passo da sua fase. */
    public void hora(List<SimEvent> events) {
        for (CaravanDef def : content.caravans().values()) {
            if (!bemFormada(def)) continue;
            CaravanState s = world.caravans.get(def.id());
            if (s == null) {
                s = new CaravanState();
                s.lugar = def.endList().get(0);
                s.saiNoTick = primeiraPartida(def);
                world.caravans.put(def.id(), s);
            }
            long agora = world.clock.tick();
            if (s.emFase(CaravanState.PARADA) && agora >= s.saiNoTick) {
                s.fase = CaravanState.ESPERANDO; // espera no extremo onde parou; parte para o outro
                s.saiNoTick = agora;
            } else if (s.emFase(CaravanState.PERDIDA) && agora >= s.saiNoTick) {
                chegaGente(def, s.lugar); // gente nova, de volta à origem
                s.fase = CaravanState.ESPERANDO;
                s.saiNoTick = agora;
                continue;
            }
            if (s.emFase(CaravanState.ESPERANDO) && agora >= s.saiNoTick) partir(def, s, events);
            else if (s.emFase(CaravanState.VIAJANDO)) andar(def, s, events);
        }
    }

    // ---------------------------------------------------------------- fases

    private void partir(CaravanDef def, CaravanState s, List<SimEvent> events) {
        List<RouteDef.Leg> legs = trechos(def, s.lugar);
        String destino = outroExtremo(def, s.lugar);
        for (String m : def.memberList()) story.apply(new Effect.NpcStatus(m, "away"), null, "caravana", events);
        s.fase = CaravanState.VIAJANDO;
        s.trecho = 0;
        s.horasRestantes = legs.get(0).hours();
        s.carga.clear();
        CaravanDef.Cargo cargo = def.cargoFor(destino);
        if (cargo != null) for (String marca : cargo.tagList()) s.carga.put(marca, 1.0);
        events.add(new SimEvent.CaravanDeparted(def.id(), s.lugar));
    }

    private void andar(CaravanDef def, CaravanState s, List<SimEvent> events) {
        List<RouteDef.Leg> legs = trechos(def, s.lugar);
        s.horasRestantes -= 1;
        while (s.horasRestantes <= 0) {
            if (s.trecho >= legs.size() - 1) {
                chegar(def, s, legs, events);
                return;
            }
            s.trecho++;
            s.horasRestantes += legs.get(s.trecho).hours();
        }
    }

    /** Fim do último trecho: o sorteio de assalto, uma vez por viagem. */
    private void chegar(CaravanDef def, CaravanState s, List<RouteDef.Leg> legs, List<SimEvent> events) {
        SplitMix64 rng = world.fluxos.de("caravana:" + def.id());
        String resultado = INTACTA;
        double perda = 0;
        if (rng.chance(chanceDeAssalto(def))) {
            if (rng.chance(CHANCE_PERDIDA)) {
                resultado = PERDIDA;
            } else {
                resultado = ROUBADA;
                perda = PERDA_MIN + (PERDA_MAX - PERDA_MIN) * rng.nextDouble();
            }
        }
        String origem = s.lugar, destino = outroExtremo(def, origem);
        s.viagens++;
        if (!INTACTA.equals(resultado)) s.roubadas++;
        cronica.anotar("caravana", def.id() + ":" + resultado, content.text("caravana.cronica." + resultado,
                def.displayName() + " " + frase(resultado) + "."));
        long agora = world.clock.tick(), porHora = world.clock.ticksPerHour();

        if (PERDIDA.equals(resultado)) {
            double horas = 0;
            for (RouteDef.Leg l : legs) horas += l.hours();
            double ciclo = horas + (def.cycle() != null ? def.cycle().stayHours() : 0);
            s.fase = CaravanState.PERDIDA; // membros seguem away; volta a esperar na origem em 2 ciclos
            s.saiNoTick = agora + Math.round(2 * ciclo * porHora);
            s.carga.clear();
            testemunham(def);
            events.add(new SimEvent.CaravanRobbed(def.id(), resultado));
            return;
        }
        Map<String, Double> chegou = new TreeMap<>();
        for (Map.Entry<String, Double> e : s.carga.entrySet()) chegou.put(e.getKey(), e.getValue() * (1 - perda));
        s.carga.clear();
        s.lugar = destino;
        s.fase = CaravanState.PARADA;
        s.saiNoTick = agora + (def.cycle() != null ? (long) def.cycle().stayHours() * porHora : 0);
        chegaGente(def, destino);
        if (ROUBADA.equals(resultado)) testemunham(def);
        if (ROUBADA.equals(resultado)) events.add(new SimEvent.CaravanRobbed(def.id(), resultado));
        CaravanDef.Cargo entrega = def.cargoFor(destino);
        if (entrega != null && entrega.merchant() != null)
            new Economy(content, world, story).supplyFromCaravan(entrega.merchant(), chegou); // R3-02
        if (entrega != null && INTACTA.equals(resultado))
            story.applyAll(entrega.intactEffects(), null, "caravana:" + def.id(), events); // R6: gancho de chegada inteira
        entregarCartas(destino, def.memberList().isEmpty() ? null : def.memberList().get(0), events); // R3-06
        events.add(new SimEvent.CaravanArrived(def.id(), destino, chegou));
    }

    /** Quem estava na caravana assaltada viu: sabe o fato com certeza {@code witnessed}. */
    private void testemunham(CaravanDef def) {
        for (String m : def.memberList()) story.learn(m, FATO_ASSALTO, null, "witnessed", "viu", null);
    }

    /** Dias sem caravana até a carta chegar por um viajante de passagem (R3-06). */
    public static final int DIAS_ATE_VIAJANTE = 10;

    /** Uma vez por dia: a carta que esperou {@link #DIAS_ATE_VIAJANTE} dias sem caravana chega por um viajante. */
    public void cartasDoDia(List<SimEvent> events) {
        for (Map<String, String> c : new ArrayList<>(world.pendingLetters)) {
            int emitida = diaDaCarta(c);
            if (world.clock.day() - emitida >= DIAS_ATE_VIAJANTE) entregar(c, null, events);
        }
    }

    /** O dia em que a carta saiu (chave {@code dia}); carta de save antigo, sem o dia, conta do fim do Cap. I. */
    private static int diaDaCarta(Map<String, String> carta) {
        String dia = carta.get("dia");
        return dia != null ? Integer.parseInt(dia) : 31;
    }

    /** Na chegada ao lugar do jogador, toda carta pendente é entregue ali; em outro lugar, nada. */
    private void entregarCartas(String lugar, String primeiroMembro, List<SimEvent> events) {
        if (world.pendingLetters.isEmpty() || world.lugares == null || !lugar.equals(world.lugares.doJogador())) return;
        for (Map<String, String> c : new ArrayList<>(world.pendingLetters)) entregar(c, primeiroMembro, events);
    }

    private void entregar(Map<String, String> carta, String porQuem, List<SimEvent> events) {
        world.pendingLetters.remove(carta);
        String id = carta.get("letterId");
        if (content.items().get(id) == null) LOG.warn("carta {} sem item em items.yaml: entregue mesmo assim", id);
        world.inventory.merge(id, 1, Integer::sum);
        cronica.anotar("carta", carta.get("capId"), content.text("carta.cronica." + id, content.text("carta.cronica", "Chegou uma carta de Pedra-Mansa.")));
        events.add(new SimEvent.LetterArrived(carta.get("capId"), porQuem));
    }

    /** Os membros ficam presentes no lugar, com o conjunto de agenda dele. */
    private void chegaGente(CaravanDef def, String lugar) {
        List<SimEvent> descartados = new ArrayList<>();
        for (String m : def.memberList()) {
            story.apply(new Effect.NpcSchedule(m, lugar), null, "caravana", descartados);
            story.apply(new Effect.NpcStatus(m, "present"), null, "caravana", descartados);
            // R3-03 (E8): sem lugar nem alvo, o ajuste de agenda deste mesmo bloco de hora (react) o põe, com
            // posição, no ponto do bloco ativo do lugar (o snap de chegarAoAlvo); só ele, ninguém mais se move
            ActorState ator = world.npcs.get(m);
            if (ator != null) {
                ator.areaId = null;
                ator.target = null;
            }
        }
    }

    // ---------------------------------------------------------------- percurso

    private boolean bemFormada(CaravanDef def) {
        if (def.endList().size() != 2 || def.cycle() == null) return false;
        RouteDef rota = content.routes().get(def.route());
        if (rota == null || rota.legList().isEmpty()) {
            LOG.warn("caravana '{}': rota '{}' ausente ou sem trechos; caravana parada", def.id(), def.route());
            return false;
        }
        return true;
    }

    private long primeiraPartida(CaravanDef def) {
        long diaTicks = world.clock.ticksPerDay();
        return (def.cycle().firstDay() - 1L) * diaTicks + def.cycle().departHour() * world.clock.ticksPerHour();
    }

    private static String outroExtremo(CaravanDef def, String lugar) {
        return def.endList().get(0).equals(lugar) ? def.endList().get(1) : def.endList().get(0);
    }

    /** Os trechos na ordem em que se anda: de {@code ends[0]} a {@code ends[1]}, ou ao contrário. */
    private List<RouteDef.Leg> trechos(CaravanDef def, String origem) {
        List<RouteDef.Leg> legs = content.routes().get(def.route()).legList();
        if (def.endList().get(0).equals(origem)) return legs;
        List<RouteDef.Leg> invertidos = new ArrayList<>(legs);
        java.util.Collections.reverse(invertidos);
        return invertidos;
    }

    private static String frase(String resultado) {
        return switch (resultado) {
            case ROUBADA -> "foi assaltada na estrada";
            case PERDIDA -> "não chegou ao destino";
            default -> "chegou sem problemas";
        };
    }
}
