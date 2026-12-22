package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Um capítulo (content/chapters.yaml, ARQUITETURA §4, PLANO v0.2 §2.3).
 *
 * @param layers       até onde o caderno do jogador pode chegar ({@code max}, {@code v1}, {@code v2})
 * @param endsAfterDay último dia do capítulo do mundo (× ritmo); nulo = o capítulo não fecha por dia
 * @param season       balanço periódico a partir deste capítulo ({@code everyDays}); nulo = nenhum
 * @param epilogue     arquivo do epílogo, relativo a {@code content/}; nulo = sem epílogo
 * @param demoEnd      fim da demo neste capítulo ({@code afterDay}, {@code epilogue}); nulo = a demo não acaba aqui
 */
public record ChapterDef(String id, String name, JsonNode layers, Integer endsAfterDay, JsonNode season,
        String epilogue, JsonNode demoEnd) {

    /** O primeiro capítulo. */
    public static final String CAP1 = "cap1";
    /** O capítulo que vem depois do primeiro. */
    public static final String CAP2 = "cap2";
    /** A comarca do Capítulo I: sair dela leva o jogador ao Capítulo II (C5). */
    public static final String COMARCA_CAP1 = "pedra_mansa";

    public String displayName() { return name != null ? name : id; }

    /** De quantos em quantos dias sai o balanço da estação; 0 = este capítulo não tem balanço. */
    public int balancoACadaDias() {
        return season == null ? 0 : Math.max(0, season.path("everyDays").asInt(0));
    }

    /** O arquivo do balanço, relativo a {@code content/}: {@code season.file} ou {@code epilogues/balanco_<id>.yaml}. */
    public String arquivoDoBalanco() {
        return season != null && season.hasNonNull("file") ? season.get("file").asText() : "epilogues/balanco_" + id + ".yaml";
    }

    /** Etapa 7 da demo: o último dia da demo neste capítulo (sem ritmo); 0 = a demo não acaba neste capítulo. */
    public int fimDaDemoDia() {
        return demoEnd == null ? 0 : Math.max(0, demoEnd.path("afterDay").asInt(0));
    }

    /** O arquivo do epílogo do fim da demo, relativo a {@code content/}: {@code demoEnd.epilogue} ou {@code epilogues/fim_demo.yaml}. */
    public String arquivoDoFimDaDemo() {
        return demoEnd != null && demoEnd.hasNonNull("epilogue") ? demoEnd.get("epilogue").asText() : "epilogues/fim_demo.yaml";
    }
}
