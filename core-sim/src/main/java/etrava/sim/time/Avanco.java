package etrava.sim.time;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.caravan.Caravanas;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ChapterDef;
import etrava.sim.economy.Economy;
import etrava.sim.rules.Effect;
import etrava.sim.story.Arcs;
import etrava.sim.knowledge.Rumores;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.ArcState;
import etrava.sim.world.Scheduled;
import etrava.sim.world.World;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O avanço do relógio: fronteiras de 10 minutos e de hora, fim de capítulo e saltos de tempo. */
public final class Avanco {
    /** O que o avanço pede à simulação (agendas, jogador, efeitos, crônica). */
    public interface Apoio {
        void stopPlayer();

        /** Põe o NPC direto no destino da agenda, sem andar. */
        void arriveAtTarget(ActorState npc);

        void updateAgendas(boolean snap);

        /** Aplica um efeito agendado, vindo do mundo. */
        void applyEffect(Effect effect);

        void chronicle(String type, String ref, String text);
    }

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Rumores rumores;
    private final Arcs arcs;
    private final Economy economy;
    private final Combat combat;
    private final List<SimEvent> buffered;
    private final Apoio apoio;
    private final Caravanas caravanas;
    private final etrava.sim.party.Grupo grupo;

    public Avanco(ContentDb content, World world, Story story, Rumores rumores, Arcs arcs, Economy economy, Combat combat,
                  List<SimEvent> buffered, Apoio apoio) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.rumores = rumores;
        this.arcs = arcs;
        this.economy = economy;
        this.combat = combat;
        this.buffered = buffered;
        this.apoio = apoio;
        this.caravanas = new Caravanas(content, world, story, apoio::chronicle);
        this.grupo = new etrava.sim.party.Grupo(content, world, story);
    }

    /** Leva o relógio até {@code target}, disparando o que estiver marcado. Devolve true se algo interrompe. */
    public boolean advanceTo(long target, boolean snap) {
        world.clock.setTick(target);
        boolean interrupted = false;
        while (!world.scheduled.isEmpty() && world.scheduled.get(0).tick() <= target) {
            Scheduled s = world.scheduled.remove(0);
            for (Effect e : s.effects()) apoio.applyEffect(e);
            interrupted |= s.interrupts();
        }
        if (target % agendaInterval() == 0) {
            economy.tenMinutes();
            combat.tenMinutes();
            apoio.updateAgendas(snap);
            if (grupo.dezMinutos(buffered, snap, combat.inCombat())) apoio.stopPlayer(); // R4-06: saída pendente e comentários
        }
        if (target % world.clock.ticksPerDay() == 0) {
            // antes da avaliação da hora: assim a virada do dia não cria uma conferência de prazos a mais
            story.afflictions().dia(buffered); // S1-05: aflições recuperam um pouco
            arcs.dia(buffered); // S2: o que continua pesando enquanto o arco está neste estágio
        }
        if (target % world.clock.ticksPerHour() == 0) {
            grupo.conferirSaidas(); // R4-06: as saídas do grupo, uma vez por hora
            story.afflictions().hora(); // S2: gente adoecendo junto vira assunto
            rumores.spreadRumors();
            arcs.evaluate(buffered); // prazos e transições, uma vez por hora (SPEC 3.2)
            caravanas.hora(buffered); // R3-01: fases das caravanas, uma vez por hora; sorteio no fluxo caravana:<id>
            interrupted |= combat.checkEncounters(buffered); // um ataque interrompe sono e espera (RF-323)
        }
        react(buffered, snap);
        if (target % world.clock.ticksPerDay() == 0) {
            apoio.chronicle("dia", "", "Dia " + world.clock.day());
            grupo.dia(); // R4-06: salário de quem anda com o jogador
            new etrava.sim.economy.Desgaste(content, world).dia(buffered); // F4-04: a roupa do corpo gasta
            new etrava.sim.economy.Turno(content, world, story).dia(buffered); // F4-02: falta ao turno, sem o jogador
            new etrava.sim.economy.Aluguel(content, world, story).dia(buffered); // F4-03: vence, avisa, despeja
            economy.daily(); // reposição dos comerciantes (SPEC 3.2: economia uma vez por dia)
            caravanas.cartasDoDia(buffered); // R3-06: carta sem caravana em 10 dias chega por viajante
            new etrava.sim.knowledge.Correio(content, world, story).dia(buffered); // F1-06: notícia entre regiões (fluxo correio)
            interrupted |= endChapterIfDue();
            interrupted |= new etrava.sim.story.Balanco(content, world, story).dia(naComarcaDoCap1(), buffered); // R6-02
        }
        return interrupted;
    }

    /**
     * Depois de qualquer efeito: os arcos conferem na hora se algo que observam
     * mudou (SPEC 4.5), e as agendas se ajustam ao novo estágio ou à ausência de alguém.
     */
    public void react(List<SimEvent> events, boolean snap) {
        if (story.takeDirty()) {
            arcs.evaluate(events);
            story.takeDirty(); // os efeitos dos próprios arcos já foram considerados
        }
        if (story.takeAgendaDirty()) apoio.updateAgendas(snap);
    }

    /** Carta de fim do Cap. I para quem está fora da comarca (entregue pelo R3-06). */
    public static final String CARTA_CAP1 = "carta_cap1";
    /** Opinião de Avel a partir da qual é ele quem escreve a carta. */
    private static final int OPINIAO_AVEL_CARTA = 20;

    /**
     * No fim do último dia do Capítulo I ({@code endsAfterDay} de chapters.yaml × ritmo), o mundo
     * monta o epílogo e vira a página ({@code chapter = cap2}). O jogador na comarca vê a tela,
     * como antes (RF-163, PRD 8.6); fora dela, fica uma carta pendente (ARQUITETURA §4.2).
     */
    private boolean endChapterIfDue() {
        ChapterDef cap = content.chapters().get(ChapterDef.CAP1);
        // no ritmo contemplativo os arcos levam o dobro; o capítulo espera por eles na mesma proporção (RF-145)
        if (cap == null || cap.endsAfterDay() == null || content.epilogue(cap.id()) == null) return false;
        long lastDay = Math.round(cap.endsAfterDay() * Math.max(1.0, world.pace));
        if ( world.flag(Simulation.CHAPTER_ENDED) || world.clock.day() <= lastDay) return false;
        world.flags.put(Simulation.CHAPTER_ENDED, true);
        world.epilogue.addAll(story.composeEpilogue());
        world.chapter = proximoCapitulo(cap.id());
        apoio.chronicle("capitulo", "1", "Fim do Capítulo I");
        if (naComarcaDoCap1()) {
            buffered.add(new SimEvent.ChapterEnded(List.copyOf(world.epilogue)));
            return true;
        }
        // o texto da carta é o mundo do dia 30, congelado aqui; o R3-06 só entrega (D-152)
        // F8: cada capítulo de origem tem a sua carta (o aprendiz, carta_cap1; o operário, carta_cap1_fornal)
        String capDaOrigem = content.origin(world.origin).chapterOuPadrao();
        String idCarta = ChapterDef.CAP1.equals(capDaOrigem) ? CARTA_CAP1 : "carta_" + capDaOrigem;
        world.epilogues.put(idCarta, story.composeEpilogue(true));
        Map<String, String> carta = new LinkedHashMap<>();
        carta.put("letterId", idCarta);
        carta.put("capId", cap.id());
        carta.put("fromNpc", remetenteDaCarta());
        carta.put("dia", Integer.toString(world.clock.day())); // R3-06: conta os dias até o viajante
        world.pendingLetters.add(carta);
        return false;
    }

    /** O capítulo seguinte na ordem de chapters.yaml; o mesmo, se for o último. */
    private String proximoCapitulo(String capId) {
        boolean achou = false;
        for (String id : content.chapters().keySet()) {
            if (achou) return id;
            achou = id.equals(capId);
        }
        return capId;
    }

    /** A área do jogador é de um lugar da comarca do Cap. I; área sem lugar conta como dentro. */
    private boolean naComarcaDoCap1() {
        if (world.lugares == null) return true;
        String comarca = world.lugares.comarca(world.lugares.doJogador());
        return comarca == null || content.origin(world.origin).comarcaOuPadrao().equals(comarca);
    }

    /**
     * Quem escreve a carta: Avel, se gosta do jogador e ainda está por lá (A2 não fechou com
     * ele indo embora); senão a taberneira; ninguém (só rumor) se o jogador saiu brigado com ela.
     */
    private String remetenteDaCarta() {
        var proprios = content.origin(world.origin).letterFromList();
        if (!proprios.isEmpty()) {   // F8: a origem diz quem escreve (Fornal não tem Avel)
            for (String id : proprios) {
                ActorState npc = world.npcs.get(id);
                if (npc != null && "present".equals(npc.status) && world.opinion(id) >= 0) return id;
            }
            return null;
        }
        ArcState a2 = world.arcs.get("a2_avel");
        boolean avelFoiEmbora = a2 != null && ("partiu".equals(a2.stage()) || "averiguacao".equals(a2.stage()));
        if (world.opinion("avel") >= OPINIAO_AVEL_CARTA && !avelFoiEmbora) return "avel";
        if (world.opinion("taberneira") >= 0) return "taberneira";
        return null;
    }

    public boolean skipTime(long ticks, boolean interruptible) {
        apoio.stopPlayer();
        // quem está no grupo não volta à agenda: o arriveAtTarget dele o reaparece junto do jogador (R4-03)
        for (ActorState npc : world.npcs.values()) if (!npc.path.isEmpty() || world.noGrupo(npc.id)) apoio.arriveAtTarget(npc);
        long end = world.clock.tick() + ticks;
        while (world.clock.tick() < end) {
            long now = world.clock.tick();
            long next = Math.min(end, (now / agendaInterval() + 1) * agendaInterval());
            if (!world.scheduled.isEmpty()) next = Math.min(next, Math.max(now + 1, world.scheduled.get(0).tick()));
            if (advanceTo(next, true) && interruptible) return true;
        }
        return false;
    }

    /** As agendas são conferidas a cada 10 minutos de jogo. */
    private long agendaInterval() {
        return world.clock.ticksPerDay() / 144;
    }
}
