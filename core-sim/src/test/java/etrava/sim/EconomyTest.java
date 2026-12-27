package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.ActorView;
import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.api.TradeView;
import etrava.sim.api.WorkerPolicy;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ItemDef;
import etrava.sim.content.MerchantDef;
import etrava.sim.economy.Economy;
import etrava.sim.rules.Effect;
import etrava.sim.validation.ContentValidator;
import etrava.sim.world.MerchantState;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** M5: itens, comércio, preços, trabalhos, habilidades, fome, contêineres com dono e reputação (AT-09). */
class EconomyTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Começa onde a origem manda: na oficina de Avel, às 06:00. */
    private static Simulation newSim(long seed) {
        return Simulation.newGame(content, seed, null);
    }

    private static void enter(Simulation sim, String area) {
        if (!area.equals(sim.view().areaId())) step(sim, new Command.EnterArea(area, null));
    }

    private static long hours(Simulation sim, double h) {
        return Math.round(h * sim.view().clock().ticksPerHour());
    }

    /** Leva o relógio até a próxima vez que marcar esta hora. */
    private static void at(Simulation sim, double hour) {
        double now = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(hours(sim, (hour - now + 24) % 24));
    }

    private static List<SimEvent> step(Simulation sim, Command... commands) {
        for (Command c : commands) sim.submit(c);
        return sim.step();
    }

    /** Põe o jogador em cima de um NPC, na área dele (os pontos da agenda nunca são bloqueados). */
    private static void goTo(Simulation sim, String npcId) {
        enter(sim, sim.view().npcArea(npcId));
        ActorView npc = sim.view().npc(npcId);
        step(sim, new Command.Teleport(npc.x(), npc.y()));
    }

    private static int choiceIndex(Simulation sim, String startsWith) {
        List<DialogueView.Choice> choices = sim.view().dialogue().choices();
        for (int i = 0; i < choices.size(); i++) if (choices.get(i).text().startsWith(startsWith)) return i;
        fail("escolha não encontrada: " + startsWith + " em " + choices);
        return -1;
    }

    /** O serviço corre inteiro, sem imprevisto (D-226; o que eles fazem está em ImprevistoTest). */
    private static void semImprevistos(Simulation sim) {
        for (String id : content.incidents().keySet()) sim.stateWorld().flags.put(Economy.IMPREVISTO + id, true);
    }

    private static void give(Simulation sim, String item, int qty, int money) {
        sim.applyNow(List.of(new Effect.Give(item, qty, money)));
    }

    // ---------------------------------------------------------------- conteúdo e origem

    @Test
    void conteudoDoM5CarregaEValida() {
        assertTrue(content.items().size() >= 25);
        assertTrue(content.merchants().size() >= 2, "mercadores: " + content.merchants().size()); // a 0.2 acrescenta os de Brasa-Velha
        assertTrue(content.jobs().size() >= 6, "trabalhos: " + content.jobs().size()); // a 0.2 acrescenta os de Brasa-Velha
        assertEquals(6, content.skills().list().size());
        assertEquals("pedra_mansa", content.origin().id());
        assertTrue(ContentValidator.validate(content).isEmpty(), ContentValidator.validate(content).toString());
        assertEquals("taverna", content.merchantOf("taberneira").id());
        assertNull(content.merchantOf("moleiro"));
    }

    @Test
    void personagemComecaComOQueAOrigemDa() {
        Simulation sim = newSim(1);
        var v = sim.view();
        assertEquals(8, v.money());
        assertEquals(2, v.inventory().get("pao"));
        assertEquals("martelo", v.equipment().get("mainHand"));
        assertEquals("camisa_linho", v.equipment().get("body"));
        assertEquals(20.0, v.skills().get("oficio"), 1e-9);
        assertEquals(0.0, v.hunger(), 1e-9);
        assertEquals(6, v.skills().size());
        assertEquals(1, sim.economy().count("martelo"));
    }

    // ---------------------------------------------------------------- AT-09

    @Test
    void at09_depoisDeE2OSalSobeNoPostoEAReposicaoVoltaOEstoqueAosLimites() {
        Simulation sim = newSim(9);
        Economy eco = sim.economy();
        MerchantDef posto = content.merchants().get("posto");
        ItemDef sal = content.items().get("sal_medicinal"), corda = content.items().get("corda");
        int salAntes = eco.buyPrice(posto, sal), cordaAntes = eco.buyPrice(posto, corda);

        sim.applyNow(List.of(new Effect.Arc("e2_sal", "subiu"))); // E2 acontece
        assertTrue(sim.view().flag("sal_subiu"));
        assertEquals(1.5, sim.view().priceMod("sal"), 1e-9);
        double comercio = 1 - eco.skill(Economy.COMMERCE) * Economy.COMMERCE_WEIGHT;
        assertEquals(Math.round(sal.value() * 1.5 * comercio), eco.buyPrice(posto, sal));
        assertTrue(eco.buyPrice(posto, sal) > salAntes);
        assertEquals(cordaAntes, eco.buyPrice(posto, corda), "item sem sal não muda");
        assertTrue(eco.buyPrice(posto, content.items().get("carne_salgada"))
                > Math.round(content.items().get("carne_salgada").value() * comercio));

        // o jogador esvazia o sal e entope o comerciante de pregos
        step(sim, new Command.EnterArea("estrada", null));
        give(sim, null, 0, 500);
        give(sim, "pregos", 12, 0);
        step(sim, new Command.OpenTrade("posto"));
        assertNotNull(sim.view().trade());
        for (int i = 0; i < 5; i++) sim.submit(new Command.Buy("sal_medicinal"));
        for (int i = 0; i < 12; i++) sim.submit(new Command.Sell("pregos"));
        sim.step();
        MerchantState s = sim.stateWorld().merchants.get("posto");
        assertEquals(0, s.qty("sal_medicinal"));
        assertEquals(20, s.qty("pregos"));
        step(sim, new Command.CloseTrade());

        sim.fastForward(hours(sim, 24 * 3)); // reposição de 3 em 3 dias
        for (MerchantDef.Entry e : posto.stockList()) {
            int qty = s.qty(e.item());
            assertTrue(qty >= e.min() && qty <= e.max(), e.item() + " fora dos limites: " + qty);
        }
        assertEquals(5, s.qty("sal_medicinal"));
        assertEquals(8, s.qty("pregos"));
        assertTrue(s.cash >= posto.cash());
    }

    // ---------------------------------------------------------------- comércio

    @Test
    void comprarEVenderMexemNoDinheiroDosDoisLadosETreinamComercio() {
        Simulation sim = newSim(2);
        at(sim, 16); // Marta serve no balcão à tarde
        enter(sim, "taverna");
        assertTrue(sim.economy().canTrade(content.merchants().get("taverna")));
        long tick = sim.view().clock().tick();
        step(sim, new Command.OpenTrade("taverna"));
        TradeView t = sim.tradeView();
        assertEquals("Marta, da taverna", t.name());
        assertFalse(t.container());
        assertEquals(40, t.partnerCash());
        TradeView.Offer pao = t.offers().stream().filter(o -> o.item().equals("pao")).findFirst().orElseThrow();
        double comercio = sim.view().skills().get("comercio");

        step(sim, new Command.Buy("pao"));
        assertEquals(8 - pao.price(), sim.view().money());
        assertEquals(3, sim.view().inventory().get("pao"));
        assertEquals(40 + pao.price(), sim.tradeView().partnerCash());
        assertTrue(sim.view().skills().get("comercio") > comercio);
        assertEquals(tick, sim.view().clock().tick(), "o relógio para com o comércio aberto (RF-324)");
        assertTrue(sim.stepPaused().isEmpty());

        // a taverna compra o que sai da horta, por menos do que vende: não dá para lucrar indo e voltando
        give(sim, "legumes", 2, 0);
        ItemDef legumes = content.items().get("legumes");
        MerchantDef taverna = content.merchants().get("taverna");
        int venda = sim.tradeView().wants().stream().filter(o -> o.item().equals("legumes")).findFirst().orElseThrow().price();
        assertTrue(venda > 0 && venda < sim.economy().buyPrice(taverna, legumes));
        int antes = sim.view().money();
        step(sim, new Command.Sell("legumes"));
        assertEquals(antes + venda, sim.view().money());
        // maçã vale tão pouco que ela não compra
        assertEquals(0, sim.economy().sellPrice(taverna, content.items().get("maca")));
        step(sim, new Command.Sell("maca"));
        assertEquals(1, sim.view().inventory().get("maca"));
        // a taverna não compra ferramenta
        step(sim, new Command.Unequip("mainHand"));
        int dinheiro = sim.view().money();
        step(sim, new Command.Sell("martelo"));
        assertEquals(dinheiro, sim.view().money());
        assertTrue(sim.tradeView().wants().stream().noneMatch(o -> o.item().equals("martelo")));
        // sem dinheiro, não compra
        sim.stateWorld().moedas.put("cobre", 0);
        step(sim, new Command.Buy("queijo"));
        assertEquals(0, sim.view().inventory().getOrDefault("queijo", 0));
        assertTrue(sim.tradeView().offers().stream().noneMatch(TradeView.Offer::possible));
        // andar com o comércio aberto não vale
        step(sim, new Command.MoveTo(4, 5));
        assertFalse(sim.view().hasDestination());
        List<SimEvent> fechou = step(sim, new Command.CloseTrade());
        assertTrue(fechou.contains(new SimEvent.TradeClosed("taverna")));
        assertNull(sim.view().trade());
        assertTrue(sim.view().clock().tick() > tick);
    }

    @Test
    void opiniaoEComercioMexemNoPreco() {
        Simulation sim = newSim(3);
        Economy eco = sim.economy();
        MerchantDef posto = content.merchants().get("posto");
        ItemDef gibao = content.items().get("gibao_couro");
        int neutro = eco.buyPrice(posto, gibao), pagaNeutro = eco.sellPrice(posto, gibao);
        sim.applyNow(List.of(new Effect.Opinion("comerciante_posto", 100)));
        assertTrue(eco.buyPrice(posto, gibao) < neutro);
        assertTrue(eco.sellPrice(posto, gibao) > pagaNeutro);
        assertEquals(-20, eco.opinionPercent(posto));
        sim.applyNow(List.of(new Effect.Opinion("comerciante_posto", -200)));
        assertTrue(eco.buyPrice(posto, gibao) > neutro);
        sim.stateWorld().skills.put("comercio", 100.0);
        sim.applyNow(List.of(new Effect.Opinion("comerciante_posto", 200)));
        assertTrue(eco.sellPrice(posto, gibao) <= eco.buyPrice(posto, gibao), "mesmo no melhor caso, sem lucro garantido");
    }

    @Test
    void reputacaoRuimFechaACozinhaMasNaoAConversa() {
        Simulation sim = newSim(4);
        at(sim, 16);
        enter(sim, "taverna");
        List<Effect> raiva = new ArrayList<>();
        for (var npc : content.npcs().values())
            if ("pedra_mansa".equals(npc.faction())) raiva.add(new Effect.Opinion(npc.id(), -30 - sim.view().opinion(npc.id())));
        sim.applyNow(raiva);
        assertEquals(-30, sim.economy().reputation("pedra_mansa"));
        assertEquals(0, sim.economy().reputation("comunidade_que_nao_existe"));
        List<SimEvent> events = step(sim, new Command.OpenTrade("taverna"));
        assertNull(sim.view().trade());
        assertTrue(events.stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && l.npcId().equals("taberneira")));

        goTo(sim, "taberneira");
        step(sim, new Command.Talk("taberneira"));
        assertNull(sim.view().dialogue(), "de mal, ela responde torto primeiro (D-240)");
        step(sim, new Command.Talk("taberneira"));
        assertNotNull(sim.view().dialogue());
        step(sim, new Command.Choose(choiceIndex(sim, "O que tem no caldeirão")));
        assertTrue(sim.view().dialogue().text().startsWith("Para você a cozinha fechou"));
    }

    @Test
    void conversaAbreOComercioQuandoAcaba() {
        Simulation sim = newSim(5);
        at(sim, 16);
        goTo(sim, "taberneira");
        step(sim, new Command.Talk("taberneira"));
        List<SimEvent> events = step(sim, new Command.Choose(choiceIndex(sim, "O que tem no caldeirão")));
        assertNull(sim.view().dialogue());
        assertTrue(events.contains(new SimEvent.TradeOpened("taverna", false)));
        assertNotNull(sim.tradeView());
    }

    // ---------------------------------------------------------------- trabalho

    @Test
    void trabalharPagaGastaTempoTreinaEUmaVezPorDia() {
        Simulation sim = newSim(6);
        semImprevistos(sim);
        double oficio = sim.view().skills().get("oficio");
        List<SimEvent> events = step(sim, new Command.Work("oficina"));
        SimEvent.JobFinished done = events.stream().filter(e -> e instanceof SimEvent.JobFinished)
                .map(e -> (SimEvent.JobFinished) e).findFirst().orElseThrow();
        assertEquals(4.0, done.hours(), 1e-9);
        assertEquals(Math.round(8 * (1 + oficio / 100 * Economy.PAY_SKILL_BONUS)), done.pay());
        assertEquals(8 + done.pay(), sim.view().money());
        assertEquals(10, sim.view().clock().hour());
        assertTrue(sim.view().skills().get("oficio") > oficio);
        assertEquals(1.0, sim.view().var("dias_de_trabalho"), 1e-9);
        assertEquals(46, sim.view().opinion("avel"), "35 do arquivo, 10 da origem e 1 do serviço");
        assertTrue(sim.view().hunger() > 15, "quatro horas de trabalho dão fome");
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("trabalho")));

        int money = sim.view().money();
        events = step(sim, new Command.Work("oficina")); // de novo no mesmo dia: não
        assertTrue(events.contains(new SimEvent.JobRefused("oficina")));
        assertEquals(money, sim.view().money());
        // fora da janela de horário também não
        at(sim, 20);
        assertFalse(sim.economy().canWork(content.jobs().get("colheita")));
        assertTrue(step(sim, new Command.Work("nao_existe")).contains(new SimEvent.JobRefused("nao_existe")));
    }

    @Test
    void famintoRendeMetade() {
        Simulation sim = newSim(7);
        semImprevistos(sim);
        sim.stateWorld().hunger = 95;
        assertTrue(sim.economy().starving());
        List<SimEvent> events = step(sim, new Command.Work("oficina"));
        SimEvent.JobFinished done = (SimEvent.JobFinished) events.stream()
                .filter(e -> e instanceof SimEvent.JobFinished).findFirst().orElseThrow();
        double oficio = 20;
        assertEquals(Math.round(8 * (1 + oficio / 100 * Economy.PAY_SKILL_BONUS) * 0.5), done.pay());
        assertEquals(List.of(new SimEvent.Menos("fome", 0)), done.menos(), "o bilhete diz por quê"); // D-262
        assertEquals(100, sim.view().hunger(), 1e-9);
    }

    @Test
    void trabalhoPelaConversaComOFerreiro() {
        Simulation sim = newSim(8);
        semImprevistos(sim);
        goTo(sim, "ferreiro");
        step(sim, new Command.Talk("ferreiro"));
        step(sim, new Command.Choose(choiceIndex(sim, "Precisa de mão")));
        List<SimEvent> events = step(sim, new Command.Choose(choiceIndex(sim, "Começo agora")));
        assertNull(sim.view().dialogue());
        assertTrue(events.stream().anyMatch(e -> e instanceof SimEvent.JobFinished j && j.jobId().equals("forja")));
        // depois de trabalhar, a oferta some da conversa
        goTo(sim, "ferreiro");
        step(sim, new Command.Talk("ferreiro"));
        assertTrue(sim.view().dialogue().choices().stream().noneMatch(c -> c.text().startsWith("Precisa de mão")));
    }

    @Test
    void labiaNaConversaTreinaEMudaAOpiniao() {
        Simulation sim = newSim(10);
        step(sim, new Command.EnterArea("estrada", null));
        sim.applyNow(List.of(new Effect.SetVar("servicos_no_posto", 2)));
        goTo(sim, "comerciante_posto");
        step(sim, new Command.Talk("comerciante_posto"));
        double labia = sim.view().skills().get("labia");
        int i = choiceIndex(sim, "Pelo tanto");
        assertEquals("Lábia", sim.view().dialogue().choices().get(i).tag());
        step(sim, new Command.Choose(i));
        assertTrue(sim.view().skills().get("labia") > labia);
        assertEquals(12, sim.view().opinion("comerciante_posto"));
    }

    // ---------------------------------------------------------------- fome, mochila e corpo

    @Test
    void fomeSobeComOTempoECaiAoComer() {
        Simulation sim = newSim(11);
        sim.fastForward(hours(sim, 12));
        assertEquals(50, sim.view().hunger(), 0.5);
        List<SimEvent> events = sim.stepPaused(); // só o que o tempo deixou pendente; nada foi usado
        assertTrue(events.stream().noneMatch(e -> e instanceof SimEvent.ItemUsed));
        sim.submit(new Command.UseItem("pao"));
        events = sim.stepPaused();
        assertTrue(events.contains(new SimEvent.ItemUsed("pao")), events.toString());
        assertEquals(20, sim.view().hunger(), 0.5);
        assertEquals(1, sim.view().inventory().get("pao"));
        sim.submit(new Command.UseItem("martelo")); // não se come martelo
        sim.stepPaused();
        assertEquals(1, sim.economy().count("martelo"));
        sim.fastForward(hours(sim, 48));
        assertEquals(100, sim.view().hunger(), 1e-9);
    }

    @Test
    void equiparTrocaOQueEstavaNoEncaixe() {
        Simulation sim = newSim(12);
        give(sim, "gibao_couro", 1, 0);
        double peso = sim.economy().weight();
        sim.submit(new Command.Equip("gibao_couro"));
        sim.stepPaused();
        assertEquals("gibao_couro", sim.view().equipment().get("body"));
        assertEquals(1, sim.view().inventory().get("camisa_linho"));
        assertEquals(peso, sim.economy().weight(), 1e-9);
        sim.submit(new Command.Equip("pao")); // pão não se veste
        sim.submit(new Command.Unequip("head")); // nada na cabeça
        sim.submit(new Command.Unequip("body"));
        sim.stepPaused();
        assertNull(sim.view().equipment().get("body"));
        assertEquals(1, sim.view().inventory().get("gibao_couro"));
        // a bolsa de cinto aumenta a carga
        double cap = sim.economy().capacity();
        give(sim, "bolsa_cinto", 1, 0);
        sim.submit(new Command.Equip("bolsa_cinto"));
        sim.stepPaused();
        assertEquals(cap + 6, sim.economy().capacity(), 1e-9);
        // efeito take tira da mochila e, se faltar, do corpo
        sim.applyNow(List.of(new Effect.Take("bolsa_cinto", 1, 3)));
        assertEquals(0, sim.economy().count("bolsa_cinto"));
        assertEquals(5, sim.view().money());
    }

    @Test
    void cargaDemaisDeixaOPersonagemLento() {
        Simulation leve = newSim(13), pesado = newSim(13);
        give(pesado, "farinha", 10, 0);
        assertTrue(pesado.economy().overloaded());
        assertFalse(leve.economy().overloaded());
        double[] andou = new double[2];
        Simulation[] sims = {leve, pesado};
        for (int i = 0; i < 2; i++) {
            double x = sims[i].view().playerX(), y = sims[i].view().playerY();
            step(sims[i], new Command.MoveDir(1, 1));
            for (int t = 0; t < 5; t++) sims[i].step();
            andou[i] = Math.hypot(sims[i].view().playerX() - x, sims[i].view().playerY() - y);
        }
        assertTrue(andou[0] > 0);
        assertEquals(Economy.OVERLOAD_SPEED, andou[1] / andou[0], 0.05);
    }

    // ---------------------------------------------------------------- contêineres com dono

    @Test
    void pegarDoQueTemDonoERouboSeAlguemVir() {
        Simulation sim = newSim(14);
        at(sim, 10); // o moleiro e a filha trabalham na mó
        enter(sim, "moinho");
        double[] feno = sim.economy().containerPoint(content.containers().get("sacos_moinho"));
        step(sim, new Command.Teleport(feno[0], feno[1]));
        step(sim, new Command.OpenContainer("sacos_moinho"));
        TradeView t = sim.tradeView();
        assertTrue(t.container());
        assertEquals("Tomé, o moleiro", t.owner());
        assertEquals(3, t.offers().get(0).qty());
        int nalia = sim.view().opinion("nalia");
        List<SimEvent> events = step(sim, new Command.TakeItem("farinha"));
        assertEquals(1, sim.view().inventory().get("farinha"));
        assertTrue(events.stream().anyMatch(e -> e instanceof SimEvent.DeedSeen d && d.deedId().equals("roubo")));
        assertEquals(nalia - 30, sim.view().opinion("nalia"));
        assertTrue(sim.view().npcKnowledge("nalia").containsKey("jogador_roubou"));
        step(sim, new Command.CloseTrade());
        enter(sim, "vila");

        // de madrugada, todo mundo dorme: ninguém vê
        at(sim, 2);
        double[] horta = sim.economy().containerPoint(content.containers().get("cesto_horta"));
        step(sim, new Command.Teleport(horta[0], horta[1]));
        int curandeira = sim.view().opinion("curandeira");
        step(sim, new Command.OpenContainer("cesto_horta"));
        events = step(sim, new Command.TakeItem("ervas"));
        assertTrue(events.stream().noneMatch(e -> e instanceof SimEvent.DeedSeen));
        assertEquals(curandeira, sim.view().opinion("curandeira"));
        assertEquals(1, sim.view().inventory().get("ervas"));
        step(sim, new Command.CloseTrade());

        // longe do contêiner, o personagem anda até lá e abre ao chegar
        var praca = content.area("vila").spots().get("praca");
        step(sim, new Command.Teleport(praca.x(), praca.y()));
        step(sim, new Command.MoveTo(horta[0] - 6, horta[1]));
        for (int i = 0; i < 300 && sim.view().playerMoving(); i++) sim.step();
        step(sim, new Command.OpenContainer("cesto_horta"));
        for (int i = 0; i < 600 && sim.view().trade() == null; i++) sim.step();
        assertNotNull(sim.view().trade());
    }

    @Test
    void donoRepoeOContainerComOTempo() {
        Simulation sim = newSim(15);
        sim.stateWorld().containers.get("sacos_moinho").put("farinha", 0);
        sim.fastForward(hours(sim, 24 * 2));
        assertEquals(3, sim.stateWorld().containers.get("sacos_moinho").get("farinha"));
    }

    // ---------------------------------------------------------------- viver trabalhando (marco M5)

    @Test
    void m5_dezDiasSoTrabalhandoEComerciando() {
        Simulation sim = newSim(42);
        WorkerPolicy policy = new WorkerPolicy(sim, "taverna");
        policy.run(10);
        var v = sim.view();
        assertEquals(11, v.clock().day());
        assertTrue(policy.maxHunger() < Economy.STARVING, "nunca passou fome de verdade: " + policy.maxHunger());
        assertTrue(v.money() > 8 + 30, "juntou dinheiro: " + v.money());
        assertTrue(v.var("dias_de_trabalho") >= 18, "trabalhou: " + v.var("dias_de_trabalho"));
        assertTrue(v.skills().get("oficio") > 25 && v.skills().get("vigor") > 20);
        assertTrue(v.skills().get("comercio") > 5);
        assertTrue(v.chronicle().stream().filter(c -> c.type().equals("trabalho")).count() >= 18);
    }

    @Test
    void politicaTrabalhadorEDeterministicaESobreviveAoSave(@TempDir Path dir) throws Exception {
        Simulation a = newSim(77), b = newSim(77);
        new WorkerPolicy(a, "taverna").run(3);
        new WorkerPolicy(b, "taverna").run(3);
        assertEquals(a.stateHash(), b.stateHash());
        assertEquals(a.commandLog().size(), b.commandLog().size());

        Path file = dir.resolve("vida.etrava");
        a.save(file, "agora");
        Simulation loaded = Simulation.load(content, file);
        assertEquals(a.stateHash(), loaded.stateHash());
        assertEquals(a.view().money(), loaded.view().money());
        assertEquals(a.view().inventory(), loaded.view().inventory());
        assertEquals(a.view().skills(), loaded.view().skills());
        a.fastForward(hours(a, 30));
        loaded.fastForward(hours(loaded, 30));
        assertEquals(a.stateHash(), loaded.stateHash());

        // não se salva com o comércio aberto
        at(a, 16);
        step(a, new Command.EnterArea("taverna", null));
        step(a, new Command.OpenTrade("taverna"));
        assertThrows(etrava.sim.save.SaveGame.SaveException.class, () -> a.save(dir.resolve("x.etrava"), ""));
    }

    // ---------------------------------------------------------------- R3-02: escassez, lugar, caravana

    /** Cópia do content/ real mais {@code economia/} de teste e um {@code economy.yaml} com k do sal = 1,2. */
    private static ContentDb mundoComRota(Path temp) throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        try (var walk = java.nio.file.Files.walk(origem)) {
            for (Path p : (Iterable<Path>) walk::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (java.nio.file.Files.isDirectory(p)) java.nio.file.Files.createDirectories(destino);
                else {
                    java.nio.file.Files.createDirectories(destino.getParent());
                    java.nio.file.Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(EconomyTest.class.getResource("/economia").toURI());
        for (String f : List.of("world/routes/sal.yaml", "world/caravans/sal.yaml", "merchants/zz_sal.yaml")) {
            java.nio.file.Files.createDirectories(copia.resolve(f).getParent());
            java.nio.file.Files.copy(extra.resolve(f), copia.resolve(f));
        }
        java.nio.file.Files.writeString(copia.resolve("economy.yaml"), "scarcity: {sal: 1.2}\n");
        return ContentDb.load(copia);
    }

    /** O preço de antes do R3-02: valor × regional × opinião × Comércio, sem escassez nem lugar. */
    private static int compraAntiga(Simulation sim, MerchantDef m, ItemDef item) {
        Economy eco = sim.economy();
        double op = sim.stateWorld().opinion(m.npc()) * Economy.OPINION_WEIGHT;
        return Math.max(1, (int) Math.round(item.value() * eco.regional(item) * (1 - op)
                * (1 - eco.skill(Economy.COMMERCE) * Economy.COMMERCE_WEIGHT)));
    }

    private static int vendaAntiga(Simulation sim, MerchantDef m, ItemDef item) {
        Economy eco = sim.economy();
        double op = sim.stateWorld().opinion(m.npc()) * Economy.OPINION_WEIGHT;
        return Math.max(0, (int) Math.floor(item.value() * eco.regional(item) * Economy.SELL_RATIO * (1 + op)
                * (1 + eco.skill(Economy.COMMERCE) * Economy.COMMERCE_WEIGHT)));
    }

    @Test
    void r302_comKZeroNenhumPrecoDoCapituloIMuda() {
        Simulation sim = newSim(3);
        sim.applyNow(List.of(new Effect.Arc("e2_sal", "subiu"))); // com a camada global mexida também
        int n = 0;
        for (MerchantDef m : content.merchants().values()) {
            for (ItemDef item : content.items().values()) {
                assertEquals(compraAntiga(sim, m, item), sim.economy().buyPrice(m, item), m.id() + "/" + item.id());
                assertEquals(vendaAntiga(sim, m, item), sim.economy().sellPrice(m, item), m.id() + "/" + item.id());
                n++;
            }
        }
        System.out.println("R3-02: " + n + " pares (comerciante x item) com o mesmo preco de antes (k = 0)");
        assertTrue(content.economy().scarcityMap().isEmpty());
    }

    @Test
    void r302_kUmVirgulaDoisComEstoqueEmUmQuartoDaUmPrecoDeUmVirgulaNove(@TempDir Path temp) throws Exception {
        ContentDb mundo = mundoComRota(temp);
        Simulation sim = Simulation.newGame(mundo, 3, null);
        MerchantDef posto = mundo.merchants().get("posto");
        ItemDef unguento = mundo.items().get("unguento_sal"); // max 4: 1 de 4 = 25 %
        MerchantState st = sim.stateWorld().merchants.get("posto");
        st.stock.put("unguento_sal", 1);
        assertEquals(1.9, sim.economy().escassez(posto, unguento), 1e-9);
        assertEquals(compraAntiga(sim, posto, unguento) * 1.9, sim.economy().buyPrice(posto, unguento), 1.0);
        st.stock.put("unguento_sal", 4);
        assertEquals(1.0, sim.economy().escassez(posto, unguento), 1e-9);
        st.stock.put("unguento_sal", 9); // sobra: piso de 0,85
        assertEquals(0.85, sim.economy().escassez(posto, unguento), 1e-9);
        st.stock.put("unguento_sal", 0);
        assertEquals(2.2, sim.economy().escassez(posto, unguento), 1e-9);
        ItemDef corda = mundo.items().get("corda"); // sem marca com k: nada muda
        st.stock.put("corda", 0);
        assertEquals(compraAntiga(sim, posto, corda), sim.economy().buyPrice(posto, corda));
    }

    @Test
    void r302_idaEVoltaNuncaDaLucro(@TempDir Path temp) throws Exception {
        ContentDb mundo = mundoComRota(temp);
        Simulation sim = Simulation.newGame(mundo, 5, null);
        int pares = 0;
        for (MerchantDef m : mundo.merchants().values()) {
            MerchantState st = sim.stateWorld().merchants.get(m.id());
            for (MerchantDef.Entry e : m.stockList()) {
                ItemDef item = mundo.items().get(e.item());
                for (int qtd = 0; qtd <= e.max() + 2; qtd++) {
                    st.stock.put(e.item(), qtd);
                    int paga = sim.economy().buyPrice(m, item);
                    st.stock.put(e.item(), Math.max(0, qtd - 1)); // o jogador levou um
                    int volta = sim.economy().sellPrice(m, item);
                    assertTrue(volta <= paga, m.id() + "/" + e.item() + " qtd " + qtd + ": comprou por " + paga
                            + ", vendeu por " + volta);
                    pares++;
                }
            }
        }
        System.out.println("R3-02: " + pares + " idas e voltas sem lucro");
    }

    @Test
    void r302_camadaPorLugarMultiplicaSoOMercadoDoLugar(@TempDir Path temp) throws Exception {
        ContentDb mundo = mundoComRota(temp);
        Simulation sim = Simulation.newGame(mundo, 3, null);
        MerchantDef taverna = mundo.merchants().get("taverna"), posto = mundo.merchants().get("posto");
        String lugarTaverna = mundo.areaEntries().get(sim.stateWorld().npcs.get(taverna.npc()).areaId).location();
        String lugarPosto = mundo.areaEntries().get(sim.stateWorld().npcs.get(posto.npc()).areaId).location();
        ItemDef sal = mundo.items().get("sal_medicinal");
        int antes = sim.economy().buyPrice(posto, sal);
        sim.stateWorld().priceModsLugar.computeIfAbsent(lugarTaverna, k -> new java.util.TreeMap<>()).put("sal", 2.0);
        assertEquals(2.0, sim.economy().modLugar(taverna, sal), 1e-9);
        if (!lugarPosto.equals(lugarTaverna)) assertEquals(antes, sim.economy().buyPrice(posto, sal));
    }

    @Test
    void r302_et04_duasCaravanasRoubadasDeixamOSalBaixoEOPrecoAlto(@TempDir Path temp) throws Exception {
        ContentDb mundo = mundoComRota(temp);
        MerchantDef zz = mundo.merchants().get("zz_sal");
        ItemDef sal = mundo.items().get("sal_medicinal");
        // O sal acaba na vila entre as chegadas (o povo compra tudo); cada chegada roubada traz de 20 a 60 % do max (5).
        // Procura-se, entre as sementes, uma em que as duas primeiras chegadas foram roubadas e fortes (sem perda total).
        for (long semente = 1; semente <= 600; semente++) {
            Simulation sim = Simulation.newGame(mundo, semente, null);
            var w = sim.stateWorld();
            MerchantState st = w.merchants.get("zz_sal");
            int cheio = compraAntiga(sim, zz, sal);
            int[] depois = new int[2], precoDepois = new int[2];
            int chegadas = 0, viagens = 0;
            while (chegadas < 2 && w.clock.day() < 8) {
                st.stock.put("sal_medicinal", 0);
                sim.fastForward(w.clock.ticksPerHour());
                var c = w.caravans.get("caravana_sal_teste");
                if (c != null && c.viagens > viagens) {
                    viagens = c.viagens;
                    if (c.roubadas < viagens || c.fase.equals("perdida")) break; // chegou intacta ou perdida
                    depois[chegadas] = st.qty("sal_medicinal");
                    precoDepois[chegadas] = sim.economy().buyPrice(zz, sal);
                    chegadas++;
                }
            }
            if (chegadas == 2 && depois[1] <= 1) { // < 30 % de max 5
                System.out.printf("R3-02 ET-04 (semente %d): sal %d/5 e %d/5 do max; preco %d e %d (cheio %d => %.2fx e %.2fx)%n",
                        semente, depois[0], depois[1], precoDepois[0], precoDepois[1], cheio,
                        (double) precoDepois[0] / cheio, (double) precoDepois[1] / cheio);
                assertTrue(depois[1] < 0.3 * 5);
                assertTrue(precoDepois[1] >= 1.6 * cheio, "preco " + precoDepois[1] + " contra " + cheio);
                assertEquals(w.clock.day(), st.lastRestockDay);
                return;
            }
        }
        fail("nenhuma semente deu duas chegadas roubadas fortes");
    }

    @Test
    void r302_supplyLocalRepoeEComCaravanaNaoRepoeNaMeiaNoite(@TempDir Path temp) throws Exception {
        ContentDb mundo = mundoComRota(temp);
        Simulation sim = Simulation.newGame(mundo, 3, null);
        MerchantState st = sim.stateWorld().merchants.get("zz_sal");
        st.stock.put("sal_medicinal", 0);
        sim.stateWorld().merchants.get("posto").stock.put("sal_medicinal", 0);
        st.lastRestockDay = -100; // já passou da hora de repor, se repusesse
        sim.economy().daily();
        assertEquals(0, st.qty("sal_medicinal"), "comerciante de caravana nao repoe");
        sim.fastForward(hours(sim, 24 * 4));
        assertEquals(5, sim.stateWorld().merchants.get("posto").qty("sal_medicinal"), "supply local repoe como antes");
    }

    // ---------------------------------------------------------------- validador

    @Test
    void validadorApontaConteudoDeEconomiaQuebrado() throws Exception {
        Path broken = Path.of(EconomyTest.class.getResource("/quebrado_economia").toURI());
        String all = String.join("\n", ContentValidator.validate(broken));
        for (String expected : List.of("categoria inválida 'inventada'", "encaixe inválido 'pe'",
                "peso, valor e comida não podem ser negativos", "item inexistente 'sumido'",
                "habilidade duplicada 'oficio'", "item inexistente 'inexistente'", "'pao' não vai no encaixe 'head'",
                "habilidade inexistente 'voar'", "NPC inexistente 'fantasma'", "mínimo/máximo inválidos",
                "comunidade sem nenhum NPC 'guilda'", "trabalho 'sem_nada'", "ponto inexistente 'a/lugar_que_nao_existe'",
                "comerciante inexistente 'banca_fantasma'", "item inexistente 'nada'", "não tem o ato 'roubo'")) {
            assertTrue(all.contains(expected), "faltou: " + expected + "\n" + all);
        }
    }
}
