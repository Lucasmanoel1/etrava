package etrava.sim.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Definição de um NPC (content/npcs/*.yaml).
 *
 * @param layer    A personagem | B morador | C figurante (PRD 9.1)
 * @param sprite   ID do asset de folha de sprites
 * @param portrait ID do asset de retrato; se omitido, vale {@code retrato.<id>}
 * @param dialogue ID do diálogo ao falar com o NPC; null = não puxa conversa
 * @param opinion  opinião inicial sobre o jogador, de -100 a 100
 * @param knows    fatos que já conhece no início: "fato" ou "fato:versão"
 * @param schedule agenda: blocos de horário que cobrem o dia inteiro
 * @param status    situação inicial: present (padrão) | away | departed | dead
 * @param relations laços com outros NPCs: mudam com quem ele troca rumores (RF-086)
 * @param faction   comunidade a que pertence; a reputação nela é a média das opiniões dos membros (RF-280)
 * @param about     uma linha para a aba Pessoas do caderno: quem o personagem acha que essa pessoa é
 * @param schedules conjuntos de agenda com nome (opcional); {@code schedule} é o conjunto {@code padrao}
 * @param scheduleStart conjunto de agenda em vigor no início; ausente = {@code padrao}
 * @param companion pode entrar no grupo do jogador (R4-02); nulo = não é companheiro
 * @param quiet     fatos que conhece e nunca conta como novidade (D-231)
 * @param falas    o que responde quem não puxa conversa (sem {@code dialogue}, D-239): uma linha por vez, em balão
 * @param standInFor id de origem (opcional): na partida dessa origem este NPC não existe; nas outras é um NPC comum
 */
public record NpcDef(String id, String name, String layer, String sprite, String portrait, String dialogue,
        int opinion, List<String> knows, List<Block> schedule, String status, List<Relation> relations,
        String faction, String about, Map<String, List<Block>> schedules, String scheduleStart,
        Companion companion, String standInFor, List<String> quiet, List<Fala> falas, List<String> recusas) {

    /** Fato que esta pessoa conhece e não conta por conta própria. */
    public boolean cala(String fato) { return quiet != null && quiet.contains(fato); }

    /** Uma frase solta de quem não abre conversa; {@code when} opcional. */
    public record Fala(String text, JsonNode when) {
        public Condition condition() { return Rules.condition(when); }
    }

    /** O que diz, em balão, quando não quer conversa com o jogador (D-240). */
    public List<String> recusaList() { return recusas != null ? recusas : List.of(); }

    public List<Fala> falaList() { return falas != null ? falas : List.of(); }

    /** Este NPC não existe na partida cuja origem é {@code origem} (ele ocupa o lugar do protagonista, F1-02). */
    public boolean ausenteNaOrigem(String origem) { return standInFor != null && standInFor.equals(origem); }

    /**
     * Companheiro (R4-02).
     *
     * @param wage      paga: {@code perDay} moedas por dia; vai embora no dia {@code maxUnpaidDays + 1} sem paga (A2)
     * @param combat    id da ficha em content/allies.yaml
     * @param follows   quão perto segue o jogador, em metros
     * @param leaves    saídas: a primeira cuja condição passar leva ao nó de diálogo {@code node}
     * @param remarks   arquivo de falas ambientes dele em viagem
     * @param witnesses vê o que o jogador faz (conta como testemunha)
     */
    public record Companion(Wage wage, String combat, Follows follows, List<Leave> leaves, String remarks,
            boolean witnesses) {
        public record Wage(int perDay, int maxUnpaidDays) {}
        public record Follows(double distance) {}
        public record Leave(JsonNode when, String node) {}

        public List<Leave> leaveList() { return leaves != null ? leaves : List.of(); }
    }

    /** Nome do conjunto de agenda que a lista {@code schedule:} define. */
    public static final String DEFAULT_SCHEDULE = "padrao";

    public static final List<String> STATUSES = List.of("present", "away", "departed", "dead");
    public static final List<String> RELATION_KINDS = List.of("familia", "amizade", "rivalidade");

    /** @param kind familia | amizade | rivalidade */
    public record Relation(String npc, String kind) {}

    /**
     * Um bloco da agenda.
     *
     * @param from     início, "HH:MM"
     * @param to       fim, "HH:MM" (pode passar da meia-noite)
     * @param activity o que o NPC faz (chave {@code do} no arquivo)
     * @param at       onde: "area/ponto"
     * @param hidden   true quando o NPC está dentro de uma construção sem interior jogável
     * @param when     condição para o bloco valer (ex.: estágio de um arco). Blocos com condição
     *                 vêm antes na lista e sobrepõem a rotina normal (RF-083); null = sempre
     * @param days     dias da semana em que o bloco vale ({@code seg…dom}); null = todo dia (F6-01).
     *                 Bloco com {@code days} conta como condicional: a agenda precisa de rotina de todo dia
     */
    public record Block(String from, String to, @JsonProperty("do") String activity, String at, boolean hidden,
            JsonNode when, List<String> days) {

        public boolean conditional() { return temWhen() || days != null; }

        private boolean temWhen() { return when != null && !when.isNull(); }

        public Condition condition() {
            if (days == null) return Rules.condition(when);
            Condition semana = new Condition.Weekday(days);
            return temWhen() ? new Condition.All(List.of(semana, Rules.condition(when))) : semana;
        }

        public int fromMinute() { return minutes(from); }
        public int toMinute() { return minutes(to); }

        public boolean contains(int minuteOfDay) {
            int a = fromMinute(), b = toMinute();
            return a <= b ? minuteOfDay >= a && minuteOfDay < b : minuteOfDay >= a || minuteOfDay < b;
        }

        public String area() { return at.substring(0, at.indexOf('/')); }
        public String spot() { return at.substring(at.indexOf('/') + 1); }

        /** Formato válido: "HH:MM" e "area/ponto". */
        public boolean wellFormed() {
            try {
                return at != null && at.indexOf('/') > 0 && at.indexOf('/') < at.length() - 1
                        && fromMinute() >= 0 && toMinute() >= 0 && fromMinute() != toMinute();
            } catch (RuntimeException e) {
                return false;
            }
        }

        private static int minutes(String hhmm) {
            String[] p = hhmm.split(":");
            int h = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]);
            if (h < 0 || h > 24 || m < 0 || m > 59) throw new IllegalArgumentException(hhmm);
            return (h * 60 + m) % 1440;
        }
    }

    public List<Block> blocks() { return schedule != null ? schedule : List.of(); }

    /**
     * Blocos de um conjunto de agenda: {@code padrao} (ou null) é a lista {@code schedule:};
     * um conjunto que o NPC não tem cai no {@code padrao}.
     */
    public List<Block> blocks(String conjunto) {
        if (conjunto == null || DEFAULT_SCHEDULE.equals(conjunto) || schedules == null) return blocks();
        List<Block> lista = schedules.get(conjunto);
        if (lista == null) return schedules.containsKey(conjunto) ? List.of() : blocks();
        return lista;
    }

    /** Conjunto de agenda inicial: {@code scheduleStart}, ou {@code padrao}. */
    public String initialScheduleSet() { return scheduleStart != null ? scheduleStart : DEFAULT_SCHEDULE; }

    /** Todos os conjuntos de agenda, em ordem: {@code padrao} (a lista {@code schedule:}) e depois os de {@code schedules:}. */
    public Map<String, List<Block>> scheduleSets() {
        Map<String, List<Block>> sets = new LinkedHashMap<>();
        if (schedule != null) sets.put(DEFAULT_SCHEDULE, schedule);
        if (schedules != null) schedules.forEach((k, v) -> sets.put(k, v != null ? v : List.of()));
        return sets;
    }
    public List<String> knowsList() { return knows != null ? knows : List.of(); }
    public String portraitId() { return portrait != null ? portrait : "retrato." + id; }
    public String displayName() { return name != null ? name : id; }

    public String initialStatus() { return status != null ? status : "present"; }
    public List<Relation> relationList() { return relations != null ? relations : List.of(); }

    /** Laço com outro NPC, ou null. */
    public String relationWith(String npcId) {
        for (Relation r : relationList()) if (npcId.equals(r.npc())) return r.kind();
        return null;
    }

    /** Bloco da rotina normal (sem condição) num minuto do dia, ou null se a agenda tiver um buraco. */
    public Block blockAt(int minuteOfDay) {
        return blockAt(minuteOfDay, c -> false);
    }

    /** Bloco em vigor: o primeiro que contém o minuto e cuja condição, se houver, passa. */
    public Block blockAt(int minuteOfDay, Predicate<Condition> test) {
        for (Block b : blocks()) {
            if (b.contains(minuteOfDay) && (!b.conditional() || test.test(b.condition()))) return b;
        }
        return null;
    }
}
