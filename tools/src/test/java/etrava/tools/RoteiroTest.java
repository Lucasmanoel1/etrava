package etrava.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RoteiroTest {
    static ContentDb db;

    @BeforeAll
    static void carrega() {
        db = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static final List<Condition> CONDICOES = List.of(
            new Condition.All(List.of(new Condition.Flag("a", true), new Condition.Flag("b", false))),
            new Condition.Any(List.of(new Condition.Flag("a", true), new Condition.Chance(0.5), new Condition.Roll("vigor", 0.4))),
            new Condition.Not(new Condition.Flag("a", true)),
            new Condition.Flag("a", true), new Condition.Var("v", 1.0, null),
            new Condition.VarDay("pago_ate", 0),
            new Condition.Knows("player", "custo_pode_ser_dividido"),
            new Condition.Opinion("npc", 10, null), new Condition.Time(2, null, 19.5, 6.0),
            new Condition.NpcIn("avel", "vila"), new Condition.NpcStatus("avel", "dead"),
            new Condition.Arc("a1_nalia", List.of("impasse"), null), new Condition.Prop("arvore", "morta"),
            new Condition.Remembers("npc", "visita", "player"), new Condition.Chance(0.25), new Condition.Roll("vigor", 0.4),
            new Condition.Has("sopa", 2, 5), new Condition.Skill("labia", 3.0, null),
            new Condition.Reputation("pedra_mansa", null, -26), new Condition.Job("oficina"), new Condition.Selling("taverna"),
            new Condition.Here("estrada"), new Condition.Location("pedra_mansa", null),
            new Condition.Location(null, "pedra_mansa"), new Condition.KnowsPlace("posto_encruzilhada"),
            new Condition.Caravan("caravana_do_sal", "viajando", "posto_encruzilhada"), new Condition.Companion("avel"),
            new Condition.Group("turno", 10, null), new Condition.Weekday(List.of("qua", "dom")), new Condition.Weather(List.of("chuva")),
            new Condition.Afflicted("belmiro", "exausto", null, null), new Condition.KnowsPractice("fechar_corte"));

    private static final List<Effect> EFEITOS = List.of(
            new Effect.SetFlag("a", true), new Effect.SetVar("v", 2), new Effect.AddVar("v", -1),
            new Effect.SetVarDay("pago_ate", 3),
            new Effect.Learn("npc", "aprendiz_desceu", null, "witnessed"), new Effect.Opinion("npc", -5),
            new Effect.Chronicle("t", "r", "algo aconteceu"),
            new Effect.Schedule(2, true, List.of(new Effect.SetFlag("a", true))),
            new Effect.SetProp("arvore", "morta"), new Effect.Arc("a1_nalia", "fim"),
            new Effect.NpcStatus("avel", "departed"), new Effect.Remember("npc", "visita", null),
            new Effect.Deed("x"), new Effect.Give("sopa", 1, 3), new Effect.Take(null, 1, 3),
            new Effect.PriceMod("sal", 2), new Effect.Train("labia", 0.5), new Effect.StartJob("oficina"),
            new Effect.StartTrade("taverna"), new Effect.Encounter("e"), new Effect.NpcSchedule("avel", "estrada"),
            new Effect.Travel("estrada_do_cobre", "posto_encruzilhada"), new Effect.Party("avel", true),
            new Effect.Group("turno", -2), new Effect.IrPara("avel", "porta"), new Effect.Olhar("avel", "player"),
            new Effect.Esperar(1.5), new Effect.Scene("prova_assembleia", "fornal_assembleia"),
            new Effect.Afflict("npc", "insonia", 2), new Effect.Sustain("npc", "insonia", 3), new Effect.Heal("chosen", 40),
            new Effect.Practice("fechar_corte", "npc"), new Effect.LearnPractice("fechar_corte"), new Effect.Sleep(), new Effect.Pass(1), new Effect.Pawn());

    @Test
    void todoTipoDeCondicaoTemFrase() {
        Set<Class<?>> vistos = new HashSet<>();
        for (Condition c : CONDICOES) {
            vistos.add(c.getClass());
            String f = LeituraDeRegras.condicao(c, db);
            assertFalse(f.isBlank(), c.toString());
            assertFalse(f.contains("Condition"), f);
        }
        for (Class<?> k : Condition.class.getPermittedSubclasses()) assertTrue(vistos.contains(k), "sem caso: " + k);
    }

    @Test
    void todoTipoDeEfeitoTemFrase() {
        Set<Class<?>> vistos = new HashSet<>();
        for (Effect e : EFEITOS) {
            vistos.add(e.getClass());
            String f = LeituraDeRegras.efeito(e, db);
            assertFalse(f.isBlank(), e.toString());
            assertFalse(f.contains("Effect"), f);
        }
        for (Class<?> k : Effect.class.getPermittedSubclasses()) assertTrue(vistos.contains(k), "sem caso: " + k);
    }

    @Test
    void fatoApareceComTextoEId() {
        String f = LeituraDeRegras.efeito(new Effect.Learn("npc", "aprendiz_desceu", null, "witnessed"), db);
        assertTrue(f.contains("aprendiz_desceu"), f);
        assertTrue(f.contains("testemunhou"), f);
        assertFalse(f.startsWith("npc"), f);
    }

    @Test
    void roteiroDeTodoNpcComDialogoNaoTemYamlCru() {
        int n = 0;
        for (var npc : db.npcs().values()) {
            var d = npc.dialogue() == null ? null : db.dialogues().get(npc.dialogue());
            if (d == null) continue;
            String md = Roteiro.gerar(npc, d, db);
            n++;
            assertTrue(md.startsWith("# " + npc.displayName()), npc.id());
            assertFalse(md.contains("when:") || md.contains("goto:") || md.contains("effects:"), npc.id());
            for (var no : d.nodes().values()) assertTrue(md.contains("## " + no.id() + "\n"), npc.id() + "#" + no.id());
        }
        assertTrue(n > 0);
    }

    @Test
    void taberneiraTemNotasEmPortugues() {
        var npc = db.npcs().get("taberneira");
        String md = Roteiro.gerar(npc, db.dialogues().get(npc.dialogue()), db);
        assertTrue(md.contains("só se: "), md);
        assertTrue(md.contains("faz: "), md);
        assertTrue(md.contains("(aprendiz_desceu"), md);
        assertTrue(md.contains("(#novidades)"), md);
    }

    @Test
    void noInalcancavelVaiParaOFim() {
        var d = new etrava.sim.content.DialogueDef("t",
                List.of(new etrava.sim.content.DialogueDef.Start(Condition.ALWAYS, "a")),
                new java.util.LinkedHashMap<>(java.util.Map.of(
                        "a", new etrava.sim.content.DialogueDef.Node("a", null, "oi", List.of(), List.of(), null,
                                List.of(), null, List.of(), null, null, List.of(), null, false),
                        "b", new etrava.sim.content.DialogueDef.Node("b", null, "perdido", List.of(), List.of(), null,
                                List.of(), null, List.of(), null, null, List.of(), null, false))));
        String md = Roteiro.gerar(db.npcs().get("avel"), d, db);
        assertTrue(md.indexOf("## b") > md.indexOf("Nunca é alcançado"), md);
        assertTrue(md.contains("nunca é alcançado"), md);
    }

    @Test
    void contracaoDonoEAlvoPorNome() {
        assertEquals("a opinião do NPC sobre o jogador cai 2", LeituraDeRegras.efeito(new Effect.Opinion("npc", -2), db));
        assertEquals("a opinião de Avel sobre o jogador cai 2",
                LeituraDeRegras.efeito(new Effect.Opinion("npc", -2), db, "avel").replace(db.npcs().get("avel").displayName(), "Avel"));
        String f = LeituraDeRegras.efeito(new Effect.Remember("npc", "confiou", "player"), db);
        assertEquals("o NPC guarda na memória \"confiou\" (sobre o jogador)", f);
    }

    @Test
    void npcAparecePeloNome() {
        String f = LeituraDeRegras.condicao(new Condition.NpcStatus("avel", "dead"), db);
        assertEquals(db.npcs().get("avel").displayName() + " morreu", f);
    }
}
