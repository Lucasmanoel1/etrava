package etrava.sim.travel;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.api.SimEvent;
import etrava.sim.combat.Combat;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DangerDef;
import etrava.sim.content.JobDef;
import etrava.sim.content.RouteDef;
import etrava.sim.content.TravelDef;
import etrava.sim.economy.Economy;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Rules;
import etrava.sim.story.Story;
import etrava.sim.time.Avanco;
import etrava.sim.world.CaravanState;
import etrava.sim.world.Journey;
import etrava.sim.world.TrocaDeArea;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A viagem (ARQUITETURA §2.3, PLANO v0.2 M6–M10): anda trecho a trecho por uma rota, chamando o
 * {@link Avanco#skipTime} de uma hora em uma hora — o mundo simula tudo como num avanço parado.
 * O jogador fica na área de partida enquanto anda e só troca de área ao chegar (ou ao ser parado
 * por um perigo, na área {@code place} dele).
 *
 * <p>Posição na rota: {@link Journey#leg} é o índice do trecho na lista da rota, e
 * {@link Journey#hoursDone} são as horas-base do trecho já andadas <b>a partir do {@code from}</b>
 * dele, no sentido em que a rota é escrita. Assim a posição não depende do sentido da viagem, e
 * quem foi parado na estrada pode seguir ou voltar com o mesmo {@code journey}.
 */
public final class Viagem {
    /** Modo a pé (o único da 0.2; a caravana é do R3). */
    public static final String A_PE = "a_pe";
    /** Prefixo do modo caravana: {@code caravana:<id>} paga a passagem; {@code caravana:<id>:trabalho} trabalha a viagem (R3-05). */
    public static final String CARAVANA = "caravana:";
    private static final String SUFIXO_TRABALHO = ":trabalho";
    /** Flag: mais de {@link TravelDef#awakeHoursLimit} horas acordado na estrada; some ao dormir. */
    public static final String EXAUSTO = "exausto";
    /** Fluxo de sorteio do perigo da estrada. */
    public static final String FLUXO = "viagem";
    private static final double EPS = 1e-9;

    /**
     * Um destino alcançável: a rota, o trecho em que se começa, o sentido, o último trecho e o
     * ponto ({@code area/ponto}) e o lugar de chegada.
     */
    record Alvo(RouteDef rota, int leg, boolean frente, int ultimo, String chegada, String lugar) {}

    /** Viagem pedida por um efeito; começa quando não houver conversa, comércio nem luta. Não vai para o save. */
    private record Pedido(String route, String to) {}

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Avanco avanco;
    private final TrocaDeArea troca;
    private final Combat combat;
    private final Economy economy;
    private Pedido pendente;

    public Viagem(ContentDb content, World world, Story story, Avanco avanco, TrocaDeArea troca, Combat combat,
            Economy economy) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.avanco = avanco;
        this.troca = troca;
        this.combat = combat;
        this.economy = economy;
    }

    // ---------------------------------------------------------------- destinos

    /**
     * Lugares conhecidos a que se chega pela saída de viagem {@code spot} da área {@code areaId}, por
     * rotas abertas. Com uma viagem parada no caminho ({@code journey}), os lugares da rota dela, nos
     * dois sentidos (seguir e voltar).
     */
    public static List<String> destinos(ContentDb content, World world, Story story, String areaId, String spot) {
        List<Alvo> alvos = world.journey != null ? alvosDaJornada(content, world)
                : alvosDe(content, world, story, areaId + "/" + spot);
        String aqui = world.journey != null ? null : world.lugares.daArea(areaId);
        Set<String> r = new LinkedHashSet<>();
        for (Alvo a : alvos) {
            if (!a.lugar().equals(aqui) && world.lugares.conhecido(a.lugar())) r.add(a.lugar());
        }
        return List.copyOf(r);
    }

    /** Destinos por rotas abertas a partir do ponto {@code area/ponto}, na ordem do conteúdo. */
    private static List<Alvo> alvosDe(ContentDb content, World world, Story story, String origem) {
        List<Alvo> r = new ArrayList<>();
        for (RouteDef rota : content.routes().values()) {
            if (rota.open() != null && !rota.open().isNull() && !story.test(Rules.condition(rota.open()), null)) continue;
            List<RouteDef.Leg> legs = rota.legList();
            for (int i = 0; i < legs.size(); i++) {
                if (origem.equals(legs.get(i).from())) adicionar(r, world, rota, i, true);
                if (rota.backwards() && origem.equals(legs.get(i).to())) adicionar(r, world, rota, i, false);
            }
        }
        return r;
    }

    /** Destinos ao longo da rota da viagem parada, seguindo e voltando a partir do trecho dela. */
    private static List<Alvo> alvosDaJornada(ContentDb content, World world) {
        List<Alvo> r = new ArrayList<>();
        RouteDef rota = content.routes().get(world.journey.route());
        if (rota == null || world.journey.leg() < 0 || world.journey.leg() >= rota.legList().size()) return r;
        adicionar(r, world, rota, world.journey.leg(), true);
        adicionar(r, world, rota, world.journey.leg(), false);
        return r;
    }

    /** Todos os pontos de chegada a partir do trecho {@code i}, num sentido. */
    private static void adicionar(List<Alvo> r, World world, RouteDef rota, int i, boolean frente) {
        List<RouteDef.Leg> legs = rota.legList();
        for (int j = i; frente ? j < legs.size() : j >= 0; j += frente ? 1 : -1) {
            String chegada = frente ? legs.get(j).to() : legs.get(j).from();
            String lugar = world.lugares.daArea(area(chegada));
            if (lugar != null) r.add(new Alvo(rota, i, frente, j, chegada, lugar));
        }
    }

    static String area(String ref) {
        int i = ref == null ? -1 : ref.indexOf('/');
        return i < 0 ? ref : ref.substring(0, i);
    }

    static String ponto(String ref) {
        int i = ref == null ? -1 : ref.indexOf('/');
        return i < 0 ? null : ref.substring(i + 1);
    }

    // ---------------------------------------------------------------- comando e efeito

    /**
     * Comando {@code Travel}: viaja até o lugar {@code destino}. Recusa destino desconhecido
     * ({@code viagem.desconhecido}), sem rota ({@code viagem.sem_rota}) ou no meio de uma luta. Com
     * uma viagem parada no caminho, continua dela. Devolve true se o tempo andou.
     */
    public boolean viajar(String destino, String mode, List<SimEvent> events) {
        if (destino == null || !world.lugares.conhecido(destino)) {
            events.add(new SimEvent.Refused("viagem.desconhecido"));
            return false;
        }
        if (combat.inCombat()) {
            events.add(new SimEvent.Refused("combate.agora_nao"));
            return false;
        }
        if (mode != null && mode.startsWith(CARAVANA)) return comCaravana(destino, mode, events);
        Alvo alvo = null;
        double pos = 0;
        if (world.journey != null) { // parada no caminho: segue (ou volta) do ponto em que estava
            for (Alvo a : alvosDaJornada(content, world)) if (a.lugar().equals(destino)) { alvo = a; break; }
            if (alvo != null) pos = world.journey.hoursDone();
        }
        String saida = null; // a saída de viagem por onde parte (não vale para retomar uma viagem parada)
        if (alvo == null) {
            for (String origem : saidasPorPerto()) {
                for (Alvo a : alvosDe(content, world, story, origem)) if (a.lugar().equals(destino)) { alvo = a; break; }
                if (alvo != null) { saida = origem; break; }
            }
            if (alvo != null) pos = alvo.frente() ? 0 : alvo.rota().legList().get(alvo.leg()).hours();
        }
        if (alvo == null) {
            events.add(new SimEvent.Refused("viagem.sem_rota"));
            return false;
        }
        if (saida != null) efeitosDaSaida(saida, events);
        return andar(alvo, pos, mode == null ? A_PE : mode, events);
    }

    /** Os efeitos da saída {@code area/ponto} por onde o jogador parte (R3-04). */
    private void efeitosDaSaida(String saida, List<SimEvent> events) {
        ContentDb.AreaEntry entry = content.areaEntry(world.areaId);
        if (entry == null) return;
        for (ContentDb.Exit e : entry.exitList()) {
            if (!(world.areaId + "/" + e.spot()).equals(saida) || e.effectList().isEmpty()) continue;
            story.applyAll(e.effectList(), null, "saida:" + saida, events);
        }
    }

    /** Saídas de viagem da área carregada ({@code area/ponto}), da mais perto do jogador à mais longe. */
    private List<String> saidasPorPerto() {
        ContentDb.AreaEntry entry = content.areaEntry(world.areaId);
        List<ContentDb.Exit> saidas = new ArrayList<>();
        if (entry != null) for (ContentDb.Exit e : entry.exitList()) if (e.travel()) saidas.add(e);
        saidas.sort(Comparator.comparingDouble(e -> {
            Point p = troca.area().spots().get(e.spot());
            return p == null ? Double.MAX_VALUE : Math.hypot(p.x() - world.player.x, p.y() - world.player.y);
        }));
        List<String> r = new ArrayList<>();
        for (ContentDb.Exit e : saidas) r.add(world.areaId + "/" + e.spot());
        return r;
    }

    /** Efeito {@code travel}: pede uma viagem forçada; ela começa assim que não houver conversa, comércio nem luta. */
    public void pedir(String route, String to) {
        pendente = new Pedido(route, to);
    }

    /** Começa a viagem pedida por efeito, se houver e der. Devolve true se o tempo andou. */
    public boolean iniciarPendente(List<SimEvent> events) {
        if (pendente == null || world.dialogue != null || world.trade != null || combat.inCombat()) return false;
        Pedido p = pendente;
        pendente = null;
        RouteDef rota = content.routes().get(p.route());
        if (rota == null || rota.legList().isEmpty()) return false;
        List<RouteDef.Leg> legs = rota.legList();
        // onde começa: o trecho que sai da área do jogador (ou chega a ela, se a rota vale de volta); senão, o começo
        int leg = 0;
        boolean frente = true;
        for (int i = 0; i < legs.size(); i++) {
            if (world.areaId.equals(area(legs.get(i).from()))) { leg = i; frente = true; break; }
            if (rota.backwards() && world.areaId.equals(area(legs.get(i).to()))) { leg = i; frente = false; break; }
        }
        List<Alvo> alvos = new ArrayList<>();
        adicionar(alvos, world, rota, leg, frente);
        Alvo alvo = null;
        if (p.to() != null) for (Alvo a : alvos) if (a.lugar().equals(p.to())) { alvo = a; break; }
        if (alvo == null) { // sem lugar (ou lugar fora da rota): até o fim da rota naquele sentido
            int ultimo = frente ? legs.size() - 1 : 0;
            String chegada = frente ? legs.get(ultimo).to() : legs.get(ultimo).from();
            alvo = new Alvo(rota, leg, frente, ultimo, chegada, world.lugares.daArea(area(chegada)));
        }
        world.journey = null; // força: começa do zero, mesmo com outra viagem parada
        return andar(alvo, alvo.frente() ? 0 : legs.get(leg).hours(), A_PE, events);
    }

    // ---------------------------------------------------------------- com a caravana (R3-05)

    /**
     * Vai junto com uma caravana. Só com ela {@code esperando} (ou {@code parada}, que na prática espera para sair) no lugar do jogador e saindo em até uma hora
     * ({@code viagem.caravana_nao_esta}). O jogador viaja <b>com</b> o estado dela: mesmos trechos, mesma hora
     * de chegada, sem o sorteio de perigo da viagem a pé. O assalto sorteado por ela na chegada (fluxo
     * {@code caravana:<id>}, uma vez por viagem) vira, com o jogador junto, um encontro na área do perigo dela.
     */
    private boolean comCaravana(String destino, String mode, List<SimEvent> events) {
        String resto = mode.substring(CARAVANA.length());
        boolean trabalhando = resto.endsWith(SUFIXO_TRABALHO);
        String id = trabalhando ? resto.substring(0, resto.length() - SUFIXO_TRABALHO.length()) : resto;
        CaravanDef def = content.caravans().get(id);
        CaravanState s = def == null ? null : world.caravans.get(id);
        RouteDef rota = def == null ? null : content.routes().get(def.route());
        long tph = world.clock.ticksPerHour();
        String aqui = world.lugares.doJogador();
        if (s == null || rota == null || rota.legList().isEmpty() || def.endList().size() != 2 || def.join() == null
                || !(s.emFase(CaravanState.ESPERANDO) || s.emFase(CaravanState.PARADA)) || aqui == null || !aqui.equals(s.lugar)
                || s.saiNoTick - world.clock.tick() > tph) {
            events.add(new SimEvent.Refused("viagem.caravana_nao_esta"));
            return false;
        }
        boolean frente = def.endList().get(0).equals(s.lugar);
        String origemLugar = s.lugar;
        String fim = frente ? def.endList().get(1) : def.endList().get(0);
        if (!fim.equals(destino)) {
            events.add(new SimEvent.Refused("viagem.sem_rota"));
            return false;
        }
        JobDef job = def.join().job() == null ? null : content.jobs().get(def.join().job());
        boolean temTrabalho = job != null && job.porTrecho() && job.wellFormed();
        int tarifa = def.join().fare();
        if (!trabalhando && world.dinheiro() < tarifa && temTrabalho) trabalhando = true; // sem dinheiro: trabalha a passagem
        if (trabalhando && !temTrabalho) {
            events.add(new SimEvent.Refused("viagem.caravana_sem_trabalho"));
            return false;
        }
        if (!trabalhando && world.dinheiro() < tarifa) {
            events.add(new SimEvent.Refused("viagem.caravana_sem_dinheiro"));
            return false;
        }
        String moedaTarifa = world.moedaLocal();
        if (!trabalhando) world.somar(moedaTarifa, -tarifa); // paga na partida
        boolean faminto = economy.starving();
        // espera a partida (até 1 h), de hora em hora: é o bloco de hora que a faz sair
        for (int i = 0; i < 3 && !s.emFase(CaravanState.VIAJANDO); i++) {
            if (avanco.skipTime(tph - world.clock.tick() % tph, true)) break;
        }
        if (!s.emFase(CaravanState.VIAJANDO) || !origemLugar.equals(s.lugar)) {
            if (!trabalhando) world.somar(moedaTarifa, tarifa); // não saiu: devolve a passagem
            events.add(new SimEvent.TravelEnded(world.lugares.doJogador(), true));
            return true;
        }
        List<RouteDef.Leg> legs = rota.legList();
        double total = 0;
        for (RouteDef.Leg l : legs) total += l.hours();
        long partida = world.clock.tick();
        int roubadasAntes = s.roubadas;
        while (true) {
            guardarPosicaoNaCaravana(rota, s, frente, mode);
            double feito = (world.clock.tick() - partida) / (double) tph;
            events.add(new SimEvent.TravelProgress(world.journey.leg(), feito, total, null));
            boolean interrompido = avanco.skipTime(tph, true);
            double horas = (world.clock.tick() - partida) / (double) tph;
            if (!s.emFase(CaravanState.VIAJANDO)) { // chegou (ou se perdeu): fim da viagem da caravana
                boolean assalto = s.roubadas > roubadasAntes;
                DangerDef perigo = assalto && def.risk() != null ? content.dangers().get(def.risk().danger()) : null;
                List<String> encontros = perigo == null ? List.of() : perigo.encounterList();
                if (perigo != null && perigo.place() != null && !encontros.isEmpty()) {
                    int ultimo = frente ? legs.size() - 1 : 0;
                    world.journey = new Journey(rota.id(), ultimo, legs.get(ultimo).hours() / 2, mode); // meio do último trecho
                    pagarTrabalho(trabalhando ? job : null, total, horas, faminto, events);
                    exaustao(partida);
                    String encontro = encontros.size() == 1 ? encontros.get(0)
                            : encontros.get(world.fluxos.de("caravana:" + def.id()).nextInt(encontros.size()));
                    troca.enterArea(perigo.place(), null, events);
                    combat.forceEncounter(encontro, events);
                    events.add(new SimEvent.TravelEnded(world.lugares.doJogador(), true));
                    return true;
                }
                String chegada = frente ? legs.get(legs.size() - 1).to() : legs.get(0).from();
                world.journey = null;
                pagarTrabalho(trabalhando ? job : null, total, horas, faminto, events);
                exaustao(partida);
                troca.enterArea(area(chegada), ponto(chegada), events);
                events.add(new SimEvent.TravelEnded(destino, false));
                return true;
            }
            if (interrompido) { // o que interrompe o sono interrompe a viagem: o jogador fica onde está
                pagarTrabalho(trabalhando ? job : null, total, horas, faminto, events);
                exaustao(partida);
                events.add(new SimEvent.TravelEnded(world.lugares.doJogador(), true));
                return true;
            }
        }
    }

    /** O {@code journey} segue o estado da caravana: o trecho da rota e as horas andadas a partir do {@code from} dele. */
    private void guardarPosicaoNaCaravana(RouteDef rota, CaravanState s, boolean frente, String mode) {
        List<RouteDef.Leg> legs = rota.legList();
        int leg = frente ? s.trecho : legs.size() - 1 - s.trecho;
        double horas = legs.get(leg).hours();
        double andado = frente ? horas - s.horasRestantes : s.horasRestantes;
        world.journey = new Journey(rota.id(), leg, Math.max(0, Math.min(horas, andado)), mode);
    }

    /** Paga o trabalho de guarda: a viagem inteira é a duração do trabalho; as horas andadas, as trabalhadas. */
    private void pagarTrabalho(JobDef job, double total, double horas, boolean faminto, List<SimEvent> events) {
        if (job == null) return;
        JobDef daViagem = new JobDef(job.id(), job.name(), job.giver(), job.at(), job.from(), job.to(), total, job.pay(),
                job.paySkill(), job.train(), job.when(), job.onFinish(), job.gossipChance());
        events.add(economy.finishJob(daViagem, horas, faminto, horas < total - EPS, events));
    }

    // ---------------------------------------------------------------- andar

    /**
     * Anda de hora em hora até o ponto de chegada do alvo. Cada passo é um {@code skipTime} de até
     * uma hora, interrompível; no fim de cada passo, num trecho com perigo, o sorteio no fluxo
     * {@value #FLUXO}. Devolve true (o tempo andou).
     */
    private boolean andar(Alvo alvo, double pos, String mode, List<SimEvent> events) {
        TravelDef td = content.travel();
        List<RouteDef.Leg> legs = alvo.rota().legList();
        boolean frente = alvo.frente();
        long tph = world.clock.ticksPerHour();
        long partida = world.clock.tick();
        int leg = alvo.leg();
        double total = 0;
        for (int j = leg; frente ? j <= alvo.ultimo() : j >= alvo.ultimo(); j += frente ? 1 : -1) total += legs.get(j).hours();
        total -= frente ? pos : legs.get(leg).hours() - pos;
        double feito = 0;
        world.journey = new Journey(alvo.rota().id(), leg, pos, mode);
        while (true) {
            RouteDef.Leg l = legs.get(leg);
            double restante = frente ? l.hours() - pos : pos;
            if (restante <= EPS) { // fim do trecho
                if (leg == alvo.ultimo()) break;
                leg += frente ? 1 : -1;
                pos = frente ? 0 : legs.get(leg).hours();
                world.journey = new Journey(alvo.rota().id(), leg, pos, mode);
                continue;
            }
            double fator = (economy.overloaded() ? td.loadFactor() : 1) * (combat.night() ? td.nightFactor() : 1);
            long faltam = Math.max(1, Math.round(restante * fator * tph));
            long passo = Math.min(tph, faltam);
            long antes = world.clock.tick();
            boolean interrompido = avanco.skipTime(passo, true);
            long andou = world.clock.tick() - antes;
            double base = andou >= faltam ? restante : Math.min(restante, andou / (double) tph / fator);
            pos = frente ? pos + base : pos - base;
            if (andou >= faltam) pos = frente ? l.hours() : 0; // sem resto de arredondamento na ponta
            feito += base;
            world.journey = new Journey(alvo.rota().id(), leg, pos, mode);
            events.add(new SimEvent.TravelProgress(leg, feito, total, null));
            if (interrompido) { // o que interrompe o sono interrompe a viagem (M9): para onde está
                exaustao(partida);
                events.add(new SimEvent.TravelEnded(world.lugares.doJogador(), true));
                return true;
            }
            DangerDef perigo = l.danger() == null ? null : content.dangers().get(l.danger());
            String encontro = perigo == null ? null : sortear(perigo);
            if (encontro != null) { // emboscada: na área do perigo, com os inimigos; a viagem fica guardada
                exaustao(partida);
                troca.enterArea(perigo.place(), null, events);
                combat.forceEncounter(encontro, events);
                events.add(new SimEvent.TravelEnded(world.lugares.doJogador(), true));
                return true;
            }
        }
        world.journey = null;
        exaustao(partida);
        troca.enterArea(area(alvo.chegada()), ponto(alvo.chegada()), events);
        events.add(new SimEvent.TravelEnded(alvo.lugar(), false));
        return true;
    }

    /** Sorteio de perigo de uma hora de estrada; devolve o encontro que saiu, ou null. */
    private String sortear(DangerDef perigo) {
        double noite = combat.night() && perigo.nightFactor() > 0 ? perigo.nightFactor() : 1;
        double chance = perigo.perHour() * noite * protecao(perigo.protectedBy());
        if (!world.fluxos.de(FLUXO).chance(chance)) return null;
        List<String> encontros = perigo.encounterList();
        if (encontros.isEmpty()) return null;
        return encontros.size() == 1 ? encontros.get(0) : encontros.get(world.fluxos.de(FLUXO).nextInt(encontros.size()));
    }

    /** {@code protectedBy: {var, factor}}: com a variável acima de zero, o risco é multiplicado pelo fator. */
    private double protecao(JsonNode protectedBy) {
        if (protectedBy == null || !protectedBy.hasNonNull("var")) return 1;
        if (world.var(protectedBy.get("var").asText()) <= 0) return 1;
        return protectedBy.path("factor").asDouble(1);
    }

    /** Mais de {@code awakeHoursLimit} horas seguidas na estrada: chega exausto (o fôlego máximo cai até dormir). */
    private void exaustao(long partida) {
        double horas = (world.clock.tick() - partida) / (double) world.clock.ticksPerHour();
        if (horas <= content.travel().awakeHoursLimit()) return;
        world.flags.put(EXAUSTO, true);
        world.stamina = Math.min(world.stamina, combat.maxStamina());
    }
}
