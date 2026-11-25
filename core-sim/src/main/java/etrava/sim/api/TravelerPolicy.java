package etrava.sim.api;

import etrava.sim.content.ContentDb;
import etrava.sim.travel.Viagem;
import java.util.ArrayList;
import java.util.List;

/**
 * Política de jogador headless {@code viajante} (R7-02, o roteiro do ET-10): trabalhador na vila
 * até o dia 12; vai ao Posto ao meio-dia até ouvir falar de Brasa-Velha; viaja a pé; vive de
 * trabalho em Brasa-Velha até o dia 32; volta a pé e segue trabalhador. Tudo por {@link Command}s.
 * A rotina de comer, trabalhar, comprar e dormir é a do {@link WorkerPolicy}, por composição.
 */
public final class TravelerPolicy {
    public static final int SAI_DO_DIA = 12, DESISTE_NO_DIA = 16, VOLTA_NO_DIA = 32;
    public static final String DESTINO = "brasa_velha", VOLTA = "posto_encruzilhada";
    private static final String AREA_POSTO = "estrada", PONTO_FOGO = "jogador" /* spawn do jogador no Posto, a ~3 m do fogo */, LOJA_FORA = "cadinho", HOSPEDARIA = "bv_cadinho";
    private static final int ESPERA_DE = 10, MEIO_DIA = 12;

    private enum Fase { VILA, IDA, FORA, VOLTA, VOLTOU, DESISTIU }

    private final Simulation sim;
    private final ContentDb content;
    private final WorkerPolicy trabalhador;
    private final String lojaDeCasa;
    private Fase fase = Fase.VILA;
    private int diaDaSaida = -1, diaDaChegada = -1, diaDaVolta = -1;
    private double maxHunger;
    private final List<String> notas = new ArrayList<>();

    public TravelerPolicy(Simulation sim, String lojaDeCasa) {
        this.sim = sim;
        this.content = sim.content();
        this.lojaDeCasa = lojaDeCasa;
        this.trabalhador = new WorkerPolicy(sim, lojaDeCasa);
    }

    public double maxHunger() { return Math.max(maxHunger, trabalhador.maxHunger()); }
    /** Dia em que partiu do Posto (-1 se nunca). */
    public int diaDaSaida() { return diaDaSaida; }
    /** Dia em que chegou a Brasa-Velha (-1 se nunca). */
    public int diaDaChegada() { return diaDaChegada; }
    /** Dia em que voltou ao Posto (-1 se nunca). */
    public int diaDaVolta() { return diaDaVolta; }
    /** O que a política registrou (por exemplo, que desistiu da viagem). */
    public List<String> notas() { return notas; }

    /** Joga {@code days} dias de jogo. */
    public void run(int days) {
        long end = sim.view().clock().tick() + days * sim.view().clock().ticksPerDay();
        while (sim.view().clock().tick() < end) decide();
    }

    private void decide() {
        WorldView v = sim.view();
        maxHunger = Math.max(maxHunger, v.hunger());
        int dia = v.clock().day();
        if (v.trade() != null) {
            trabalhador.decide(); // fecha o comércio
            return;
        }
        if (sim.combat().inCombat()) { // luta no caminho: deixa a simulação andar
            sim.submit(new Command.Wait(1));
            sim.step();
            return;
        }
        switch (fase) {
            case VILA -> {
                if (dia >= SAI_DO_DIA) {
                    if (v.knownLocations().contains(DESTINO)) {
                        fase = Fase.IDA;
                        diaDaSaida = dia;
                        irAoFogo();
                        viajar(DESTINO);
                        return;
                    }
                    if (dia > DESISTE_NO_DIA) {
                        fase = Fase.DESISTIU;
                        notas.add("dia " + dia + ": não ouviu falar de " + DESTINO + "; segue trabalhador");
                    } else if (v.clock().hour() >= ESPERA_DE && v.clock().hour() <= MEIO_DIA) {
                        irAoFogo();
                        if (v.clock().hour() < MEIO_DIA) {
                            sim.submit(new Command.Wait(1)); // até o meio-dia, com o tempo andando
                            sim.step();
                        } else {
                            // as conversas ambientes só tocam com o tempo correndo tick a tick (Wait salta o tempo)
                            while (sim.view().clock().hour() == MEIO_DIA && !sim.view().knownLocations().contains(DESTINO)) {
                                sim.step();
                            }
                        }
                        return;
                    }
                }
                trabalhador.decide();
            }
            case IDA -> viajar(DESTINO);
            case FORA -> {
                if (dia >= VOLTA_NO_DIA) {
                    fase = Fase.VOLTA;
                    viajar(VOLTA);
                } else {
                    if (dormirNaHospedaria()) return;
                    trabalhador.decide();
                }
            }
            case VOLTA -> viajar(VOLTA);
            default -> trabalhador.decide();
        }
    }

    /** Vai ao fogo do Posto (atalho dos lugares de partida), onde o viajante e o Posto conversam ao meio-dia. */
    private void irAoFogo() {
        trabalhador.eat();
        if (!AREA_POSTO.equals(sim.view().areaId())) {
            sim.submit(new Command.EnterArea(AREA_POSTO, PONTO_FOGO));
            sim.step();
        }
    }

    /**
     * Das 20 às 6 h, em Brasa-Velha, o robô fica na hospedaria (o Cadinho) e dorme lá: o entreposto tem cão
     * de guarda à noite, e a rotina do trabalhador passa por ele ao procurar serviço. Devolve true se agiu.
     */
    private boolean dormirNaHospedaria() {
        int hora = sim.view().clock().hour();
        if ((hora < 20 && hora >= 6) || !DESTINO.equals(lugar())) return false;
        trabalhador.eat();
        if (!HOSPEDARIA.equals(sim.view().areaId())) {
            sim.submit(new Command.EnterArea(HOSPEDARIA, "porta"));
            sim.step();
        }
        sim.submit(hora >= 22 || hora < 5 ? new Command.Sleep() : new Command.Wait(1));
        sim.step();
        return true;
    }

    /** Anda (a pé) até {@code destino}; viagem parada no caminho continua na próxima decisão. */
    private void viajar(String destino) {
        trabalhador.eat();
        if (fase == Fase.VOLTA && DESTINO.equals(lugar()) && !DESTINO.equals(sim.view().areaId())) {
            sim.submit(new Command.EnterArea(DESTINO, "portao")); // de dentro de uma casa: sai pela porta ao portão
            sim.step();
        }
        long antes = sim.view().clock().tick();
        sim.submit(new Command.Travel(destino, Viagem.A_PE));
        sim.step();
        if (sim.view().clock().tick() == antes) { // recusada: deixa o tempo passar, não trava
            sim.submit(new Command.Wait(1));
            sim.step();
        }
        String lugar = lugar();
        if (fase == Fase.IDA && DESTINO.equals(lugar)) {
            fase = Fase.FORA;
            diaDaChegada = sim.view().clock().day();
            trabalhador.shop(LOJA_FORA);
            trabalhador.rotina(8, 35); // longe de casa: compra o dia todo e come mais cedo
        } else if (fase == Fase.VOLTA && VOLTA.equals(lugar)) {
            fase = Fase.VOLTOU;
            diaDaVolta = sim.view().clock().day();
            trabalhador.shop(lojaDeCasa);
            trabalhador.rotina(15, WorkerPolicy.EAT_AT);
        }
    }

    private String lugar() {
        String area = sim.view().areaId();
        ContentDb.AreaEntry e = area == null ? null : content.areaEntry(area);
        return e == null ? null : e.location();
    }
}
