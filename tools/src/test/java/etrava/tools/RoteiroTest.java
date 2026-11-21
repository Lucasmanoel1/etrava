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
            new Condition.Any(List.of(new Condition.Flag("a", true), new Condition.Chance(0.5))),
            new Condition.Not(new Condition.Flag("a", true)),
            new Condition.Flag("a", true), new Condition.Var("v", 1.0, null),
            new Condition.Knows("player", "custo_pode_ser_dividido"),
            new Condition.Opinion("npc", 10, null), new Condition.Time(2, null, 19.5, 6.0),
            new Condition.NpcIn("avel", "vila"), new Condition.NpcStatus("avel", "dead"),
            new Condition.Arc("a1_nalia", List.of("impasse"), null), new Condition.Prop("arvore", "morta"),
            new Condition.Remembers("npc", "visita", "player"), new Condition.Chance(0.25),
            new Condition.Has("sopa", 2, 5), new Condition.Skill("labia", 3.0, null),
            new Condition.Reputation("pedra_mansa", null, -26), new Condition.Job("oficina"),
            new Condition.Here("estrada"));

    private static final List<Effect> EFEITOS = List.of(
            new Effect.SetFlag("a", true), new Effect.SetVar("v", 2), new Effect.AddVar("v", -1),
            new Effect.Learn("npc", "aprendiz_desceu", null, "witnessed"), new Effect.Opinion("npc", -5),
            new Effect.Chronicle("t", "r", "algo aconteceu"),
            new Effect.Schedule(2, true, List.of(new Effect.SetFlag("a", true))),
            new Effect.SetProp("arvore", "morta"), new Effect.Arc("a1_nalia", "fim"),
            new Effect.NpcStatus("avel", "departed"), new Effect.Remember("npc", "visita", null),
            new Effect.Deed("x"), new Effect.Give("sopa", 1, 3), new Effect.Take(null, 1, 3),
            new Effect.PriceMod("sal", 2), new Effect.Train("labia", 0.5), new Effect.StartJob("oficina"),
            new Effect.StartTrade("taverna"), new Effect.Encounter("e"));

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
    void npcAparecePeloNome() {
        String f = LeituraDeRegras.condicao(new Condition.NpcStatus("avel", "dead"), db);
        assertEquals(db.npcs().get("avel").displayName() + " morreu", f);
    }
}
