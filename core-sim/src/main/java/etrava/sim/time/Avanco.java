package etrava.sim.time;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ChapterDef;
import etrava.sim.economy.Economy;
import etrava.sim.rules.Effect;
import etrava.sim.story.Arcs;
import etrava.sim.knowledge.Rumores;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.Scheduled;
import etrava.sim.world.World;
import java.util.List;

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
        }
        if (target % world.clock.ticksPerHour() == 0) {
            rumores.spreadRumors();
            arcs.evaluate(buffered); // prazos e transições, uma vez por hora (SPEC 3.2)
            interrupted |= combat.checkEncounters(buffered); // um ataque interrompe sono e espera (RF-323)
        }
        react(buffered, snap);
        if (target % world.clock.ticksPerDay() == 0) {
            apoio.chronicle("dia", "", "Dia " + world.clock.day());
            economy.daily(); // reposição dos comerciantes (SPEC 3.2: economia uma vez por dia)
            interrupted |= endChapterIfDue();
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

    /** No fim do último dia do capítulo, monta o epílogo e avisa a apresentação (RF-163, PRD 8.6). */
    private boolean endChapterIfDue() {
        ChapterDef cap = content.chapters().get(ChapterDef.CAP1);
        // no ritmo contemplativo os arcos levam o dobro; o capítulo espera por eles na mesma proporção (RF-145)
        if (cap == null || cap.endsAfterDay() == null || content.epilogue(cap.id()) == null) return false;
        long lastDay = Math.round(cap.endsAfterDay() * Math.max(1.0, world.pace));
        if ( world.flag(Simulation.CHAPTER_ENDED) || world.clock.day() <= lastDay) return false;
        world.flags.put(Simulation.CHAPTER_ENDED, true);
        world.epilogue.addAll(story.composeEpilogue());
        apoio.chronicle("capitulo", "1", "Fim do Capítulo I");
        buffered.add(new SimEvent.ChapterEnded(List.copyOf(world.epilogue)));
        return true;
    }

    public boolean skipTime(long ticks, boolean interruptible) {
        apoio.stopPlayer();
        for (ActorState npc : world.npcs.values()) if (!npc.path.isEmpty()) apoio.arriveAtTarget(npc);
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
