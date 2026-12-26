package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import java.util.List;
import java.util.Map;

/**
 * Um item (content/items.yaml, RF-202).
 *
 * @param weight   peso em kg
 * @param value    valor base em moedas, antes dos modificadores (RF-262)
 * @param category arma | armadura | ferramenta | consumivel | material | mercadoria | documento | especial
 * @param tags     marcas livres; os eventos mexem no preço por elas (E2 → {@code sal})
 * @param slot     onde se equipa: mainHand | offHand | body | head | accessory; null = não se equipa
 * @param food     quanto a fome cai ao comer; 0 = não se come
 * @param use      efeitos ao usar (comer, beber, ler); ver CONTENT.md
 * @param icon     ID do asset do ícone; se omitido, vale {@code icone.<id>}
 * @param stats    números para sistemas futuros (dano, proteção, luz — M6)
 * @param text     o que está escrito, para documentos (RF-124): aparece ao ler, e o papel não se gasta
 * @param durability usos até 100 % de desgaste (F4-04); ausente = não se gasta
 * @param repairWith materiais que servem ao conserto; ausente = {@code sucata}
 * @param repairSkill Ofício mínimo para consertar por inteiro; ausente = 10
 */
public record ItemDef(String id, String name, String description, double weight, int value, String category,
        List<String> tags, String slot, int food, JsonNode use, String icon, Map<String, Double> stats,
        String text, Integer durability, List<String> repairWith, Integer repairSkill) {

    public static final List<String> CATEGORIES = List.of("arma", "armadura", "ferramenta", "consumivel",
            "material", "mercadoria", "documento", "especial", "improviso");
    public static final List<String> SLOTS = List.of("mainHand", "offHand", "body", "head", "accessory");

    /** Item e quantidade, como aparece em estoques, contêineres e na origem. */
    public record Stack(String item, int qty) {
        public int amount() { return qty > 0 ? qty : 1; }
    }

    public String displayName() { return name != null ? name : id; }
    public List<String> tagList() { return tags != null ? tags : List.of(); }
    public String iconId() { return icon != null ? icon : "icone." + id; }
    /** Dá para comer, beber ou usar: tem comida, efeitos de uso ou cura (stat {@code cura}, M6). */
    public boolean usable() {
        return food > 0 || stat("cura") > 0 || document() || (use != null && !use.isNull() && use.size() > 0);
    }
    /** Documento legível: usar é ler, e ele continua na mochila. */
    public boolean document() { return "documento".equals(category) || text != null; }
    public List<Effect> useEffects() { return Rules.effects(use); }
    public double stat(String name) { return stats != null ? stats.getOrDefault(name, 0.0) : 0.0; }

    /** Gasta com o uso (F4-04). */
    public boolean wears() { return durability != null && durability > 0; }
    public List<String> repairMaterials() { return repairWith != null && !repairWith.isEmpty() ? repairWith : List.of("sucata"); }
    public int repairSkillMin() { return repairSkill != null ? repairSkill : 10; }

    /** A categoria e as marcas: é por elas que os modificadores de preço pegam o item. */
    public boolean hasTag(String tag) { return tag.equals(category) || tagList().contains(tag); }
}
