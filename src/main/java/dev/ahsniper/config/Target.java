package dev.ahsniper.config;

/** One identification profile. Every non-blank criterion must match. */
public class Target {
    public enum Strictness { STRICT, NORMAL, FUZZY }

    public String label = "New target";
    public boolean enabled = false;
    public boolean autoBuy = false;
    public Strictness strictness = Strictness.NORMAL;

    public String exactName = "";
    public String nameContains = "";
    public String loreContains = "";       // ';' separated, all required
    public String enchantments = "";       // "sharpness:5;Lifesteal III"
    public String customModelData = "";    // "1001" or "ruby_sword"
    public String itemId = "";             // optional vanilla base item
    public String itemModel = "";          // minecraft:item_model component
    public String customData = "";         // server identifier, e.g. mmoitems:id:RUBY
    public String componentContains = "";  // raw text in any component

    public long maxPrice = 0;              // 0 = not set, never matches
    public boolean perUnit = false;
    public int minCount = 1;
    public int maxCount = 99;

    public boolean hasCriteria() {
        return !(exactName + nameContains + loreContains + enchantments + customModelData
                + itemId + itemModel + customData + componentContains).isBlank();
    }
}
