package etrava.sim.validation;

import etrava.sim.content.AmbientDef;
import etrava.sim.content.ArcDef;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContainerDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DeedDef;
import etrava.sim.content.DialogueDef;
import etrava.sim.content.EpilogueDef;
import etrava.sim.content.FactDef;
import etrava.sim.content.ItemDef;
import etrava.sim.content.JobDef;
import etrava.sim.content.MerchantDef;
import etrava.sim.content.NpcDef;
import etrava.sim.content.OriginDef;
import etrava.sim.content.PropDef;
import etrava.sim.content.SkillsDef;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.EncounterDef;
import etrava.sim.content.EnemyDef;
import etrava.sim.economy.Economy;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.world.KnowledgeEntry;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Regras narrativas do validador (RF-442, PRD 20.3), conferidas sem rodar o jogo:
 * referências que não existem, nós de diálogo inalcançáveis, fato que destrava
 * ramificação com menos de 2 fontes (RF-123), fato de camada V2/V3 ao alcance do
 * jogador no Capítulo I, fato V1 entregue como certeza, arco que pode ficar sem
 * desfecho (RF-141) e epílogo sem texto garantido para os arcos maiores (RF-163).
 */
final class NarrativeValidator {
    /** Sem declarar o capítulo I em chapters.yaml: camada mais funda que o jogador alcança (PRD 8.2): V1, só como pista. */
    private static final int DEFAULT_MAX_LAYER_CHAPTER_1 = 1;
    private static final int MIN_EPILOGUE_FRAGMENTS = 15;
    private static final List<String> IMPERATIVES =
            List.of("Vá ", "Vai ", "Fale ", "Procure ", "Encontre ", "Volte ", "Leve ", "Descubra ", "Investigue ");

    private final ContentDb db;
    private final List<String> errors;
    private final List<String> warnings;
    /** Fato → de onde o jogador pode aprendê-lo. */
    private final Map<String, Set<String>> playerSources = new LinkedHashMap<>();
    /** Fato → onde ele é exigido do jogador para abrir um caminho. */
    private final Map<String, Set<String>> requiredBy = new LinkedHashMap<>();
    /** O epílogo só descreve o que houve: o que ele consulta não é ramificação a destravar. */
    private boolean trackRequirements = true;
    /** NPC de presença (arco com {@code presence}) → arco que o declara. */
    private final Map<String, String> presencas = new LinkedHashMap<>();

    private NarrativeValidator(ContentDb db, List<String> errors, List<String> warnings) {
        this.db = db;
        this.errors = errors;
        this.warnings = warnings;
        for (etrava.sim.content.ChapterDef cap : db.chapters().values()) {
            if (cap.layers() != null && cap.layers().hasNonNull("max")
                    && FactDef.LAYERS.indexOf(cap.layers().get("max").asText()) < 0)
                errors.add("chapters.yaml: capítulo '" + cap.id() + "': camada máxima inválida '"
                        + cap.layers().get("max").asText() + "' (use V0 a V3)");
        }
        for (ArcDef a : db.arcs().values())
            if (a.presence() != null) for (String id : a.presence().idList()) presencas.putIfAbsent(id, a.id());
    }

    static void validate(ContentDb db, List<String> errors, List<String> warnings) {
        NarrativeValidator v = new NarrativeValidator(db, errors, warnings);
        v.facts();
        v.npcs();
        for (DialogueDef d : db.dialogues().values()) v.dialogue(d);
        v.aberturas();
        for (AmbientDef a : db.ambients().values()) v.ambient(a);
        v.deeds();
        v.praticas();
        v.saidas();
        v.economy();
        v.combat();
        for (ArcDef a : db.arcs().values()) {
            v.arc(a);
            v.peaceful(a);
        }
        v.epilogue();
        v.redundancy();
        v.presencas();
        v.mundo();
    }

    /** Efeitos das saídas das áreas (areas.yaml): o mesmo percurso dos outros efeitos. */
    private void saidas() {
        for (ContentDb.AreaEntry a : db.areaEntries().values())
            for (ContentDb.Exit x : a.exitList())
                if (x.effects() != null)
                    effects("areas/areas.yaml", "área '" + a.id() + "', saída '" + x.spot() + "'", x.effectList(),
                            "area:" + a.id());
    }

    private void aflicao(String file, String where, String id) {
        if (!db.afflictions().containsKey(id)) errors.add(file + ": " + where + ": aflição inexistente '" + id + "'");
    }

    private void pratica(String file, String where, String id) {
        if (!db.practices().containsKey(id)) errors.add(file + ": " + where + ": prática inexistente '" + id + "'");
    }

    /** Práticas e aflições (S1): tipos de custo, quem paga, itens, estágios e efeitos. */
    private void praticas() {
        if (!db.practices().isEmpty() && !db.deeds().containsKey(etrava.sim.story.Practices.ATO))
            errors.add("deeds.yaml: falta o ato '" + etrava.sim.story.Practices.ATO + "', de quem é visto praticando");
        String prefixo = etrava.sim.story.Afflictions.FATO_DO_LUGAR;
        Set<String> faccoes = new HashSet<>();
        for (NpcDef n : db.npcs().values()) faccoes.add(n.faction());
        for (FactDef f : db.facts().values()) {
            if (!f.id().startsWith(prefixo)) continue;
            if (!db.locations().containsKey(f.id().substring(prefixo.length())))
                errors.add("fato '" + f.id() + "': lugar inexistente '" + f.id().substring(prefixo.length()) + "'");
            if (f.interpretations() != null) f.interpretations().forEach((faccao, versao) -> {
                if (!faccoes.contains(faccao) || !f.hasVersion(versao))
                    errors.add("fato '" + f.id() + "': interpretação inválida '" + faccao + ": " + versao + "'");
            });
        }
        for (etrava.sim.content.AfflictionDef a : db.afflictions().values()) {
            String where = "aflição '" + a.id() + "'";
            if (!etrava.sim.content.PracticeDef.KINDS.contains(a.from()))
                errors.add("afflictions.yaml: " + where + ": tipo de custo inválido '" + a.from() + "'");
            if (a.stageList().isEmpty()) errors.add("afflictions.yaml: " + where + " não tem estágios");
            double antes = 0;
            for (var s : a.stageList()) {
                if (s.tag() == null || s.min() <= antes)
                    errors.add("afflictions.yaml: " + where + ": estágio sem 'tag' ou com 'min' fora de ordem");
                antes = s.min();
            }
        }
        for (etrava.sim.content.PracticeDef p : db.practices().values()) {
            String file = "practices.yaml", where = "prática '" + p.id() + "'";
            if (!FactDef.LAYERS.contains(p.layer())) errors.add(file + ": " + where + ": camada inválida '" + p.layer() + "'");
            if (p.hours() <= 0) errors.add(file + ": " + where + ": 'time' precisa ser maior que 0");
            if (p.needs() != null) {
                if (p.needs().item() != null) item(file, where, p.needs().item());
                if (p.needs().skill() != null) skill(file, where, p.needs().skill().name());
                if (p.needs().when() != null) condition(file, where, p.needs().condition());
            }
            var c = p.cost();
            if (c != null) {
                if (!etrava.sim.content.PracticeDef.BEARERS.contains(c.bearer()))
                    errors.add(file + ": " + where + ": 'bearer' inválido '" + c.bearer() + "'");
                if (c.amount() == null || c.amount() <= 0) errors.add(file + ": " + where + ": custo sem 'amount' maior que 0");
                if (db.afflictions().values().stream().noneMatch(a -> a.from() != null && a.from().equals(c.kind())))
                    errors.add(file + ": " + where + ": nenhuma aflição vem do custo '" + c.kind() + "'");
                if ("redirected".equals(c.bearer()) && p.redirect() == null)
                    errors.add(file + ": " + where + ": 'redirected' sem 'redirect'");
            }
            var r = p.redirect();
            if (r != null) {
                if (r.with() == null || r.with().item() == null) errors.add(file + ": " + where + ": 'redirect' sem objeto");
                else item(file, where, r.with().item());
                String to = r.to() == null ? "" : r.to();
                boolean lugar = to.startsWith("location:") && db.locations().containsKey(to.substring(9));
                if (!lugar && !to.equals("nearest") && !to.equals("chosen"))
                    errors.add(file + ": " + where + ": destino de custo inválido '" + to + "'");
                if (r.leakOrZero() < 0 || r.leakOrZero() > 1) errors.add(file + ": " + where + ": 'leak' vai de 0 a 1");
            }
            effects(file, where, p.effects(), "pratica:" + p.id());
        }
    }

    private void deeds() {
        for (DeedDef d : db.deeds().values()) {
            if (d.fact() != null) fact("deeds.yaml: ato '" + d.id() + "'", d.fact(), null);
        }
    }

    /**
     * Arco: estágios que existem, prazo em todo estágio não terminal e a garantia de
     * que, só pelos prazos, sempre se chega a um desfecho (RF-141, risco R6).
     */
    private void arc(ArcDef a) {
        String file = db.arcFile(a.id()), arc = "arco '" + a.id() + "'";
        if (!a.stages().containsKey(a.start()))
            errors.add(file + ": " + arc + " começa em estágio inexistente '" + a.start() + "'");
        boolean hasTerminal = false, hasKindEnding = false;
        for (ArcDef.Stage s : a.stages().values()) {
            String where = arc + ", estágio '" + s.id() + "'";
            effects(file, where, s.onEnter(), "arco:" + a.id());
            effects(file, where, s.onExit(), "arco:" + a.id());
            for (ArcDef.Daily d : s.onDay()) {
                condition(file, where, d.when());
                if (d.effects().isEmpty()) errors.add(file + ": " + where + ": 'onDay' sem efeitos ('do')");
                effects(file, where, d.effects(), "arco:" + a.id());
            }
            if (s.terminal()) {
                hasTerminal = true;
                hasKindEnding |= !"tragico".equals(s.outcome());
                if (!ArcDef.OUTCOMES.contains(s.outcome()))
                    errors.add(file + ": " + where + " é um desfecho sem 'outcome' válido (use "
                            + String.join(", ", ArcDef.OUTCOMES) + ")");
                continue;
            }
            for (ArcDef.Transition t : s.transitions()) {
                condition(file, where, t.when());
                stage(file, where, a, t.to());
            }
            if (s.timeout() == null || s.timeout().options().isEmpty()) {
                errors.add(file + ": " + where + " não tem prazo ('timeout'): o arco pode ficar sem desfecho (RF-141)");
                continue;
            }
            if (s.timeout().hours() <= 0) errors.add(file + ": " + where + " tem prazo sem duração ('after')");
            boolean fallback = false;
            for (ArcDef.Option o : s.timeout().options()) {
                condition(file, where, o.when());
                stage(file, where, a, o.to());
                fallback |= !o.conditional() && o.weight() > 0;
            }
            if (!fallback)
                errors.add(file + ": " + where + ": o prazo precisa de pelo menos uma saída sem condição (RF-141)");
        }
        if (!hasTerminal) errors.add(file + ": " + arc + " não tem nenhum desfecho (estágio 'terminal')");
        else if (!hasKindEnding) errors.add(file + ": " + arc + " só tem desfecho trágico (PRD 20.3)");
        // seguindo só os prazos a partir de qualquer estágio, não pode haver círculo
        for (ArcDef.Stage s : a.stages().values()) {
            if (loops(a, s.id(), new HashSet<>()))
                errors.add(file + ": " + arc + ": pelos prazos, o estágio '" + s.id()
                        + "' pode voltar a si mesmo e o arco nunca terminar (RF-141)");
        }
    }

    private boolean loops(ArcDef a, String stageId, Set<String> path) {
        ArcDef.Stage s = a.stage(stageId);
        if (s == null || s.terminal() || s.timeout() == null) return false;
        if (!path.add(stageId)) return true;
        for (ArcDef.Option o : s.timeout().options()) {
            if (loops(a, o.to(), path)) return true;
        }
        path.remove(stageId);
        return false;
    }

    private void stage(String file, String where, ArcDef a, String stageId) {
        if (!a.stages().containsKey(stageId))
            errors.add(file + ": " + where + " aponta para estágio inexistente '" + stageId + "'");
    }

    /** Epílogo: espaços e fragmentos coerentes; todo arco maior tem texto mesmo sem o jogador (RF-163). */
    private void epilogue() {
        Set<String> covered = new HashSet<>();
        epilogue(db.epilogue(), db.epilogueFile(etrava.sim.content.ChapterDef.CAP1), covered, true);
        // F6-06: o epílogo de cada outro capítulo de origem (cap1_fornal) também cobre arco maior
        for (etrava.sim.content.ChapterDef cap : db.chapters().values())
            if (!etrava.sim.content.ChapterDef.CAP1.equals(cap.id()) && db.epilogue(cap.id()) != null)
                epilogue(db.epilogue(cap.id()), db.epilogueFile(cap.id()), covered, true);
        // R6: o balanço da estação de cada capítulo também cobre arco maior (os do Cap. II fecham nele)
        for (etrava.sim.content.ChapterDef cap : db.chapters().values())
            if (db.balanco(cap.id()) != null) epilogue(db.balanco(cap.id()), cap.arquivoDoBalanco(), covered, false);
        // etapa 7 da demo: o fim da demo também cobre arco maior
        for (etrava.sim.content.ChapterDef cap : db.chapters().values())
            if (db.fimDaDemo(cap.id()) != null) epilogue(db.fimDaDemo(cap.id()), cap.arquivoDoFimDaDemo(), covered, false);
        for (ArcDef a : db.arcs().values()) {
            if (a.major() && !covered.contains(a.id()))
                errors.add(db.arcFile(a.id()) + ": arco maior '" + a.id()
                        + "' não tem espaço com fragmento garantido no epílogo nem no balanço (RF-163)");
        }
    }

    private void epilogue(EpilogueDef e, String file, Set<String> covered, boolean minimo) {
        if (e != null) {
            if (minimo && e.fragments().size() < MIN_EPILOGUE_FRAGMENTS)
                warnings.add(file + ": o epílogo tem " + e.fragments().size() + " fragmentos; o MVP pede pelo menos "
                        + MIN_EPILOGUE_FRAGMENTS + " (RF-163)");
            Set<String> slots = new HashSet<>();
            for (EpilogueDef.Slot s : e.slots()) {
                if (!slots.add(s.id())) errors.add(file + ": espaço repetido '" + s.id() + "'");
                boolean any = false, guaranteed = false;
                for (EpilogueDef.Fragment f : e.fragments()) {
                    if (!f.slot().equals(s.id())) continue;
                    any = true;
                    guaranteed |= f.unconditional();
                }
                if (!any) errors.add(file + ": espaço '" + s.id() + "' sem nenhum fragmento");
                if (s.arc() == null) continue;
                if (!db.arcs().containsKey(s.arc())) errors.add(file + ": espaço '" + s.id() + "' cita arco inexistente '" + s.arc() + "'");
                else if (guaranteed) covered.add(s.arc());
                if (any && !guaranteed)
                    errors.add(file + ": espaço '" + s.id() + "' trata de um arco e precisa de um fragmento sem condição (RF-163)");
            }
            trackRequirements = false;
            for (EpilogueDef.Fragment f : e.fragments()) {
                String where = "fragmento do espaço '" + f.slot() + "'";
                if (!slots.contains(f.slot())) errors.add(file + ": fragmento em espaço inexistente '" + f.slot() + "'");
                condition(file, where, f.when());
            }
            trackRequirements = true;
        }
    }

    private void facts() {
        for (FactDef f : db.facts().values()) {
            String where = "facts.yaml: fato '" + f.id() + "'";
            if (f.layerIndex() < 0) errors.add(where + " com camada inválida '" + f.layer() + "' (use V0 a V3)");
            if (f.versionList().isEmpty()) errors.add(where + " sem nenhuma versão de texto");
            Set<String> seen = new HashSet<>();
            for (FactDef.Version v : f.versionList()) {
                if (v.id() == null || !seen.add(v.id())) errors.add(where + " com versão repetida ou sem id");
                if (v.hint() && f.layerIndex() != 2)
                    errors.add(where + ": a versão '" + v.id() + "' tem 'hint', que só vale em fato de camada V2 (o fato é "
                            + f.layer() + ")");
                if (v.text() == null || v.text().isBlank()) errors.add(where + " com versão sem texto");
                else for (String imp : IMPERATIVES) {
                    if (v.text().startsWith(imp))
                        warnings.add(where + ": o texto parece uma instrução (\"" + imp.trim()
                                + "…\"); o caderno registra o que se soube, não o que fazer");
                }
            }
        }
    }

    /** F1-02: {@code standInFor} cita origem que existe, e nenhum arco cita o NPC (ele some numa das partidas). */
    private void standIn(String file, NpcDef npc) {
        if (!db.origins().containsKey(npc.standInFor()))
            errors.add(file + ": 'standInFor' cita origem inexistente '" + npc.standInFor() + "'");
        java.util.regex.Pattern ref = java.util.regex.Pattern.compile("\"" + java.util.regex.Pattern.quote(npc.id()) + "\"");
        com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper();
        for (ArcDef a : db.arcs().values()) {
            try {
                if (ref.matcher(json.writeValueAsString(a)).find())
                    errors.add(db.arcFile(a.id()) + ": arco '" + a.id() + "' cita '" + npc.id()
                            + "', que ocupa o lugar do protagonista (standInFor) e some numa origem");
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                errors.add(file + ": não foi possível checar arcos: " + e.getMessage());
            }
        }
    }

    private void npcs() {
        for (NpcDef npc : db.npcs().values()) {
            String file = "npcs/" + npc.id() + ".yaml";
            if (npc.dialogue() != null && !db.dialogues().containsKey(npc.dialogue()))
                errors.add(file + ": diálogo inexistente '" + npc.dialogue() + "'");
            if (npc.standInFor() != null) standIn(file, npc);
            if (!NpcDef.STATUSES.contains(npc.initialStatus()))
                errors.add(file + ": situação inválida '" + npc.status() + "' (use " + String.join(", ", NpcDef.STATUSES) + ")");
            for (NpcDef.Relation r : npc.relationList()) {
                npc(file, "relação", r.npc());
                if (!NpcDef.RELATION_KINDS.contains(r.kind()))
                    errors.add(file + ": tipo de relação inválido '" + r.kind() + "' (use "
                            + String.join(", ", NpcDef.RELATION_KINDS) + ")");
            }
            if (npc.scheduleStart() != null && !NpcDef.DEFAULT_SCHEDULE.equals(npc.scheduleStart())
                    && !npc.scheduleSets().containsKey(npc.scheduleStart()))
                errors.add(file + ": 'scheduleStart' aponta para um conjunto de agenda que não existe '"
                        + npc.scheduleStart() + "' (há " + npc.scheduleSets().keySet() + ")");
            for (NpcDef.Block b : npc.blocks()) {
                if (!b.conditional()) continue;
                try {
                    condition(file, "agenda", b.condition());
                } catch (IllegalArgumentException e) {
                    errors.add(file + ": condição inválida num bloco da agenda: " + e.getMessage());
                }
            }
            for (String ref : npc.knowsList()) fact(file, AmbientDef.factId(ref), AmbientDef.factVersion(ref));
        }
    }

    private void dialogue(DialogueDef d) {
        String file = "dialogues/" + d.id() + ".yaml";
        Deque<String> queue = new ArrayDeque<>();
        Set<String> reached = new LinkedHashSet<>();
        for (DialogueDef.Start s : d.start()) {
            condition(file, "start", s.when());
            target(file, "start", d, s.target(), queue);
        }
        for (DialogueDef.Node node : d.nodes().values()) {
            String where = "nó '" + node.id() + "'";
            if (node.speaker() != null) npc(file, where, node.speaker());
            if (node.gossip() != null) {
                DialogueDef.Node fallback = d.nodes().get(node.gossip());
                if (fallback == null) errors.add(file + ": " + where + ": 'gossip' aponta para nó inexistente '" + node.gossip() + "'");
                else if (fallback.gossip() != null)
                    errors.add(file + ": " + where + ": 'gossip' precisa apontar para um nó comum, não para outro nó de novidades");
            }
            effects(file, where, node.effects(), "dialogo:" + d.id());
            effects(file, where, node.onLeave(), "dialogo:" + d.id());
            effects(file, where, node.stage(), "dialogo:" + d.id());
            for (DialogueDef.Start b : node.branch()) condition(file, where, b.when());
            for (DialogueDef.Choice c : node.choices()) {
                condition(file, where, c.when());
                effects(file, where, c.effects(), "dialogo:" + d.id());
                if (c.relevant() && new HashSet<>(c.channels()).size() < 2)
                    errors.add(file + ": " + where + ": escolha relevante \"" + c.text()
                            + "\" precisa declarar pelo menos 2 canais (RF-161)");
            }
        }
        while (!queue.isEmpty()) {
            String id = queue.poll();
            if (!reached.add(id)) continue;
            DialogueDef.Node node = d.nodes().get(id);
            if (node == null) continue;
            String where = "nó '" + id + "'";
            if (node.next() != null) target(file, where, d, node.next(), queue);
            if (node.gossip() != null && d.nodes().containsKey(node.gossip())) queue.add(node.gossip());
            for (DialogueDef.Start b : node.branch()) target(file, where, d, b.target(), queue);
            for (DialogueDef.Choice c : node.choices()) {
                if (c.target() != null) target(file, where, d, c.target(), queue);
            }
        }
        for (String id : d.nodes().keySet()) {
            if (!reached.contains(id)) errors.add(file + ": nó inalcançável '" + id + "'");
        }
    }

    /** Aberturas de conversa: quantidade por ato, tamanho, condições e nenhuma frase igual, nem entre personagens. */
    private void aberturas() {
        Map<String, String> vistas = new java.util.HashMap<>();
        for (DialogueDef d : db.dialogues().values())
            for (DialogueDef.Node n : d.nodes().values())
                if (!n.text().isBlank()) vistas.putIfAbsent(igualavel(n.text()), "dialogues/" + d.id() + ".yaml");
        for (etrava.sim.content.OpeningsDef o : db.openings().values()) {
            String file = "openings/" + o.npc() + ".yaml";
            npc(file, "aberturas", o.npc());
            NpcDef dono = db.npcs().get(o.npc());
            if (dono != null && dono.dialogue() == null) errors.add(file + ": '" + o.npc() + "' não tem diálogo");
            boolean vazio = o.act1().isEmpty() && o.act2().isEmpty();
            int semResposta = 0;
            for (int ato = 1; ato <= 3; ato++) {
                List<etrava.sim.content.OpeningsDef.Line> falas = ato == 1 ? o.act1() : ato == 2 ? o.act2() : o.any();
                String where = ato == 3 ? "qualquer ato" : "ato " + ato;
                long livres = falas.stream().filter(etrava.sim.content.OpeningsDef.Line::free).count();
                if (ato < 3 && livres < o.minimo() && (vazio || !o.passing() || !falas.isEmpty()))
                    errors.add(file + ": " + where + ": " + livres + " aberturas sem condição; precisa de " + o.minimo());
                for (var l : falas) {
                    condition(file, where, l.when());
                    if (l.reply() == null) semResposta++;
                    if (l.back() != null && l.reply() == null)
                        errors.add(file + ": " + where + ": 'back' sem 'reply': \"" + l.text() + "\"");
                    if (l.only() && l.free()) errors.add(file + ": " + where + ": 'only' sem 'when': \"" + l.text() + "\"");
                    if (l.text().split("[.!?…]+(\\s+|$)").length > 3)
                        errors.add(file + ": " + where + ": abertura com mais de 3 frases: \"" + l.text() + "\"");
                    String antes = vistas.putIfAbsent(igualavel(l.text()), file + " (" + where + ")");
                    if (antes != null)
                        errors.add(file + ": " + where + ": \"" + l.text() + "\" já existe em " + antes);
                }
            }
            if (semResposta > 0) errors.add(file + ": " + semResposta + " aberturas sem 'reply' (a resposta do jogador)");
        }
    }

    /** O texto sem caixa, espaço nem pontuação, para achar frases iguais. */
    private static String igualavel(String texto) {
        return texto.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private void target(String file, String where, DialogueDef d, String target, Deque<String> queue) {
        if (!d.nodes().containsKey(target)) errors.add(file + ": " + where + " aponta para nó inexistente '" + target + "'");
        else queue.add(target);
    }

    private void ambient(AmbientDef a) {
        String file = db.ambientFile(a.id()), where = "conversa '" + a.id() + "'";
        for (String p : a.participants()) npc(file, where, p);
        for (AmbientDef.Line line : a.lines()) {
            if (!a.participants().contains(line.speaker()))
                errors.add(file + ": " + where + ": '" + line.speaker() + "' fala sem estar entre os participantes");
        }
        condition(file, where, a.when());
        for (String ref : a.facts()) {
            String id = AmbientDef.factId(ref);
            if (fact(file + ": " + where, id, AmbientDef.factVersion(ref))) {
                layer(file + ": " + where, id, "rumor");
                playerSources.computeIfAbsent(id, k -> new TreeSet<>()).add("conversa:" + a.id());
            }
        }
    }

    private void condition(String file, String where, Condition c) {
        switch (c) {
            case Condition.All a -> a.of().forEach(x -> condition(file, where, x));
            case Condition.Any a -> a.of().forEach(x -> condition(file, where, x));
            case Condition.Not n -> condition(file, where, n.of());
            case Condition.Knows k -> {
                if (fact(file + ": " + where, k.fact(), null)) {
                    if (k.who().equals("player")) {
                        if (trackRequirements) requiredBy.computeIfAbsent(k.fact(), x -> new TreeSet<>()).add(file);
                    } else if (!k.who().equals("npc")) {
                        npc(file, where, k.who());
                    }
                }
            }
            case Condition.Opinion o -> {
                if (!o.npc().equals("npc")) npc(file, where, o.npc());
            }
            case Condition.NpcIn n -> {
                npc(file, where, n.npc());
                if (db.area(n.area()) == null) errors.add(file + ": " + where + ": área inexistente '" + n.area() + "'");
            }
            case Condition.NpcStatus n -> {
                if (!n.npc().equals("npc")) npc(file, where, n.npc());
                status(file, where, n.status());
            }
            case Condition.Arc a -> {
                ArcDef def = db.arcs().get(a.id());
                if (def == null) {
                    errors.add(file + ": " + where + ": arco inexistente '" + a.id() + "'");
                } else {
                    for (String s : a.stages()) stage(file, where, def, s);
                    if (a.outcome() != null && !ArcDef.OUTCOMES.contains(a.outcome()))
                        errors.add(file + ": " + where + ": desfecho inválido '" + a.outcome() + "'");
                }
            }
            case Condition.Prop p -> prop(file, where, p.key(), p.state());
            case Condition.Remembers r -> {
                if (!r.npc().equals("npc")) npc(file, where, r.npc());
            }
            case Condition.Has h -> {
                if (h.item() != null) item(file, where, h.item());
            }
            case Condition.Skill sk -> skill(file, where, sk.name());
            case Condition.Reputation r -> {
                if (db.npcs().values().stream().noneMatch(n -> r.faction().equals(n.faction())))
                    errors.add(file + ": " + where + ": comunidade sem nenhum NPC '" + r.faction() + "'");
            }
            case Condition.Group g -> {
                if (!db.groups().containsKey(g.id())) errors.add(file + ": " + where + ": grupo inexistente '" + g.id() + "' (ver world/groups.yaml)");
            }
            case Condition.Selling s -> {
                if (!db.merchants().containsKey(s.id()))
                    errors.add(file + ": " + where + ": comerciante inexistente '" + s.id() + "'");
            }
            case Condition.Job j -> {
                if (!db.jobs().containsKey(j.id())) errors.add(file + ": " + where + ": trabalho inexistente '" + j.id() + "'");
            }
            case Condition.Weather w -> {
                for (String t : w.kinds())
                    if (db.regions().values().stream().noneMatch(r -> r.weather() != null && r.weather().containsKey(t)))
                        errors.add(file + ": " + where + ": nenhuma região tem o tempo '" + t + "'");
            }
            case Condition.Weekday w -> {
                if (w.days().isEmpty()) errors.add(file + ": " + where + ": weekday sem dias");
                for (String d : w.days())
                    if (!etrava.sim.content.ShiftDef.SEMANA.contains(d))
                        errors.add(file + ": " + where + ": dia da semana inválido '" + d + "' (use "
                                + String.join(", ", etrava.sim.content.ShiftDef.SEMANA) + ")");
            }
            case Condition.Afflicted a -> {
                if (!a.owner().equals("npc") && !a.owner().equals("player")) npc(file, where, a.owner());
                if (a.id() != null) aflicao(file, where, a.id());
                else if (db.afflictions().values().stream().flatMap(d -> d.stageList().stream()).noneMatch(s -> a.tag().equals(s.tag())))
                    errors.add(file + ": " + where + ": nenhuma aflição tem o estágio '" + a.tag() + "'");
            }
            case Condition.KnowsPractice k -> pratica(file, where, k.id());
            case Condition.Roll r -> skill(file, where, r.skill());
            case Condition.Here h -> {
                if (db.area(h.area()) == null) errors.add(file + ": " + where + ": área inexistente '" + h.area() + "'");
            }
            default -> { /* sem referências a conferir */ }
        }
    }

    private void effects(String file, String where, List<Effect> effects, String source) {
        for (Effect e : effects) {
            switch (e) {
                case Effect.NpcSchedule ns -> {
                    if (!ns.npc().equals("npc")) {
                        npc(file, where, ns.npc());
                        NpcDef alvo = db.npcs().get(ns.npc());
                        if (alvo != null && !NpcDef.DEFAULT_SCHEDULE.equals(ns.set())
                                && !alvo.scheduleSets().containsKey(ns.set()))
                            errors.add(file + ": " + where + ": npcSchedule: '" + ns.npc()
                                    + "' não tem o conjunto de agenda '" + ns.set() + "' (há "
                                    + alvo.scheduleSets().keySet() + ")");
                    }
                }
                case Effect.Learn l -> {
                    if (presencas.containsKey(l.who()) && "witnessed".equals(l.certainty()))
                        errors.add(file + ": " + where + ": '" + l.who() + "' é presença do arco '"
                                + presencas.get(l.who()) + "' e não pode ser sujeito de 'learn' com certeza 'witnessed'");
                    if (!KnowledgeEntry.CERTAINTIES.contains(l.certainty()))
                        errors.add(file + ": " + where + ": grau de certeza inválido '" + l.certainty() + "'");
                    if (!fact(file + ": " + where, l.fact(), l.version())) continue;
                    if (l.who().equals("player")) {
                        layer(file + ": " + where, l.fact(), l.certainty());
                        playerSources.computeIfAbsent(l.fact(), k -> new TreeSet<>()).add(source);
                    } else if (!l.who().equals("npc")) {
                        npc(file, where, l.who());
                    }
                }
                case Effect.Opinion o -> {
                    if (!o.npc().equals("npc")) npc(file, where, o.npc());
                }
                case Effect.Schedule s -> effects(file, where, s.effects(), source);
                case Effect.SetProp p -> prop(file, where, p.key(), p.state());
                case Effect.Arc a -> {
                    ArcDef def = db.arcs().get(a.id());
                    if (def == null) errors.add(file + ": " + where + ": arco inexistente '" + a.id() + "'");
                    else stage(file, where, def, a.to());
                }
                case Effect.NpcStatus n -> {
                    if (!n.npc().equals("npc")) npc(file, where, n.npc());
                    status(file, where, n.status());
                }
                case Effect.Remember r -> {
                    if (!r.npc().equals("npc")) npc(file, where, r.npc());
                }
                case Effect.Deed d -> {
                    if (!db.deeds().containsKey(d.id()))
                        errors.add(file + ": " + where + ": ato inexistente '" + d.id() + "' (ver deeds.yaml)");
                }
                case Effect.Give g -> {
                    if (g.item() != null) item(file, where, g.item());
                }
                case Effect.Take t -> {
                    if (t.item() != null) item(file, where, t.item());
                }
                case Effect.PriceMod pm -> {
                    if (pm.factor() <= 0) errors.add(file + ": " + where + ": priceMod precisa de 'factor' maior que 0");
                    if (db.items().values().stream().noneMatch(i -> i.hasTag(pm.tag())))
                        warnings.add(file + ": " + where + ": priceMod em '" + pm.tag()
                                + "', mas nenhum item tem essa categoria ou marca");
                }
                case Effect.Group g -> {
                    if (!db.groups().containsKey(g.id())) errors.add(file + ": " + where + ": grupo inexistente '" + g.id() + "' (ver world/groups.yaml)");
                }
                case Effect.Train t -> skill(file, where, t.skill());
                case Effect.StartJob j -> {
                    if (!db.jobs().containsKey(j.id())) errors.add(file + ": " + where + ": trabalho inexistente '" + j.id() + "'");
                }
                case Effect.StartTrade t -> {
                    if (!db.merchants().containsKey(t.id()))
                        errors.add(file + ": " + where + ": comerciante inexistente '" + t.id() + "'");
                }
                case Effect.Scene sc -> {
                    if (!db.dialogues().containsKey(sc.id()))
                        errors.add(file + ": " + where + ": scene: diálogo inexistente '" + sc.id() + "'");
                    if (db.area(sc.at()) == null)
                        errors.add(file + ": " + where + ": scene: área inexistente '" + sc.at() + "'");
                }
                case Effect.Afflict a -> {
                    if (!a.owner().equals("npc") && !a.owner().equals("player")) npc(file, where, a.owner());
                    aflicao(file, where, a.id());
                }
                case Effect.Sustain a -> {
                    if (!a.owner().equals("npc") && !a.owner().equals("player")) npc(file, where, a.owner());
                    aflicao(file, where, a.id());
                }
                case Effect.Practice p -> {
                    pratica(file, where, p.id());
                    if (!List.of("npc", "chosen", "player").contains(p.target())) npc(file, where, p.target());
                }
                case Effect.LearnPractice l -> pratica(file, where, l.id());
                case Effect.Heal h -> {
                    if (!List.of("npc", "chosen", "player").contains(h.target()))
                        errors.add(file + ": " + where + ": heal: alvo inválido '" + h.target() + "' (use player, npc ou chosen)");
                }
                case Effect.IrPara ip -> {
                    if (!ip.npc().equals("npc")) npc(file, where, ip.npc());
                }
                case Effect.Olhar ol -> {
                    if (!ol.npc().equals("npc")) npc(file, where, ol.npc());
                }
                case Effect.Encounter en -> {
                    if (!db.encounters().containsKey(en.id()))
                        errors.add(file + ": " + where + ": encontro inexistente '" + en.id() + "' (ver encounters.yaml)");
                }
                default -> { /* sem referências a conferir */ }
            }
        }
    }

    /** O jogador não pode receber V2/V3 no Capítulo I, nem V1 como coisa certa (PRD 8.2). */
    private void layer(String where, String factId, String certainty) {
        FactDef f = db.facts().get(factId);
        etrava.sim.content.ChapterDef cap = db.chapters().get(f.chapter());
        if (cap == null) {
            if (!f.chapter().equals(etrava.sim.content.ChapterDef.CAP1)) {
                errors.add(where + ": fato '" + factId + "' é do capítulo '" + f.chapter()
                        + "', que não existe em chapters.yaml");
                return;
            }
        }
        int max = DEFAULT_MAX_LAYER_CHAPTER_1;
        boolean v1Verified = false, v2Hint = false;
        if (cap != null && cap.layers() != null) {
            if (cap.layers().hasNonNull("max")) {
                int m = FactDef.LAYERS.indexOf(cap.layers().get("max").asText());
                if (m >= 0) max = m;
            }
            v1Verified = "verified".equals(cap.layers().path("v1").asText());
            v2Hint = "hint".equals(cap.layers().path("v2").asText());
        }
        boolean v2Pista = f.layerIndex() == 2 && v2Hint && f.versionList().stream().anyMatch(FactDef.Version::hint);
        if (f.layerIndex() > max && !v2Pista)
            errors.add(where + ": fato '" + factId + "' é de camada " + f.layer()
                    + " e não pode chegar ao jogador no Capítulo " + (f.chapter().equals(etrava.sim.content.ChapterDef.CAP1) ? "I" : "'" + f.chapter() + "'"));
        else if (f.layerIndex() == 2 && v2Pista && certainty.equals("verified"))
            errors.add(where + ": fato '" + factId + "' é de camada V2 e só pode aparecer como indício, nunca como 'verified'");
        else if (f.layerIndex() == 1 && certainty.equals("verified") && !v1Verified)
            errors.add(where + ": fato '" + factId + "' é de camada V1 e só pode aparecer como pista, nunca como 'verified'");
    }

    private boolean fact(String where, String id, String version) {
        FactDef f = db.facts().get(id);
        if (f == null) {
            errors.add(where + ": fato inexistente '" + id + "'");
            return false;
        }
        if (version != null && !f.hasVersion(version))
            errors.add(where + ": o fato '" + id + "' não tem a versão '" + version + "'");
        return true;
    }

    private void status(String file, String where, String status) {
        if (!NpcDef.STATUSES.contains(status))
            errors.add(file + ": " + where + ": situação de NPC inválida '" + status + "'");
    }

    /** A chave precisa estar num prop do mapa, e o estado entre as variantes dele (RF-043). */
    private void prop(String file, String where, String key, String state) {
        PropDef def = db.keyedProp(key);
        boolean placed = false;
        for (AreaDef area : db.areas().values()) placed |= area.props().stream().anyMatch(p -> key.equals(p.key()));
        if (!placed) errors.add(file + ": " + where + ": nenhum prop do mapa tem a chave '" + key + "'");
        else if (def != null && !def.stateMap().containsKey(state))
            errors.add(file + ": " + where + ": o prop '" + key + "' não tem a variante '" + state + "'");
    }

    private void item(String file, String where, String id) {
        if (!db.items().containsKey(id)) errors.add(file + ": " + where + ": item inexistente '" + id + "'");
    }

    private void skill(String file, String where, String id) {
        if (db.skills().skill(id) == null)
            errors.add(file + ": " + where + ": habilidade inexistente '" + id + "' (ver skills.yaml)");
    }

    /** "area/ponto" que existe num mapa. */
    private void place(String file, String where, String at) {
        int slash = at == null ? -1 : at.indexOf('/');
        if (slash <= 0) {
            errors.add(file + ": " + where + ": lugar mal escrito '" + at + "' (use area/ponto)");
            return;
        }
        AreaDef area = db.area(at.substring(0, slash));
        if (area == null) errors.add(file + ": " + where + ": área inexistente '" + at.substring(0, slash) + "'");
        else if (!area.spots().containsKey(at.substring(slash + 1)))
            errors.add(file + ": " + where + ": ponto inexistente '" + at + "'");
    }

    /** Itens, habilidades, origem, comerciantes, trabalhos e contêineres (M5). */
    private void economy() {
        Set<String> skillIds = new HashSet<>();
        for (SkillsDef.Skill s : db.skills().list()) {
            if (!skillIds.add(s.id())) errors.add("skills.yaml: habilidade duplicada '" + s.id() + "'");
        }
        for (ItemDef i : db.items().values()) {
            String where = "item '" + i.id() + "'";
            if (!ItemDef.CATEGORIES.contains(i.category()) && !Combat.IMPROVISED.equals(i.category())) // D-250
                errors.add("items.yaml: " + where + ": categoria inválida '" + i.category() + "' " + ItemDef.CATEGORIES);
            if (i.slot() != null && !ItemDef.SLOTS.contains(i.slot()))
                errors.add("items.yaml: " + where + ": encaixe inválido '" + i.slot() + "' " + ItemDef.SLOTS);
            if (i.weight() < 0 || i.value() < 0 || i.food() < 0)
                errors.add("items.yaml: " + where + ": peso, valor e comida não podem ser negativos");
            try {
                effects("items.yaml", where, i.useEffects(), "item:" + i.id());
            } catch (IllegalArgumentException e) {
                errors.add("items.yaml: " + where + ": " + e.getMessage());
            }
        }
        for (etrava.sim.content.CaravanDef c : db.caravans().values())
            for (etrava.sim.content.CaravanDef.Cargo cargo : c.cargoList()) {
                String where = "caravana '" + c.id() + "', carga para '" + cargo.to() + "' (intact)";
                try {
                    effects("world/caravans.yaml", where, cargo.intactEffects(), "caravana:" + c.id());
                } catch (IllegalArgumentException e) {
                    errors.add("world/caravans.yaml: " + where + ": " + e.getMessage());
                }
            }
        for (OriginDef o : db.origins().values()) {
            String file = "origins/" + o.id() + ".yaml";
            for (ItemDef.Stack s : o.itemList()) item(file, "itens", s.item());
            for (Map.Entry<String, String> e : o.equipmentMap().entrySet()) {
                ItemDef i = db.items().get(e.getValue());
                if (i == null) item(file, "equipamento", e.getValue());
                else if (!e.getKey().equals(i.slot()))
                    errors.add(file + ": equipamento: '" + i.id() + "' não vai no encaixe '" + e.getKey() + "'");
            }
            for (String s : o.skillMap().keySet()) skill(file, "habilidades", s);
            if (o.startArea() != null && db.area(o.startArea()) == null)
                errors.add(file + ": start: área '" + o.startArea() + "' não existe");
            if (o.chapter() != null && !db.chapters().containsKey(o.chapter()))
                errors.add(file + ": chapter: capítulo '" + o.chapter() + "' não existe");
            for (String n : o.letterFromList()) npc(file, "letterFrom", n);
        }
        for (MerchantDef m : db.merchants().values()) {
            String where = "comerciante '" + m.id() + "'";
            npc("merchants.yaml", where, m.npc());
            for (MerchantDef.Entry e : m.stockList()) {
                item("merchants.yaml", where, e.item());
                if (e.min() < 0 || e.min() > e.max())
                    errors.add("merchants.yaml: " + where + ": estoque de '" + e.item() + "' com mínimo/máximo inválidos");
            }
            for (String tag : m.buysList()) {
                if (db.items().values().stream().noneMatch(i -> i.hasTag(tag)))
                    warnings.add("merchants.yaml: " + where + ": compra '" + tag
                            + "', mas nenhum item tem essa categoria ou marca");
            }
            condition("merchants.yaml", where, m.condition());
            for (String at : m.atList()) {
                if (at.indexOf('/') >= 0) place("merchants.yaml", where, at);
                else if (db.area(at) == null) errors.add("merchants.yaml: " + where + ": área inexistente '" + at + "'");
            }
        }
        for (JobDef j : db.jobs().values()) {
            String where = "trabalho '" + j.id() + "'";
            if (!j.wellFormed()) {
                errors.add("jobs.yaml: " + where + ": precisa de giver, at (area/ponto), hours > 0, pay >= 0 e horários HH:MM");
                continue;
            }
            npc("jobs.yaml", where, j.giver());
            place("jobs.yaml", where, j.at());
            if (j.paySkill() != null) skill("jobs.yaml", where, j.paySkill());
            for (String s : j.trainMap().keySet()) skill("jobs.yaml", where, s);
            condition("jobs.yaml", where, j.condition());
            effects("jobs.yaml", where, j.finishEffects(), "trabalho:" + j.id());
        }
        for (etrava.sim.content.IncidentDef i : db.incidents().values()) { // D-226
            String where = "imprevisto '" + i.id() + "'";
            if (!db.dialogues().containsKey(i.id())) errors.add("incidents.yaml: " + where + ": falta o diálogo '" + i.id() + "'");
            if (i.jobList().isEmpty()) errors.add("incidents.yaml: " + where + ": sem 'jobs'");
            for (String j : i.jobList())
                if (!db.jobs().containsKey(j)) errors.add("incidents.yaml: " + where + ": trabalho inexistente '" + j + "'");
                else if (db.jobs().get(j).porTrecho()) errors.add("incidents.yaml: " + where + ": '" + j + "' é trabalho de viagem");
            condition("incidents.yaml", where, i.condition());
        }
        for (etrava.sim.content.DetailDef d : db.details().values()) { // D-227
            String where = "detalhe '" + d.id() + "'";
            if (d.prop() != null && !db.props().containsKey(d.prop())) errors.add("details: " + where + ": prop inexistente '" + d.prop() + "'");
            if (d.prop() == null && !d.examinavel()) errors.add("details: " + where + ": sem 'see' e sem 'prop' não é nada");
            if (!d.examinavel()) continue;
            if (d.name() == null || d.name().isBlank()) errors.add("details: " + where + ": sem 'name'");
            if (d.see().get(d.see().size() - 1).has("when")) errors.add("details: " + where + ": o último 'see' não pode ter 'when' (sempre há o que ver)");
        }
        for (etrava.sim.content.GameDef g : db.games().values()) { // D-226
            String where = "jogador '" + g.npc() + "'";
            npc("games.yaml", where, g.npc());
            condition("games.yaml", where, g.condition());
            if (g.stakeList().isEmpty() || g.purse() <= 0 || g.tell() == null) errors.add("games.yaml: " + where + ": precisa de stakes, purse e tell");
            for (String m : etrava.sim.content.GameDef.MOMENTOS)
                if (g.lines(m).isEmpty()) errors.add("games.yaml: " + where + ": sem fala para '" + m + "'");
        }
        for (etrava.sim.content.ShiftDef s : db.shifts().values()) { // F4-02
            String where = "turno '" + s.id() + "'";
            if (!db.jobs().containsKey(s.job())) errors.add("shifts.yaml: " + where + ": trabalho inexistente '" + s.job() + "'");
            if (s.origin() != null && !db.origins().containsKey(s.origin()))
                errors.add("shifts.yaml: " + where + ": origem inexistente '" + s.origin() + "'");
            if (!db.groups().containsKey(s.group()))
                errors.add("shifts.yaml: " + where + ": grupo inexistente '" + s.group() + "' (ver world/groups.yaml)");
            if (!db.groups().containsKey("companhia"))
                errors.add("shifts.yaml: " + where + ": a falta cobra do grupo 'companhia', que não existe");
            if (s.currency() == null || !db.currencies().containsKey(s.currency()))
                errors.add("shifts.yaml: " + where + ": moeda inexistente '" + s.currency() + "'");
            if (!s.diasValidos()) errors.add("shifts.yaml: " + where + ": days deve ser 'todos' ou lista de seg..dom");
            if (s.quota() <= 0 || s.fine() < 0 || s.tolerance() < 0)
                errors.add("shifts.yaml: " + where + ": quota > 0, fine >= 0 e tolerance >= 0");
            if (s.start() == null || !s.start().matches("([01]\\d|2[0-3]):[0-5]\\d"))
                errors.add("shifts.yaml: " + where + ": start deve ser HH:MM");
        }
        for (etrava.sim.content.RecipeDef r : db.recipes().values()) {
            String where = "receita '" + r.id() + "'";
            if (r.out() == null || r.out().item() == null || r.out().amount() <= 0 || r.inList().isEmpty()
                    || r.hoursOrDefault() <= 0) {
                errors.add("recipes.yaml: " + where + ": precisa de out {item, qty > 0}, in (ao menos um) e hours > 0");
                continue;
            }
            item("recipes.yaml", where, r.out().item());
            for (etrava.sim.content.RecipeDef.Stack s : r.inList()) {
                item("recipes.yaml", where, s.item());
                if (s.amount() <= 0) errors.add("recipes.yaml: " + where + ": quantidade de '" + s.item() + "' deve ser > 0");
            }
            skill("recipes.yaml", where, r.skillId());
            if (r.minSkill() < 0 || r.minSkill() > 100)
                errors.add("recipes.yaml: " + where + ": min deve estar entre 0 e 100");
            if (r.at() != null && !r.needsBench())
                errors.add("recipes.yaml: " + where + ": at só aceita 'bancada' (ou ausente)");
        }
        for (etrava.sim.content.PassanteDef p : db.passantes().values()) condition("passantes.yaml", "bloco '" + p.id() + "'", p.condition());
        for (etrava.sim.content.NpcDef n : db.npcs().values())
            for (var f : n.falaList()) condition("npcs/" + n.id() + ".yaml", "fala solta", f.condition());
        for (ContainerDef c : db.containers().values()) {
            String where = "contêiner '" + c.id() + "'";
            if (!c.wellFormed()) {
                errors.add("containers.yaml: " + where + ": 'at' precisa ser area/ponto");
                continue;
            }
            place("containers.yaml", where, c.at());
            if (c.owner() != null) {
                npc("containers.yaml", where, c.owner());
                if (!db.deeds().containsKey(Economy.THEFT_DEED))
                    errors.add("containers.yaml: " + where + ": tem dono, mas deeds.yaml não tem o ato '"
                            + Economy.THEFT_DEED + "'");
            }
            for (ItemDef.Stack s : c.itemList()) item("containers.yaml", where, s.item());
            try {
                condition("containers.yaml", where, c.condition());
            } catch (IllegalArgumentException e) {
                errors.add("containers.yaml: " + where + ": condição inválida: " + e.getMessage());
            }
        }
    }

    /** Inimigos, encontros e o que as áreas dizem sobre perigo (M6). */
    private void combat() {
        boolean humans = false;
        for (EnemyDef e : db.enemies().values()) {
            String where = "inimigo '" + e.id() + "'";
            if (!EnemyDef.KINDS.contains(e.kind()))
                errors.add("enemies.yaml: " + where + ": tipo inválido '" + e.kind() + "' " + EnemyDef.KINDS);
            if (e.health() <= 0 || e.damage() < 0 || e.protection() < 0)
                errors.add("enemies.yaml: " + where + ": precisa de health > 0, damage e protection não negativos");
            if (e.flee() < 0 || e.flee() >= 1 || e.surrender() < 0 || e.surrender() > 1)
                errors.add("enemies.yaml: " + where + ": flee vai de 0 a 1 (exclusive) e surrender de 0 a 1");
            if (e.surrender() > 0 && !e.human())
                warnings.add("enemies.yaml: " + where + ": só humanos se rendem; 'surrender' não tem efeito");
            if (e.guard() < 0 || e.guard() > 1) errors.add("enemies.yaml: " + where + ": guard vai de 0 a 1");
            if (e.courage() < 0 || e.dreadOr() < 0)
                errors.add("enemies.yaml: " + where + ": courage e dread não podem ser negativos");
            for (ItemDef.Stack s : e.lootList()) item("enemies.yaml", where, s.item());
            humans |= e.human();
        }
        if (humans && !db.deeds().containsKey(Combat.EXECUTION_DEED))
            errors.add("deeds.yaml: há inimigos humanos (que se rendem) mas falta o ato '" + Combat.EXECUTION_DEED + "'");
        if (!db.deeds().containsKey(Combat.AGGRESSION_DEED))
            errors.add("deeds.yaml: falta o ato '" + Combat.AGGRESSION_DEED + "' (empurrar um NPC)");
        for (EncounterDef enc : db.encounters().values()) {
            String where = "encontro '" + enc.id() + "'";
            AreaDef area = db.area(enc.area());
            if (area == null) errors.add("encounters.yaml: " + where + ": área inexistente '" + enc.area() + "'");
            for (String spot : enc.spots()) {
                if (area != null && !area.spots().containsKey(spot) && !area.spawns().containsKey(spot))
                    errors.add("encounters.yaml: " + where + ": ponto inexistente '" + enc.area() + "/" + spot + "'");
            }
            if (enc.groups().isEmpty()) errors.add("encounters.yaml: " + where + ": sem inimigos");
            for (EncounterDef.Group g : enc.groups()) {
                if (!db.enemies().containsKey(g.enemy()))
                    errors.add("encounters.yaml: " + where + ": inimigo inexistente '" + g.enemy() + "'");
            }
            if (enc.chance() <= 0 || enc.chance() > 1)
                errors.add("encounters.yaml: " + where + ": chance precisa estar entre 0 (exclusive) e 1");
            if (!enc.once() && enc.cooldown() <= 0)
                errors.add("encounters.yaml: " + where + ": sem 'cooldown' e sem 'once': aconteceria a toda hora");
            condition("encounters.yaml", where, enc.condition());
            effects("encounters.yaml", where, enc.winEffects(), "encontro:" + enc.id());
            effects("encounters.yaml", where, enc.loseEffects(), "encontro:" + enc.id());
            effects("encounters.yaml", where, enc.fleeEffects(), "encontro:" + enc.id());
            for (EncounterDef.Grab g : enc.grabs()) { // D-250
                ItemDef item = db.items().get(g.item());
                item("encounters.yaml", where, g.item());
                if (item != null && !Combat.IMPROVISED.equals(item.category()))
                    errors.add("encounters.yaml: " + where + ": 'grab' com '" + g.item() + "', que não é da categoria '"
                            + Combat.IMPROVISED + "'");
                if (area != null && !area.spots().containsKey(g.at()) && !area.spawns().containsKey(g.at()))
                    errors.add("encounters.yaml: " + where + ": 'grab' num ponto inexistente '" + enc.area() + "/" + g.at() + "'");
            }
            if (enc.brawl()) {
                for (EncounterDef.Group g : enc.groups()) {
                    EnemyDef e = db.enemies().get(g.enemy());
                    if (e != null && !e.human())
                        errors.add("encounters.yaml: " + where + ": briga só com gente; '" + g.enemy() + "' é " + e.kind());
                }
                if (!db.deeds().containsKey(Combat.BLADE_DEED))
                    errors.add("deeds.yaml: falta o ato '" + Combat.BLADE_DEED + "' (sacar arma numa briga)");
            }
        }
        for (ContentDb.AreaEntry e : db.areaEntries().values()) {
            String where = "área '" + e.id() + "'";
            AreaDef area = db.area(e.id());
            for (ContentDb.Exit x : e.exitList()) {
                if (area != null && !area.spots().containsKey(x.spot()))
                    errors.add("areas/areas.yaml: " + where + ": saída num ponto inexistente '" + x.spot() + "'");
                if (x.travel()) continue; // saída de viagem (R1-09): não tem área de destino; as rotas dizem aonde vai
                AreaDef to = db.area(x.to());
                if (to == null) errors.add("areas/areas.yaml: " + where + ": saída para área inexistente '" + x.to() + "'");
                else if (x.spawn() != null && !to.spawns().containsKey(x.spawn()))
                    errors.add("areas/areas.yaml: " + where + ": saída chega a um ponto inexistente '" + x.to() + "/"
                            + x.spawn() + "' (camada spawns)");
            }
            if (e.wakeAt() != null) {
                place("areas/areas.yaml", where + " (wakeAt)", e.wakeAt());
                ContentDb.AreaEntry wake = db.areaEntry(e.wakeAt().substring(0, Math.max(0, e.wakeAt().indexOf('/'))));
                if (wake != null && wake.lethal())
                    errors.add("areas/areas.yaml: " + where + ": acordar numa área letal não faz sentido");
            }
            if (e.finder() != null) {
                npc("areas/areas.yaml", where, e.finder());
                if (!db.facts().containsKey(Simulation.FOUND_FACT))
                    errors.add("facts.yaml: falta o fato '" + Simulation.FOUND_FACT + "' (quem acha o jogador desacordado)");
            }
        }
    }

    /**
     * RF-225 / AT-13: nenhum desfecho de arco pode exigir vencer um combate. Cada desfecho
     * precisa ser alcançável do estágio inicial por caminhos cujas condições não dependam
     * de abater alguém ({@code abatidos.*}) nem de flags de combate ({@code combate*}).
     */
    private void peaceful(ArcDef a) {
        if (a.stage(a.start()) == null) return;
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>(List.of(a.start()));
        while (!queue.isEmpty()) {
            ArcDef.Stage s = a.stage(queue.poll());
            if (s == null || !seen.add(s.id()) || s.terminal()) continue;
            for (ArcDef.Transition t : s.transitions()) if (!needsCombat(t.when())) queue.add(t.to());
            if (s.timeout() != null)
                for (ArcDef.Option o : s.timeout().options()) if (!needsCombat(o.when())) queue.add(o.to());
        }
        for (ArcDef.Stage s : a.stages().values()) {
            if (s.terminal() && !seen.contains(s.id()))
                errors.add(db.arcFile(a.id()) + ": arco '" + a.id() + "': o desfecho '" + s.id()
                        + "' só se alcança vencendo um combate (RF-225)");
        }
    }

    /** A condição só é verdadeira depois de uma vitória em combate? ({@code any} basta que uma saída seja pacífica.) */
    static boolean needsCombat(Condition c) {
        return switch (c) {
            case Condition.All all -> all.of().stream().anyMatch(NarrativeValidator::needsCombat);
            case Condition.Any any -> !any.of().isEmpty() && any.of().stream().allMatch(NarrativeValidator::needsCombat);
            case Condition.Var v -> v.name().startsWith(Combat.KILLS_VAR) && v.min() != null && v.min() > 0;
            case Condition.Flag f -> f.name().startsWith("combate") && f.value();
            default -> false;
        };
    }

    /** Arco com {@code presence}: os ids não falam (diálogo, fala de conversa ambiente). O {@code learn} fica em effects(). */
    private void presencas() {
        for (ArcDef a : db.arcs().values()) {
            if (a.presence() == null) continue;
            String file = db.arcFile(a.id()), arc = "arco '" + a.id() + "' (presença '" + a.presence().nome() + "')";
            for (String id : a.presence().idList()) {
                NpcDef npc = db.npcs().get(id);
                if (npc == null) errors.add(file + ": " + arc + ": NPC inexistente '" + id + "'");
                else if (npc.dialogue() != null)
                    errors.add(file + ": " + arc + ": '" + id + "' tem diálogo ('" + npc.dialogue()
                            + "'), mas uma presença não fala com o jogador");
                for (DialogueDef d : db.dialogues().values())
                    for (DialogueDef.Node n : d.nodes().values())
                        if (id.equals(n.speaker()))
                            errors.add("dialogues/" + d.id() + ".yaml: nó '" + n.id() + "': '" + id
                                    + "' fala, mas é presença do arco '" + a.id() + "'");
                for (AmbientDef amb : db.ambients().values())
                    if (amb.participants().contains(id))
                        errors.add(db.ambientFile(amb.id()) + ": conversa '" + amb.id() + "': '" + id
                                + "' fala, mas é presença do arco '" + a.id() + "'");
            }
        }
    }

    private void npc(String file, String where, String id) {
        if (!db.npcs().containsKey(id)) errors.add(file + ": " + where + ": NPC inexistente '" + id + "'");
    }

    /** RF-123: fato que abre caminho precisa estar ao alcance do jogador por 2 fontes diferentes. */
    private void redundancy() {
        for (Map.Entry<String, Set<String>> e : requiredBy.entrySet()) {
            Set<String> sources = playerSources.getOrDefault(e.getKey(), Set.of());
            if (sources.size() < 2)
                errors.add("facts.yaml: fato '" + e.getKey() + "' destrava ramificação em " + e.getValue()
                        + " mas o jogador só tem " + sources.size() + " fonte(s) para ele " + sources
                        + "; são exigidas 2 (RF-123)");
        }
    }

    /** Mundo: áreas, lugares, regiões, rotas, perigos (ARQUITETURA §2.6). */
    private void mundo() {
        String areasFile = "areas/areas.yaml", lugares = "world/locations.yaml", rotas = "world/routes.yaml";
        for (ContentDb.AreaEntry e : db.areaEntries().values()) {
            String where = "área '" + e.id() + "'";
            if (e.location() == null || e.location().isBlank())
                errors.add(areasFile + ": " + where + " não tem 'location' (todo mapa pertence a um lugar)");
            else if (!db.locations().containsKey(e.location()))
                errors.add(areasFile + ": " + where + ": lugar inexistente '" + e.location() + "' (ver world/locations.yaml)");
        }
        for (etrava.sim.content.RentDef r : db.rents().values()) { // F4-03
            String onde = "rents.yaml: aluguel '" + r.id() + "': ";
            if (!db.origins().containsKey(r.origin())) errors.add(onde + "origem inexistente '" + r.origin() + "'");
            if (r.landlord() != null) npc("rents.yaml", "aluguel '" + r.id() + "'", r.landlord());
            if (db.area(r.room()) == null) errors.add(onde + "área inexistente '" + r.room() + "'");
            else if (!db.area(r.room()).spots().containsKey(r.bed())) errors.add(onde + "ponto da cama inexistente '" + r.bed() + "'");
            if (!db.containers().containsKey(r.chest())) errors.add(onde + "baú inexistente '" + r.chest() + "'");
            if (!db.containers().containsKey(r.street())) errors.add(onde + "contêiner da rua inexistente '" + r.street() + "'");
            if (!db.currencies().containsKey(r.currency())) errors.add(onde + "moeda inexistente '" + r.currency() + "'");
            if (r.price() <= 0) errors.add(onde + "price precisa ser maior que 0");
            if (r.group() != null && !db.groups().containsKey(r.group())) errors.add(onde + "grupo inexistente '" + r.group() + "'");
        }
        for (etrava.sim.content.GroupDef g : db.groups().values()) {
            if (!db.regions().containsKey(g.region()))
                errors.add("world/groups.yaml: grupo '" + g.id() + "': região inexistente '" + g.region() + "'");
            if (g.start() < -100 || g.start() > 100)
                errors.add("world/groups.yaml: grupo '" + g.id() + "': start fora de -100..100");
        }
        for (etrava.sim.content.CalendarDef c : db.calendars().values()) {
            String onde = "world/calendars.yaml: calendário '" + c.id() + "': ";
            if (c.months() == null || c.months().isEmpty()) errors.add(onde + "sem meses");
            else if (c.months().stream().anyMatch(m -> m == null || m.isBlank())) errors.add(onde + "mês sem nome");
            if (c.diasPorMes() < 1) errors.add(onde + "daysPerMonth precisa ser maior que 0");
        }
        for (etrava.sim.content.RegionDef r : db.regions().values()) {
            if (r.calendar() != null && !db.calendars().containsKey(r.calendar()))
                errors.add("world/regions.yaml: região '" + r.id() + "': calendário inexistente '" + r.calendar()
                        + "' (ver world/calendars.yaml)");
            java.util.List<java.util.Map<String, Double>> tabelas = new java.util.ArrayList<>();
            if (r.weather() != null) tabelas.add(r.weather());
            if (r.weatherByDay() != null) for (var d : r.weatherByDay().entrySet()) {
                String quando = "world/regions.yaml: região '" + r.id() + "': weatherByDay '" + d.getKey() + "'";
                if (!etrava.sim.content.ShiftDef.SEMANA.contains(d.getKey())) errors.add(quando + ": dia da semana inválido");
                if (r.weather() == null) errors.add(quando + " sem weather");
                else for (String t : d.getValue().keySet())
                    if (!r.weather().containsKey(t)) errors.add(quando + ": tempo '" + t + "' fora de weather");
                tabelas.add(d.getValue());
            }
            for (var tabela : tabelas) {
                double soma = 0;
                for (var e : tabela.entrySet()) {
                    if (e.getValue() == null || e.getValue() < 0)
                        errors.add("world/regions.yaml: região '" + r.id() + "': clima '" + e.getKey() + "' com chance negativa");
                    else soma += e.getValue();
                }
                if (Math.abs(soma - 1.0) > 1e-6)
                    errors.add("world/regions.yaml: região '" + r.id() + "': as chances do clima somam " + soma + " (devem somar 1)");
            }
            if (!db.currencies().containsKey(r.moedaOuPadrao()))
                errors.add("world/regions.yaml: região '" + r.id() + "': moeda inexistente '" + r.moedaOuPadrao()
                        + "' (ver world/currencies.yaml)");
        }
        for (etrava.sim.content.MerchantDef m : db.merchants().values()) {
            etrava.sim.content.MerchantDef.Exchange x = m.exchange();
            if (x == null) continue;
            if (!db.currencies().containsKey(x.de()) || !db.currencies().containsKey(x.para()) || x.taxa() <= 0)
                errors.add("merchants.yaml: comerciante '" + m.id() + "': câmbio com moeda inexistente ou taxa <= 0");
        }
        for (etrava.sim.content.LocationDef l : db.locations().values()) {
            String where = "lugar '" + l.id() + "'";
            if (l.region() == null || l.region().isBlank())
                errors.add(lugares + ": " + where + " não tem região ('region')");
            else if (!db.regions().containsKey(l.region()))
                errors.add(lugares + ": " + where + ": região inexistente '" + l.region() + "' (ver world/regions.yaml)");
        }
        for (etrava.sim.content.RouteDef r : db.routes().values()) {
            String rota = "rota '" + r.id() + "'";
            if (r.legList().isEmpty()) errors.add(rotas + ": " + rota + " não tem nenhum trecho ('legs')");
            String anterior = null;
            int n = 0;
            for (etrava.sim.content.RouteDef.Leg leg : r.legList()) {
                String where = rota + ", trecho " + (++n);
                place(rotas, where + " (from)", leg.from());
                place(rotas, where + " (to)", leg.to());
                // o trecho parte de uma saída de viagem, ou de onde o anterior chegou
                if (!java.util.Objects.equals(leg.from(), anterior) && !travelExit(leg.from()))
                    errors.add(rotas + ": " + where + ": '" + leg.from()
                            + "' não é uma saída de viagem ('travel: true' em areas/areas.yaml) nem o fim do trecho anterior");
                if (leg.hours() <= 0) errors.add(rotas + ": " + where + ": duração ('hours') precisa ser maior que 0");
                if (leg.danger() != null && !db.dangers().containsKey(leg.danger()))
                    errors.add(rotas + ": " + where + ": perigo inexistente '" + leg.danger() + "' (ver world/dangers.yaml)");
                anterior = leg.to();
            }
        }
        conexo();
        for (etrava.sim.content.DangerDef d : db.dangers().values()) {
            String where = "perigo '" + d.id() + "'";
            if (d.encounterList().isEmpty()) errors.add("world/dangers.yaml: " + where + " não aponta nenhum encontro");
            for (String enc : d.encounterList())
                if (!db.encounters().containsKey(enc))
                    errors.add("world/dangers.yaml: " + where + ": encontro inexistente '" + enc + "' (ver encounters.yaml)");
            if (d.place() == null || db.area(d.place()) == null)
                errors.add("world/dangers.yaml: " + where + ": área inexistente '" + d.place() + "' ('place')");
        }
        for (etrava.sim.content.LocationDef l : db.locations().values()) {
            if (l.start() || l.debug()) continue;
            int melhor = 0;
            for (String f : l.knownFacts()) melhor = Math.max(melhor, playerSources.getOrDefault(f, Set.of()).size());
            if (melhor < 2)
                errors.add(lugares + ": lugar '" + l.id() + "' não é 'start' e o jogador só tem " + melhor
                        + " fonte(s) para saber dele (fatos " + l.knownFacts() + "); são exigidas 2 (RF-123)");
        }
    }

    /** O ponto é uma saída de viagem da sua área? ({@code area/ponto}) */
    private boolean travelExit(String at) {
        String area = areaDe(at);
        ContentDb.AreaEntry entry = area == null ? null : db.areaEntry(area);
        if (entry == null) return false;
        String spot = at.substring(at.indexOf('/') + 1);
        return entry.exitList().stream().anyMatch(x -> x.travel() && spot.equals(x.spot()));
    }

    /** Lugares com área ligados entre si por saída a pé ou por rota formam um só mundo. */
    private void conexo() {
        Map<String, Set<String>> viz = new java.util.TreeMap<>();
        for (ContentDb.AreaEntry e : db.areaEntries().values())
            if (e.location() != null && db.locations().containsKey(e.location())
                    && !db.locations().get(e.location()).debug()) // lugar de console fica fora (D-153)
                viz.computeIfAbsent(e.location(), k -> new TreeSet<>());
        for (ContentDb.AreaEntry e : db.areaEntries().values()) {
            for (ContentDb.Exit x : e.exitList()) if (!x.travel()) liga(viz, e.id(), x.to());
        }
        for (etrava.sim.content.RouteDef r : db.routes().values())
            for (etrava.sim.content.RouteDef.Leg l : r.legList()) liga(viz, areaDe(l.from()), areaDe(l.to()));
        if (viz.size() < 2) return;
        Set<String> visto = new TreeSet<>();
        Deque<String> fila = new ArrayDeque<>(List.of(viz.keySet().iterator().next()));
        while (!fila.isEmpty()) {
            String l = fila.poll();
            if (visto.add(l)) fila.addAll(viz.get(l));
        }
        Set<String> fora = new TreeSet<>(viz.keySet());
        fora.removeAll(visto);
        if (!fora.isEmpty())
            errors.add("world/routes.yaml: o mundo não é conexo: " + fora + " não se liga(m) por saída nem por rota a "
                    + visto);
    }

    private void liga(Map<String, Set<String>> viz, String areaA, String areaB) {
        ContentDb.AreaEntry a = areaA == null ? null : db.areaEntry(areaA), b = areaB == null ? null : db.areaEntry(areaB);
        if (a == null || b == null || a.location() == null || b.location() == null
                || !viz.containsKey(a.location()) || !viz.containsKey(b.location())) return;
        viz.get(a.location()).add(b.location());
        viz.get(b.location()).add(a.location());
    }

    private static String areaDe(String at) {
        int slash = at == null ? -1 : at.indexOf('/');
        return slash <= 0 ? null : at.substring(0, slash);
    }
}
