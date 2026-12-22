package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.List;

/**
 * Um comerciante (content/merchants.yaml, RF-261): quem vende, o que tem, quanto
 * dinheiro guarda e de quanto em quanto tempo repõe.
 *
 * @param npc         o NPC que atende; só negocia acordado, à vista e na mesma área do jogador
 * @param cash        dinheiro em caixa; volta a esse valor na reposição se tiver caído abaixo
 * @param stock       o que vende: item, mínimo e máximo do estoque
 * @param buys        categorias ou marcas que ele compra do jogador
 * @param restockDays de quantos em quantos dias repõe o estoque
 * @param when        condição para aceitar negociar (com "npc" = o próprio comerciante); null = sempre
 * @param at       onde ele vende: "area" (a área toda) ou "area/ponto" (a até {@link #ALCANCE_DO_PONTO} m do ponto);
 *                 longe daí ele conversa, mas não vende. Ausente = em qualquer lugar
 * @param exchange câmbio: ausente = não troca moeda (só o cambista troca)
 * @param supply      de onde vem o estoque: ausente ou {@code local} = reposição local; {@code {caravan: id}} = só o que a caravana traz
 */
public record MerchantDef(String id, String npc, int cash, List<Entry> stock, List<String> buys, int restockDays,
        JsonNode when, JsonNode supply, Exchange exchange, List<String> at) {
    /** Até onde do ponto de venda o comerciante ainda está "na banca", em metros. */
    public static final double ALCANCE_DO_PONTO = 5.0;

    /**
     * Câmbio (F1-03): este comerciante troca moeda. {@code taxa} é quantas unidades de {@code de} valem 1 de {@code para}.
     */
    public record Exchange(String de, String para, int taxa) {}


    /** @param min estoque abaixo disso é reposto; @param max teto do estoque (o excedente some na reposição) */
    public record Entry(String item, int min, int max) {}

    public List<String> atList() { return at != null ? at : List.of(); }
    public List<Entry> stockList() { return stock != null ? stock : List.of(); }
    public List<String> buysList() { return buys != null ? buys : List.of(); }
    public int restockEvery() { return restockDays > 0 ? restockDays : 3; }
    public Condition condition() { return Rules.condition(when); }

    /** O estoque se repõe localmente (padrão)? */
    public boolean local() { return caravan() == null; }

    /** A caravana que abastece este comerciante, ou null se o estoque é local. */
    public String caravan() {
        return supply != null && supply.isObject() && supply.hasNonNull("caravan") ? supply.get("caravan").asText() : null;
    }

    public Entry entry(String itemId) {
        for (Entry e : stockList()) if (e.item().equals(itemId)) return e;
        return null;
    }

    /** Compra este item do jogador? */
    public boolean buys(ItemDef item) {
        for (String tag : buysList()) if (item.hasTag(tag)) return true;
        return false;
    }
}
