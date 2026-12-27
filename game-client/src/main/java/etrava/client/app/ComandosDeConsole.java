package etrava.client.app;

import com.badlogic.gdx.Gdx;
import etrava.client.UserDirs;
import etrava.client.camera.IsoCameraRig;
import etrava.sim.api.ActorView;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.WorldView;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.validation.ContentValidator;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Os comandos do console de depuração (e do roteiro de capturas, {@code --cmd} e do bot): um texto entra, um texto sai. */
public final class ComandosDeConsole {
    private final Contexto ctx;
    private final AcoesDoJogo acoes;

    public ComandosDeConsole(Contexto ctx, AcoesDoJogo acoes) {
        this.ctx = ctx;
        this.acoes = acoes;
    }

    public String executar(String line) {
        String[] p = line.trim().split("\\s+");
        WorldView v = ctx.sim.view();
        switch (p[0].toLowerCase(Locale.ROOT)) {
            case "ajuda":
                return "pos | tp X Y | ir X Y | area ID | hora [H] | avancar HORAS | esperar HORAS | dormir\n"
                        + "salvar [NOME] | carregar [NOME] | saves | npcs | cronica | agendar HORAS TEXTO\n"
                        + "falar NPC | opiniao NPC N | cutucar [VEZES] [fig_x] | escolher N | caderno [ABA 0-6] | sabe NPC\n"
                        + "telas (depuração): mochila | ficha | caderno [ABA] | mapa [comarca|regiao] | comercio ID | conteiner ID | conversa NPC | pausa\n"
                        + "  opcoes | salvar | carregar (sem nome: abrem a tela) | menu | novo | epilogo | derrota | morte | documento ITEM\n"
                        + "  fechar | vt08 comercio|caderno|conversa|tudo|off (massa de teste do VT-08, só na tela)\n"
                        + "arcos | arco ID ESTAGIO | prop CHAVE ESTADO | status NPC SITUACAO | ato ID | epilogo\n"
                        + "trabalhar ID | comercio ID | abrir CONTEINER | mochila | ficha | dar ITEM [N] | dinheiro [MOEDA] N | cambista COMERCIO | origem ID\n"
                        + "fome N | vida | precos\n"
                        + "encontro ID | puxar [M] | saude N | folego N | usar golpe_pesado|empurrao | sacar | agarrar [ID] | derrubar | inimigos | equipar ITEM\n"
                        + "vel FATOR | zoom VALOR | semente | luz on/off | pos-fx on/off | colisao | hud | validar | recarregar | sair\n"
                        + "cena ID [AREA] | gastar ITEM N | bancada [consertar|fazer] (F4-08)\n"
                        + "praticar ID [NPC|player] [no] | aflicao NPC|player ID N (0.4)\n"
                        + "carinho (vai até o bicho manso mais perto) | aviso TEXTO | balao ID TEXTO | pele [ferrugem|caldris|nenhuma] (U1) | cursor (V7: HUD e mouse) | grupo teste [NPC] | grupo cair | grupo levantar\n"
                        + "grupo ID N (reputação do grupo) | aluguel atrasar N (negativo: faltam N dias) | turno faltar (F4-07)";
            case "pos":
                return String.format(Locale.ROOT, "(%.2f, %.2f) em %s", v.playerX(), v.playerY(), v.areaId());
            case "tp":
                if (ctx.sim.nav().isBlockedAt(num(p, 1), num(p, 2))) {
                    double[] livre = pontoLivrePerto(num(p, 1), num(p, 2), 12);
                    if (livre == null) return "teletransporte recusado: nenhum ponto livre a 12 células do pedido";
                    irPerto(livre[0], livre[1], 0);
                    WorldView w = ctx.sim.view();
                    return String.format(Locale.ROOT, "teletransporte para (%.2f, %.2f): o ponto pedido estava bloqueado",
                            w.playerX(), w.playerY());
                }
                ctx.sim.submit(new Command.Teleport(num(p, 1), num(p, 2)));
                return "teletransporte pedido";
            case "ir":
                ctx.sim.submit(new Command.MoveTo(num(p, 1), num(p, 2)));
                return "andando";
            case "hora":
                if (p.length > 1) { // avança até a próxima vez que o relógio marcar essa hora
                    double target = num(p, 1) % 24, now = v.clock().minuteOfDay() / 60.0;
                    double delta = (target - now + 24) % 24;
                    ctx.sim.fastForward(Math.round(delta * v.clock().ticksPerHour()));
                }
                return v.clock().format() + " (tick " + v.clock().tick() + ")";
            case "opiniao": // D-240: opiniao NPC N → o que ele acha do jogador
                if (p.length < 3) return "use: opiniao NPC N";
                ctx.sim.stateWorld().opinions.put(p[1], (int) num(p, 2));
                return p[1] + ": " + v.opinion(p[1]);
            case "cutucar": { // D-240: cutucar [vezes] [aparência] → fala com o passante mais perto, como o clique
                String de = p.length > 2 ? "personagem." + p[2] : null;
                return ctx.cutucar == null ? "sem entrada" : ctx.cutucar.apply(p.length > 1 ? (int) num(p, 1) : 1, de);
            }
            case "falar":
                if (p.length < 2) return "use: falar NPC";
                ctx.sim.submit(new Command.Talk(p[1]));
                return "indo falar com " + p[1];
            case "escolher":
                acoes.chooseDialogue((int) num(p, 1) - 1);
                return "";
            case "caderno": {
                boolean was = ctx.ui.notebookOpen();
                fecharTudo();
                if (!was || p.length > 1) {
                    ctx.ui.toggleNotebook();
                    if (p.length > 1) ctx.ui.notebookTabTo((int) num(p, 1));
                }
                return "";
            }
            case "arcos": {
                StringBuilder sb = new StringBuilder();
                GameClockStamp stamp = new GameClockStamp(v);
                for (var def : ctx.content.arcs().values()) {
                    var state = v.arcs().get(def.id());
                    String outcome = ctx.sim.arcOutcome(def.id());
                    sb.append(def.id()).append(": ").append(state.stage()).append(outcome != null
                            ? " (desfecho " + outcome + ")"
                            : state.deadline() == -2 ? " (espera o jogador ouvir falar)" // ritmo Explorador, R1-10
                            : state.deadline() < 0 ? " (sem prazo)"
                            : " (prazo: " + stamp.format(state.deadline()) + ")").append("\n");
                }
                return sb.length() == 0 ? "nenhum arco" : sb.toString().trim();
            }
            case "arco":
                if (p.length < 3) return "use: arco ID ESTAGIO";
                if (!ctx.content.arcs().containsKey(p[1])) return "arco inexistente: " + p[1];
                if (ctx.content.arcs().get(p[1]).stage(p[2]) == null)
                    return "estágios de " + p[1] + ": " + String.join(", ", ctx.content.arcs().get(p[1]).stages().keySet());
                ctx.sim.applyNow(List.of(new Effect.Arc(p[1], p[2])));
                return p[1] + " agora em " + v.arcs().get(p[1]).stage();
            case "prop":
                if (p.length < 3) return "use: prop CHAVE ESTADO";
                if (ctx.content.keyedProp(p[1]) == null) return "nenhum prop com a chave " + p[1];
                if (!ctx.content.keyedProp(p[1]).stateMap().containsKey(p[2]))
                    return "estados de " + p[1] + ": " + String.join(", ", ctx.content.keyedProp(p[1]).stateMap().keySet());
                ctx.sim.applyNow(List.of(new Effect.SetProp(p[1], p[2])));
                return p[1] + ": " + p[2];
            case "status":
                if (p.length < 3 || !ctx.content.npcs().containsKey(p[1])) return "use: status NPC present|away|departed|dead";
                if (!etrava.sim.content.NpcDef.STATUSES.contains(p[2])) return "situação inválida: " + p[2];
                ctx.sim.applyNow(List.of(new Effect.NpcStatus(p[1], p[2])));
                return p[1] + ": " + v.npcStatus(p[1]);
            case "ato": // comete um ato onde o jogador está: só pesa para quem estiver vendo
                if (p.length < 2 || !ctx.content.deeds().containsKey(p[1]))
                    return "atos: " + String.join(", ", ctx.content.deeds().keySet());
                ctx.sim.applyNow(List.of(new Effect.Deed(p[1])));
                return v.chronicle().get(v.chronicle().size() - 1).text();
            case "mapa": { // "mapa comarca" / "mapa regiao" (R1-08): abre já na aba pedida
                boolean was = ctx.ui.mapOpen();
                fecharTudo();
                if (p.length > 1) {
                    ctx.ui.abaDoMapa("regiao".equalsIgnoreCase(p[1]) ? etrava.client.ui.telas.TelaMapa.REGIAO
                            : etrava.client.ui.telas.TelaMapa.COMARCA);
                    ctx.ui.toggleMap();
                } else if (!was) ctx.ui.toggleMap();
                return "";
            }
            case "epilogo": {
                List<String> lines = v.epilogue().isEmpty() ? ctx.sim.previewEpilogue() : v.epilogue();
                if (lines.isEmpty()) return "sem epílogo no conteúdo";
                ctx.ui.showEpilogue(lines, ctx.sim.stateWorld().origin);
                return v.epilogue().isEmpty() ? "prévia: o capítulo ainda não terminou" : "";
            }
            case "abertura": { // etapa 8 da demo: a página antes do primeiro passo, da origem de quem joga
                var origem = ctx.content.origin(ctx.sim.stateWorld().origin);
                if (origem.aberturaOuVazia().isEmpty()) return "a origem não tem abertura";
                ctx.ui.showAbertura(origem.name(), origem.aberturaOuVazia());
                return "";
            }
            case "fimdemo": { // etapa 7 da demo: a página do fim da demo (prévia, se ainda não saiu)
                List<String> lines = ctx.sim.previewFimDaDemo();
                if (lines.isEmpty()) return "sem fim da demo no conteúdo";
                ctx.ui.showFimDaDemo(lines, ctx.sim.stateWorld().origin);
                return "";
            }
            case "sabe": {
                if (p.length < 2) return "use: sabe NPC";
                StringBuilder sb = new StringBuilder("opinião " + v.opinion(p[1]) + " · " + v.npcStatus(p[1]) + "\n");
                v.memories(p[1]).forEach(m -> sb.append("lembra: ").append(m.type()).append(" (").append(m.subject())
                        .append(", dia ").append(m.day()).append(")\n"));
                v.npcKnowledge(p[1]).values().forEach(k -> sb.append(k.fact()).append(" (").append(k.version())
                        .append(", ").append(k.certainty()).append(", ").append(k.source()).append(")\n"));
                return sb.toString().trim();
            }
            case "trabalhar":
                if (p.length < 2) return "trabalhos: " + String.join(", ", ctx.content.jobs().keySet());
                ctx.sim.submit(new Command.Work(p[1]));
                return ctx.sim.economy().canWork(ctx.content.jobs().get(p[1])) ? "trabalhando" : "agora não dá (hora, quem dá, ou já feito hoje)";
            case "mochila": {
                boolean was = ctx.ui.inventoryOpen();
                fecharTudo();
                if (!was) ctx.ui.toggleInventory();
                return "";
            }
            case "ficha": {
                boolean was = ctx.ui.characterOpen();
                fecharTudo();
                if (!was) ctx.ui.toggleCharacter();
                return "";
            }
            case "abrir":
                if (p.length < 2) return "contêineres: " + String.join(", ", ctx.content.containers().keySet());
                ctx.sim.submit(new Command.OpenContainer(p[1]));
                return "indo até " + p[1];
            case "comercio":
                if (p.length < 2) return "comércios: " + String.join(", ", ctx.content.merchants().keySet());
                fecharTudo();
                ctx.sim.submit(new Command.OpenTrade(p[1]));
                return "abrindo " + p[1];
            case "mentira": { // D-226 (depuração, capturas): senta à mesa com NPC e joga JOGADAS vezes; "duvidar" no fim abre os copos
                if (p.length < 2 || !ctx.content.games().containsKey(p[1])) return "jogadores: " + String.join(", ", ctx.content.games().keySet());
                fecharTudo();
                var quem = ctx.sim.stateWorld().npcs.get(p[1]);
                if (!v.areaId().equals(quem.areaId)) return p[1] + " está em " + quem.areaId;
                irPerto(quem.x, quem.y, 1);
                ctx.sim.submit(new Command.Talk(p[1]));
                ctx.sim.step();
                for (int i = 0; i < 6 && ctx.sim.view().dialogue() != null && !escolherQue("Joga uma"); i++) {
                    ctx.sim.submit(ctx.sim.view().dialogue().choices().isEmpty() ? new Command.Advance() : new Command.Choose(0));
                    ctx.sim.step();
                }
                int jogadas = p.length > 2 ? (int) num(p, 2) : 1;
                for (int i = 0; i < jogadas; i++) {
                    ctx.sim.submit(new Command.Choose(0));
                    ctx.sim.step();
                }
                if (p.length > 3) escolherQue("Mentira");
                return "";
            }
            case "nomes": // D-227 (capturas): como se Alt estivesse apertado
                ctx.mostrarNomes = p.length < 2 || !p[1].equals("nao");
                return "";
            case "examinar": { // D-227 (depuração, capturas): leva até a coisa e olha
                var det = p.length < 2 ? null : ctx.content.details().get(p[1]);
                if (det == null) return "detalhes: " + String.join(", ", ctx.content.details().keySet());
                double[] onde = det.area().equals(v.areaId()) ? det.ponto(ctx.sim.area()) : null;
                if (onde == null) return "esse detalhe fica em " + det.area();
                fecharTudo();
                irPerto(onde[0], onde[1], 0);
                ctx.sim.submit(new Command.Examine(det.id()));
                return "";
            }
            case "imprevisto": { // D-226 (depuração, capturas): abre um imprevisto do trabalho agora
                var inc = p.length < 2 ? null : ctx.content.incidents().get(p[1]);
                if (inc == null) return "imprevistos: " + String.join(", ", ctx.content.incidents().keySet());
                fecharTudo();
                return ctx.sim.abrirImprevisto(p[1], inc.jobList().get(0), new ArrayList<>()) ? "" : "não abriu";
            }
            case "conteiner": { // como "abrir", mas põe o jogador ao lado (depuração, capturas)
                if (p.length < 2 || !ctx.content.containers().containsKey(p[1]))
                    return "contêineres: " + String.join(", ", ctx.content.containers().keySet());
                fecharTudo();
                double[] at = ctx.sim.economy().containerPoint(ctx.content.containers().get(p[1]));
                if (at == null) return "esse contêiner não está nesta área (" + v.areaId() + ")";
                irPerto(at[0], at[1], 0);
                ctx.sim.submit(new Command.OpenContainer(p[1]));
                return "abrindo " + p[1];
            }
            case "conversa": { // como "falar", mas põe o jogador ao lado do NPC (depuração, capturas)
                if (p.length < 2) return "use: conversa NPC";
                var npc = ctx.sim.stateWorld().npcs.get(p[1]);
                if (npc == null || !npc.present() || npc.hidden) return p[1] + " não está presente";
                if (!v.areaId().equals(npc.areaId)) return p[1] + " está em " + npc.areaId + "; use: area " + npc.areaId;
                fecharTudo();
                irPerto(npc.x, npc.y, 1);
                ctx.sim.submit(new Command.Talk(p[1]));
                return "falando com " + p[1];
            }
            case "pausa":
                fecharTudo();
                acoes.openPause();
                return "";
            case "opcoes":
                fecharTudo();
                ctx.menu.showPause();
                ctx.menu.showOptions(ctx.menu::showPause);
                return "";
            case "menu":
                fecharTudo();
                ctx.menu.showMain(!acoes.saveSlots(false).isEmpty());
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            case "creditos": { // P0-03: a tela de créditos, do menu principal ou ("creditos epilogo") do epílogo
                if (p.length > 1 && p[1].equals("epilogo")) {
                    List<String> lines = v.epilogue().isEmpty() ? ctx.sim.previewEpilogue() : v.epilogue();
                    if (lines.isEmpty()) return "sem epílogo no conteúdo";
                    ctx.ui.showEpilogue(lines, ctx.sim.stateWorld().origin);
                    ctx.ui.abrirCreditos(lines);
                    return "";
                }
                fecharTudo();
                boolean continuar = !acoes.saveSlots(false).isEmpty();
                ctx.menu.showMain(continuar);
                ctx.menu.showCredits(() -> ctx.menu.showMain(continuar));
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            }
            case "novo":
                fecharTudo();
                ctx.menu.showMain(!acoes.saveSlots(false).isEmpty());
                ctx.menu.showNewGame();
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            case "derrota": {
                fecharTudo();
                List<String> lines = new ArrayList<>();
                lines.add(ctx.texts.get("derrota.acorda", 9L));
                lines.add(ctx.texts.get("derrota.dinheiro", ctx.ui.coins(12)));
                lines.add(ctx.texts.get("derrota.itens", acoes.itemNames(List.of("pao", "faca"))));
                lines.add(ctx.texts.get("derrota.achou", "Avel"));
                ctx.ui.showWake(ctx.texts.get("derrota.titulo"), lines);
                return "";
            }
            case "morte": {
                fecharTudo();
                List<String> lines = new ArrayList<>();
                lines.add(ctx.texts.get("morte.texto"));
                var chronicle = v.chronicle();
                for (int i = Math.max(0, chronicle.size() - 4); i < chronicle.size(); i++) lines.add(chronicle.get(i).text());
                if (chronicle.isEmpty()) lines.add("Avel fechou a oficina e ninguém perguntou por quê.");
                Map<String, String> saves = new java.util.LinkedHashMap<>();
                saves.put("rapido", ctx.texts.get("morte.save.rapido", 3, "14:20"));
                saves.put("auto_1", ctx.texts.get("morte.save.auto", 2, "08:05"));
                ctx.ui.showDeath(lines, saves);
                return "";
            }
            case "rendido": { // a folha de decidir sobre um rendido (depuração, capturas); nada acontece com ninguém
                fecharTudo();
                if (p.length > 1) { // D-250: rendido caido|confirmar → as folhas do desacordado (o mais perto, ou um de mentira)
                    EnemyState e = Briga.caidoMaisPerto(v);
                    var def = e == null ? null : ctx.content.enemies().get(e.type);
                    String id = e == null ? "teste" : e.id, nome = def == null ? "Salteador" : def.displayName();
                    if ("confirmar".equals(p[1])) ctx.ui.confirmarExecucao(id, nome);
                    else ctx.ui.showCaido(id, nome, e != null && e.revistado);
                    return "";
                }
                ctx.ui.showResolve("teste", "Salteador", "Chega. Eu me rendo, deixa eu ir.");
                return "";
            }
            case "documento": {
                var docs = ctx.content.items().values().stream().filter(i -> i.document()).map(i -> i.id()).toList();
                if (p.length < 2 || !docs.contains(p[1])) return "documentos: " + String.join(", ", docs);
                fecharTudo();
                var item = ctx.content.items().get(p[1]);
                ctx.ui.showDocument(item.displayName(), Apresentador.textoDoDocumento(ctx, item));
                return "";
            }
            case "fechar":
                fecharTudo();
                return "";
            case "vt08": {
                String what = p.length > 1 ? p[1] : "tudo";
                if (!List.of("comercio", "caderno", "conversa", "tudo", "off").contains(what))
                    return "use: vt08 comercio|caderno|conversa|tudo|off";
                fecharTudo();
                if (what.equals("off")) return "massa desligada";
                ctx.massa.ligar(what);
                if (what.equals("caderno") || what.equals("tudo")) ctx.ui.toggleNotebook();
                return "massa do VT-08: " + what + " (só na tela; o jogo não muda)";
            }
            case "cena": { // F4-08: abre a cena (diálogo com efeito scene) na área atual
                if (p.length < 2 || !ctx.content.dialogues().containsKey(p[1]))
                    return "use: cena ID (diálogos: " + String.join(", ", ctx.content.dialogues().keySet()) + ")";
                fecharTudo();
                if (p.length > 2 && !p[2].equals(v.areaId())) { // cena numa área onde o jogador está prestes a entrar (roteiros de captura)
                    ctx.sim.schedule(v.clock().tick() + 3, false, List.of(new Effect.Scene(p[1], p[2])));
                    return "cena " + p[1] + " agendada para daqui a 3 ticks, em " + p[2];
                }
                ctx.sim.applyNow(List.of(new Effect.Scene(p[1], v.areaId())));
                return "cena " + p[1] + (ctx.sim.view().dialogue() != null ? " aberta" : " rodou sem a tela");
            }
            case "ensinar": {
                if (p.length < 2 || !ctx.content.practices().containsKey(p[1]))
                    return "use: ensinar ID (" + String.join(", ", ctx.content.practices().keySet()) + ")";
                ctx.sim.stateWorld().practices.add(p[1]);
                return "agora sabe " + p[1];
            }
            case "caderno_acao": // capturas: aperta o botão 1 ou 2 do detalhe
                ctx.ui.notebookAction((int) num(p, 1));
                return "";
            case "praticar": { // S1-06: ensina (se preciso) e pratica; "no" joga o custo em outro
                if (p.length < 2 || !ctx.content.practices().containsKey(p[1]))
                    return "use: praticar ID [NPC|player] [no] (" + String.join(", ", ctx.content.practices().keySet()) + ")";
                fecharTudo();
                ctx.sim.stateWorld().practices.add(p[1]);
                ctx.sim.submit(new Command.Practice(p[1], p.length > 2 ? p[2] : null, p.length > 3 && p[3].equals("no")));
                return "praticando " + p[1];
            }
            case "aflicao": { // S1-06: soma N (pode ser negativo) à aflição de alguém
                if (p.length < 4 || !ctx.content.afflictions().containsKey(p[2])
                        || !(p[1].equals("player") || ctx.sim.stateWorld().npcs.containsKey(p[1])))
                    return "use: aflicao NPC|player ID N (" + String.join(", ", ctx.content.afflictions().keySet()) + ")";
                ctx.sim.applyNow(List.of(new Effect.Afflict(p[1], p[2], num(p, 3))));
                double q = ctx.sim.stateWorld().afflictions.getOrDefault(p[1], java.util.Map.of()).getOrDefault(p[2], 0.0);
                var estagio = ctx.content.afflictions().get(p[2]).stageFor(q);
                return p[1] + ": " + p[2] + " " + q + (estagio != null ? " (" + estagio.tag() + ")" : "");
            }
            case "gastar": { // F4-08: põe o desgaste do item em N (0 a 100)
                var def = p.length < 3 ? null : ctx.content.items().get(p[1]);
                if (def == null || !def.wears()) return "use: gastar ITEM N (itens com durabilidade: "
                        + ctx.content.items().values().stream().filter(i -> i.wears()).map(i -> i.id()).collect(java.util.stream.Collectors.joining(", ")) + ")";
                double n = Math.max(0, Math.min(100, num(p, 2)));
                if (n <= 0) ctx.sim.stateWorld().desgaste.remove(p[1]);
                else ctx.sim.stateWorld().desgaste.put(p[1], n);
                return p[1] + " com " + Math.round(n) + "% de desgaste";
            }
            case "habilidade": { // F4-08: põe uma habilidade em N (depuração e capturas)
                if (p.length < 3 || ctx.content.skills().list().stream().noneMatch(s -> s.id().equals(p[1])))
                    return "use: habilidade ID N (" + ctx.content.skills().list().stream().map(s -> s.id()).collect(java.util.stream.Collectors.joining(", ")) + ")";
                ctx.sim.stateWorld().skills.put(p[1], num(p, 2));
                return p[1] + " = " + num(p, 2);
            }
            case "bancada": { // F4-08: abre a tela da bancada (depuração); vale a aba pedida
                fecharTudo();
                ctx.ui.abaDaBancada(p.length > 1 ? p[1] : "consertar");
                ctx.ui.abrirBancada();
                return "";
            }
            case "dar":
                if (p.length < 2 || !ctx.content.items().containsKey(p[1]))
                    return "itens: " + String.join(", ", ctx.content.items().keySet());
                ctx.sim.applyNow(List.of(new Effect.Give(p[1], p.length > 2 ? (int) num(p, 2) : 1, 0)));
                return "recebeu " + p[1];
            case "dinheiro":
                if (p.length > 2) { // dinheiro MOEDA N: dá na moeda pedida (F1-05)
                    if (!ctx.content.currencies().containsKey(p[1]))
                        return "moedas: " + String.join(", ", ctx.content.currencies().keySet());
                    ctx.sim.stateWorld().somar(p[1], (int) num(p, 2));
                    return v.moedas().toString();
                }
                ctx.sim.applyNow(List.of(new Effect.Give(null, 0, (int) num(p, 1))));
                return v.money() + " moedas";
            case "cambista": { // depuração (F1-05): faz de um comerciante existente um cambista cobre/ficha
                var m = p.length < 2 ? null : ctx.content.merchants().get(p[1]);
                if (m == null) return "use: cambista COMERCIO (um de: " + String.join(", ", ctx.content.merchants().keySet()) + ")";
                ctx.content.merchants().put(m.id(), new etrava.sim.content.MerchantDef(m.id(), m.npc(), m.cash(), m.stock(),
                        m.buys(), m.restockDays(), m.when(), m.supply(), new etrava.sim.content.MerchantDef.Exchange("cobre", "ficha", 3), m.at()));
                return p[1] + " agora troca cobre por ficha (3 para 1)";
            }
            case "clima": { // F8-02: força o tempo de hoje, só visual (capturas); sem argumento volta ao sorteio
                java.util.Set<String> validos = java.util.Set.of("sol", "nublado", "chuva", "fumaca", "chuva_fina");
                if (p.length < 2) { ctx.climaForcado = null; return "clima: o sorteio do motor"; }
                if (!validos.contains(p[1])) return "climas: sol, nublado, chuva, fumaca, chuva_fina";
                ctx.climaForcado = p[1];
                return "clima forçado: " + p[1];
            }
            case "origem": { // novo jogo nessa origem (depuração, F1-05)
                if (p.length < 2 || !ctx.content.origins().containsKey(p[1]))
                    return "origens: " + String.join(", ", ctx.content.origins().keySet());
                fecharTudo();
                ctx.hud.limparAvisos();
                acoes.menuActions().newGame("", etrava.sim.api.Simulation.PACE_NORMAL, p[1]);
                return "novo jogo na origem " + p[1];
            }
            case "encontro": // força um encontro de encounters.yaml, se o jogador estiver na área dele
                ctx.sim.applyNow(List.of(new Effect.Encounter(p[1])));
                return v.enemies().size() + " inimigo(s) na área";
            case "equipar":
                ctx.sim.submit(new Command.Equip(p[1]));
                ctx.sim.stepPaused();
                return "corpo: " + v.equipment();
            case "saude":
                ctx.sim.stateWorld().health = Math.max(1, Math.min(ctx.sim.combat().maxHealth(), num(p, 1)));
                return "vida " + Math.round(v.health());
            case "folego": // U3 (capturas): fôlego do jogador
                ctx.sim.stateWorld().stamina = Math.max(0, Math.min(ctx.sim.combat().maxStamina(), num(p, 1)));
                return "fôlego " + Math.round(ctx.sim.view().stamina());
            case "usar": // U3 (capturas): usa golpe_pesado ou empurrao, como Q e E
                if (p.length < 2) return "uso: usar golpe_pesado|empurrao";
                ctx.sim.submit(new Command.Ability(p[1]));
                return "usou " + p[1];
            case "sacar": // D-250: como a tecla X
                ctx.sim.submit(new Command.DrawWeapon());
                return ctx.sim.combat().emBriga() ? "sacar ou guardar" : "não há briga";
            case "agarrar": { // D-250: agarrar [ID] → sem ID, o objeto de briga mais perto
                var perto = Briga.maisPerto(v);
                if (p.length < 2 && perto == null) return "nada no chão para agarrar";
                String id = p.length > 1 ? p[1] : perto.id();
                ctx.sim.submit(new Command.Grab(id));
                return "agarrar " + id;
            }
            case "guarda": // D-251 (depuração, capturas): quem luta ergue a guarda
                for (var e : v.enemies()) if (e.hostile()) {
                    e.state = EnemyState.GUARD;
                    e.hitTick = v.clock().tick() + Math.round(etrava.sim.combat.Combat.GUARD_TIME * etrava.sim.time.GameClock.TICKS_PER_SECOND);
                }
                return "guarda erguida";
            case "bater": { // D-251 (capturas): um golpe comum, que não erra por falta de Luta, no de pé mais perto
                ctx.sim.stateWorld().skills.put("luta", 100.0);
                v.enemies().stream().filter(EnemyState::hostile).min(java.util.Comparator.comparingDouble(
                        e -> Math.hypot(e.x - v.playerX(), e.y - v.playerY()))).ifPresent(e -> ctx.sim.submit(new Command.Attack(e.id, true)));
                return "";
            }
            case "derrubar": { // D-250 (depuração, capturas): derrubar [TIPO] → o inimigo de pé mais perto fica com vida 1 e o jogador bate até ele cair
                EnemyState alvo = null;
                for (var e : v.enemies())
                    if (e.hostile() && (p.length < 2 || e.type.equals(p[1])) && (alvo == null || Math.hypot(e.x - v.playerX(), e.y - v.playerY())
                            < Math.hypot(alvo.x - v.playerX(), alvo.y - v.playerY()))) alvo = e;
                if (alvo == null) return "ninguém para derrubar";
                alvo.health = 1;
                ctx.sim.submit(new Command.Attack(alvo.id, true));
                return alvo.id + " com vida 1: o próximo golpe que acertar derruba";
            }
            case "inimigos": {
                StringBuilder sb = new StringBuilder();
                for (var e : v.enemies())
                    sb.append(String.format(Locale.ROOT, "%s %s vida %.0f (%.1f, %.1f)%n", e.id, e.state, e.health, e.x, e.y));
                return sb.length() == 0 ? "ninguém" : sb.toString().trim();
            }
            case "puxar": { // depuração (V3, capturas): traz os inimigos da área para 4 m do jogador (ou M: "puxar 1.2")
                var w = ctx.sim.stateWorld();
                double dist = p.length > 1 ? num(p, 1) : 4;
                int i = 0;
                for (var e : w.enemies) {
                    double a = 2 * Math.PI * i++ / Math.max(1, w.enemies.size()) + 0.6;
                    e.x = w.player.x + dist * Math.cos(a);
                    e.y = w.player.y + dist * Math.sin(a);
                    e.homeX = e.x;
                    e.homeY = e.y;
                    e.path.clear();
                }
                ctx.previous.clear();
                return w.enemies.size() + " inimigo(s) a " + dist + " m";
            }
            case "fome":
                ctx.sim.stateWorld().hunger = Math.max(0, Math.min(100, num(p, 1)));
                return "fome " + v.hunger();
            case "vida": {
                StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%d moedas · fome %.0f · carga %.1f/%.1f kg%n",
                        v.money(), v.hunger(), ctx.sim.economy().weight(), ctx.sim.economy().capacity()));
                v.skills().forEach((k, val) -> sb.append(String.format(Locale.ROOT, "%s %.1f  ", k, val)));
                sb.append("\nmochila ").append(v.inventory()).append("\ncorpo ").append(v.equipment());
                ctx.content.factionsInUse().forEach(f -> sb.append("\nreputação em ").append(f).append(": ")
                        .append(ctx.sim.economy().reputation(f)));
                return sb.toString();
            }
            case "precos": {
                StringBuilder sb = new StringBuilder("modificadores: " + ctx.sim.stateWorld().priceMods + "\n");
                for (var m : ctx.content.merchants().values()) {
                    sb.append(m.id()).append(": ");
                    for (var e : m.stockList()) {
                        var item = ctx.content.items().get(e.item());
                        sb.append(e.item()).append(" ").append(ctx.sim.economy().buyPrice(m, item)).append("  ");
                    }
                    sb.append("\n");
                }
                return sb.toString().trim();
            }
            case "esperar":
                ctx.sim.submit(new Command.Wait((int) num(p, 1)));
                return "esperando";
            case "aluguel": { // F4-07: aluguel atrasar N → o aluguel desta área (ou da origem) vence há N dias
                if (p.length < 3 || !p[1].equals("atrasar")) return "use: aluguel atrasar N";
                var w = ctx.sim.stateWorld();
                etrava.sim.content.RentDef alvo = null;
                for (var r : ctx.content.rents().values()) {
                    if (!w.aluguel.containsKey(r.id())) continue;
                    if (alvo == null || r.room().equals(v.areaId())) alvo = r;
                }
                if (alvo == null) return "nenhum aluguel nesta partida (a origem não tem aluguel)";
                var e = w.aluguel.get(alvo.id());
                int atraso = (int) num(p, 2); // negativo = ainda faltam |N| dias para vencer
                e.pagoAte = w.clock.day() - atraso;
                e.avisos = 0;
                return "aluguel " + alvo.id() + (atraso >= 0 ? " vence há " + atraso + " dias (o despejo vem no próximo passo de dia)" : " vence em " + -atraso + " dias");
            }
            case "turno": { // F4-07: turno faltar → marca a falta de hoje, como o passo de dia faria
                if (p.length < 2 || !p[1].equals("faltar")) return "use: turno faltar";
                int n = ctx.sim.faltarAoTurnoHoje();
                return n == 0 ? "nenhum turno a faltar hoje (não é dia de turno, ou já feito)" : "faltou a " + n + " turno(s) de hoje";
            }
            case "dormir":
                ctx.sim.submit(new Command.Sleep());
                return "dormindo até de manhã";
            case "visitar": {
                if (ctx.sim == null) return "sem jogo em andamento";
                if (p.length < 2) return "visitar tudo | visitar ID_DA_AREA";
                List<String> alvos = new ArrayList<>();
                if (p[1].equalsIgnoreCase("tudo")) alvos.addAll(ctx.content.areas().keySet());
                else if (ctx.content.area(p[1]) != null) alvos.add(p[1]);
                else return "área inexistente: " + p[1];
                if (Automatico.visitaAtiva != null) return "uma visita já está em andamento";
                Automatico.visitaAtiva = new Visita(ctx, alvos);
                return "visitando " + alvos.size() + " área(s); o resultado vai para o log (VISITAR ...)";
            }
            case "viajar": { // R1-09: viajar LUGAR [seguir] - o caminho do jogo (Command.Travel), a partir de uma saída de viagem
                if (ctx.sim == null) return "sem jogo em andamento";
                if (p.length < 2) return "viajar ID_DO_LUGAR (de uma área com saída de viagem, ex.: viajar vau_do_cobre)";
                if (!ctx.content.locations().containsKey(p[1])) return "lugar inexistente: " + p[1];
                // o console só existe com --debug: o lugar passa a ser conhecido, como se já se tivesse estado lá
                ctx.sim.stateWorld().flags.put(etrava.sim.world.Lugares.VISITADO + p[1], true);
                ctx.sim.submit(new Command.Travel(p[1], etrava.sim.travel.Viagem.A_PE));
                if (p.length > 2 && "seguir".equals(p[2]) && Automatico.visitaAtiva == null) {
                    Automatico.visitaAtiva = new SeguirViagem(ctx, p[1]); // R8-06: retoma nas paradas até chegar
                    return "viajando para " + p[1] + " sem parar no caminho";
                }
                return "viajando para " + p[1];
            }
            case "fumaca": { // R1-09: a fumaça do gradle - visitar tudo e, depois, a viagem de ida e volta
                if (ctx.sim == null) return "sem jogo em andamento";
                if (Automatico.visitaAtiva != null) return "uma visita já está em andamento";
                Visita visita = new Visita(ctx, new ArrayList<>(ctx.content.areas().keySet()));
                visita.depois(new ViagemDeFumaca(ctx));
                Automatico.visitaAtiva = visita;
                return "visitando " + ctx.content.areas().size() + " área(s) e viajando; o resultado vai para o log (VISITAR ..., VIAGEM ...)";
            }
            case "grupo": { // R4-07 (depuração, capturas): aliada de mentira no grupo, sem dado real no content/
                // grupo teste [NPC]  → faz de NPC (o primeiro da área, se não disser) companheira de teste e a põe no grupo, ao lado do jogador
                // grupo cair | grupo levantar → derruba ou levanta a aliada (e injeta o evento do aviso)
                if (p.length < 2) return "use: grupo teste [NPC] | grupo cair | grupo levantar | grupo ID N";
                var w = ctx.sim.stateWorld();
                if (ctx.content.groups().containsKey(p[1])) { // F4-07: grupo ID N → põe a reputação do grupo no valor N (−100..100)
                    if (p.length < 3) return p[1] + " = " + w.grupos.getOrDefault(p[1], ctx.content.groups().get(p[1]).start());
                    int alvo = Math.max(-100, Math.min(100, (int) num(p, 2)));
                    int atual = w.grupos.getOrDefault(p[1], ctx.content.groups().get(p[1]).start());
                    ctx.sim.applyNow(List.of(new Effect.Group(p[1], alvo - atual)));
                    return "grupo " + p[1] + " = " + w.grupos.get(p[1]);
                }
                switch (p[1]) {
                    case "teste" -> {
                        String id = p.length > 2 ? p[2] : v.actors().isEmpty() ? null : v.actors().get(0).id();
                        var def = id == null ? null : ctx.content.npcs().get(id);
                        if (def == null) return "nenhum NPC para ser a aliada de teste nesta área";
                        final String ficha = "aliada_de_teste";
                        ctx.content.allies().put(ficha, new etrava.sim.content.AllyDef(ficha, 60, 8, 1, 40, 3.2, 1.8, 1.4, 0.4, 0, true));
                        ctx.content.npcs().put(id, new etrava.sim.content.NpcDef(def.id(), def.name(), def.layer(), def.sprite(),
                                def.portrait(), def.dialogue(), def.opinion(), def.knows(), def.schedule(), def.status(), def.relations(),
                                def.faction(), def.about(), def.schedules(), def.scheduleStart(),
                                new etrava.sim.content.NpcDef.Companion(new etrava.sim.content.NpcDef.Companion.Wage(0, 3), ficha,
                                        new etrava.sim.content.NpcDef.Companion.Follows(1.6), List.of(), null, true), def.standInFor(), def.quiet(), def.falas(), def.recusas()));
                        var ator = w.npcs.get(id);
                        if (ator != null) {
                            ator.areaId = v.areaId();
                            ator.hidden = false;
                            ator.x = w.player.x + 1.6;
                            ator.y = w.player.y + 0.6;
                        }
                        ctx.sim.applyNow(List.of(new Effect.Party(id, true)));
                        ctx.previous.clear();
                        return id + " no grupo";
                    }
                    case "cair", "levantar" -> {
                        if (w.party.isEmpty()) return "sem grupo";
                        String id = w.party.get(0);
                        var a = w.allies.get(id);
                        boolean cair = "cair".equals(p[1]);
                        a.estado = cair ? etrava.sim.world.World.CAIDO : etrava.sim.world.World.DE_PE;
                        a.vida = cair ? 0 : 30;
                        ctx.apres.aplicar(List.of(cair ? new SimEvent.AllyDown(id) : new SimEvent.AllyUp(id)));
                        return id + (cair ? " caiu" : " levantou");
                    }
                    default -> { return "use: grupo teste [NPC] | grupo cair | grupo levantar"; }
                }
            }
            case "figura": { // depuração (R2-07, capturas): figura FOLHA X Y [direção]; "figura limpar" tira todas
                if (p.length >= 2 && p[1].equals("limpar")) {
                    ctx.apres.figuras.clear();
                    return "figuras tiradas";
                }
                if (p.length < 4) return "use: figura FOLHA X Y [direção em radianos]";
                var d = new etrava.client.render.SceneRenderer.ActorDraw();
                d.id = "figura." + p[1] + "." + ctx.apres.figuras.size();
                d.sprite = p[1];
                d.x = num(p, 2);
                d.y = num(p, 3);
                d.facing = p.length > 4 ? num(p, 4) : 0;
                ctx.apres.figuras.add(d);
                return "figura " + p[1] + " em " + d.x + ", " + d.y;
            }
            case "carinho": // D-215: vai até o bicho manso mais perto (capturas e teste à mão)
                ctx.procurarBicho = 60;
                return "procurando um bicho manso por perto";
            case "multidao": { // depuração (F3-04, bench e capturas): multidao N força N figurantes na área; -1 volta ao normal
                if (p.length < 2) return "use: multidao N (N = -1 volta à faixa da hora)";
                int n = (int) num(p, 1);
                ctx.sim.submit(new Command.ForcarMultidao(n));
                return n < 0 ? "multidão normal" : "multidão forçada: " + n;
            }
            case "area":
                if (p.length < 2) return "áreas: " + String.join(", ", ctx.content.areas().keySet());
                if (ctx.content.area(p[1]) == null) return "área inexistente: " + p[1];
                ctx.sim.submit(new Command.EnterArea(p[1], p.length > 2 ? p[2] : null));
                return "indo para " + p[1];
            case "salvar":
                if (p.length < 2) { // sem nome: a tela de salvar
                    fecharTudo();
                    acoes.openPause();
                    ctx.menu.showSlots(true, ctx.menu::showPause);
                    return "";
                }
                return acoes.saveGame(p[1]);
            case "carregar":
                if (p.length < 2) {
                    fecharTudo();
                    ctx.menu.showPause();
                    ctx.menu.showSlots(false, ctx.menu::showPause);
                    return "";
                }
                return acoes.loadGame(p[1]);
            case "saves": {
                StringBuilder sb = new StringBuilder();
                java.io.File[] files = UserDirs.saves().toFile().listFiles((d, n) -> n.endsWith(SaveGame.EXTENSION));
                if (files != null) {
                    for (java.io.File f : files) {
                        SaveGame.Meta m = SaveGame.readMeta(f.toPath());
                        sb.append(f.getName().replace(SaveGame.EXTENSION, "")).append(": ")
                                .append(m == null ? "ilegível" : "Dia " + m.day() + ", " + m.time() + ", " + m.areaId())
                                .append("\n");
                    }
                }
                return sb.length() == 0 ? "nenhum save" : sb.toString().trim();
            }
            case "npcs": {
                StringBuilder sb = new StringBuilder();
                for (String id : ctx.content.npcs().keySet()) {
                    ActorView n = v.npc(id);
                    sb.append(String.format(Locale.ROOT, "%s: %s em %s (%.1f, %.1f)%n", id, n.activity(),
                            v.npcArea(id), n.x(), n.y()));
                }
                return sb.toString().trim();
            }
            case "cronica": {
                StringBuilder sb = new StringBuilder();
                List<etrava.sim.world.ChronicleEntry> all = v.chronicle();
                for (int i = Math.max(0, all.size() - 10); i < all.size(); i++) {
                    sb.append("tick ").append(all.get(i).tick()).append(" [").append(all.get(i).type()).append("] ")
                            .append(all.get(i).text()).append("\n");
                }
                return sb.length() == 0 ? "crônica vazia" : sb.toString().trim();
            }
            case "agendar": { // agendar HORAS TEXTO — cria um evento que interrompe sono e espera
                long at = v.clock().tick() + Math.round(num(p, 1) * v.clock().ticksPerHour());
                String text = p.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(p, 2, p.length)) : "evento";
                ctx.sim.schedule(at, true, List.of(new Effect.Chronicle("depuracao", "", text)));
                return "agendado para daqui a " + p[1] + " h";
            }
            case "avancar":
                // o que já foi pedido (ex.: "area X") vale antes de avançar: o tempo passa em X (F8)
                ctx.apres.aplicar(ctx.sim.stepPaused());
                ctx.sim.fastForward((long) (num(p, 1) * v.clock().ticksPerHour()));
                return "agora: " + v.clock().format();
            case "vel":
                ctx.timeScale = (float) Math.max(0, Math.min(20, num(p, 1)));
                return "velocidade x" + ctx.timeScale;
            case "zoom":
                ((IsoCameraRig) ctx.camera).setPixelScale((int) num(p, 1));
                return "zoom: cada pixel de arte ocupa " + (int) num(p, 1) + " px da tela (0 = vista de longe, 1 a 4)";
            case "semente":
                return "semente " + v.seed();
            case "luz":
                ctx.scene.lightingEnabled = onOff(p);
                return "luz " + (ctx.scene.lightingEnabled ? "ligada" : "desligada");
            case "presenca":
                if (ctx.scene != null) ctx.scene.presenceEnabled = p.length < 2 || !p[1].equals("off");
                return "luz de presença " + (ctx.scene != null && ctx.scene.presenceEnabled ? "ligada" : "desligada");
            case "pos-fx":
                ctx.scene.postEnabled = onOff(p);
                return "pós-processamento " + (ctx.scene.postEnabled ? "ligado" : "desligado");
            case "colisao":
                ctx.showCollision = !ctx.showCollision;
                return "";
            case "hud":
                ctx.showHud = !ctx.showHud;
                return "";
            case "validar":
                ContentValidator.Report report = ContentValidator.validate(ctx.options.contentDir(), ctx.options.assetsDir());
                List<String> out = new ArrayList<>(report.errors());
                for (String w : report.warnings()) out.add("aviso: " + w);
                return out.isEmpty() ? "conteúdo válido" : String.join("\n", out);
            case "recarregar": // R1-11: relê content/ sem reiniciar, mantendo a partida
                return Sessao.recarregarConteudo(ctx, ctx.options.contentDir(), acoes::rebuildScene);
            case "console":
                if (ctx.console == null) return "o console só existe com --debug";
                ctx.console.toggle();
                return "";
            case "aviso": // depuração (V7, capturas): um bilhete de aviso com o texto dado
                ctx.hud.aviso(line.trim().substring(Math.min(line.trim().length(), 5)).trim());
                return "";
            case "balao": // depuração (V7, capturas): balão de fala: balao ID texto
                if (p.length < 3) return "use: balao ID TEXTO (jogador para o jogador)";
                ctx.balloons.removeIf(b -> b[0].equals(p[1]));
                ctx.balloons.add(new Object[] {p[1], line.trim().substring(line.trim().indexOf(p[1]) + p[1].length()).trim(), 60f});
                return "";
            case "caravana": { // R3-07 (depuração, capturas): caravana de mentira, sem dado real no content/
                // caravana teste [HORAS]  → põe uma caravana de teste saindo do lugar do jogador daqui a HORAS horas e abre o painel
                // caravana evento saiu|chegou|roubada → injeta os eventos da caravana de teste (o Apresentador decide o aviso)
                if (p.length < 2) return "use: caravana teste [HORAS] | caravana evento saiu|chegou|roubada";
                var entradaAqui = ctx.content.areaEntry(v.areaId());
                String aqui = entradaAqui == null ? null : entradaAqui.location();
                final String idTeste = "caravana_do_sal_teste";
                switch (p[1]) {
                    case "teste" -> {
                        if (aqui == null) return "esta área não pertence a um lugar";
                        String outro = ctx.content.locations().keySet().stream().filter(k -> !k.equals(aqui)).findFirst().orElse(null);
                        if (outro == null) return "só há um lugar no conteúdo";
                        int horas = p.length > 2 ? Integer.parseInt(p[2]) : 20;
                        long saida = v.clock().tick() + (long) horas * v.clock().ticksPerHour();
                        int dia = (int) (saida / v.clock().ticksPerDay()) + 1;
                        int hora = (int) (saida % v.clock().ticksPerDay() / v.clock().ticksPerHour());
                        ctx.content.caravans().put(idTeste, new etrava.sim.content.CaravanDef(idTeste, "Caravana do sal", "teste",
                                ctx.content.routes().keySet().stream().findFirst().orElse(null), List.of(aqui, outro), new etrava.sim.content.CaravanDef.Cycle(dia, hora, 6), List.of(), 0,
                                List.of(), null, new etrava.sim.content.CaravanDef.Join(5, null)));
                        ctx.sim.stateWorld().caravans.remove(idTeste);
                        var entradaDaArea = ctx.content.areaEntry(v.areaId());
                        var saidaDeViagem = entradaDaArea.exitList().stream()
                                .filter(etrava.sim.content.ContentDb.Exit::travel).findFirst().orElse(null);
                        ctx.apres.aplicar(List.of(new SimEvent.TravelOffered(saidaDeViagem != null ? saidaDeViagem.spot() : "saida",
                                List.of(outro))));
                    }
                    case "evento" -> {
                        if (p.length < 3) return "use: caravana evento saiu|chegou|roubada";
                        switch (p[2]) {
                            case "saiu" -> ctx.apres.aplicar(List.of(new SimEvent.CaravanDeparted(idTeste, aqui)));
                            case "chegou" -> ctx.apres.aplicar(List.of(new SimEvent.CaravanArrived(idTeste, aqui, java.util.Map.of())));
                            case "roubada" -> ctx.apres.aplicar(List.of(new SimEvent.CaravanRobbed(idTeste, "roubada"),
                                    new SimEvent.CaravanArrived(idTeste, aqui, java.util.Map.of("sal", 0.5))));
                            default -> { return "use: caravana evento saiu|chegou|roubada"; }
                        }
                    }
                    default -> { return "use: caravana teste [HORAS] | caravana evento saiu|chegou|roubada"; }
                }
                return "";
            }
            case "viagem": { // R1-07 (depuração, capturas): a tela de viagem sem a máquina de viagem
                // viagem oferta [ID ...]                        → TravelOffered pelo Apresentador (rotas do conteúdo)
                // viagem oferta ID:HORAS:PORHORA:NOITE[:Nome_X] → painel com um destino de mentira (só captura)
                // viagem passo FEITAS TOTAL [linha]             → TravelProgress
                // viagem fim | viagem esc
                if (p.length < 2) return "use: viagem oferta|passo|fim|esc";
                switch (p[1]) {
                    case "oferta" -> {
                        List<String> ids = new ArrayList<>();
                        List<etrava.client.ui.telas.TelaViagem.Destino> falsos = new ArrayList<>();
                        for (int i = 2; i < p.length; i++) {
                            String[] f = p[i].split(":");
                            if (f.length < 4) {
                                ids.add(p[i]);
                                continue;
                            }
                            var lugar = ctx.content.locations().get(f[0]);
                            String nome = lugar != null ? lugar.displayName() : f.length > 4 ? f[4].replace('_', ' ') : f[0];
                            double horas = Double.parseDouble(f[1]);
                            String risco = etrava.client.ui.telas.TelaViagem.chaveDeRisco(List.of(new etrava.client.ui.telas.TelaViagem.Perna(
                                    horas, Double.parseDouble(f[2]), Double.parseDouble(f[3]))));
                            falsos.add(new etrava.client.ui.telas.TelaViagem.Destino(f[0], nome, horas, risco));
                        }
                        if (!falsos.isEmpty()) ctx.apres.viagem().oferecer(falsos);
                        else {
                            if (ids.isEmpty()) ids.addAll(ctx.content.locations().keySet());
                            var entradaDaArea = ctx.content.areaEntry(v.areaId());
                            var saidaDeViagem = entradaDaArea == null ? null : entradaDaArea.exitList().stream()
                                    .filter(etrava.sim.content.ContentDb.Exit::travel).findFirst().orElse(null);
                            ctx.apres.aplicar(List.of(new SimEvent.TravelOffered(saidaDeViagem != null ? saidaDeViagem.spot() : "saida", ids)));
                        }
                    }
                    case "passo" -> {
                        if (p.length < 4) return "use: viagem passo FEITAS TOTAL [linha]";
                        String resto = p.length > 4 ? line.trim().split("\\s+", 5)[4] : null;
                        double feitas = Double.parseDouble(p[2]);
                        // sem a máquina o relógio não anda: a tela recebe o relógio de quando a hora acabaria
                        var agora = new etrava.sim.time.GameClock(v.clock().ticksPerDay());
                        agora.setTick(v.clock().tick() + Math.round(feitas * v.clock().ticksPerHour()));
                        ctx.apres.viagem().andar(new SimEvent.TravelProgress(0, feitas, Double.parseDouble(p[3]), resto), agora);
                    }
                    case "fim" -> {
                        var area = ctx.content.areaEntry(v.areaId());
                        ctx.apres.aplicar(List.of(new SimEvent.TravelEnded(area != null ? area.location() : null, false)));
                    }
                    case "esc" -> {
                        return ctx.apres.escViagem() ? "" : "nada de viagem na tela";
                    }
                    default -> {
                        return "use: viagem oferta|passo|fim|esc";
                    }
                }
                return "";
            }
            case "pele": { // U1: troca a pele da interface (ferrugem | caldris | nenhuma = o tema de hoje)
                var tema = ctx.hud.tema();
                if (p.length < 2) return "pele atual: " + (tema.pele() == null ? "nenhuma" : tema.pele());
                tema.pele(p[1].equalsIgnoreCase("nenhuma") ? null : p[1]);
                return "pele: " + (tema.pele() == null ? "nenhuma (tema de hoje)" : tema.pele());
            }
            case "cursor": // depuração (V7): o cursor atual e se o mouse está sobre a interface
                return ctx.hud.ui().cursorAtual() + (acoes.overInterface() ? " (sobre a interface)" : "");
            case "sair":
                Gdx.app.exit();
                return "";
            default:
                return "comando desconhecido: " + p[0] + " (digite 'ajuda')";
        }
    }

    /** Fecha toda tela aberta por comando (depuração): janelas, caderno, folhas, comércio, conversa, menu e a massa do VT-08. */
    private void fecharTudo() {
        ctx.massa.desligar();
        ctx.ui.closeWindows();
        ctx.ui.closeNotebook();
        ctx.ui.closeDeath();
        if (ctx.sim != null) {
            if (ctx.sim.view().trade() != null) ctx.sim.submit(new Command.CloseTrade());
            if (ctx.sim.view().dialogue() != null) ctx.sim.submit(new Command.LeaveDialogue());
        }
        if (ctx.menu.isOpen() && ctx.menu.inGame()) ctx.menu.close();
    }

    /** Escolhe a opção que começa com {@code texto}; false se não há. */
    private boolean escolherQue(String texto) {
        var d = ctx.sim.view().dialogue();
        for (int i = 0; d != null && i < d.choices().size(); i++) {
            if (!d.choices().get(i).text().startsWith(texto)) continue;
            ctx.sim.submit(new Command.Choose(i));
            ctx.sim.step();
            return true;
        }
        return false;
    }

    /** Põe o jogador num ponto livre perto de (x, y), a {@code raio} de distância se possível (depuração). */
    private void irPerto(double x, double y, double raio) {
        double[][] desvios = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}, {-0.7, -0.7},
                {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {0, 0}};
        for (double[] d : desvios) {
            double tx = x + d[0] * Math.max(raio, 0.5), ty = y + d[1] * Math.max(raio, 0.5);
            ctx.sim.submit(new Command.Teleport(tx, ty));
            List<SimEvent> events = ctx.sim.stepPaused();
            if (!events.isEmpty()) acoes.handleEvents(events);
            WorldView w = ctx.sim.view();
            if (Math.hypot(w.playerX() - tx, w.playerY() - ty) < 0.01) {
                ctx.camera.snapTo(w.playerX(), w.playerY());
                ctx.previous.clear();
                acoes.capturePrevious(w);
                return;
            }
        }
    }

    /** O centro de célula livre mais perto de (x, y), em anéis de até {@code raio} células; null se não houver (depuração). */
    private double[] pontoLivrePerto(double x, double y, int raio) {
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y);
        for (int r = 1; r <= raio; r++) {
            double melhor = Double.MAX_VALUE;
            double[] achado = null;
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    if (!ctx.sim.nav().inBounds(cx + dx, cy + dy)) continue;
                    double tx = cx + dx + 0.5, ty = cy + dy + 0.5;
                    if (ctx.sim.nav().isBlockedAt(tx, ty)) continue;
                    double d = Math.hypot(tx - x, ty - y);
                    if (d < melhor) {
                        melhor = d;
                        achado = new double[] {tx, ty};
                    }
                }
            }
            if (achado != null) return achado;
        }
        return null;
    }

    /** Escreve um tick como "Dia N, HH:MM" (para o console). */
    private static final class GameClockStamp {
        private final etrava.sim.time.GameClock clock;

        GameClockStamp(WorldView v) {
            clock = new etrava.sim.time.GameClock(v.clock().ticksPerDay());
        }

        String format(long tick) {
            clock.setTick(tick);
            return clock.format();
        }
    }

    private static boolean onOff(String[] parts) {
        if (parts.length < 2) throw new IllegalArgumentException("use on ou off");
        return parts[1].equalsIgnoreCase("on");
    }

    private static double num(String[] parts, int index) {
        if (index >= parts.length) throw new IllegalArgumentException("faltou um número");
        try {
            return Double.parseDouble(parts[index].replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("número inválido: " + parts[index]);
        }
    }

    /**
     * Visita áreas uma a uma, pelo mesmo comando de troca de área do jogo ({@link Command.EnterArea}),
     * esperando 2 s em cada e escrevendo no log {@code VISITAR <área> ok} ou {@code VISITAR <área> FALHOU: <motivo>}.
     * Ao fim devolve o jogador à área onde estava. Quem a movimenta a cada quadro é o {@link Automatico}.
     */
    /** Uma rotina automática do console (visita, viagem de fumaça) que o jogador automático espera acabar. */
    interface Rotina {
        /** Avança um quadro; devolve {@code true} quando terminou. */
        boolean atualizar(float dt);

        /** O que vem depois de esta terminar; null se nada. */
        default Rotina seguinte() { return null; }
    }

    static final class Visita implements Rotina {
        private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(etrava.client.EtravaGame.class);
        private static final float ESPERA = 2f, LIMITE_CHEGADA = 5f;
        private final Contexto ctx;
        private final List<String> alvos;
        private final String origem;
        private int indice;
        private boolean enviado, voltando;
        private float tempo;
        private int falhas;
        private Rotina depois;

        Visita(Contexto ctx, List<String> alvos) {
            this.ctx = ctx;
            this.alvos = alvos;
            this.origem = ctx.sim.view().areaId();
        }

        void depois(Rotina r) { this.depois = r; }

        @Override public Rotina seguinte() { return depois; }

        @Override public boolean atualizar(float dt) {
            if (ctx.sim == null) {
                LOG.info("VISITAR interrompida: o jogo foi para o menu");
                return true;
            }
            if (voltando) {
                tempo += dt;
                if (origem.equals(ctx.sim.view().areaId()) || tempo > LIMITE_CHEGADA) {
                    LOG.info("VISITAR fim: {} área(s), {} falha(s); jogador de volta em {}", alvos.size(), falhas, ctx.sim.view().areaId());
                    return true;
                }
                return false;
            }
            if (indice >= alvos.size()) {
                voltando = true;
                tempo = 0;
                if (!origem.equals(ctx.sim.view().areaId())) ctx.sim.submit(new Command.EnterArea(origem, null));
                return false;
            }
            String alvo = alvos.get(indice);
            tempo += dt;
            if (!enviado) {
                // o núcleo recusa calado a troca de área com conversa ou comércio abertos: fecha pelo caminho normal do jogo
                WorldView v = ctx.sim.view();
                if (v.dialogue() != null && tempo < LIMITE_CHEGADA) {
                    ctx.sim.submit(new Command.LeaveDialogue());
                    return false;
                }
                if (v.trade() != null && tempo < LIMITE_CHEGADA) {
                    ctx.sim.submit(new Command.CloseTrade());
                    return false;
                }
                if (v.dialogue() != null || v.trade() != null) {
                    proxima(alvo, motivoDaRecusa(v));
                    return false;
                }
                enviado = true;
                tempo = 0;
                if (!alvo.equals(v.areaId())) ctx.sim.submit(new Command.EnterArea(alvo, null));
                return false;
            }
            boolean la = alvo.equals(ctx.sim.view().areaId());
            if (!la) {
                if (tempo > LIMITE_CHEGADA) proxima(alvo, motivoDaRecusa(ctx.sim.view()) + " (estava em " + ctx.sim.view().areaId() + ")");
            } else if (tempo >= ESPERA) {
                proxima(alvo, null);
            }
            return false;
        }

        private static String motivoDaRecusa(WorldView v) {
            if (v.dialogue() != null) return "em conversa, que não fechou";
            if (v.trade() != null) return "comércio ou contêiner aberto, que não fechou";
            if (v.dead()) return "jogador morto";
            return "a troca de área foi recusada ou não aconteceu em " + LIMITE_CHEGADA + " s";
        }

        private void proxima(String alvo, String falha) {
            if (falha == null) LOG.info("VISITAR {} ok", alvo);
            else {
                falhas++;
                LOG.info("VISITAR {} FALHOU: {}", alvo, falha);
            }
            indice++;
            enviado = false;
            tempo = 0;
        }
    }

    /**
     * R1-09: a viagem da fumaça. Da estrada, viaja até Brasa-Velha pela estrada do cobre (rota real, 12 h) e volta ao
     * Posto da Encruzilhada, pelo caminho do jogo ({@code Command.Travel}); cada perna vai para o log como
     * {@code VIAGEM ida ok} ou {@code VIAGEM ida FALHOU: motivo}.
     */
    static final class ViagemDeFumaca implements Rotina {
        private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(etrava.client.EtravaGame.class);
        private static final float LIMITE = 30f; // a rota real tem 12 h e quatro pernas (R5-14)
        static final String DESTINO = "brasa_velha", VOLTA = "posto_encruzilhada";
        private final Contexto ctx;
        private final String origem;
        /** 0 vai à estrada, 1 espera a ida, 2 espera a volta, 3 volta ao ponto de origem. */
        private int fase;
        private float tempo;
        private int falhas;
        private int retomadas;
        private float ultimaRetomada;

        ViagemDeFumaca(Contexto ctx) {
            this.ctx = ctx;
            this.origem = ctx.sim.view().areaId();
        }

        @Override public boolean atualizar(float dt) {
            if (ctx.sim == null) {
                LOG.info("VIAGEM interrompida: o jogo foi para o menu");
                return true;
            }
            WorldView v = ctx.sim.view();
            tempo += dt;
            switch (fase) {
                case 0 -> {
                    if (v.dialogue() != null) ctx.sim.submit(new Command.LeaveDialogue());
                    else if (v.trade() != null) ctx.sim.submit(new Command.CloseTrade());
                    else if (!"estrada".equals(v.areaId())) ctx.sim.submit(new Command.EnterArea("estrada", null));
                    else {
                        ctx.sim.stateWorld().flags.put(etrava.sim.world.Lugares.VISITADO + DESTINO, true);
                        ctx.sim.submit(new Command.Travel(DESTINO, etrava.sim.travel.Viagem.A_PE));
                        fase = 1;
                        tempo = 0;
                    }
                    if (fase == 0 && tempo > LIMITE) {
                        falhar("ida", "não chegou à estrada (estava em " + v.areaId() + ")");
                        return true;
                    }
                }
                case 1 -> {
                    if ("brasa_velha".equals(v.areaId()) && ctx.sim.stateWorld().journey == null) {
                        LOG.info("VIAGEM ida ok");
                        ctx.sim.submit(new Command.Travel(VOLTA, etrava.sim.travel.Viagem.A_PE));
                        fase = 2;
                        tempo = 0;
                    } else if (ctx.sim.stateWorld().journey != null && v.dialogue() == null && tempo - ultimaRetomada > 1.5f
                            && retomadas < 6) {
                        // a viagem parou no caminho (emboscada resolvida, parada): segue, como o jogador faria
                        retomadas++;
                        ultimaRetomada = tempo;
                        ctx.sim.submit(new Command.Travel(DESTINO, etrava.sim.travel.Viagem.A_PE));
                    } else if (tempo > LIMITE) {
                        falhar("ida", "não chegou a Brasa-Velha em " + LIMITE + " s (estava em " + v.areaId() + ", jornada " + ctx.sim.stateWorld().journey + ", hora " + v.clock().tick() + ")");
                        fase = 3;
                    }
                }
                case 2 -> {
                    if ("estrada".equals(v.areaId()) && ctx.sim.stateWorld().journey == null) {
                        LOG.info("VIAGEM volta ok");
                        fase = 3;
                    } else if (tempo > LIMITE) {
                        falhar("volta", "não voltou à estrada em " + LIMITE + " s (estava em " + v.areaId() + ")");
                        fase = 3;
                    }
                }
                default -> {
                    if (!origem.equals(v.areaId())) ctx.sim.submit(new Command.EnterArea(origem, null));
                    LOG.info("VIAGEM fim: {} falha(s)", falhas);
                    return true;
                }
            }
            return false;
        }

        private void falhar(String perna, String motivo) {
            falhas++;
            LOG.info("VIAGEM {} FALHOU: {}", perna, motivo);
        }
    }

    /**
     * R8-06 ({@code viajar LUGAR seguir}): quando a viagem para no caminho (parada, encontro resolvido), manda seguir,
     * como o jogador faria pela tela de viagem, até chegar ou passar de 60 s.
     */
    static final class SeguirViagem implements Rotina {
        private final Contexto ctx;
        private final String destino;
        private float tempo, ultima;

        SeguirViagem(Contexto ctx, String destino) {
            this.ctx = ctx;
            this.destino = destino;
        }

        @Override public boolean atualizar(float dt) {
            if (ctx.sim == null) return true;
            tempo += dt;
            var w = ctx.sim.stateWorld();
            if (w.journey == null && tempo > 0.5f) return true; // chegou (ou a viagem não começou)
            if (w.journey != null && ctx.sim.view().dialogue() == null && tempo - ultima > 1f) {
                ultima = tempo;
                ctx.sim.submit(new Command.Travel(destino, etrava.sim.travel.Viagem.A_PE));
            }
            return tempo > 60f;
        }
    }
}
