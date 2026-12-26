package etrava.sim.content;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Definições imutáveis carregadas de {@code content/}. O carregamento é tolerante:
 * o que falha vira uma entrada em {@link #problems()} e o jogo segue; quem decide
 * se isso quebra o build é o validador.
 */
public final class ContentDb {
    private static final Logger LOG = LoggerFactory.getLogger(ContentDb.class);
    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());
    /** A única origem do MVP (PRD 8.4). */
    public static final String ORIGIN_FILE = "origins/pedra_mansa.yaml";
    public static final String TRAVEL_FILE = "world/travel.yaml";
    public static final String ECONOMY_FILE = "economy.yaml";

    /**
     * Entrada de areas/areas.yaml.
     *
     * @param dark   escura de dia e de noite (ruína, porão): só se vê no raio de luz (RF-008)
     * @param lethal perder aqui é morrer de verdade (RF-341)
     * @param exits  saídas: chegar perto do ponto leva a outra área
     * @param wakeAt onde se acorda depois de uma derrota não letal aqui ("area/ponto"); ausente = na própria área
     * @param finder NPC que encontra o jogador desacordado (fica sabendo e lembra); pode faltar
     * @param interior dentro de uma construção: luz própria (lareira, lampião), sem dia e noite lá fora
     * @param place  lugar nomeado a que a área pertence (Covelas, Posto…): entrar a primeira vez anota (RF-007)
     * @param mapPos onde a área fica no mapa ilustrado, de 0 a 1 em cada eixo (RF-385)
     * @param music  faixa de música da área (ID de asset); ausente = a da exploração
     * @param ambience som ambiente da área; o cliente acrescenta {@code .dia}/{@code .noite} se existir
     * @param location ID do lugar (content/world/locations.yaml) a que a área pertence
     */
    public record AreaEntry(String id, String name, String map, boolean dark, boolean lethal, List<Exit> exits,
            String wakeAt, String finder, boolean interior, String place, List<Double> mapPos, String music,
            String ambience, String location) {
        public List<Exit> exitList() { return exits != null ? exits : List.of(); }
        public String displayName() { return name != null ? name : id; }
    }

    /**
     * Saída de uma área: o ponto do mapa e para onde leva (área e ponto de chegada em {@code spawns}).
     * Com {@code when}, só leva enquanto a condição valer (o buraco que se abre, a porta trancada).
     * Com {@code travel}, é uma saída de viagem: abre as rotas em vez de trocar de área.
     */
    /**
     * @param effects aplicados quando o jogador usa a saída: ao trocar de área ou, numa saída de viagem,
     *                ao partir por ela (R3-04: furar o pedágio é atravessar o mato, à vista de quem está perto)
     */
    public record Exit(String spot, String to, String spawn, com.fasterxml.jackson.databind.JsonNode when,
            boolean travel, com.fasterxml.jackson.databind.JsonNode effects) {
        public etrava.sim.rules.Condition condition() { return etrava.sim.rules.Rules.condition(when); }
        public List<etrava.sim.rules.Effect> effectList() { return etrava.sim.rules.Rules.effects(effects); }
    }

    private final Map<String, PropDef> props = new LinkedHashMap<>();
    private final Map<String, AreaDef> areas = new LinkedHashMap<>();
    private final Map<String, AreaEntry> areaEntries = new LinkedHashMap<>();
    private final Map<String, NpcDef> npcs = new LinkedHashMap<>();
    private final Map<String, FactDef> facts = new LinkedHashMap<>();
    private final Map<String, DialogueDef> dialogues = new LinkedHashMap<>();
    private final Map<String, OpeningsDef> openings = new LinkedHashMap<>();
    private final Map<String, AmbientDef> ambients = new LinkedHashMap<>();
    private final Map<String, String> ambientFiles = new LinkedHashMap<>();
    private final Map<String, String> texts = new LinkedHashMap<>();
    private final Map<String, ArcDef> arcs = new LinkedHashMap<>();
    private final Map<String, String> arcFiles = new LinkedHashMap<>();
    private final Map<String, DeedDef> deeds = new LinkedHashMap<>();
    private final Map<String, ChapterDef> chapters = new LinkedHashMap<>();
    private final Map<String, EpilogueDef> epilogues = new LinkedHashMap<>();
    /** R6-02: o texto do balanço da estação, por capítulo; arquivo ausente = sem entrada. */
    private final Map<String, EpilogueDef> balancos = new LinkedHashMap<>();
    private final Map<String, EpilogueDef> fimDaDemo = new LinkedHashMap<>();
    private final Map<String, ItemDef> items = new LinkedHashMap<>();
    private final Map<String, MerchantDef> merchants = new LinkedHashMap<>();
    private final Map<String, JobDef> jobs = new LinkedHashMap<>();
    private final Map<String, RecipeDef> recipes = new LinkedHashMap<>();
    private final Map<String, PracticeDef> practices = new LinkedHashMap<>();
    private final Map<String, GameDef> games = new LinkedHashMap<>();
    private final Map<String, IncidentDef> incidents = new LinkedHashMap<>();
    private final Map<String, AfflictionDef> afflictions = new LinkedHashMap<>();
    private final Map<String, ContainerDef> containers = new LinkedHashMap<>();
    private final Map<String, EnemyDef> enemies = new LinkedHashMap<>();
    private final Map<String, AllyDef> allies = new LinkedHashMap<>();
    private final Map<String, EncounterDef> encounters = new LinkedHashMap<>();
    private SkillsDef skills = SkillsDef.EMPTY;
    private OriginDef origin = OriginDef.EMPTY;
    private final Map<String, OriginDef> origins = new LinkedHashMap<>();
    private final Map<String, RegionDef> regions = new LinkedHashMap<>();
    private final Map<String, CalendarDef> calendars = new LinkedHashMap<>();
    private final Map<String, CurrencyDef> currencies = new LinkedHashMap<>();
    private final Map<String, GroupDef> groups = new LinkedHashMap<>();
    private final Map<String, ShiftDef> shifts = new LinkedHashMap<>();
    private final Map<String, RentDef> rents = new LinkedHashMap<>();
    private final Map<String, LocationDef> locations = new LinkedHashMap<>();
    private final Map<String, RouteDef> routes = new LinkedHashMap<>();
    private final Map<String, DangerDef> dangers = new LinkedHashMap<>();
    private final Map<String, CaravanDef> caravans = new LinkedHashMap<>();
    private final Map<String, NewsDef> news = new LinkedHashMap<>();
    private final Map<String, CrowdDef> crowds = new LinkedHashMap<>();
    private final Map<String, PassanteDef> passantes = new LinkedHashMap<>();
    private final Map<String, FiguraDef> figuras = new LinkedHashMap<>();
    private final Map<String, DetailDef> details = new LinkedHashMap<>();
    private final Map<String, CasaDef> casas = new LinkedHashMap<>();
    private final Map<String, List<DetailDef>> detailsByArea = new LinkedHashMap<>();
    private EconomyDef economy = EconomyDef.PADRAO;
    private TravelDef travel = TravelDef.PADRAO;
    private final List<String> problems = new ArrayList<>();

    public static ContentDb load(Path contentDir) {
        ContentDb db = new ContentDb();
        if (!Files.exists(contentDir.resolve("props.yaml")) && !Files.isDirectory(contentDir.resolve("props"))) {
            db.problem("props.yaml", "não foi possível ler: arquivo ausente");
        }
        db.list(contentDir, "props", new TypeReference<List<PropDef>>() {}, PropDef::id, db.props, "prop");

        Path areasFile = contentDir.resolve("areas/areas.yaml");
        List<AreaEntry> entries = List.of();
        try {
            entries = YAML.readValue(areasFile.toFile(), new TypeReference<List<AreaEntry>>() {});
        } catch (Exception e) {
            db.problem("areas/areas.yaml", "não foi possível ler: " + e.getMessage());
        }
        for (AreaEntry entry : entries) {
            db.areaEntries.put(entry.id(), entry);
            Path map = contentDir.resolve("areas").resolve(entry.map());
            if (!Files.exists(map)) {
                db.problem("areas/areas.yaml", "área '" + entry.id() + "': mapa não encontrado: " + entry.map());
                continue;
            }
            try {
                db.areas.put(entry.id(), TiledMapLoader.load(entry.id(), map));
            } catch (Exception e) {
                db.problem("areas/" + entry.map(), "não foi possível ler: " + e.getMessage());
            }
        }
        db.loadNpcs(contentDir.resolve("npcs"));
        db.loadNarrative(contentDir);
        db.loadWorld(contentDir);
        db.loadMap(contentDir);
        db.loadEconomy(contentDir);
        db.loadDetails(contentDir);
        db.list(contentDir, "enemies", new TypeReference<List<EnemyDef>>() {}, EnemyDef::id, db.enemies, "inimigo");
        db.list(contentDir, "allies", new TypeReference<List<AllyDef>>() {}, AllyDef::id, db.allies, "aliado");
        db.list(contentDir, "encounters", new TypeReference<List<EncounterDef>>() {}, EncounterDef::id,
                db.encounters, "encontro");
        for (String p : db.problems) LOG.warn("Conteúdo: {}", p);
        return db;
    }

    /** Um arquivo por NPC em content/npcs/, lidos em ordem alfabética (ordem estável = determinismo). */
    private void loadNpcs(Path dir) {
        if (!Files.isDirectory(dir)) return;
        List<Path> files;
        try (java.util.stream.Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".yaml")).sorted().toList();
        } catch (java.io.IOException e) {
            problem("npcs", "não foi possível listar: " + e.getMessage());
            return;
        }
        for (Path file : files) {
            String name = "npcs/" + file.getFileName();
            try {
                NpcDef def = YAML.readValue(file.toFile(), NpcDef.class);
                if (def == null || def.id() == null) problem(name, "NPC sem id");
                else if (npcs.put(def.id(), def) != null) problem(name, "NPC duplicado: " + def.id());
            } catch (Exception e) {
                problem(name, "não foi possível ler: " + e.getMessage());
            }
        }
    }

    /** Fatos, diálogos e conversas ambientes. Pastas ausentes são só conteúdo que ainda não existe. */
    private void loadNarrative(Path contentDir) {
        list(contentDir, "facts", new TypeReference<List<FactDef>>() {}, FactDef::id, facts, "fato");
        Path textsFile = contentDir.resolve("textos.yaml");
        if (Files.exists(textsFile)) {
            try {
                Map<String, String> map = YAML.readValue(textsFile.toFile(), new TypeReference<Map<String, String>>() {});
                if (map != null) texts.putAll(map);
            } catch (Exception e) {
                problem("textos.yaml", "não foi possível ler: " + e.getMessage());
            }
        }
        for (Path file : yamlFiles(contentDir.resolve("dialogues"), "dialogues")) {
            String name = "dialogues/" + file.getFileName();
            try {
                DialogueDef def = DialogueDef.parse(YAML.readTree(file.toFile()));
                if (dialogues.put(def.id(), def) != null) problem(name, "diálogo duplicado: " + def.id());
            } catch (Exception e) {
                problem(name, "não foi possível ler: " + e.getMessage());
            }
        }
        for (Path file : yamlFiles(contentDir.resolve("openings"), "openings")) {
            String name = "openings/" + file.getFileName();
            try {
                OpeningsDef def = OpeningsDef.parse(YAML.readTree(file.toFile()));
                if (openings.put(def.npc(), def) != null) problem(name, "aberturas duplicadas: " + def.npc());
            } catch (Exception e) {
                problem(name, "não foi possível ler: " + e.getMessage());
            }
        }
        for (Path file : yamlFiles(contentDir.resolve("ambient"), "ambient")) {
            String name = "ambient/" + file.getFileName();
            try {
                for (com.fasterxml.jackson.databind.JsonNode n : YAML.readTree(file.toFile())) {
                    AmbientDef def = AmbientDef.parse(n);
                    if (ambients.put(def.id(), def) != null) problem(name, "conversa duplicada: " + def.id());
                    ambientFiles.put(def.id(), name);
                }
            } catch (Exception e) {
                problem(name, "não foi possível ler: " + e.getMessage());
            }
        }
    }

    /** Arcos de mundo, atos e epílogo. Um arquivo de arcos pode trazer um arco ou uma lista deles. */
    private void loadWorld(Path contentDir) {
        for (Path file : yamlFiles(contentDir.resolve("arcs"), "arcs")) {
            String name = "arcs/" + file.getFileName();
            try {
                com.fasterxml.jackson.databind.JsonNode root = YAML.readTree(file.toFile());
                for (com.fasterxml.jackson.databind.JsonNode n : root.isArray() ? root : List.of(root)) {
                    ArcDef def = ArcDef.parse(n);
                    if (arcs.put(def.id(), def) != null) problem(name, "arco duplicado: " + def.id());
                    arcFiles.put(def.id(), name);
                }
            } catch (Exception e) {
                problem(name, "não foi possível ler: " + e.getMessage());
            }
        }
        list(contentDir, "deeds", new TypeReference<List<DeedDef>>() {}, DeedDef::id, deeds, "ato");
        list(contentDir, "chapters", new TypeReference<List<ChapterDef>>() {}, ChapterDef::id, chapters, "capítulo");
        for (ChapterDef cap : chapters.values()) {
            if (cap.balancoACadaDias() > 0) {
                Path balancoFile = contentDir.resolve(cap.arquivoDoBalanco());
                if (Files.exists(balancoFile)) {
                    try {
                        balancos.put(cap.id(), EpilogueDef.parse(YAML.readTree(balancoFile.toFile())));
                    } catch (Exception e) {
                        problem(cap.arquivoDoBalanco(), "não foi possível ler: " + e.getMessage());
                    }
                }
            }
            if (cap.fimDaDemoDia() > 0) { // etapa 7 da demo
                Path fimFile = contentDir.resolve(cap.arquivoDoFimDaDemo());
                if (!Files.exists(fimFile)) problem("chapters.yaml", "capítulo '" + cap.id() + "': fim da demo não encontrado: " + cap.arquivoDoFimDaDemo());
                else try {
                    fimDaDemo.put(cap.id(), EpilogueDef.parse(YAML.readTree(fimFile.toFile())));
                } catch (Exception e) {
                    problem(cap.arquivoDoFimDaDemo(), "não foi possível ler: " + e.getMessage());
                }
            }
            if (cap.epilogue() == null) continue;
            Path epilogueFile = contentDir.resolve(cap.epilogue());
            if (!Files.exists(epilogueFile)) {
                problem("chapters.yaml", "capítulo '" + cap.id() + "': epílogo não encontrado: " + cap.epilogue());
                continue;
            }
            try {
                epilogues.put(cap.id(), EpilogueDef.parse(YAML.readTree(epilogueFile.toFile())));
            } catch (Exception e) {
                problem(cap.epilogue(), "não foi possível ler: " + e.getMessage());
            }
        }
    }

    /** Regiões, lugares, rotas, perigos e números da viagem (content/world/). Arquivo ausente = lista vazia. */
    private void loadMap(Path contentDir) {
        list(contentDir, "world/currencies", new TypeReference<List<CurrencyDef>>() {}, CurrencyDef::id, currencies, "moeda");
        list(contentDir, "rents", new TypeReference<List<RentDef>>() {}, RentDef::id, rents, "aluguel");
        list(contentDir, "world/groups", new TypeReference<List<GroupDef>>() {}, GroupDef::id, groups, "grupo");
        list(contentDir, "world/calendars", new TypeReference<List<CalendarDef>>() {}, CalendarDef::id, calendars, "calendário");
        list(contentDir, "world/regions", new TypeReference<List<RegionDef>>() {}, RegionDef::id, regions, "região");
        list(contentDir, "world/locations", new TypeReference<List<LocationDef>>() {}, LocationDef::id, locations,
                "lugar");
        list(contentDir, "world/routes", new TypeReference<List<RouteDef>>() {}, RouteDef::id, routes, "rota");
        list(contentDir, "world/dangers", new TypeReference<List<DangerDef>>() {}, DangerDef::id, dangers, "perigo");
        list(contentDir, "world/caravans", new TypeReference<List<CaravanDef>>() {}, CaravanDef::id, caravans,
                "caravana");
        list(contentDir, "crowds", new TypeReference<List<CrowdDef>>() {}, c -> c.area() + "@" + c.de() + (c.especial() ? "@" + c.dias() + c.tempo() : ""), crowds,
                "faixa de multidão");
        list(contentDir, "passantes", new TypeReference<List<PassanteDef>>() {}, PassanteDef::id, passantes,
                "frases de passante");
        list(contentDir, "figuras", new TypeReference<List<FiguraDef>>() {}, FiguraDef::id, figuras, "figura");
        list(contentDir, "casas", new TypeReference<List<CasaDef>>() {}, CasaDef::id, casas, "casa");
        list(contentDir, "world/news", new TypeReference<List<NewsDef>>() {}, NewsDef::id, news, "correio");
        Path travelFile = contentDir.resolve(TRAVEL_FILE);
        if (Files.exists(travelFile)) {
            try {
                TravelDef lido = YAML.readValue(travelFile.toFile(), TravelDef.class);
                if (lido != null) travel = lido;
            } catch (Exception e) {
                problem(TRAVEL_FILE, "não foi possível ler: " + e.getMessage());
            }
        }
    }

    /** Itens, comerciantes, trabalhos, contêineres, habilidades e a origem (M5). Arquivo ausente = lista vazia. */
    /** O que se examina no mapa (D-227): cada um vira um diálogo narrado e, se traz um objeto, um prop a mais na área. */
    private void loadDetails(Path contentDir) {
        list(contentDir, "details", new TypeReference<List<DetailDef>>() {}, DetailDef::id, details, "detalhe");
        String pista = text("detalhe.pista", "Há mais alguma coisa aqui. Você olha e não acha o quê.");
        Map<String, List<PropPlacement>> aMais = new LinkedHashMap<>();
        for (DetailDef d : details.values()) {
            AreaDef area = areas.get(d.area());
            double[] p = d.ponto(area);
            if (p == null) {
                problem("details", "detalhe '" + d.id() + "': área ou ponto inexistente: " + d.area() + " " + d.at());
                continue;
            }
            if (d.prop() != null) aMais.computeIfAbsent(d.area(), k -> new ArrayList<>()).add(new PropPlacement(d.prop(), null, p[0], p[1], 0));
            if (!d.examinavel()) continue;
            try {
                dialogues.put(d.dialogo(), d.conversa(pista));
                detailsByArea.computeIfAbsent(d.area(), k -> new ArrayList<>()).add(d);
            } catch (Exception e) {
                problem("details", "detalhe '" + d.id() + "': " + e.getMessage());
            }
        }
        aMais.forEach((id, novos) -> {
            AreaDef a = areas.get(id);
            List<PropPlacement> todos = new ArrayList<>(a.props());
            todos.addAll(novos);
            areas.put(id, new AreaDef(a.id(), a.width(), a.height(), a.terrain(), a.collision(), List.copyOf(todos), a.spots(), a.spawns()));
        });
    }

    private void loadEconomy(Path contentDir) {
        list(contentDir, "items", new TypeReference<List<ItemDef>>() {}, ItemDef::id, items, "item");
        list(contentDir, "merchants", new TypeReference<List<MerchantDef>>() {}, MerchantDef::id, merchants,
                "comerciante");
        list(contentDir, "jobs", new TypeReference<List<JobDef>>() {}, JobDef::id, jobs, "trabalho");
        list(contentDir, "shifts", new TypeReference<List<ShiftDef>>() {}, ShiftDef::id, shifts, "turno");
        list(contentDir, "recipes", new TypeReference<List<RecipeDef>>() {}, RecipeDef::id, recipes, "receita");
        list(contentDir, "practices", new TypeReference<List<PracticeDef>>() {}, PracticeDef::id, practices, "prática");
        list(contentDir, "games", new TypeReference<List<GameDef>>() {}, GameDef::npc, games, "jogador de dados");
        list(contentDir, "incidents", new TypeReference<List<IncidentDef>>() {}, IncidentDef::id, incidents, "imprevisto");
        list(contentDir, "afflictions", new TypeReference<List<AfflictionDef>>() {}, AfflictionDef::id, afflictions,
                "aflição");
        list(contentDir, "containers", new TypeReference<List<ContainerDef>>() {}, ContainerDef::id, containers,
                "contêiner");
        Path economyFile = contentDir.resolve(ECONOMY_FILE);
        if (Files.exists(economyFile)) {
            try {
                EconomyDef lido = YAML.readValue(economyFile.toFile(), EconomyDef.class);
                if (lido != null) economy = lido;
            } catch (Exception e) {
                problem(ECONOMY_FILE, "não foi possível ler: " + e.getMessage());
            }
        }
        Path skillsFile = contentDir.resolve("skills.yaml");
        if (Files.exists(skillsFile)) {
            try {
                skills = YAML.readValue(skillsFile.toFile(), SkillsDef.class);
            } catch (Exception e) {
                problem("skills.yaml", "não foi possível ler: " + e.getMessage());
            }
        }
        Path originsDir = contentDir.resolve("origins");
        if (Files.isDirectory(originsDir)) {
            List<Path> arquivos = new ArrayList<>();
            try (java.util.stream.Stream<Path> st = Files.list(originsDir)) {
                st.filter(p -> p.getFileName().toString().endsWith(".yaml")).sorted().forEach(arquivos::add);
            } catch (java.io.IOException e) {
                problem("origins", "não foi possível listar: " + e.getMessage());
            }
            for (Path arquivo : arquivos) {
                String nome = "origins/" + arquivo.getFileName();
                try {
                    OriginDef o = YAML.readValue(arquivo.toFile(), OriginDef.class);
                    if (origins.containsKey(o.id())) problem(nome, "origem '" + o.id() + "' repetida");
                    else origins.put(o.id(), o);
                } catch (Exception e) {
                    problem(nome, "não foi possível ler: " + e.getMessage());
                }
            }
            if (origins.get(OriginDef.PADRAO) != null) origin = origins.get(OriginDef.PADRAO);
        }
    }

    /**
     * Lista única em arquivo ou pasta: soma content/&lt;lista&gt;.yaml (se existir) e content/&lt;lista&gt;/*.yaml
     * (se existir), em ordem de nome de arquivo. ID repetido vira problema apontando os dois arquivos.
     */
    private <T> void list(Path contentDir, String name, TypeReference<List<T>> type,
            java.util.function.Function<T, String> id, Map<String, T> into, String what) {
        Map<String, String> origem = new LinkedHashMap<>();
        Path unico = contentDir.resolve(name + ".yaml");
        if (Files.exists(unico)) lerLista(unico, name + ".yaml", type, id, into, what, origem);
        for (Path arquivo : yamlFiles(contentDir.resolve(name), name)) {
            lerLista(arquivo, name + "/" + arquivo.getFileName(), type, id, into, what, origem);
        }
    }

    private <T> void lerLista(Path path, String file, TypeReference<List<T>> type,
            java.util.function.Function<T, String> id, Map<String, T> into, String what, Map<String, String> origem) {
        try {
            List<T> list = YAML.readValue(path.toFile(), type);
            for (T t : list == null ? List.<T>of() : list) {
                String chave = id.apply(t);
                if (chave == null) problem(file, what + " sem id");
                else if (into.containsKey(chave)) {
                    problem(file, what + " duplicado: " + chave + " (já definido em " + origem.get(chave) + ")");
                } else {
                    into.put(chave, t);
                    origem.put(chave, file);
                }
            }
        } catch (Exception e) {
            problem(file, "não foi possível ler: " + e.getMessage());
        }
    }

    private List<Path> yamlFiles(Path dir, String label) {
        if (!Files.isDirectory(dir)) return List.of();
        try (java.util.stream.Stream<Path> stream = Files.list(dir)) {
            return stream.filter(p -> p.getFileName().toString().endsWith(".yaml")).sorted().toList();
        } catch (java.io.IOException e) {
            problem(label, "não foi possível listar: " + e.getMessage());
            return List.of();
        }
    }

    private void problem(String file, String message) {
        problems.add(file + ": " + message);
    }

    public Map<String, PropDef> props() { return props; }
    public Map<String, AreaDef> areas() { return areas; }
    public AreaEntry areaEntry(String id) { return areaEntries.get(id); }
    public AreaDef area(String id) { return areas.get(id); }
    public Map<String, NpcDef> npcs() { return npcs; }
    public Map<String, FactDef> facts() { return facts; }
    /** Texto avulso de content/textos.yaml (falas genéricas, rótulos); usa o padrão se faltar. */
    public String text(String key, String fallback) { return texts.getOrDefault(key, fallback); }
    /** Aberturas de conversa, por NPC. */
    public Map<String, OpeningsDef> openings() { return openings; }
    public Map<String, DialogueDef> dialogues() { return dialogues; }
    public Map<String, AmbientDef> ambients() { return ambients; }
    /** Arquivo em que uma conversa ambiente foi definida, para mensagens do validador. */
    public String ambientFile(String id) { return ambientFiles.getOrDefault(id, "ambient"); }
    public Map<String, ArcDef> arcs() { return arcs; }
    /** Arquivo em que um arco foi definido, para mensagens do validador. */
    public String arcFile(String id) { return arcFiles.getOrDefault(id, "arcs"); }
    public Map<String, DeedDef> deeds() { return deeds; }
    /** O ato cujo rumor é este fato, ou null. */
    public DeedDef deedByFact(String factId) {
        for (DeedDef d : deeds.values()) if (factId.equals(d.fact())) return d;
        return null;
    }
    /** Capítulos (content/chapters.yaml), na ordem do arquivo. */
    public Map<String, ChapterDef> chapters() { return chapters; }
    /** Epílogo de um capítulo, ou null se o capítulo não tiver um. */
    public EpilogueDef epilogue(String capId) { return epilogues.get(capId); }
    /** Epílogo do Capítulo I, ou null se o conteúdo não tiver um. */
    /** O balanço da estação do capítulo (R6-02), ou nulo se o arquivo não existe. */
    public EpilogueDef balanco(String capId) { return balancos.get(capId); }
    /** Etapa 7 da demo: o epílogo do fim da demo do capítulo, ou null. */
    public EpilogueDef fimDaDemo(String capId) { return fimDaDemo.get(capId); }

    public EpilogueDef epilogue() { return epilogue(ChapterDef.CAP1); }
    /** Arquivo do epílogo de um capítulo (para mensagens do validador); "chapters.yaml" se não declarar. */
    public String epilogueFile(String capId) {
        ChapterDef cap = chapters.get(capId);
        return cap != null && cap.epilogue() != null ? cap.epilogue() : "chapters.yaml";
    }
    /** A definição do prop posicionado no mapa com esta chave, ou null se a chave não existe. */
    public PropDef keyedProp(String key) {
        for (AreaDef area : areas.values()) {
            for (PropPlacement p : area.props()) if (key.equals(p.key())) return props.get(p.propId());
        }
        return null;
    }
    public Map<String, ItemDef> items() { return items; }
    public Map<String, MerchantDef> merchants() { return merchants; }
    /** O comércio que este NPC atende, ou null. */
    public MerchantDef merchantOf(String npcId) {
        for (MerchantDef m : merchants.values()) if (npcId.equals(m.npc())) return m;
        return null;
    }
    public Map<String, JobDef> jobs() { return jobs; }
    /** Turnos com cota (content/shifts, F4-02). */
    public Map<String, ShiftDef> shifts() { return shifts; }

    /** Receitas de oficina (content/recipes.yaml, F4-05). */
    public Map<String, RecipeDef> recipes() { return recipes; }

    /** Práticas do sobrenatural (content/practices.yaml, S1-01). */
    public Map<String, PracticeDef> practices() { return practices; }

    /** Quem joga Mentira, por NPC (content/games.yaml, D-226). */
    public Map<String, GameDef> games() { return games; }

    /** Imprevistos do trabalho (content/incidents.yaml, D-226). */
    public Map<String, IncidentDef> incidents() { return incidents; }

    /** Aflições (content/afflictions.yaml, S1-01). */
    public Map<String, AfflictionDef> afflictions() { return afflictions; }
    public Map<String, ContainerDef> containers() { return containers; }
    public SkillsDef skills() { return skills; }
    /** Comunidades que têm ao menos um NPC (para relatórios de reputação). */
    public java.util.Set<String> factionsInUse() {
        java.util.Set<String> set = new java.util.TreeSet<>();
        for (NpcDef n : npcs.values()) if (n.faction() != null) set.add(n.faction());
        return set;
    }
    public OriginDef origin() { return origin; }
    /** Todas as origens (content/origins/*.yaml), por id, na ordem dos arquivos. */
    public Map<String, OriginDef> origins() { return origins; }
    /** A origem pelo id; a padrão se o id não existir (save de conteúdo que sumiu). */
    public OriginDef origin(String id) { OriginDef o = id == null ? null : origins.get(id); return o != null ? o : origin; }
    /** Tipos de inimigo (M6). */
    public Map<String, EnemyDef> enemies() { return enemies; }

    /** Fichas de combate dos aliados (content/allies.yaml); vazio se o arquivo faltar. */
    public Map<String, AllyDef> allies() { return allies; }
    /** Encontros por área (M6). */
    public Map<String, EncounterDef> encounters() { return encounters; }
    /** Regiões do mundo (content/world/regions). */
    public Map<String, RegionDef> regions() { return regions; }

    /** Calendários por cultura (world/calendars.yaml, F6-01). */
    public Map<String, CalendarDef> calendars() { return calendars; }

    /** Aluguéis (content/rents.yaml, F4-03). */
    public Map<String, RentDef> rents() { return rents; }
    /** Grupos com reputação guardada (content/world/groups, F4-01). */
    public Map<String, GroupDef> groups() { return groups; }
    /** Moedas do mundo (content/world/currencies). */
    public Map<String, DetailDef> details() { return details; }
    /** O que se examina numa área, na ordem dos arquivos. */
    public List<DetailDef> details(String area) { return detailsByArea.getOrDefault(area, List.of()); }
    public Map<String, CurrencyDef> currencies() { return currencies; }
    /** Lugares nomeados (content/world/locations). */
    public Map<String, LocationDef> locations() { return locations; }
    /** Rotas de viagem (content/world/routes). */
    public Map<String, RouteDef> routes() { return routes; }
    /** Perigos de estrada (content/world/dangers). */
    public Map<String, DangerDef> dangers() { return dangers; }
    /** Correio entre regiões (content/world/news.yaml), por {@code de->para}. */
    public Map<String, NewsDef> news() { return news; }

    /** Faixas de multidão por área e hora (content/crowds.yaml), chave {@code area@de}. */
    public Map<String, CrowdDef> crowds() { return crowds; }

    /** Frases soltas dos figurantes por área e hora (content/passantes.yaml). */
    public Map<String, PassanteDef> passantes() { return passantes; }

    /** Quem é cada aparência de figurante (content/figuras.yaml, D-240). */
    public Map<String, FiguraDef> figuras() { return figuras; }

    /** Casas de gente (content/casas.yaml, D-239). */
    public Map<String, CasaDef> casas() { return casas; }
    /** A casa cujo interior é esta área, ou null. */
    public CasaDef casaDaArea(String area) {
        for (CasaDef c : casas.values()) if (area != null && area.equals(c.area())) return c;
        return null;
    }
    /** A casa cuja porta é este ponto desta área, ou null. */
    public CasaDef casaDaPorta(String area, String ponto) {
        for (CasaDef c : casas.values()) if (c.porta().equals(area + "/" + ponto)) return c;
        return null;
    }

    /** Caravanas (content/world/caravans). */
    public Map<String, CaravanDef> caravans() { return caravans; }
    /** Números da economia de rota (content/economy.yaml); o padrão (k = 0) se o arquivo faltar. */
    public EconomyDef economy() { return economy; }
    /** Números da viagem (content/world/travel.yaml); o padrão se o arquivo faltar. */
    public TravelDef travel() { return travel; }
    /** Áreas declaradas em areas.yaml (com ou sem mapa carregado). */
    public Map<String, AreaEntry> areaEntries() { return areaEntries; }
    /** Problemas encontrados durante o carregamento (arquivo: mensagem). */
    public List<String> problems() { return problems; }
}
