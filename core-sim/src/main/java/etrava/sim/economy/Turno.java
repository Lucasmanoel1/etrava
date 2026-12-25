package etrava.sim.economy;

import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ShiftDef;
import etrava.sim.story.Story;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.World;
import java.util.List;
import java.util.Locale;

/** Turno com cota e multa (F4-02): produção do trabalho-turno e falta no passo de dia. */
public final class Turno {
    /** Grupo e chave de dívida de quem cobra a falta. */
    public static final String COMPANHIA = "companhia";
    public static final String FLUXO = "turno";
    /** Marca de quem faltou e ainda não voltou ao turno (D-231): é o que o supervisor cobra. */
    public static final String FALTOU = "faltou_ao_turno";

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Turno(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /** O turno cujo trabalho é este, se vale para a origem da partida; senão null. */
    public ShiftDef doTrabalho(String jobId) {
        for (ShiftDef s : content.shifts().values()) if (s.job().equals(jobId) && s.valeParaOrigem(world.origin)) return s;
        return null;
    }

    /** Produção de {@code horas} de turno: horas × (0,6 + Ofício/100 × 0,6 + Vigor/200) mais ruído do fluxo turno (±0,5). */
    public double producao(double horas, double oficio, double vigor) {
        double ruido = world.fluxos.de(FLUXO).nextDouble() - 0.5;
        return Math.max(0, horas * (0.6 + oficio / 100 * 0.6 + vigor / 200) + ruido);
    }

    /**
     * Fim do trabalho-turno: compara a produção com a cota. Abaixo, multa descontada da paga e grupo −2;
     * cumprida, grupo +1. Devolve a paga final.
     */
    public int terminar(ShiftDef s, double horas, double oficio, double vigor, int pagaBruta, List<SimEvent> events) {
        int paga = conferirCota(s, horas, oficio, vigor, pagaBruta, events);
        world.flags.remove(FALTOU);
        int desconto = Math.min(world.dividas.getOrDefault(COMPANHIA, 0), paga);
        if (desconto > 0) { // a multa da falta sai da primeira paga
            world.dividas.merge(COMPANHIA, -desconto, Integer::sum);
            if (world.dividas.get(COMPANHIA) <= 0) world.dividas.remove(COMPANHIA);
            events.add(new SimEvent.DebtPaid(desconto));
        }
        return paga - desconto;
    }

    private int conferirCota(ShiftDef s, double horas, double oficio, double vigor, int pagaBruta, List<SimEvent> events) {
        double produzido = producao(horas, oficio, vigor);
        if (produzido >= s.quota()) {
            story.reputacaoDeGrupo(s.group(), 1, events);
            events.add(new SimEvent.ShiftDone(s.id(), produzido, s.quota(), 0));
            return pagaBruta;
        }
        int multa = Math.min(s.fine(), pagaBruta);
        story.reputacaoDeGrupo(s.group(), -2, events);
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "turno", s.id(),
                String.format(Locale.ROOT, "Cota não cumprida: %.1f de %d; multa de %d.", produzido, s.quota(), s.fine())));
        events.add(new SimEvent.QuotaMissed(s.id(), produzido, s.quota(), multa));
        return pagaBruta - multa;
    }

    /** Passo de dia: cada dia de turno já encerrado sem o trabalho feito é falta (multa vira dívida, grupo −3, crônica). */
    public void dia(List<SimEvent> events) {
        boolean algum = false;
        for (ShiftDef s : content.shifts().values()) if (s.valeParaOrigem(world.origin)) algum = true;
        if (!algum) return;
        int hoje = world.clock.day();
        int de = world.turnoConferido == 0 ? hoje - 1 : world.turnoConferido + 1;
        for (int d = Math.max(1, de); d < hoje; d++) {
            for (ShiftDef s : content.shifts().values()) {
                if (!s.valeParaOrigem(world.origin) || !s.diaDeTurno(d)) continue;
                if (world.jobDay.getOrDefault(s.job(), 0) == d) continue;
                faltar(s, d, events);
            }
        }
        world.turnoConferido = hoje - 1;
    }

    /** A falta de um dia de turno: multa vira dívida, grupo −3, crônica e evento. */
    private void faltar(ShiftDef s, int d, List<SimEvent> events) {
        world.dividas.merge(COMPANHIA, s.fine(), Integer::sum);
        world.turno.merge(s.id(), 1, Integer::sum);
        world.flags.put(FALTOU, true);
        story.reputacaoDeGrupo(COMPANHIA, -3, events);
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "turno", s.id(),
                "Faltou ao turno do dia " + d + "; multa de " + s.fine() + " na dívida da companhia."));
        events.add(new SimEvent.ShiftMissed(s.id(), d, s.fine()));
    }

    /**
     * Depuração (console {@code turno faltar}, F4-07): marca a falta de hoje nos turnos da origem que caem hoje e ainda
     * não foram feitos, como o passo de dia faria. Marca o dia como feito para o passo de dia não cobrar de novo.
     * Devolve quantos turnos faltaram.
     */
    public int faltarHoje(List<SimEvent> events) {
        int hoje = world.clock.day(), n = 0;
        for (ShiftDef s : content.shifts().values()) {
            if (!s.valeParaOrigem(world.origin) || !s.diaDeTurno(hoje) || world.jobDay.getOrDefault(s.job(), 0) == hoje) continue;
            faltar(s, hoje, events);
            world.jobDay.put(s.job(), hoje);
            n++;
        }
        return n;
    }
}
