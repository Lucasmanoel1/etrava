package etrava.sim.economy;

import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.RentDef;
import etrava.sim.story.Story;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.World;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Aluguel e despejo (F4-03). Tudo corre no passo de dia, com ou sem o jogador por perto (FT-07).
 * {@code pagoAte} é o último dia em que o período pago ainda vale: no dia {@code pagoAte} o aluguel vence;
 * o dia seguinte é o atraso 1 (aviso); no atraso {@code grace} vem o despejo.
 */
public final class Aluguel {
    /** Estado de um aluguel: até que dia está pago e quantos avisos já saíram. */
    public static final class Estado {
        public int pagoAte;
        public int avisos;

        public Estado(int pagoAte, int avisos) {
            this.pagoAte = pagoAte;
            this.avisos = avisos;
        }
    }

    /** Distância máxima da cama para o {@code Sleep} contar como dormir nela. */
    public static final double ALCANCE_DA_CAMA = Economy.CONTAINER_RANGE;

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Aluguel(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    /** Põe o estado inicial (primeiro período pago) dos aluguéis da origem; chamado ao montar a simulação. */
    public static void iniciar(ContentDb content, World world) {
        for (RentDef r : content.rents().values()) {
            if (!r.origin().equals(world.origin)) continue;
            world.aluguelInicio.put(r.id(), r.periodOuPadrao());
            world.aluguel.putIfAbsent(r.id(), new Estado(r.periodOuPadrao(), 0));
        }
    }

    /** O contêiner pertence a um aluguel de outra origem (não existe nesta partida). */
    public static boolean deOutraOrigem(ContentDb content, World world, String containerId) {
        for (RentDef r : content.rents().values())
            if ((containerId.equals(r.chest()) || containerId.equals(r.street())) && !r.origin().equals(world.origin)) return true;
        return false;
    }

    /** Passo de dia: vence, avisa, despeja. */
    public void dia(List<SimEvent> events) {
        int dia = world.clock.day();
        for (RentDef r : content.rents().values()) {
            Estado e = world.aluguel.get(r.id());
            if (e == null) continue;
            int atraso = dia - e.pagoAte;
            if (atraso == 0) {
                events.add(new SimEvent.RentDue(r.id(), r.price()));
            } else if (atraso >= 1 && e.avisos == 0) {
                e.avisos = 1;
                events.add(new SimEvent.RentWarning(r.id(), atraso));
                cronica("aluguel", r, r.cronicas().get("aviso"));
                if (r.landlord() != null) story.remember(r.landlord(), "aluguel.atrasado", r.id());
            }
            if (atraso >= r.graceOuPadrao() && !world.flag(r.flagDespejo())) despejar(r, events);
        }
    }

    private void despejar(RentDef r, List<SimEvent> events) {
        Map<String, Integer> bau = world.containers.get(r.chest());
        Map<String, Integer> rua = world.containers.computeIfAbsent(r.street(), k -> new TreeMap<>());
        if (bau != null) {
            bau.forEach((item, qtd) -> { if (qtd > 0) rua.merge(item, qtd, Integer::sum); });
            bau.clear();
        }
        world.flags.put(r.flagDespejo(), true);
        if (r.group() != null) story.reputacaoDeGrupo(r.group(), -5, events);
        cronica("despejo", r, r.cronicas().get("despejo"));
        events.add(new SimEvent.Evicted(r.id()));
    }

    /** Paga um período. Devolve o motivo da recusa, ou null se pagou. */
    public String pagar(String id) {
        RentDef r = content.rents().get(id);
        Estado e = world.aluguel.get(id);
        if (r == null || e == null) return "aluguel.inexistente";
        int dia = world.clock.day(), periodo = r.periodOuPadrao();
        if (e.pagoAte >= dia + periodo) return "aluguel.adiantado";
        if (world.dinheiro(r.currency()) < r.price()) return "aluguel.sem_dinheiro";
        world.somar(r.currency(), -r.price());
        e.pagoAte = Math.max(e.pagoAte + periodo, dia + periodo - 1);
        e.avisos = 0;
        world.flags.remove(r.flagDespejo()); // pagar reabre o quarto; o baú não volta
        return null;
    }

    /** O motivo de o {@code Sleep} ser recusado aqui (jogador na cama de um quarto despejado), ou null. */
    public String recusaDeSono() {
        for (RentDef r : content.rents().values()) {
            if (!world.aluguel.containsKey(r.id()) || !world.flag(r.flagDespejo()) || !r.room().equals(world.areaId)) continue;
            var p = content.area(r.room()).spots().get(r.bed());
            if (p != null && Math.hypot(p.x() - world.player.x, p.y() - world.player.y) <= ALCANCE_DA_CAMA)
                return "aluguel.despejado";
        }
        return null;
    }

    private void cronica(String tipo, RentDef r, String texto) {
        if (texto != null) world.chronicle.add(new ChronicleEntry(world.clock.tick(), tipo, r.id(), texto));
    }
}
