package dev.ahsniper.gui;

import dev.ahsniper.config.Config;
import dev.ahsniper.config.Target;
import dev.ahsniper.core.Sniper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class MainScreen extends BaseScreen {
    private static int tab = 0;
    private int page = 0;
    private static final int PER_PAGE = 6;

    public MainScreen(Screen parent) {
        super("Auction House Sniper", parent);
    }

    @Override
    protected void init() {
        super.init();
        String[] tabs = {"Dashboard", "Target Items", "Settings"};
        int w = (panelWidth - 16) / 3;
        for (int i = 0; i < 3; i++) {
            int index = i;
            button(left + 8 + i * w, top + 18, w - 2, (tab == i ? "§b" : "") + tabs[i], () -> {
                tab = index;
                clearAndInit();
            });
        }
        if (tab == 0) dashboard();
        else if (tab == 1) targets();
        else settings();
        button(left + panelWidth - 68, top + 209, 60, "Done", this::close);
    }

    private void dashboard() {
        Sniper s = Sniper.INSTANCE;
        cycle(left + 8, top + 42, 140, () -> s.enabled ? "Sniper: §aENABLED" : "Sniper: §cDISABLED",
                () -> s.setEnabled(!s.enabled));
        button(left + 152, top + 42, 100, "Reset session", s::resetSession);
    }

    private void targets() {
        var list = Config.get().targets;
        page = Math.max(0, Math.min(page, (list.size() - 1) / PER_PAGE));
        for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
            Target t = list.get(i);
            int y = top + 42 + (i % PER_PAGE) * 27;
            cycle(left + panelWidth - 138, y, 36, () -> t.enabled ? "§aOn" : "§cOff", () -> {
                t.enabled = !t.enabled;
                Config.save();
            });
            button(left + panelWidth - 98, y, 44, "Edit", () -> client.setScreen(new TargetScreen(this, t)));
            button(left + panelWidth - 50, y, 42, "Del", () -> client.setScreen(new net.minecraft.client.gui.screen.ConfirmScreen(yes -> {
                if (yes) {
                    list.remove(t);
                    Config.save();
                }
                client.setScreen(this);
            }, net.minecraft.text.Text.literal("Remove " + t.label + "?"), net.minecraft.text.Text.empty())));
        }
        button(left + 8, top + 209, 70, "Add", () -> {
            Target t = new Target();
            list.add(t);
            client.setScreen(new TargetScreen(this, t));
        });
        button(left + 82, top + 209, 24, "<", () -> { page--; clearAndInit(); });
        button(left + 110, top + 209, 24, ">", () -> { page++; clearAndInit(); });
    }

    private void settings() {
        Config c = Config.get();
        int w = (panelWidth - 20) / 2, x1 = left + 8, x2 = x1 + w + 4, y = top + 42;
        cycle(x1, y, w, () -> "Sound: " + onOff(c.sound), () -> c.sound = !c.sound);
        cycle(x2, y, w, () -> "Chat alerts: " + onOff(c.chat), () -> c.chat = !c.chat);
        cycle(x1, y + 21, w, () -> "Auto-buy: " + onOff(c.autoBuy), () -> c.autoBuy = !c.autoBuy);
        cycle(x2, y + 21, w, () -> "Only new listings: " + onOff(c.onlyNewListings), () -> c.onlyNewListings = !c.onlyNewListings);
        cycle(x1, y + 42, w, () -> "Auto-refresh: " + onOff(c.autoRefresh), () -> c.autoRefresh = !c.autoRefresh);
        cycle(x2, y + 42, w, () -> "Fuzzy sensitivity: " + Math.round(c.fuzzyThreshold * 100) + "%",
                () -> c.fuzzyThreshold = c.fuzzyThreshold >= 0.99 ? 0.70 : c.fuzzyThreshold + 0.05);
        cycle(x1, y + 63, w, () -> "Scan every " + c.scanIntervalTicks + " ticks",
                () -> c.scanIntervalTicks = c.scanIntervalTicks >= 20 ? 1 : c.scanIntervalTicks + 1);
        cycle(x2, y + 63, w, () -> "Buy limit/session: " + c.maxPurchasesPerSession,
                () -> c.maxPurchasesPerSession = c.maxPurchasesPerSession >= 20 ? 1 : c.maxPurchasesPerSession + 1);
        int fx = left + 110, fw = panelWidth - 118;
        field(fx, y + 87, fw, c.auctionTitleRegex, v -> c.auctionTitleRegex = v);
        field(fx, y + 107, fw, c.priceLabels, v -> c.priceLabels = v);
        field(fx, y + 127, fw, c.confirmTitleRegex, v -> c.confirmTitleRegex = v);
        field(fx, y + 147, fw, c.successRegex, v -> c.successRegex = v);
    }

    private static String onOff(boolean b) {
        return b ? "§aON" : "§cOFF";
    }

    @Override
    protected void drawContent(DrawContext ctx) {
        text(ctx, "Auction House Sniper", left + 8, top + 7, ACCENT);
        if (tab == 0) {
            Sniper s = Sniper.INSTANCE;
            int y = top + 68;
            text(ctx, "Listings scanned: " + s.scanned, left + 8, y, WHITE);
            text(ctx, "Matches detected: " + s.matched, left + 8, y + 12, WHITE);
            text(ctx, "Purchase attempts: " + s.attempts, left + 8, y + 24, WHITE);
            text(ctx, "Successful purchases: " + s.purchased, left + 8, y + 36, WHITE);
            text(ctx, textRenderer.trimToWidth("Status: " + s.status, panelWidth - 16), left + 8, y + 52, GREY);
            text(ctx, "Recent matches", left + 8, y + 68, ACCENT);
            int row = y + 80;
            for (String line : s.recent) {
                text(ctx, textRenderer.trimToWidth(line, panelWidth - 16), left + 8, row, GREY);
                row += 11;
            }
        } else if (tab == 1) {
            var list = Config.get().targets;
            if (list.isEmpty()) text(ctx, "No targets. Click Add, or hover an item and press J.", left + 8, top + 48, GREY);
            for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
                Target t = list.get(i);
                int y = top + 42 + (i % PER_PAGE) * 27;
                text(ctx, textRenderer.trimToWidth(t.label, panelWidth - 152), left + 8, y, WHITE);
                text(ctx, "max " + String.format("%,d", t.maxPrice) + (t.perUnit ? " each" : "")
                        + "  " + t.strictness.name().toLowerCase(), left + 8, y + 10, GREY);
            }
        } else {
            String[] labels = {"AH title regex", "Price labels", "Confirm title", "Success message"};
            for (int i = 0; i < 4; i++) text(ctx, labels[i], left + 8, top + 134 + i * 20, GREY);
        }
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }
}
