package etrava.sim.save;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.world.ActorState;
import etrava.sim.world.ArcState;
import etrava.sim.world.CaravanState;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.EnemyState;
import etrava.sim.world.Journey;
import etrava.sim.world.MemoryEntry;
import etrava.sim.world.MerchantState;
import etrava.sim.world.Scheduled;
import etrava.sim.world.World;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Save do jogo (SPEC 5): um arquivo {@code .etrava}, que é um ZIP com
 * {@code meta.json} (resumo para a tela de carregar) e {@code state.json}
 * (o {@link World} inteiro). O esquema é versionado; saves antigos passam por
 * migrações em cadeia ou são recusados com mensagem clara (RF-363).
 */
public final class SaveGame {
    /** Aumenta a cada mudança incompatível no formato de state.json. */
    public static final int SCHEMA_VERSION = 11;
    public static final String EXTENSION = ".etrava";

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final ObjectMapper CANONICAL = new ObjectMapper()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

    /** Erro esperado ao salvar ou carregar; a mensagem pode ir direto para o jogador. */
    public static final class SaveException extends Exception {
        public SaveException(String message) { super(message); }
        public SaveException(String message, Throwable cause) { super(message, cause); }
    }

    /** Leva a árvore JSON da versão {@code from} para {@code from + 1}. */
    public interface Migration {
        int from();
        void apply(ObjectNode state);
    }

    /** Resumo de um save, para listar sem carregar tudo. */
    /** {@code playedSeconds}: tempo real de jogo, contado pela apresentação (0 em saves antigos). */
    public record Meta(int schemaVersion, int day, String time, String areaId, long tick, String savedAt,
            long playedSeconds) {}

    public record Loaded(Meta meta, World world) {}

    /**
     * Migrações em produção. 4 → 5 (M6): o bloco "combat" é novo; sem ele, o personagem
     * começa com vida e fôlego cheios e ninguém por perto — basta marcar o save.
     * 5 → 6 (M7, D-070): a cena de referência virou Pedra-Mansa ({@code vila}) e a área de teste
     * virou a estrada ({@code estrada}). Os nomes mudam em todo o estado; quem cair num lugar que
     * agora é parede é reposto no ponto de chegada ao carregar ({@code Simulation.fromWorld}).
     */
    private static final List<Migration> MIGRATIONS = List.of(new Migration() {
        @Override public int from() { return 4; }
        @Override public void apply(ObjectNode state) {
            state.putObject("combat").put("health", -1).put("stamina", -1);
        }
    }, new Migration() {
        @Override public int from() { return 5; }
        @Override public void apply(ObjectNode state) {
            renameAreas(state);
        }
    }, new Migration() {
        /** 6 → 7 (P2-02): o gerador único {@code rngState} vira o fluxo {@code legado} de {@code rngStreams}. */
        @Override public int from() { return 6; }
        @Override public void apply(ObjectNode state) {
            ObjectNode meta = (ObjectNode) state.path("meta");
            long antigo = meta.path("rngState").asLong();
            meta.remove("rngState");
            meta.putObject("rngStreams").put(etrava.sim.rng.Fluxos.LEGADO, antigo);
        }
    }, new Migration() {
        /**
         * 7 → 8 (R1-01): o epílogo único vira {@code epilogues.cap1}; a flag de fim do Cap. I dá
         * {@code chapter: cap2} (a flag fica, porque o conteúdo a usa em condições). R1-03: {@code visitou.lugar.<NomeTexto>}
         * vira {@code visitou.local.<locId>}. Os demais campos
         * novos do 8 ficam ausentes e são lidos com o padrão.
         */
        @Override public int from() { return 7; }
        @Override public void apply(ObjectNode state) {
            JsonNode antigo = state.remove("epilogue");
            ObjectNode epilogues = state.putObject("epilogues");
            if (antigo instanceof ArrayNode linhas && !linhas.isEmpty())
                epilogues.set(World.CAPITULO_INICIAL, linhas);
            if (state.path("flags").path(etrava.sim.api.Simulation.CHAPTER_ENDED).asBoolean())
                state.put("chapter", "cap2");
            // R1-03: a flag de primeira visita passa do texto do lugar ao id (visitou.local.<locId>)
            Map<String, String> lugarDoTexto = Map.of(
                    "Pedra-Mansa", "pedra_mansa",
                    "Posto da Encruzilhada", "posto_encruzilhada",
                    "O buraco no campo", "pedra_mansa");
            if (state.path("flags") instanceof ObjectNode flags) {
                List<String> nomes = new ArrayList<>();
                flags.fieldNames().forEachRemaining(nomes::add);
                for (String nome : nomes) {
                    if (!nome.startsWith("visitou.lugar.")) continue;
                    String loc = lugarDoTexto.get(nome.substring("visitou.lugar.".length()));
                    if (loc == null) continue;
                    boolean visitou = flags.path(nome).asBoolean();
                    flags.remove(nome);
                    if (visitou) flags.put("visitou.local." + loc, true);
                }
            }
        }
    }, new Migration() {
        /** 8 → 9 (F1-01): o save passa a gravar a origem da partida; os antigos são do aprendiz de Pedra-Mansa. */
        @Override public int from() { return 8; }
        @Override public void apply(ObjectNode state) {
            state.put("origin", World.ORIGEM_PADRAO);
        }
    }, new Migration() {
        /** 9 → 10 (S1-02): entram aflições e práticas conhecidas; o padrão é vazio, então nada a escrever. */
        @Override public int from() { return 9; }
        @Override public void apply(ObjectNode state) {}
    }, new Migration() {
        /**
         * 10 → 11 (D-258): o Fundo e o Meio de Fornal mudaram de lugar (D-255). Quem estava neles perde a posição e o
         * caminho, e {@code Simulation.fromWorld} o repõe onde a agenda manda; o jogador só perde o caminho.
         */
        @Override public int from() { return 10; }
        @Override public void apply(ObjectNode state) {
            for (Map.Entry<String, JsonNode> e : state.path("npcs").properties()) {
                if (!(e.getValue() instanceof ObjectNode n) || !replanejada(n.path("area").asText())) continue;
                n.putArray("path");
                boolean noGrupo = false;
                for (JsonNode p : state.path("party")) noGrupo |= p.asText().equals(e.getKey());
                if (!noGrupo && "present".equals(n.path("status").asText("present"))) n.putNull("area");
            }
            if (replanejada(state.path("meta").path("area").asText()) && state.path("player") instanceof ObjectNode j) {
                j.putArray("path");
                j.put("hasDestination", false);
            }
        }
    });

    private static boolean replanejada(String area) {
        return area.equals("fornal_fundo") || area.equals("fornal_meio");
    }

    /** Troca, em qualquer texto do estado, os ids e os "area/ponto" das áreas que mudaram de nome no M7. */
    private static void renameAreas(JsonNode node) {
        if (node instanceof ObjectNode obj) {
            for (Map.Entry<String, JsonNode> e : List.copyOf(obj.properties())) {
                if (e.getValue().isTextual()) obj.put(e.getKey(), renamed(e.getValue().asText()));
                else renameAreas(e.getValue());
            }
        } else if (node instanceof com.fasterxml.jackson.databind.node.ArrayNode arr) {
            for (int i = 0; i < arr.size(); i++) {
                if (arr.get(i).isTextual()) arr.set(i, arr.textNode(renamed(arr.get(i).asText())));
                else renameAreas(arr.get(i));
            }
        }
    }

    private static String renamed(String s) {
        if (s.equals("vila_ref") || s.startsWith("vila_ref/")) return "vila" + s.substring(8);
        if (s.equals("area_teste") || s.startsWith("area_teste/")) return "estrada" + s.substring(10);
        return s;
    }

    private SaveGame() {}

    // ---------------------------------------------------------------- gravar

    public static void write(Path file, World world, String savedAt) throws SaveException {
        write(file, world, savedAt, 0);
    }

    public static void write(Path file, World world, String savedAt, long playedSeconds) throws SaveException {
        ObjectNode meta = JSON.createObjectNode();
        meta.put("schemaVersion", SCHEMA_VERSION);
        meta.put("day", world.clock.day());
        meta.put("time", String.format("%02d:%02d", world.clock.hour(), world.clock.minute()));
        meta.put("areaId", world.areaId);
        meta.put("tick", world.clock.tick());
        meta.put("savedAt", savedAt == null ? "" : savedAt);
        meta.put("playedSeconds", Math.max(0, playedSeconds));

        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(tmp); ZipOutputStream zip = new ZipOutputStream(out)) {
                zip.putNextEntry(new ZipEntry("meta.json"));
                zip.write(JSON.writeValueAsBytes(meta));
                zip.closeEntry();
                zip.putNextEntry(new ZipEntry("state.json"));
                zip.write(JSON.writeValueAsBytes(toJson(world)));
                zip.closeEntry();
            }
            // escrita atômica: o arquivo antigo só some quando o novo está completo (RF-365)
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // nada a fazer
            }
            throw new SaveException("Não foi possível salvar o jogo: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------- ler

    public static Loaded read(Path file) throws SaveException {
        return read(file, MIGRATIONS);
    }

    /** Lê só o resumo; devolve null se o arquivo não for um save legível. */
    public static Meta readMeta(Path file) {
        try {
            JsonNode meta = entry(file, "meta.json");
            return meta == null ? null : meta(meta);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static Loaded read(Path file, List<Migration> migrations) throws SaveException {
        if (!Files.exists(file)) throw new SaveException("Save não encontrado: " + file.getFileName());
        JsonNode metaNode, stateNode;
        try {
            metaNode = entry(file, "meta.json");
            stateNode = entry(file, "state.json");
        } catch (IOException | RuntimeException e) {
            throw new SaveException("O arquivo de save está corrompido ou não pôde ser lido.", e);
        }
        if (metaNode == null || !(stateNode instanceof ObjectNode state))
            throw new SaveException("O arquivo de save está corrompido (faltam partes).");

        int version = state.path("schemaVersion").asInt(-1);
        if (version > SCHEMA_VERSION)
            throw new SaveException("Este save foi criado por uma versão mais nova do jogo (formato "
                    + version + "; este jogo lê até o " + SCHEMA_VERSION + ").");
        while (version < SCHEMA_VERSION) {
            int from = version;
            Migration m = migrations.stream().filter(x -> x.from() == from).findFirst().orElse(null);
            if (m == null)
                throw new SaveException("Este save é de uma versão antiga do jogo (formato " + version
                        + ") e não pode mais ser carregado.");
            m.apply(state);
            version++;
            state.put("schemaVersion", version);
        }
        try {
            return new Loaded(meta(metaNode), fromJson(state));
        } catch (RuntimeException e) {
            throw new SaveException("O arquivo de save está corrompido (conteúdo inválido).", e);
        }
    }

    private static Meta meta(JsonNode n) {
        return new Meta(n.path("schemaVersion").asInt(), n.path("day").asInt(), n.path("time").asText(),
                n.path("areaId").asText(), n.path("tick").asLong(), n.path("savedAt").asText(),
                n.path("playedSeconds").asLong(0));
    }

    private static JsonNode entry(Path file, String name) throws IOException {
        try (InputStream in = Files.newInputStream(file); ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.getName().equals(name)) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    zip.transferTo(bytes);
                    return JSON.readTree(bytes.toByteArray());
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- hash

    /** SHA-256 do estado em forma canônica: dois mundos iguais têm o mesmo hash (AT-03, AT-05). */
    public static String hash(World world) {
        try {
            Object tree = CANONICAL.treeToValue(toJson(world), Object.class);
            byte[] bytes = CANONICAL.writeValueAsBytes(tree);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("falha ao calcular o hash do estado", e);
        }
    }

    // ---------------------------------------------------------------- World ⇄ JSON

    public static ObjectNode toJson(World w) {
        ObjectNode root = JSON.createObjectNode();
        root.put("schemaVersion", SCHEMA_VERSION);
        ObjectNode meta = root.putObject("meta");
        meta.put("seed", w.seed).put("tick", w.clock.tick())
                .put("ticksPerDay", w.clock.ticksPerDay()).put("area", w.areaId).put("nextSeq", w.nextSeq)
                .put("pace", w.pace)
                .put("playerName", w.playerName);
        ObjectNode rngStreams = meta.putObject("rngStreams");
        w.fluxos.estados().forEach(rngStreams::put);

        ObjectNode flags = root.putObject("flags");
        w.flags.forEach(flags::put);
        ObjectNode vars = root.putObject("vars");
        w.vars.forEach(vars::put);

        ObjectNode player = actor(w.player);
        player.put("hasDestination", w.hasDestination).put("destX", w.destinationX).put("destY", w.destinationY)
                .put("dirX", w.dirX).put("dirY", w.dirY);
        root.set("player", player);

        ObjectNode npcs = root.putObject("npcs");
        for (Map.Entry<String, ActorState> e : w.npcs.entrySet()) {
            ObjectNode n = actor(e.getValue());
            n.put("sprite", e.getValue().sprite).put("target", e.getValue().target)
                    .put("activity", e.getValue().activity).put("hidden", e.getValue().hidden)
                    .put("leaving", e.getValue().leaving).put("status", e.getValue().status);
            int semPagar = w.diasSemPagar.getOrDefault(e.getKey(), 0);
            if (semPagar > 0) n.put("diasSemPagar", semPagar); // R4-02: ausente = 0
            npcs.set(e.getKey(), n);
        }

        ArrayNode scheduled = root.putArray("scheduled");
        for (Scheduled s : w.scheduled) {
            ObjectNode n = scheduled.addObject();
            n.put("tick", s.tick()).put("seq", s.seq()).put("interrupts", s.interrupts());
            ArrayNode effects = n.putArray("effects");
            for (Effect effect : s.effects()) effects.add(Rules.toJson(effect));
        }

        ObjectNode story = root.putObject("story");
        ArrayNode known = story.putArray("playerKnowledge");
        for (KnowledgeEntry k : w.playerKnowledge) known.add(knowledge(k));
        ArrayNode marked = story.putArray("marked");
        w.marked.forEach(marked::add);
        ObjectNode npcKnown = story.putObject("npcKnowledge");
        for (Map.Entry<String, Map<String, KnowledgeEntry>> e : w.npcKnowledge.entrySet()) {
            ArrayNode list = npcKnown.putArray(e.getKey());
            for (KnowledgeEntry k : e.getValue().values()) list.add(knowledge(k));
        }
        ObjectNode opinions = story.putObject("opinions");
        w.opinions.forEach(opinions::put);
        ObjectNode ambientLast = story.putObject("ambientLast");
        w.ambientLast.forEach(ambientLast::put);
        story.put("ambientId", w.ambientId).put("ambientLine", w.ambientLine)
                .put("ambientNextTick", w.ambientNextTick).put("pendingTalk", w.pendingTalk);

        ObjectNode arcs = root.putObject("arcs");
        for (Map.Entry<String, ArcState> e : w.arcs.entrySet()) {
            arcs.putObject(e.getKey()).put("stage", e.getValue().stage()).put("entered", e.getValue().enteredTick())
                    .put("deadline", e.getValue().deadline());
        }
        ObjectNode props = root.putObject("props");
        w.props.forEach(props::put);
        ObjectNode memories = root.putObject("memories");
        for (Map.Entry<String, List<MemoryEntry>> e : w.memories.entrySet()) {
            ArrayNode list = memories.putArray(e.getKey());
            for (MemoryEntry m : e.getValue()) {
                list.addObject().put("type", m.type()).put("subject", m.subject()).put("day", m.day())
                        .put("place", m.place());
            }
        }
        ObjectNode epilogues = root.putObject("epilogues");
        for (Map.Entry<String, List<String>> e : w.epilogues.entrySet()) {
            ArrayNode lines = epilogues.putArray(e.getKey());
            e.getValue().forEach(lines::add);
        }
        root.put("chapter", w.chapter).put("playerChapter", w.playerChapter).put("origin", w.origin);
        ArrayNode letters = root.putArray("pendingLetters");
        for (Map<String, String> l : w.pendingLetters) { // todas as chaves da carta (R3-06: "dia")
            ObjectNode o = letters.addObject();
            l.forEach(o::put);
        }
        if (!w.correio.isEmpty()) { // F1-06: só quando há cartas, para o save sem correio ficar idêntico
            ArrayNode correio = root.putArray("correio");
            for (Map<String, String> c : w.correio) {
                ObjectNode o = correio.addObject();
                c.forEach(o::put);
            }
        }
        if (w.journey == null) {
            root.putNull("journey");
        } else {
            root.putObject("journey").put("route", w.journey.route()).put("leg", w.journey.leg())
                    .put("hoursDone", w.journey.hoursDone()).put("mode", w.journey.mode());
        }
        ObjectNode grupos = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode(); // F4-01
        w.grupos.forEach((id, v) -> { if (!v.equals(w.gruposInicio.get(id))) grupos.put(id, v); });
        if (!grupos.isEmpty()) root.set("grupos", grupos); // só o que saiu do start: sem grupo mexido, o save fica como era
        if (w.turnoConferido > 0 || !w.turno.isEmpty() || !w.dividas.isEmpty()) { // F4-02: só se o turno agiu
            ObjectNode t = root.putObject("turno");
            t.put("conferido", w.turnoConferido);
            ObjectNode faltas = t.putObject("faltas");
            w.turno.forEach(faltas::put);
            ObjectNode dv = t.putObject("dividas");
            w.dividas.forEach(dv::put);
        }
        ObjectNode alugueis = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode(); // F4-03
        w.aluguel.forEach((id, e) -> {
            if (e.pagoAte != w.aluguelInicio.getOrDefault(id, e.pagoAte) || e.avisos != 0)
                alugueis.putObject(id).put("pagoAte", e.pagoAte).put("avisos", e.avisos);
        });
        if (!alugueis.isEmpty()) root.set("aluguel", alugueis); // só o que saiu do padrão: sem mexida, o save fica como era
        if (!w.party.isEmpty()) { // R4-02: sem grupo, o save fica como era
            ArrayNode party = root.putArray("party");
            w.party.forEach(party::add);
            ObjectNode allies = root.putObject("allies");
            for (Map.Entry<String, World.AllyState> e : w.allies.entrySet())
                allies.putObject(e.getKey()).put("vida", e.getValue().vida).put("estado", e.getValue().estado);
        }
        ObjectNode scheduleSets = root.putObject("npcScheduleSet");
        w.npcScheduleSet.forEach(scheduleSets::put);
        if (!w.caravans.isEmpty()) { // R3-01: sem caravana, o save fica como era
            ObjectNode caravans = root.putObject("caravans");
            for (Map.Entry<String, CaravanState> e : w.caravans.entrySet()) {
                CaravanState c = e.getValue();
                ObjectNode n = caravans.putObject(e.getKey());
                n.put("fase", c.fase).put("lugar", c.lugar).put("trecho", c.trecho)
                        .put("horasRestantes", c.horasRestantes).put("saiNoTick", c.saiNoTick);
                ObjectNode carga = n.putObject("carga");
                c.carga.forEach(carga::put);
                n.put("viagens", c.viagens).put("roubadas", c.roubadas);
            }
        }

        ObjectNode life = root.putObject("life");
        life.put("hunger", w.hunger).put("pendingContainer", w.pendingContainer);
        ObjectNode moedas = life.putObject("moedas");
        w.moedas.forEach(moedas::put);
        ObjectNode inventory = life.putObject("inventory");
        w.inventory.forEach(inventory::put);
        ObjectNode equipment = life.putObject("equipment");
        w.equipment.forEach(equipment::put);
        ObjectNode skills = life.putObject("skills");
        w.skills.forEach(skills::put);
        ObjectNode jobDay = life.putObject("jobDay");
        w.jobDay.forEach(jobDay::put);
        if (!w.desgaste.isEmpty()) { // só quando há desgaste: save e hash de quem não gastou nada ficam como eram
            ObjectNode desgaste = life.putObject("desgaste");
            w.desgaste.forEach(desgaste::put);
        }
        if (!w.afflictions.isEmpty()) { // S1-02: só quando há aflição, para quem não tem ficar como era
            ObjectNode af = life.putObject("afflictions");
            w.afflictions.forEach((dono, mapa) -> {
                ObjectNode o = af.putObject(dono);
                mapa.forEach(o::put);
            });
        }
        if (!w.afflictionPrevSet.isEmpty()) {
            ObjectNode ps = life.putObject("afflictionPrevSet");
            w.afflictionPrevSet.forEach(ps::put);
        }
        if (!w.practices.isEmpty()) {
            ArrayNode pr = life.putArray("practices");
            w.practices.forEach(pr::add);
        }

        if (!w.falasDitas.isEmpty()) { // aberturas: só depois da primeira conversa
            ObjectNode falas = life.putObject("falasDitas");
            w.falasDitas.forEach((npc, ditas) -> ditas.forEach(falas.putArray(npc)::add));
        }

        ObjectNode combat = root.putObject("combat");
        combat.put("health", w.health).put("stamina", w.stamina).put("nextEnemySeq", w.nextEnemySeq)
                .put("attackTarget", w.attackTarget).put("attackRepeat", w.attackRepeat)
                .put("attackReadyTick", w.attackReadyTick).put("exertTick", w.exertTick)
                .put("dodgeTicks", w.dodgeTicks).put("dodgeX", w.dodgeX).put("dodgeY", w.dodgeY).put("dead", w.dead);
        if (w.armaSacada) combat.put("armaSacada", true); // D-250: a briga; ausente = nenhuma em curso
        if (w.puxouArma) combat.put("puxouArma", true);
        if (w.improvisoNaMao != null) combat.put("improvisoNaMao", w.improvisoNaMao).put("improvisoGolpes", w.improvisoGolpes);
        if (!w.improvisos.isEmpty()) {
            ArrayNode improvisos = combat.putArray("improvisos");
            for (World.Improviso o : w.improvisos)
                improvisos.addObject().put("id", o.id()).put("item", o.item()).put("x", o.x()).put("y", o.y());
        }
        ObjectNode cooldowns = combat.putObject("cooldowns");
        w.cooldowns.forEach(cooldowns::put);
        ObjectNode encounterLast = combat.putObject("encounterLast");
        w.encounterLast.forEach(encounterLast::put);
        ArrayNode enemies = combat.putArray("enemies");
        for (EnemyState e : w.enemies) {
            ObjectNode n = enemies.addObject();
            n.put("id", e.id).put("type", e.type).put("sprite", e.sprite).put("encounter", e.encounter)
                    .put("x", e.x).put("y", e.y).put("facing", e.facing).put("moving", e.moving)
                    .put("health", e.health).put("state", e.state).put("homeX", e.homeX).put("homeY", e.homeY)
                    .put("nextAttackTick", e.nextAttackTick).put("hitTick", e.hitTick)
                    .put("staggerUntil", e.staggerUntil).put("pathTick", e.pathTick).put("fleeSince", e.fleeSince);
            if (e.alvo != null) n.put("alvo", e.alvo); // R4-02: ausente = o jogador
            if (e.revistado) n.put("revistado", true); // D-250: ausente = não
            if (e.abalo > 0) n.put("abalo", e.abalo); // D-252
            ArrayNode path = n.putArray("path");
            for (Point p : e.path) path.addArray().add(p.x()).add(p.y());
        }

        ObjectNode economy = root.putObject("economy");
        ObjectNode priceMods = economy.putObject("priceMods");
        w.priceMods.forEach(priceMods::put);
        if (!w.priceModsLugar.isEmpty()) { // R3-01: lugar → marca → fator
            ObjectNode porLugar = economy.putObject("priceModsLugar");
            for (Map.Entry<String, Map<String, Double>> e : w.priceModsLugar.entrySet()) {
                e.getValue().forEach(porLugar.putObject(e.getKey())::put);
            }
        }
        ObjectNode merchants = economy.putObject("merchants");
        for (Map.Entry<String, MerchantState> e : w.merchants.entrySet()) {
            ObjectNode m = merchants.putObject(e.getKey());
            m.put("cash", e.getValue().cash).put("lastRestockDay", e.getValue().lastRestockDay);
            ObjectNode stock = m.putObject("stock");
            e.getValue().stock.forEach(stock::put);
        }
        ObjectNode containers = economy.putObject("containers");
        for (Map.Entry<String, Map<String, Integer>> e : w.containers.entrySet()) {
            ObjectNode c = containers.putObject(e.getKey());
            e.getValue().forEach(c::put);
        }
        ObjectNode containerRestock = economy.putObject("containerRestock");
        w.containerRestock.forEach(containerRestock::put);

        ArrayNode chronicle = root.putArray("chronicle");
        for (ChronicleEntry c : w.chronicle) {
            chronicle.addObject().put("tick", c.tick()).put("type", c.type()).put("ref", c.ref()).put("text", c.text());
        }
        return root;
    }

    private static ObjectNode actor(ActorState a) {
        ObjectNode n = JSON.createObjectNode();
        n.put("area", a.areaId).put("x", a.x).put("y", a.y).put("facing", a.facing).put("moving", a.moving);
        ArrayNode path = n.putArray("path");
        for (Point p : a.path) path.addArray().add(p.x()).add(p.y());
        return n;
    }

    private static ObjectNode knowledge(KnowledgeEntry k) {
        return JSON.createObjectNode().put("fact", k.fact()).put("version", k.version())
                .put("certainty", k.certainty()).put("source", k.source()).put("day", k.day()).put("place", k.place());
    }

    private static KnowledgeEntry knowledge(JsonNode n) {
        return new KnowledgeEntry(n.path("fact").asText(), n.path("version").asText(), n.path("certainty").asText(),
                n.path("source").asText(), n.path("day").asInt(), text(n, "place"));
    }

    public static World fromJson(ObjectNode root) {
        JsonNode meta = root.path("meta");
        World w = new World(meta.path("seed").asLong(), meta.path("ticksPerDay").asLong());
        meta.path("rngStreams").properties().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> w.fluxos.restaurar(e.getKey(), e.getValue().asLong()));
        w.clock.setTick(meta.path("tick").asLong());
        w.areaId = meta.path("area").asText();
        w.nextSeq = meta.path("nextSeq").asLong();
        w.pace = meta.path("pace").asDouble(1.0);
        w.playerName = meta.path("playerName").asText("");

        root.path("flags").properties().forEach(e -> w.flags.put(e.getKey(), e.getValue().asBoolean()));
        root.path("vars").properties().forEach(e -> w.vars.put(e.getKey(), e.getValue().asDouble()));

        JsonNode player = root.path("player");
        readActor(player, w.player);
        w.hasDestination = player.path("hasDestination").asBoolean();
        w.destinationX = player.path("destX").asDouble();
        w.destinationY = player.path("destY").asDouble();
        w.dirX = player.path("dirX").asDouble();
        w.dirY = player.path("dirY").asDouble();

        root.path("npcs").properties().forEach(e -> {
            JsonNode n = e.getValue();
            ActorState npc = new ActorState(e.getKey(), text(n, "sprite"));
            readActor(n, npc);
            npc.target = text(n, "target");
            npc.activity = n.path("activity").asText("");
            npc.hidden = n.path("hidden").asBoolean();
            npc.leaving = n.path("leaving").asBoolean();
            npc.status = n.path("status").asText("present");
            int semPagar = n.path("diasSemPagar").asInt(0);
            if (semPagar > 0) w.diasSemPagar.put(e.getKey(), semPagar);
            w.npcs.put(e.getKey(), npc);
        });

        for (JsonNode n : root.path("scheduled")) {
            List<Effect> effects = new ArrayList<>();
            for (JsonNode e : n.path("effects")) effects.add(Rules.effect(e));
            w.scheduled.add(new Scheduled(n.path("tick").asLong(), n.path("seq").asLong(),
                    n.path("interrupts").asBoolean(), effects));
        }
        JsonNode story = root.path("story");
        for (JsonNode n : story.path("playerKnowledge")) w.playerKnowledge.add(knowledge(n));
        for (JsonNode n : story.path("marked")) w.marked.add(n.asText());
        story.path("npcKnowledge").properties().forEach(e -> {
            Map<String, KnowledgeEntry> map = new java.util.LinkedHashMap<>();
            for (JsonNode n : e.getValue()) {
                KnowledgeEntry k = knowledge(n);
                map.put(k.fact(), k);
            }
            w.npcKnowledge.put(e.getKey(), map);
        });
        story.path("opinions").properties().forEach(e -> w.opinions.put(e.getKey(), e.getValue().asInt()));
        story.path("ambientLast").properties().forEach(e -> w.ambientLast.put(e.getKey(), e.getValue().asLong()));
        w.ambientId = text(story, "ambientId");
        w.ambientLine = story.path("ambientLine").asInt();
        w.ambientNextTick = story.path("ambientNextTick").asLong();
        w.pendingTalk = text(story, "pendingTalk");

        root.path("arcs").properties().forEach(e -> w.arcs.put(e.getKey(), new ArcState(
                e.getValue().path("stage").asText(), e.getValue().path("entered").asLong(),
                e.getValue().path("deadline").asLong(-1))));
        root.path("props").properties().forEach(e -> w.props.put(e.getKey(), e.getValue().asText()));
        root.path("memories").properties().forEach(e -> {
            List<MemoryEntry> list = new ArrayList<>();
            for (JsonNode n : e.getValue()) {
                list.add(new MemoryEntry(n.path("type").asText(), n.path("subject").asText(), n.path("day").asInt(),
                        text(n, "place")));
            }
            w.memories.put(e.getKey(), list);
        });
        // save 8: tudo opcional na leitura (ausente = padrão)
        root.path("epilogues").properties().forEach(e -> {
            List<String> lines = new ArrayList<>();
            for (JsonNode n : e.getValue()) lines.add(n.asText());
            w.epilogues.put(e.getKey(), lines);
        });
        w.chapter = root.path("chapter").asText(World.CAPITULO_INICIAL);
        w.playerChapter = root.path("playerChapter").asText(World.CAPITULO_INICIAL);
        w.origin = root.path("origin").asText(World.ORIGEM_PADRAO); // save 9
        for (JsonNode n : root.path("pendingLetters")) {
            Map<String, String> l = new java.util.LinkedHashMap<>();
            n.properties().forEach(e -> l.put(e.getKey(), e.getValue().isNull() ? null : e.getValue().asText()));
            w.pendingLetters.add(l);
        }
        for (JsonNode n : root.path("correio")) { // F1-06: ausente = vazio
            Map<String, String> c = new java.util.LinkedHashMap<>();
            n.properties().forEach(e -> c.put(e.getKey(), e.getValue().asText()));
            w.correio.add(c);
        }
        JsonNode journey = root.path("journey");
        if (journey.isObject()) {
            w.journey = new Journey(text(journey, "route"), journey.path("leg").asInt(),
                    journey.path("hoursDone").asDouble(), text(journey, "mode"));
        }
        root.path("grupos").properties().forEach(e -> w.grupos.put(e.getKey(), e.getValue().asInt())); // F4-01: ausente = o start
        JsonNode turno = root.path("turno"); // F4-02: ausente = sem faltas nem dívidas
        w.turnoConferido = turno.path("conferido").asInt();
        turno.path("faltas").properties().forEach(e -> w.turno.put(e.getKey(), e.getValue().asInt()));
        turno.path("dividas").properties().forEach(e -> w.dividas.put(e.getKey(), e.getValue().asInt()));
        root.path("aluguel").properties().forEach(e -> w.aluguel.put(e.getKey(), // F4-03: ausente = o padrão
                new etrava.sim.economy.Aluguel.Estado(e.getValue().path("pagoAte").asInt(), e.getValue().path("avisos").asInt())));
        for (JsonNode n : root.path("party")) w.party.add(n.asText()); // R4-02: ausente = grupo vazio
        root.path("allies").properties().forEach(e -> w.allies.put(e.getKey(),
                new World.AllyState(e.getValue().path("vida").asDouble(), e.getValue().path("estado").asText(World.DE_PE))));
        root.path("npcScheduleSet").properties()
                .forEach(e -> w.npcScheduleSet.put(e.getKey(), e.getValue().asText()));
        root.path("caravans").properties().forEach(e -> { // R3-01: ausente = nenhuma caravana saiu do lugar
            JsonNode n = e.getValue();
            CaravanState c = new CaravanState();
            c.fase = n.path("fase").asText(CaravanState.ESPERANDO);
            c.lugar = text(n, "lugar");
            c.trecho = n.path("trecho").asInt();
            c.horasRestantes = n.path("horasRestantes").asDouble();
            c.saiNoTick = n.path("saiNoTick").asLong(-1);
            n.path("carga").properties().forEach(x -> c.carga.put(x.getKey(), x.getValue().asDouble()));
            c.viagens = n.path("viagens").asInt();
            c.roubadas = n.path("roubadas").asInt();
            w.caravans.put(e.getKey(), c);
        });

        JsonNode life = root.path("life");
        if (life.has("moedas")) life.path("moedas").properties().forEach(e -> w.moedas.put(e.getKey(), e.getValue().asInt()));
        else w.moedas.put(World.MOEDA_PADRAO, life.path("money").asInt()); // save antigo: o int é em cobre
        w.hunger = life.path("hunger").asDouble();
        w.pendingContainer = text(life, "pendingContainer");
        life.path("inventory").properties().forEach(e -> w.inventory.put(e.getKey(), e.getValue().asInt()));
        life.path("equipment").properties().forEach(e -> w.equipment.put(e.getKey(), e.getValue().asText()));
        life.path("skills").properties().forEach(e -> w.skills.put(e.getKey(), e.getValue().asDouble()));
        life.path("jobDay").properties().forEach(e -> w.jobDay.put(e.getKey(), e.getValue().asInt()));
        life.path("desgaste").properties().forEach(e -> w.desgaste.put(e.getKey(), e.getValue().asDouble())); // F4-04: padrão = sem desgaste
        life.path("afflictions").properties().forEach(e -> { // S1-02: padrão = sem aflições
            Map<String, Double> m = new java.util.TreeMap<>();
            e.getValue().properties().forEach(a -> m.put(a.getKey(), a.getValue().asDouble()));
            w.afflictions.put(e.getKey(), m);
        });
        life.path("afflictionPrevSet").properties().forEach(e -> w.afflictionPrevSet.put(e.getKey(), e.getValue().asText()));
        life.path("practices").forEach(n -> w.practices.add(n.asText()));
        life.path("falasDitas").properties().forEach(e -> { // padrão = nada dito
            java.util.Set<String> ditas = new java.util.LinkedHashSet<>();
            e.getValue().forEach(n -> ditas.add(n.asText()));
            w.falasDitas.put(e.getKey(), ditas);
        });
        JsonNode combat = root.path("combat");
        // -1 (save migrado da versão 4) = cheio; a Simulation ajusta ao máximo verdadeiro ao carregar
        w.health = combat.path("health").asDouble(-1);
        w.stamina = combat.path("stamina").asDouble(-1);
        w.nextEnemySeq = combat.path("nextEnemySeq").asLong();
        w.attackTarget = text(combat, "attackTarget");
        w.attackRepeat = combat.path("attackRepeat").asBoolean();
        w.attackReadyTick = combat.path("attackReadyTick").asLong();
        w.exertTick = combat.path("exertTick").asLong(-1_000_000);
        w.dodgeTicks = combat.path("dodgeTicks").asInt();
        w.dodgeX = combat.path("dodgeX").asDouble();
        w.dodgeY = combat.path("dodgeY").asDouble();
        w.dead = combat.path("dead").asBoolean();
        w.armaSacada = combat.path("armaSacada").asBoolean();
        w.puxouArma = combat.path("puxouArma").asBoolean();
        w.improvisoNaMao = text(combat, "improvisoNaMao");
        w.improvisoGolpes = combat.path("improvisoGolpes").asInt();
        for (JsonNode n : combat.path("improvisos"))
            w.improvisos.add(new World.Improviso(n.path("id").asText(), n.path("item").asText(), n.path("x").asDouble(), n.path("y").asDouble()));
        combat.path("cooldowns").properties().forEach(e -> w.cooldowns.put(e.getKey(), e.getValue().asLong()));
        combat.path("encounterLast").properties().forEach(e -> w.encounterLast.put(e.getKey(), e.getValue().asLong()));
        for (JsonNode n : combat.path("enemies")) {
            EnemyState e = new EnemyState(n.path("id").asText(), n.path("type").asText(), n.path("sprite").asText());
            e.encounter = text(n, "encounter");
            e.x = n.path("x").asDouble();
            e.y = n.path("y").asDouble();
            e.facing = n.path("facing").asDouble();
            e.moving = n.path("moving").asBoolean();
            e.health = n.path("health").asDouble();
            e.state = n.path("state").asText(EnemyState.IDLE);
            e.homeX = n.path("homeX").asDouble();
            e.homeY = n.path("homeY").asDouble();
            e.nextAttackTick = n.path("nextAttackTick").asLong();
            e.hitTick = n.path("hitTick").asLong();
            e.staggerUntil = n.path("staggerUntil").asLong();
            e.pathTick = n.path("pathTick").asLong();
            e.fleeSince = n.path("fleeSince").asLong();
            e.alvo = text(n, "alvo");
            e.revistado = n.path("revistado").asBoolean();
            e.abalo = n.path("abalo").asInt();
            for (JsonNode p : n.path("path")) e.path.add(new Point(p.get(0).asDouble(), p.get(1).asDouble()));
            w.enemies.add(e);
        }
        JsonNode economy = root.path("economy");
        economy.path("priceMods").properties().forEach(e -> w.priceMods.put(e.getKey(), e.getValue().asDouble()));
        economy.path("priceModsLugar").properties().forEach(e -> {
            Map<String, Double> marcas = new java.util.TreeMap<>();
            e.getValue().properties().forEach(x -> marcas.put(x.getKey(), x.getValue().asDouble()));
            w.priceModsLugar.put(e.getKey(), marcas);
        });
        economy.path("merchants").properties().forEach(e -> {
            MerchantState m = new MerchantState();
            m.cash = e.getValue().path("cash").asInt();
            m.lastRestockDay = e.getValue().path("lastRestockDay").asInt();
            e.getValue().path("stock").properties().forEach(x -> m.stock.put(x.getKey(), x.getValue().asInt()));
            w.merchants.put(e.getKey(), m);
        });
        economy.path("containers").properties().forEach(e -> {
            Map<String, Integer> items = new java.util.TreeMap<>();
            e.getValue().properties().forEach(x -> items.put(x.getKey(), x.getValue().asInt()));
            w.containers.put(e.getKey(), items);
        });
        economy.path("containerRestock").properties()
                .forEach(e -> w.containerRestock.put(e.getKey(), e.getValue().asInt()));

        for (JsonNode n : root.path("chronicle")) {
            w.chronicle.add(new ChronicleEntry(n.path("tick").asLong(), n.path("type").asText(),
                    n.path("ref").asText(), n.path("text").asText()));
        }
        return w;
    }

    private static void readActor(JsonNode n, ActorState a) {
        a.areaId = text(n, "area");
        a.x = n.path("x").asDouble();
        a.y = n.path("y").asDouble();
        a.facing = n.path("facing").asDouble();
        a.moving = n.path("moving").asBoolean();
        for (JsonNode p : n.path("path")) a.path.add(new Point(p.get(0).asDouble(), p.get(1).asDouble()));
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }
}
