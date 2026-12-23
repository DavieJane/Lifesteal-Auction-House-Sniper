package dev.ahsniper.core;

import dev.ahsniper.config.Config;
import dev.ahsniper.config.Target;
import dev.ahsniper.match.ItemData;
import dev.ahsniper.match.ItemMatcher;
import dev.ahsniper.match.PriceParser;
import dev.ahsniper.match.TextUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

public final class Sniper {
    public static final Sniper INSTANCE = new Sniper();
    private static final int SETTLE_TICKS = 8;
    private static final int TIMEOUT_TICKS = 100;
    private static final int SEEN_LIMIT = 5000;

    private enum Phase { CLICK, CONFIRM, RESULT }

    private static final class Pending {
        Phase phase = Phase.CLICK;
        Target target;
        int syncId, slotId;
        long price, due, deadline;
        String key, name;
    }

    public boolean enabled;
    public long scanned, matched, attempts, purchased;
    public String status = "Idle";
    public final Deque<String> recent = new ArrayDeque<>();

    /** Listing key -> true, oldest entries dropped first. */
    private final Map<String, Boolean> seen = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> e) {
            return size() > SEEN_LIMIT;
        }
    };
    private Pending pending;
    private long tick, openedAt, lastScan, lastRefresh, confirmSeenAt;
    private int syncId = -1;
    private boolean baselineDone;

    public void setEnabled(boolean value) {
        enabled = value;
        pending = null;
        baselineDone = false;
        syncId = -1;
        status = value ? "Waiting for an auction screen" : "Disabled";
    }

    public void resetSession() {
        seen.clear();
        counted.clear();
        recent.clear();
        scanned = matched = attempts = purchased = 0;
    }

    public void tick(MinecraftClient mc) {
        tick++;
        if (!enabled || mc.player == null || mc.interactionManager == null) return;
        Config cfg = Config.get();
        if (pending != null && tick > pending.deadline) {
            if (pending.phase != Phase.CLICK) say(mc, "No result for " + pending.name + ". Check your inventory and balance.");
            pending = null;
        }
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;
        ScreenHandler handler = screen.getScreenHandler();
        if (handler == mc.player.playerScreenHandler) return;
        String title = TextUtil.normalize(screen.getTitle().getString());

        if (pending != null && pending.phase == Phase.CONFIRM && TextUtil.find(cfg.confirmTitleRegex, title)) {
            confirm(mc, cfg, handler);
            return;
        }
        if (TextUtil.find(cfg.confirmTitleRegex, title) || !TextUtil.find(cfg.auctionTitleRegex, title)) return;

        if (handler.syncId != syncId) {
            syncId = handler.syncId;
            openedAt = lastRefresh = tick;
        }
        if (pending != null) {
            if (pending.phase == Phase.CLICK && tick >= pending.due) buy(mc, handler);
            return;
        }
        if (tick - openedAt < SETTLE_TICKS || tick - lastScan < Math.max(1, cfg.scanIntervalTicks)) return;
        lastScan = tick;
        status = "Scanning: " + title;
        scan(mc, cfg, handler);
        if (pending == null && cfg.autoRefresh && tick - lastRefresh >= Math.max(40, cfg.refreshTicks)) refresh(mc, cfg, handler);
    }

    private static List<Slot> containerSlots(ScreenHandler handler) {
        List<Slot> out = new ArrayList<>();
        for (Slot s : handler.slots) {
            if (!(s.inventory instanceof PlayerInventory) && !s.getStack().isEmpty()) out.add(s);
        }
        return out;
    }

    /** Identity of a listing that stays stable while its countdown changes. */
    private static String key(ItemData d, OptionalLong price) {
        StringBuilder sb = new StringBuilder(d.id()).append('|').append(d.name()).append('|')
                .append(d.count()).append('|').append(price.orElse(-1)).append('|').append(d.customData());
        for (String line : d.lore()) {
            if (!line.matches("(?i).*(expire|time|left|ends|remaining|\\d+\\s*[dhms]\\b).*")) sb.append('|').append(line);
        }
        return sb.toString();
    }

    private void scan(MinecraftClient mc, Config cfg, ScreenHandler handler) {
        List<Slot> slots = containerSlots(handler);
        if (slots.isEmpty()) return;
        Map<String, Integer> copies = new HashMap<>();
        boolean baseline = cfg.onlyNewListings && !baselineDone;
        for (Slot slot : slots) {
            ItemData data = ItemData.of(slot.getStack());
            OptionalLong price = PriceParser.parse(data.lore(), cfg.priceLabels);
            if (price.isEmpty()) continue; // buttons, filler and unreadable listings
            String base = key(data, price);
            String key = base + "#" + copies.merge(base, 1, Integer::sum);
            if (seen.containsKey(key)) continue;
            if (firstSighting(key)) scanned++; // counts each listing once
            if (baseline) {
                seen.put(key, true);
                continue;
            }
            Target hit = null;
            for (Target t : cfg.targets) {
                long p = t.perUnit ? Math.ceilDiv(price.getAsLong(), data.count()) : price.getAsLong();
                if (t.enabled && t.maxPrice > 0 && p <= t.maxPrice && ItemMatcher.matches(t, data)) {
                    hit = t;
                    break;
                }
            }
            // Non-matches are not remembered, so editing a target applies to visible listings
            if (hit == null) continue;
            seen.put(key, true);
            matched++;
            notifyMatch(mc, cfg, hit, data, price.getAsLong());
            if (pending == null && cfg.autoBuy && hit.autoBuy && hit.strictness != Target.Strictness.FUZZY
                    && attempts < cfg.maxPurchasesPerSession) {
                pending = new Pending();
                pending.target = hit;
                pending.syncId = handler.syncId;
                pending.slotId = slot.id;
                pending.price = price.getAsLong();
                pending.key = base;
                pending.name = data.name();
                pending.due = tick + Math.max(2, cfg.clickDelayTicks);
                pending.deadline = pending.due + 40;
            }
        }
        baselineDone = true;
    }

    /** Listings already included in the scanned total. */
    private final Map<String, Boolean> counted = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> e) {
            return size() > SEEN_LIMIT;
        }
    };

    private boolean firstSighting(String key) {
        return counted.put(key, true) == null;
    }

    private void buy(MinecraftClient mc, ScreenHandler handler) {
        Pending p = pending;
        if (handler.syncId != p.syncId || p.slotId >= handler.slots.size() || !handler.getCursorStack().isEmpty()) {
            pending = null;
            return;
        }
        ItemData now = ItemData.of(handler.getSlot(p.slotId).getStack());
        OptionalLong price = PriceParser.parse(now.lore(), Config.get().priceLabels);
        if (price.isEmpty() || price.getAsLong() != p.price || !key(now, price).equals(p.key)) {
            say(mc, "Listing changed before the click; skipped.");
            pending = null;
            return;
        }
        attempts++;
        p.phase = Phase.CONFIRM;
        p.deadline = tick + TIMEOUT_TICKS;
        confirmSeenAt = 0;
        mc.interactionManager.clickSlot(handler.syncId, p.slotId, 0, SlotActionType.PICKUP, mc.player);
    }

    private void confirm(MinecraftClient mc, Config cfg, ScreenHandler handler) {
        if (confirmSeenAt == 0) confirmSeenAt = tick;
        if (tick - confirmSeenAt < Math.max(SETTLE_TICKS, cfg.clickDelayTicks)) return;
        boolean itemShown = false;
        Slot button = null;
        for (Slot slot : containerSlots(handler)) {
            ItemData d = ItemData.of(slot.getStack());
            OptionalLong price = PriceParser.parse(d.lore(), cfg.priceLabels);
            if (price.isPresent() && price.getAsLong() != pending.price) {
                say(mc, "Confirm screen shows a different price; not confirming.");
                pending = null;
                return;
            }
            if (d.name().equals(pending.name) && ItemMatcher.matches(pending.target, d)) itemShown = true;
            else if (button == null && TextUtil.find(cfg.confirmButtonRegex, TextUtil.normalize(d.name()))
                    && !TextUtil.find("(?i)cancel|decline|\\bno\\b", TextUtil.normalize(d.name()))) button = slot;
        }
        if (!itemShown || button == null) {
            say(mc, "Could not verify the confirm screen; finish or cancel it yourself.");
            pending = null;
            return;
        }
        pending.phase = Phase.RESULT;
        pending.deadline = tick + TIMEOUT_TICKS;
        mc.interactionManager.clickSlot(handler.syncId, button.id, 0, SlotActionType.PICKUP, mc.player);
    }

    private void refresh(MinecraftClient mc, Config cfg, ScreenHandler handler) {
        lastRefresh = tick;
        if (!handler.getCursorStack().isEmpty()) return;
        for (Slot slot : containerSlots(handler)) {
            ItemData d = ItemData.of(slot.getStack());
            if (TextUtil.find(cfg.refreshButtonRegex, TextUtil.normalize(d.name()))
                    && PriceParser.parse(d.lore(), cfg.priceLabels).isEmpty()) {
                mc.interactionManager.clickSlot(handler.syncId, slot.id, 0, SlotActionType.PICKUP, mc.player);
                return;
            }
        }
    }

    public void onGameMessage(MinecraftClient mc, String raw) {
        if (pending == null || pending.phase == Phase.CLICK) return;
        String msg = TextUtil.normalize(raw);
        if (TextUtil.find(Config.get().successRegex, msg)) {
            purchased++;
            say(mc, "Purchase confirmed: " + pending.name);
            pending = null;
        } else if (TextUtil.find(Config.get().failureRegex, msg)) {
            say(mc, "Purchase failed: " + pending.name);
            pending = null;
        }
    }

    private void notifyMatch(MinecraftClient mc, Config cfg, Target t, ItemData d, long price) {
        String line = String.format("%s x%d for %,d [%s]", d.name(), d.count(), price, t.label);
        recent.addFirst(line);
        while (recent.size() > 5) recent.removeLast();
        if (cfg.chat) say(mc, "Match: " + line);
        if (cfg.sound) mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
    }

    private static void say(MinecraftClient mc, String msg) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[AH Sniper]§r " + msg), false);
    }
}
