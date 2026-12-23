package dev.ahsniper.gui;

import dev.ahsniper.config.Config;
import dev.ahsniper.config.Target;
import dev.ahsniper.match.PriceParser;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class TargetScreen extends BaseScreen {
    private static final String[] LEFT = {"Label", "Exact name", "Name contains", "Lore (a;b)", "Enchants", "Model data", "Max price"};
    private static final String[] RIGHT = {"Item ID", "Item model", "Custom data", "Component", "Min count", "Max count"};
    private final Target t;

    TargetScreen(Screen parent, Target target) {
        super("Edit target", parent);
        this.t = target;
    }

    @Override
    protected void init() {
        super.init();
        int col = (panelWidth - 16) / 2, fw = col - 74, x1 = left + 80, x2 = left + 80 + col, y = top + 22;
        field(x1, y, fw, t.label, v -> t.label = v);
        field(x1, y + 22, fw, t.exactName, v -> t.exactName = v);
        field(x1, y + 44, fw, t.nameContains, v -> t.nameContains = v);
        field(x1, y + 66, fw, t.loreContains, v -> t.loreContains = v);
        field(x1, y + 88, fw, t.enchantments, v -> t.enchantments = v);
        field(x1, y + 110, fw, t.customModelData, v -> t.customModelData = v);
        field(x1, y + 132, fw, Long.toString(t.maxPrice), v -> {
            Long parsed = PriceParser.parseInput(v);
            t.maxPrice = parsed == null ? 0 : parsed; // unreadable input disables matching
        });
        field(x2, y, fw, t.itemId, v -> t.itemId = v);
        field(x2, y + 22, fw, t.itemModel, v -> t.itemModel = v);
        field(x2, y + 44, fw, t.customData, v -> t.customData = v);
        field(x2, y + 66, fw, t.componentContains, v -> t.componentContains = v);
        field(x2, y + 88, fw, Integer.toString(t.minCount), v -> t.minCount = number(v, 1));
        field(x2, y + 110, fw, Integer.toString(t.maxCount), v -> t.maxCount = number(v, 99));

        int w = (panelWidth - 20) / 2;
        cycle(left + 8, y + 154, w, () -> "Enabled: " + (t.enabled ? "yes" : "no"), () -> t.enabled = !t.enabled);
        cycle(left + 12 + w, y + 154, w, () -> "Auto-buy this item: " + (t.autoBuy ? "yes" : "no"), () -> t.autoBuy = !t.autoBuy);
        cycle(left + 8, y + 173, w, () -> "Matching: " + t.strictness, () -> t.strictness =
                Target.Strictness.values()[(t.strictness.ordinal() + 1) % Target.Strictness.values().length]);
        cycle(left + 12 + w, y + 173, w, () -> "Price is: " + (t.perUnit ? "per item" : "whole stack"), () -> t.perUnit = !t.perUnit);
        button(left + panelWidth - 68, top + 214, 60, "Save", this::close);
    }

    private static int number(String s, int fallback) {
        try {
            return Math.max(1, Integer.parseInt(s.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    protected void drawContent(DrawContext ctx) {
        text(ctx, "Edit target (blank fields are ignored)", left + 8, top + 8, ACCENT);
        int col = (panelWidth - 16) / 2;
        for (int i = 0; i < LEFT.length; i++) text(ctx, LEFT[i], left + 6, top + 27 + i * 22, GREY);
        for (int i = 0; i < RIGHT.length; i++) text(ctx, RIGHT[i], left + 10 + col, top + 27 + i * 22, GREY);
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }
}
