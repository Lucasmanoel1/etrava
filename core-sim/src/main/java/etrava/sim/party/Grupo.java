package etrava.sim.party;

import etrava.sim.api.SimEvent;
import etrava.sim.content.AmbientDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.rules.Rules;
import etrava.sim.story.Story;
import etrava.sim.time.GameClock;
import etrava.sim.world.ActorState;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Quem anda com o jogador (R4-06): salário no corte de dia, saídas ({@code leaves}) conferidas a cada hora e ao fim
 * de cada conversa, comentários de viagem e as regras de testemunha e de alcance. Sem estado próprio: tudo mora em
 * {@code world.vars} (que o save já grava) e em {@code world.diasSemPagar}. Grupo vazio = nada acontece.
 *
 * <p>Vars de mundo usadas, por companheiro {@code <id>}: {@code <id>_dias_sem_pagar} (espelho de diasSemPagar, para
 * o conteúdo ler), {@code <id>_saida_pendente} (índice da saída + 1, esperando o jogador ficar livre),
 * {@code <id>_saindo} (1 enquanto a conversa de saída está aberta) e {@code <id>_ultimo_comentario} (tick do último
 * comentário).
 */
public final class Grupo {
    /** Quem está no grupo conversa de até 4 m, em vez do alcance normal. */
    public static final double ALCANCE_CONVERSA = 4.0;
    /** Intervalo mínimo entre dois comentários: 90 s de jogo. */
    public static final long INTERVALO_COMENTARIO = 90L * GameClock.TICKS_PER_SECOND;

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Set<String> arquivosDeComentario = new HashSet<>();

    public Grupo(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
        for (NpcDef def : content.npcs().values())
            if (def.companion() != null && def.companion().remarks() != null) arquivosDeComentario.add(def.companion().remarks());
    }

    // ---------------------------------------------------------------- regras estáticas

    /** O alcance da conversa com esse NPC: 4 m se ele está no grupo, o normal caso contrário. */
    public static double alcanceDaConversa(World world, String npcId) {
        return world.noGrupo(npcId) ? ALCANCE_CONVERSA : Story.TALK_RANGE;
    }

    /** A companheira que testemunha vê todo ato do jogador, sem filtro de distância ou área (A4). */
    public static boolean veSempre(ContentDb content, World world, String npcId) {
        if (!world.noGrupo(npcId)) return false;
        NpcDef def = content.npcs().get(npcId);
        return def != null && def.companion() != null && def.companion().witnesses();
    }

    /** Esta conversa ambiente é um comentário de viagem (quem a toca é o {@code Grupo}, não o sorteio geral). */
    public boolean ehComentario(String ambientId) {
        return !arquivosDeComentario.isEmpty() && arquivosDeComentario.contains(content.ambientFile(ambientId));
    }

    // ---------------------------------------------------------------- salário

    /** Corte de dia: paga cada companheira do bolso do jogador, ou conta mais um dia sem pagar. */
    public void dia() {
        for (String id : new ArrayList<>(world.party)) {
            NpcDef.Companion c = companheira(id);
            if (c == null || c.wage() == null) continue;
            if (world.dinheiro() >= c.wage().perDay()) {
                world.somar(-c.wage().perDay());
                world.diasSemPagar.remove(id);
            } else {
                world.diasSemPagar.merge(id, 1, Integer::sum);
            }
            espelharDias(id);
        }
    }

    private void espelharDias(String id) {
        world.vars.put(id + "_dias_sem_pagar", (double) world.diasSemPagar.getOrDefault(id, 0));
    }

    // ---------------------------------------------------------------- saídas

    /** A cada hora e ao fim de cada conversa: a primeira saída cuja condição passa fica pendente. */
    public void conferirSaidas() {
        for (String id : new ArrayList<>(world.party)) {
            NpcDef.Companion c = companheira(id);
            if (c == null) continue;
            espelharDias(id);
            String chave = id + "_saida_pendente";
            if (world.vars.containsKey(chave) || world.vars.containsKey(id + "_saindo")) continue;
            List<NpcDef.Companion.Leave> saidas = c.leaveList();
            for (int i = 0; i < saidas.size(); i++) {
                if (saidas.get(i).when() == null || !story.test(Rules.condition(saidas.get(i).when()), id)) continue;
                world.vars.put(chave, i + 1.0);
                break;
            }
        }
    }

    /**
     * No próximo momento livre (sem diálogo nem luta, e sem salto de tempo) abre a conversa de saída pendente.
     * Devolve true se abriu uma.
     */
    private boolean abrirSaida(List<SimEvent> events) {
        for (String id : new ArrayList<>(world.party)) {
            String chave = id + "_saida_pendente";
            int indice = (int) world.var(chave) - 1;
            if (indice < 0) continue;
            NpcDef.Companion c = companheira(id);
            world.vars.remove(chave);
            if (c == null || indice >= c.leaveList().size()) continue;
            if (story.abrirNo(id, c.leaveList().get(indice).node(), events)) {
                world.vars.put(id + "_saindo", 1.0);
                return true;
            }
            org.slf4j.LoggerFactory.getLogger(Grupo.class).warn("saída '{}' de {} sem conversa; sai direto",
                    c.leaveList().get(indice).node(), id);
            story.grupo(id, false, events);
        }
        return false;
    }

    /** Fim de uma conversa (gancho do {@code Story}): quem estava saindo sai; as demais saídas são reconferidas. */
    public void aoFecharConversa(String npcId, List<SimEvent> events) {
        if (world.party.isEmpty() && !world.vars.containsKey(npcId + "_saindo")) return;
        if (world.vars.remove(npcId + "_saindo") != null) story.grupo(npcId, false, events);
        conferirSaidas();
    }

    // ---------------------------------------------------------------- a cada 10 minutos

    /**
     * Abre a saída pendente e, se der, solta um comentário de viagem. Nenhum dos dois acontece durante um salto de
     * tempo ({@code snap}), diálogo ou luta. Devolve true se abriu uma conversa.
     */
    public boolean dezMinutos(List<SimEvent> events, boolean snap, boolean emLuta) {
        if (world.party.isEmpty() || snap || emLuta || world.dialogue != null) return false;
        if (abrirSaida(events)) return true;
        comentar();
        return false;
    }

    private void comentar() {
        if (world.ambientId != null) return;
        long agora = world.clock.tick();
        for (String id : world.party) {
            NpcDef.Companion c = companheira(id);
            ActorState a = world.npcs.get(id);
            if (c == null || c.remarks() == null || a == null || a.hidden || a.moving || !a.path.isEmpty()
                    || !world.areaId.equals(a.areaId)) continue;
            String chave = id + "_ultimo_comentario";
            if (world.vars.containsKey(chave) && agora - (long) world.var(chave) < INTERVALO_COMENTARIO) continue;
            AmbientDef melhor = null;
            long melhorTick = Long.MAX_VALUE;
            for (AmbientDef def : content.ambients().values()) {
                if (!def.participants().contains(id) || !c.remarks().equals(content.ambientFile(def.id()))) continue;
                if (!story.test(def.when(), id)) continue;
                long ultimo = world.ambientLast.getOrDefault(def.id(), -1L); // o menos recente primeiro; empate: ordem do arquivo
                if (ultimo < melhorTick) {
                    melhor = def;
                    melhorTick = ultimo;
                }
            }
            if (melhor == null) continue;
            world.ambientId = melhor.id();
            world.ambientLine = 0;
            world.ambientNextTick = agora;
            world.vars.put(chave, (double) agora);
            return;
        }
    }

    private NpcDef.Companion companheira(String id) {
        NpcDef def = content.npcs().get(id);
        return def == null ? null : def.companion();
    }
}
