package etrava.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** F4-07: a palavra do grupo, quais grupos aparecem e as linhas discretas do HUD (turno, aluguel, despejo). */
class RotinaTest {
    private static final Path CONTENT = Path.of(System.getProperty("etrava.content"));

    @Test
    void palavraDoGrupoNosLimites() {
        assertEquals("hostil", Rotina.palavraDoGrupo(-100));
        assertEquals("hostil", Rotina.palavraDoGrupo(-50));
        assertEquals("desconfiado", Rotina.palavraDoGrupo(-49));
        assertEquals("desconfiado", Rotina.palavraDoGrupo(-15));
        assertEquals("neutro", Rotina.palavraDoGrupo(-14));
        assertEquals("neutro", Rotina.palavraDoGrupo(0));
        assertEquals("neutro", Rotina.palavraDoGrupo(14));
        assertEquals("confia", Rotina.palavraDoGrupo(15));
        assertEquals("confia", Rotina.palavraDoGrupo(49));
        assertEquals("dos_seus", Rotina.palavraDoGrupo(50));
        assertEquals("dos_seus", Rotina.palavraDoGrupo(100));
    }

    @Test
    void gruposSoDaRegiaoDaOrigemOuMexidos() {
        ContentDb db = ContentDb.load(CONTENT);
        Map<String, Integer> valores = new LinkedHashMap<>();
        db.groups().values().forEach(g -> valores.put(g.id(), g.start()));
        assertEquals("caldris", Rotina.regiaoDaOrigem(db, "fornal"));
        assertFalse(Rotina.gruposVisiveis(db.groups(), valores, Rotina.regiaoDaOrigem(db, "fornal")).isEmpty());
        // Pedra-Mansa: nenhum grupo de Caldris aparece
        assertTrue(Rotina.gruposVisiveis(db.groups(), valores, Rotina.regiaoDaOrigem(db, "pedra_mansa")).isEmpty());
        // ...a não ser que o jogador tenha mexido com um
        valores.put("guarda", -20);
        assertEquals(List.of("guarda"), Rotina.gruposVisiveis(db.groups(), valores, Rotina.regiaoDaOrigem(db, "pedra_mansa"))
                .stream().map(g -> g.id()).toList());
    }

    private static World mundo(ContentDb db, String origem, int dia, int hora) {
        World w = new World(1L, 24000L);
        w.origin = origem;
        w.clock.setTick((dia - 1L) * w.clock.ticksPerDay() + hora * w.clock.ticksPerHour());
        etrava.sim.economy.Aluguel.iniciar(db, w);
        return w;
    }

    @Test
    void linhasDoHudDeTurnoEAluguel() {
        ContentDb db = ContentDb.load(CONTENT);
        Texts t = new Texts(CONTENT);
        // segunda, 5 h: turno; aluguel pago até o dia 7, ainda longe
        assertEquals(List.of("Turno 06:00"), Rotina.linhasDoHud(db, mundo(db, "fornal", 1, 5), t));
        // passou da hora do turno: some
        assertTrue(Rotina.linhasDoHud(db, mundo(db, "fornal", 1, 10), t).isEmpty());
        // domingo (dia 7) não é dia de turno; o aluguel vence hoje
        assertEquals(List.of("Aluguel vence hoje"), Rotina.linhasDoHud(db, mundo(db, "fornal", 7, 5), t));
        // 2 dias, 1 dia, atrasado, despejado
        assertEquals(List.of("Aluguel vence em 2 dias"), Rotina.linhasDoHud(db, mundo(db, "fornal", 5, 10), t));
        assertEquals(List.of("Aluguel vence amanhã"), Rotina.linhasDoHud(db, mundo(db, "fornal", 6, 10), t));
        assertEquals(List.of("Aluguel atrasado"), Rotina.linhasDoHud(db, mundo(db, "fornal", 8, 10), t));
        World w = mundo(db, "fornal", 11, 10);
        w.flags.put("despejado.prova_quarto", true);
        assertEquals(List.of("Despejado do quarto"), Rotina.linhasDoHud(db, w, t));
        // quem não é de Fornal não vê nada
        assertTrue(Rotina.linhasDoHud(db, mundo(db, "pedra_mansa", 1, 5), t).isEmpty());
    }
}
