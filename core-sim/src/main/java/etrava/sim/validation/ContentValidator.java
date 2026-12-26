package etrava.sim.validation;

import etrava.sim.content.AreaDef;
import etrava.sim.content.AssetManifest;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.content.PropDef;
import etrava.sim.content.PropPlacement;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Validador de conteúdo (RF-442). Cada problema aponta arquivo e item.
 * Cobre props, áreas, agendas e referências a assets; as regras narrativas
 * (fontes de fatos, camadas de verdade, desfecho padrão de arcos, epílogo)
 * ficam no {@code NarrativeValidator}.
 */
public final class ContentValidator {
    /** Erros quebram o build; avisos não (ex.: asset no manifesto mas ainda sem arquivo). */
    public record Report(List<String> errors, List<String> warnings) {
        public boolean ok() { return errors.isEmpty(); }
    }

    private ContentValidator() {}

    /** Só o conteúdo, sem conferir assets. */
    public static List<String> validate(Path contentDir) {
        return validate(ContentDb.load(contentDir));
    }

    public static List<String> validate(ContentDb db) {
        return validate(db, new ArrayList<>());
    }

    private static List<String> validate(ContentDb db, List<String> warnings) {
        List<String> problems = new ArrayList<>(db.problems());
        if (db.areas().isEmpty()) problems.add("areas/areas.yaml: nenhuma área carregada");
        java.util.Map<String, String> keyProp = new java.util.HashMap<>();

        for (AreaDef area : db.areas().values()) {
            String file = "areas/" + db.areaEntry(area.id()).map();
            for (PropPlacement p : area.props()) {
                PropDef def = db.props().get(p.propId());
                if (def == null)
                    problems.add(file + ": prop inexistente '" + p.propId() + "' em ("
                            + fmt(p.x()) + ", " + fmt(p.y()) + ")");
                else if (p.key() != null && def.stateMap().isEmpty())
                    problems.add(file + ": o prop '" + p.propId() + "' tem a chave '" + p.key()
                            + "' mas não declara variantes ('states') em props.yaml");
                // vários objetos podem dividir uma chave (uma fileira de estacas), desde que sejam do mesmo tipo
                if (p.key() != null) {
                    String first = keyProp.putIfAbsent(p.key(), p.propId());
                    if (first != null && !first.equals(p.propId()))
                        problems.add(file + ": a chave '" + p.key() + "' é usada por props diferentes ('" + first
                                + "' e '" + p.propId() + "')");
                }
            }
            NavGrid nav = area.buildNavGrid(db.props());
            checkPoints(problems, file, "spawn", area.spawns(), nav);
            // sem o ponto 'jogador', quem entra sem ponto de chegada cai no centro do mapa (TrocaDeArea; D-234)
            if (!area.spawns().containsKey(AreaDef.PLAYER_SPAWN) && nav.isBlockedAt(area.width() / 2.0, area.height() / 2.0))
                problems.add(file + ": sem spawn '" + AreaDef.PLAYER_SPAWN + "' e com o centro do mapa bloqueado");
            checkPoints(problems, file, "ponto", area.spots(), nav);
        }
        for (NpcDef npc : db.npcs().values()) checkNpc(problems, db, npc);
        for (etrava.sim.content.CasaDef casa : db.casas().values()) checkCasa(problems, db, casa);
        java.util.Set<String> frasesDePassante = new java.util.HashSet<>();
        for (etrava.sim.content.PassanteDef pd : db.passantes().values()) {
            String file = "passantes.yaml (" + pd.id() + ")";
            if (pd.areaList().isEmpty()) problems.add(file + ": sem áreas");
            for (String a : pd.areaList()) if (db.area(a) == null) problems.add(file + ": área inexistente '" + a + "'");
            if ((pd.de() == null) != (pd.ate() == null)) problems.add(file + ": 'de' e 'ate' andam juntos");
            if (pd.falaList().isEmpty()) problems.add(file + ": sem falas");
            for (String q : pd.quemList()) if (!etrava.sim.content.FiguraDef.TIPOS.contains(q)) problems.add(file + ": tipo desconhecido '" + q + "'");
            if (pd.quemList().contains(etrava.sim.content.FiguraDef.JOVEM) && pd.quemList().size() > 1)
                problems.add(file + ": fala de jovem não se divide com adulto (D-240)");
            if (pd.daVez() < 1 || pd.daVez() > etrava.sim.content.PassanteDef.VEZES) problems.add(file + ": 'vez' vai de 1 a 3");
            if (pd.when() != null) {
                if (pd.when().toString().matches(".*\"(chance|roll)\".*")) problems.add(file + ": 'when' de passante não sorteia nem testa");
            }
            for (String f : pd.falaList()) {
                if (f.split("[.!?…]+(\\s+|$)").length > 2) problems.add(file + ": fala de passante com mais de 2 frases: \"" + f + "\"");
                if (!frasesDePassante.add(f.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip()))
                    problems.add(file + ": fala repetida: \"" + f + "\"");
            }
        }
        for (etrava.sim.content.FiguraDef f : db.figuras().values()) for (String t : f.tipoList())
            if (!etrava.sim.content.FiguraDef.TIPOS.contains(t)) problems.add("figuras.yaml (" + f.id() + "): tipo desconhecido '" + t + "'");
        for (etrava.sim.content.CrowdDef c : db.crowds().values()) {
            String file = "crowds.yaml (" + c.area() + " " + c.de() + "-" + c.ate() + ")";
            java.util.List<String> aparencias = new java.util.ArrayList<>(c.aparenciaList());
            for (var parada : c.paradaList()) if (parada.aparencias() != null) aparencias.addAll(parada.aparencias());
            for (String a : aparencias) if (!db.figuras().containsKey(a)) // sem ficha, um menor diria fala de adulto
                problems.add(file + ": '" + a + "' não está em figuras.yaml");
            AreaDef area = db.area(c.area());
            if (area == null) {
                problems.add(file + ": área inexistente '" + c.area() + "'");
                continue;
            }
            if (c.quantos() < 0) problems.add(file + ": quantos negativo");
            if (c.dias() != null) for (String d : c.dias())
                if (!etrava.sim.content.ShiftDef.SEMANA.contains(d)) problems.add(file + ": dia da semana inválido '" + d + "'");
            var regiao = etrava.sim.world.Clima.regiaoDaArea(db, c.area());
            if (c.tempo() != null) for (String t : c.tempo())
                if (regiao == null || regiao.weather() == null || !regiao.weather().containsKey(t))
                    problems.add(file + ": a região não tem o tempo '" + t + "'");
            if (c.de() < 0 || c.de() > 23 || c.ate() < 0 || c.ate() > 24) problems.add(file + ": hora fora de 0 a 24");
            if (c.quantos() > 0 && c.rotaList().isEmpty()) problems.add(file + ": sem rotas");
            if (c.quantos() > 0 && c.aparenciaList().isEmpty()) problems.add(file + ": sem aparências");
            for (List<String> rota : c.rotaList()) {
                if (rota == null || rota.size() < 2) {
                    problems.add(file + ": rota precisa de pelo menos dois pontos: " + rota);
                    continue;
                }
                for (String ponto : rota)
                    if (!area.spots().containsKey(ponto))
                        problems.add(file + ": ponto inexistente '" + ponto + "' em " + c.area());
            }
            if (c.parados() > 0 && c.saidaList().isEmpty()) problems.add(file + ": paradas sem 'saidas' nem rotas");
            if (c.parados() > 0 && c.aparenciaList().isEmpty()) problems.add(file + ": sem aparências");
            List<String> citados = new java.util.ArrayList<>(c.saidaList());
            for (etrava.sim.content.CrowdDef.Parada p : c.paradaList()) {
                citados.add(p.ponto());
                if (p.olhar() != null) citados.add(p.olhar());
                if (!etrava.sim.content.CrowdDef.Parada.JEITOS.contains(p.modo()))
                    problems.add(file + ": jeito desconhecido '" + p.jeito() + "' em " + p.ponto());
                if (!"roda".equals(p.modo()) && p.olhar() == null)
                    problems.add(file + ": " + p.modo() + " em " + p.ponto() + " precisa de 'olhar'");
                if (p.quantos() < 1) problems.add(file + ": parada vazia em " + p.ponto());
            }
            for (String ponto : citados)
                if (!area.spots().containsKey(ponto))
                    problems.add(file + ": ponto inexistente '" + ponto + "' em " + c.area());
        }
        NarrativeValidator.validate(db, problems, warnings);
        return problems;
    }

    /** Conteúdo + assets: todo ID de asset citado precisa existir no manifesto. */
    public static Report validate(Path contentDir, Path assetsDir) {
        ContentDb db = ContentDb.load(contentDir);
        AssetManifest manifest = AssetManifest.load(assetsDir);
        List<String> warnings = new ArrayList<>();
        List<String> errors = validate(db, warnings);
        errors.addAll(manifest.problems());
        errors.addAll(creditosFaltando(contentDir, manifest.entries().values()));

        for (PropDef prop : db.props().values()) {
            if (prop.stateMap().isEmpty())
                requireAsset(errors, manifest, "props.yaml", "prop '" + prop.id() + "'", prop.spriteId());
            for (Map.Entry<String, String> state : prop.stateMap().entrySet()) {
                requireAsset(errors, manifest, "props.yaml",
                        "prop '" + prop.id() + "', variante '" + state.getKey() + "'", state.getValue());
            }
        }
        requireAsset(errors, manifest, "(jogador)", "personagem do jogador", World.PLAYER_SPRITE);
        for (etrava.sim.content.OriginDef origem : db.origins().values()) {
            String arquivo = "origins/" + origem.id() + ".yaml";
            requireAsset(errors, manifest, arquivo, "sprite da origem '" + origem.id() + "'", origem.spriteOuPadrao());
            if (origem.portrait() != null)
                requireAsset(errors, manifest, arquivo, "retrato da origem '" + origem.id() + "'", origem.portrait());
        }
        for (etrava.sim.content.EnemyDef enemy : db.enemies().values())
            requireAsset(errors, manifest, "enemies.yaml", "inimigo '" + enemy.id() + "'", enemy.spriteId());
        for (AreaDef area : db.areas().values()) {
            String file = "areas/" + db.areaEntry(area.id()).map();
            for (String terrain : area.terrainsUsed()) {
                requireAsset(errors, manifest, file, "terreno '" + terrain + "'", "tile." + terrain);
            }
        }
        for (NpcDef npc : db.npcs().values()) {
            String file = "npcs/" + npc.id() + ".yaml";
            if (npc.sprite() == null) errors.add(file + ": NPC sem sprite");
            else requireAsset(errors, manifest, file, "NPC '" + npc.id() + "'", npc.sprite());
            if (npc.dialogue() != null) {
                requireAsset(errors, manifest, file, "retrato do NPC '" + npc.id() + "'", npc.portraitId());
            }
        }
        // F3-03: aparência de figurante ausente do manifesto é só aviso (a arte vem de outro cartão; o jogo usa placeholder)
        java.util.Set<String> semAparencia = new java.util.TreeSet<>();
        for (etrava.sim.content.CrowdDef c : db.crowds().values())
            for (String id : c.aparenciaList()) if (!manifest.has(id)) semAparencia.add(id);
        for (String id : semAparencia)
            warnings.add("crowds.yaml: aparência '" + id + "' ainda não está no manifesto — o jogo usa placeholder");
        for (AssetManifest.Entry entry : manifest.entries().values()) {
            for (String f : entry.allFiles()) {
                if (!Files.exists(assetsDir.resolve(f)))
                    warnings.add("asset '" + entry.id() + "': arquivo ausente (" + f + ") — o jogo usa placeholder");
            }
            boolean hasFile = entry.allFiles().stream().anyMatch(f -> Files.exists(assetsDir.resolve(f)));
            if (hasFile && (isBlank(entry.source()) || isBlank(entry.license())))
                warnings.add("asset '" + entry.id() + "': sem origem/licença registrada (RF-426)");
        }
        return new Report(errors, warnings);
    }

    /**
     * VT-17: toda entrada com licença CC-BY-* precisa ter o autor (texto antes de ':' em source) numa seção de
     * {@code creditos.yaml} com o mesmo 'autor', e cada título entre aspas simples do source nas 'linhas' dela.
     */
    public static List<String> creditosFaltando(Path contentDir, java.util.Collection<AssetManifest.Entry> entradas) {
        List<String> erros = new ArrayList<>();
        List<AssetManifest.Entry> ccBy = new ArrayList<>();
        for (AssetManifest.Entry e : entradas)
            if (e.license() != null && e.license().toUpperCase(Locale.ROOT).startsWith("CC-BY")) ccBy.add(e);
        if (ccBy.isEmpty()) return erros;
        Path arquivo = contentDir.resolve("creditos.yaml");
        List<Map<String, Object>> secoes;
        try {
            if (!Files.exists(arquivo)) {
                erros.add("creditos.yaml: ausente — créditos obrigatórios pela licença CC BY");
                return erros;
            }
            secoes = new com.fasterxml.jackson.databind.ObjectMapper(new com.fasterxml.jackson.dataformat.yaml.YAMLFactory())
                    .readValue(arquivo.toFile(), new com.fasterxml.jackson.core.type.TypeReference<>() {});
        } catch (java.io.IOException ex) {
            erros.add("creditos.yaml: ilegível (" + ex.getMessage() + ") — créditos obrigatórios pela licença CC BY");
            return erros;
        }
        for (AssetManifest.Entry e : ccBy) {
            String src = e.source() == null ? "" : e.source();
            int dois = src.indexOf(':');
            String autor = (dois < 0 ? src : src.substring(0, dois)).trim();
            String texto = null;
            for (Map<String, Object> sec : secoes) {
                if (!autor.equals(String.valueOf(sec.get("autor")))) continue;
                Object linhas = sec.get("linhas");
                texto = (texto == null ? "" : texto) + "\n" + (linhas == null ? "" : linhas.toString());
            }
            if (texto == null) {
                erros.add("creditos.yaml: asset '" + e.id() + "' (" + e.license() + ") sem seção com autor '" + autor + "'");
                continue;
            }
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("'([^']+)'")
                    .matcher(dois < 0 ? "" : src.substring(dois + 1));
            while (m.find())
                if (!texto.contains("'" + m.group(1) + "'"))
                    erros.add("creditos.yaml: asset '" + e.id() + "': título '" + m.group(1)
                            + "' de " + autor + " (" + e.license() + ") não aparece nos créditos");
        }
        return erros;
    }

    /** Casa (D-239): porta e interior que existem e se ligam, moradores com o que dizer, falas de situações conhecidas. */
    private static void checkCasa(List<String> problems, ContentDb db, etrava.sim.content.CasaDef casa) {
        String file = "casas.yaml (" + casa.id() + ")";
        if (casa.nome() == null) problems.add(file + ": sem nome");
        if (casa.porta() == null || casa.porta().indexOf('/') < 1) {
            problems.add(file + ": 'porta' precisa ser area/ponto");
            return;
        }
        AreaDef rua = db.area(casa.areaDaPorta());
        if (rua == null || !rua.spots().containsKey(casa.pontoDaPorta())) problems.add(file + ": porta inexistente '" + casa.porta() + "'");
        if (casa.abre() == null || !List.of("todos", "conhecidos", "ninguem").contains(casa.abre()))
            problems.add(file + ": 'abre' desconhecido '" + casa.abre() + "'");
        if (casa.de() < 0 || casa.de() > 23 || casa.ate() < 0 || casa.ate() > 24) problems.add(file + ": hora fora de 0 a 24");
        if (casa.falas() != null) for (var f : casa.falas().entrySet()) {
            if (!etrava.sim.content.CasaDef.SITUACOES.contains(f.getKey())) problems.add(file + ": situação desconhecida '" + f.getKey() + "'");
            if (f.getValue() == null || f.getValue().isEmpty()) problems.add(file + ": sem falas em '" + f.getKey() + "'");
        }
        for (String id : casa.gente()) {
            NpcDef npc = db.npcs().get(id);
            if (npc == null) problems.add(file + ": morador inexistente '" + id + "'");
            else if (npc.dialogue() == null && npc.falaList().isEmpty()) problems.add(file + ": '" + id + "' não tem nada a dizer (dialogue ou falas)");
            else if (casa.area() != null && npc.blocks().stream().noneMatch(b -> b.wellFormed() && casa.area().equals(b.area())))
                problems.add(file + ": '" + id + "' nunca está em casa");
        }
        if (casa.area() == null) return;
        AreaDef dentro = db.area(casa.area());
        if (dentro == null) {
            problems.add(file + ": interior inexistente '" + casa.area() + "'");
            return;
        }
        if (casa.gente().isEmpty()) problems.add(file + ": casa com interior e sem morador");
        if (db.areaEntry(casa.area()).exitList().stream().noneMatch(x -> casa.areaDaPorta().equals(x.to())))
            problems.add(file + ": o interior não tem saída para " + casa.areaDaPorta());
        ContentDb.AreaEntry entrada = db.areaEntry(casa.areaDaPorta());
        if (entrada != null && entrada.exitList().stream().noneMatch(x -> casa.area().equals(x.to()) && casa.pontoDaPorta().equals(x.spot())))
            problems.add(file + ": a porta não leva ao interior em areas.yaml");
        if (casa.reservado() != null) {
            if (casa.reservado().length != 4) problems.add(file + ": 'reservado' tem quatro números");
            else for (Point p : dentro.spawns().values())
                if (casa.noReservado(p.x(), p.y())) problems.add(file + ": quem entra já cai na parte reservada");
        }
    }

    /** Agenda: blocos bem formados, apontando para pontos que existem, cobrindo as 24 horas. */
    private static void checkNpc(List<String> problems, ContentDb db, NpcDef npc) {
        String file = "npcs/" + npc.id() + ".yaml";
        if (npc.blocks().isEmpty()) {
            problems.add(file + ": NPC sem agenda");
            return;
        }
        boolean wellFormed = true;
        for (NpcDef.Block b : npc.blocks()) {
            if (!b.wellFormed()) {
                problems.add(file + ": bloco de agenda inválido (" + b.from() + "–" + b.to() + " em '" + b.at() + "')");
                wellFormed = false;
                continue;
            }
            AreaDef area = db.area(b.area());
            if (area == null) problems.add(file + ": agenda usa área inexistente '" + b.area() + "'");
            else if (!area.spots().containsKey(b.spot()))
                problems.add(file + ": agenda usa ponto inexistente '" + b.at() + "'");
        }
        if (!wellFormed) return;
        for (int minute = 0; minute < 1440; minute += 10) {
            if (npc.blockAt(minute) == null) {
                problems.add(file + String.format(": agenda sem bloco às %02d:%02d", minute / 60, minute % 60));
                return;
            }
        }
    }

    private static void requireAsset(List<String> errors, AssetManifest manifest, String file, String what, String id) {
        if (!manifest.has(id)) errors.add(file + ": " + what + " usa asset inexistente '" + id + "'");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static void checkPoints(List<String> problems, String file, String kind,
            Map<String, Point> points, NavGrid nav) {
        for (Map.Entry<String, Point> e : points.entrySet()) {
            if (e.getKey().isBlank()) problems.add(file + ": " + kind + " sem nome");
            if (nav.isBlockedAt(e.getValue().x(), e.getValue().y()))
                problems.add(file + ": " + kind + " '" + e.getKey() + "' está em local bloqueado");
        }
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
