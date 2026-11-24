package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.validation.ContentValidator;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * R1-12: as oito regras do validador do mundo e dos capítulos, cada uma com um caso quebrado de propósito em
 * {@code quebrado_mundo/}. Cada erro precisa vir com o arquivo no começo da mensagem.
 */
class ValidadorMundoTest {
    private static List<String> erros;
    private static String todos;

    @BeforeAll
    static void validar() throws Exception {
        erros = ContentValidator.validate(Path.of(ValidadorMundoTest.class.getResource("/quebrado_mundo").toURI()));
        todos = String.join("\n", erros);
    }

    private static void tem(String arquivo, String texto) {
        assertTrue(erros.stream().anyMatch(e -> e.startsWith(arquivo) && e.contains(texto)),
                "esperava erro em " + arquivo + " contendo \"" + texto + "\"; vieram:\n" + todos);
    }

    @Test
    void regra1_areaSemLugarLugarSemRegiaoRegiaoInexistente() {
        tem("areas/areas.yaml", "área 'sem_lugar' não tem 'location'");
        tem("areas/areas.yaml", "área 'lugar_fantasma': lugar inexistente 'lugar_que_nao_existe'");
        tem("world/locations.yaml", "lugar 'sem_regiao' não tem região");
        tem("world/locations.yaml", "lugar 'regiao_fantasma': região inexistente 'abismo'");
    }

    @Test
    void regra2_pernaDeRotaLigaPontosQueExistemEPartedeSaidaDeViagem() {
        tem("world/routes.yaml", "rota 'rota_ruim', trecho 1: 'aldeia/centro' não é uma saída de viagem");
        tem("world/routes.yaml", "rota 'rota_ruim', trecho 1 (to): área inexistente 'area_que_nao_existe'");
        tem("world/routes.yaml", "rota 'rota_ruim', trecho 2: perigo inexistente 'perigo_fantasma'");
        assertFalse(todos.contains("rota 'rota_boa'"), "a rota boa não podia gerar erro:\n" + todos);
    }

    @Test
    void regra3_mundoPrecisaSerConexo() {
        tem("world/routes.yaml", "o mundo não é conexo: [ilha]");
        assertFalse(todos.contains("conexo: [aldeia") || todos.contains("[vilarejo"),
                "só a ilha está solta:\n" + todos);
        assertFalse(todos.contains("ilha_debug"), "lugar debug isolado não acusa:\n" + todos);
    }

    @Test
    void regra4_lugarNaoStartPrecisaDeDuasFontes() {
        tem("world/locations.yaml", "lugar 'vilarejo' não é 'start' e o jogador só tem 1 fonte(s)");
    }

    @Test
    void regra5_perigoApontaEncontrosEAreaQueExistem() {
        tem("world/dangers.yaml", "perigo 'perigo_ruim': encontro inexistente 'encontro_fantasma'");
        tem("world/dangers.yaml", "perigo 'perigo_ruim': área inexistente 'area_do_perigo_fantasma'");
    }

    @Test
    void regra6_agendaApontaConjuntoQueExiste() {
        tem("npcs/bento.yaml", "'scheduleStart' aponta para um conjunto de agenda que não existe 'noite_que_nao_existe'");
        tem("dialogues/d_bento.yaml", "npcSchedule: 'bento' não tem o conjunto de agenda 'noturno'");
    }

    @Test
    void regra7_camadaVemDoChaptersEHintSoEmFatoV2() {
        tem("dialogues/d_bento.yaml", "fato 'f_pista_errada' é de camada V1 e não pode chegar ao jogador no Capítulo I");
        tem("facts.yaml", "fato 'f_pista_errada': a versão 'base' tem 'hint', que só vale em fato de camada V2");
        assertFalse(todos.contains("fato 'f_vilarejo' é de camada"), "V0 passa:\n" + todos);
    }

    @Test
    void regra8_presencaNaoFalaNemEhSujeitoDeLearnWitnessed() {
        tem("arcs/motor.yaml", "'torek' é presença do arco 'motor' e não pode ser sujeito de 'learn' com certeza 'witnessed'");
        tem("arcs/motor.yaml", "'torek' tem diálogo ('d_torek')");
        tem("dialogues/d_torek.yaml", "nó 'oi': 'torek' fala, mas é presença do arco 'motor'");
    }

    @Test
    void et07_camadaConferidaContraOCapituloDoFato() {
        tem("dialogues/d_bento.yaml", "fato 'f_cap1_v2' é de camada V2 e não pode chegar ao jogador no Capítulo I");
        tem("dialogues/d_bento.yaml", "fato 'f_cap2_v2_sem_pista' é de camada V2 e não pode chegar ao jogador no Capítulo 'cap2'");
        tem("dialogues/d_bento.yaml", "fato 'f_cap2_v2_verificado' é de camada V2 e só pode aparecer como indício");
        tem("dialogues/d_bento.yaml", "fato 'f_cap_fantasma' é do capítulo 'cap9', que não existe em chapters.yaml");
        assertFalse(todos.contains("fato 'f_cap2_v1'"), "V1 verified do cap2 passa:\n" + todos);
        assertFalse(todos.contains("fato 'f_cap2_v2_pista'"), "V2 com hint do cap2 passa:\n" + todos);
    }

    @Test
    void et15_arcoNaoExigeLuta() throws Exception {
        List<String> erros = ContentValidator.validate(
                Path.of(ValidadorMundoTest.class.getResource("/quebrado_combate").toURI()));
        assertTrue(erros.stream().anyMatch(e -> e.startsWith("arcs/briga.yaml")
                && e.contains("'so_na_briga': o desfecho 'paz' só se alcança vencendo um combate")),
                "arco cujo único desfecho depende de abatidos.* reprova:\n" + String.join("\n", erros));
        assertFalse(String.join("\n", erros).contains("'briga_opcional'"), "lutar pode ser um caminho");
    }
}
