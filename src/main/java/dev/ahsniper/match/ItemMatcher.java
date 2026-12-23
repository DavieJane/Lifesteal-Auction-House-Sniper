package dev.ahsniper.match;

import dev.ahsniper.config.Config;
import dev.ahsniper.config.Target;
import dev.ahsniper.config.Target.Strictness;

import java.util.regex.Pattern;

public final class ItemMatcher {
    private ItemMatcher() {
    }

    /** Identity and quantity only; price is checked by the caller. */
    public static boolean matches(Target t, ItemData d) {
        if (!t.hasCriteria() || d.count() < t.minCount || d.count() > t.maxCount) return false;
        Strictness s = t.strictness;

        if (!t.itemId.isBlank() && !id(t.itemId).equals(d.id())) return false;
        if (!t.itemModel.isBlank() && !id(t.itemModel).equals(d.itemModel())) return false;
        if (!t.customModelData.isBlank() && !d.modelData().contains(t.customModelData.trim())) return false;

        if (!t.exactName.isBlank()) {
            String want = prep(t.exactName, s), have = prep(d.name(), s);
            boolean ok = s == Strictness.FUZZY
                    ? TextUtil.similarity(want, have) >= Config.get().fuzzyThreshold
                    : want.equals(have);
            if (!ok) return false;
        }
        if (!t.nameContains.isBlank() && !prep(d.name(), s).contains(prep(t.nameContains, s))) return false;

        for (String part : t.loreContains.split(";")) {
            if (!part.isBlank() && !inLore(d, part, s)) return false;
        }
        for (String part : t.enchantments.split(";")) {
            if (!part.isBlank() && !hasEnchant(d, part.trim(), s)) return false;
        }
        if (!t.customData.isBlank() && !hasData(d.customData(), t.customData)) return false;
        return t.componentContains.isBlank() || d.componentDump().contains(t.componentContains.trim());
    }

    private static String id(String s) {
        String v = s.trim();
        return v.contains(":") ? v : "minecraft:" + v;
    }

    private static String prep(String s, Strictness strictness) {
        return strictness == Strictness.STRICT ? TextUtil.clean(s) : TextUtil.normalize(s);
    }

    private static boolean inLore(ItemData d, String part, Strictness s) {
        String want = prep(part, s);
        return d.lore().stream().anyMatch(line -> prep(line, s).contains(want));
    }

    /** Vanilla enchantment "name:level", otherwise a whole-word lore match for custom ones. */
    private static boolean hasEnchant(ItemData d, String spec, Strictness s) {
        String[] p = spec.toLowerCase().split(":");
        boolean levelled = p.length > 1 && p[p.length - 1].matches("\\d+");
        String name = levelled ? spec.substring(0, spec.lastIndexOf(':')) : spec;
        String wantId = id(name.toLowerCase().replace(' ', '_'));
        for (String e : d.enchants()) {
            int cut = e.lastIndexOf(':');
            if (e.substring(0, cut).equals(wantId)
                    && (!levelled || e.substring(cut + 1).equals(p[p.length - 1]))) return true;
        }
        Pattern word = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(prep(spec, s)) + "(?![\\p{L}\\p{N}])");
        return d.lore().stream().anyMatch(line -> word.matcher(prep(line, s)).find());
    }

    /** Compares SNBT ignoring quotes and spaces; a value must end at a delimiter. */
    private static boolean hasData(String snbt, String wanted) {
        String have = snbt.replaceAll("[\"'\\s]", "");
        String want = wanted.replaceAll("[\"'\\s]", "");
        return Pattern.compile("(?<![\\w.])" + Pattern.quote(want) + "(?![\\w.])").matcher(have).find();
    }
}
