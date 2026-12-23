package dev.ahsniper;

import dev.ahsniper.config.Config;
import dev.ahsniper.config.Target;
import dev.ahsniper.core.Sniper;
import dev.ahsniper.gui.MainScreen;
import dev.ahsniper.match.ItemData;
import dev.ahsniper.mixin.HandledScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AhSniperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.get();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("ahsniper", "main"));
        KeyBinding toggle = key("key.ahsniper.toggle", GLFW.GLFW_KEY_K, category);
        KeyBinding menu = key("key.ahsniper.menu", GLFW.GLFW_KEY_O, category);
        KeyBinding capture = key("key.ahsniper.capture", GLFW.GLFW_KEY_J, category);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.wasPressed()) toggle(mc);
            while (menu.wasPressed()) mc.setScreen(new MainScreen(mc.currentScreen));
            Sniper.INSTANCE.tick(mc);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Sniper.INSTANCE.onGameMessage(MinecraftClient.getInstance(), message.getString());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Sniper.INSTANCE.setEnabled(false));

        // Keybinds do not fire while a container is open, so listen on the screen too
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?>)) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((s, input) -> {
                if (s.getFocused() instanceof net.minecraft.client.gui.widget.TextFieldWidget) return; // typing
                if (toggle.matchesKey(input)) toggle(mc);
                if (capture.matchesKey(input)) capture(mc, ((HandledScreenAccessor) s).ahsniper$getFocusedSlot());
            });
        });
    }

    private static KeyBinding key(String id, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(id, InputUtil.Type.KEYSYM, code, category));
    }

    private static void toggle(MinecraftClient mc) {
        Sniper.INSTANCE.setEnabled(!Sniper.INSTANCE.enabled);
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("AH Sniper " + (Sniper.INSTANCE.enabled ? "ON" : "OFF")), true);
        }
    }

    /** Creates a disabled profile from the hovered item and copies all its data to the clipboard. */
    private static void capture(MinecraftClient mc, Slot slot) {
        if (slot == null || slot.getStack().isEmpty() || mc.player == null) return;
        ItemData d = ItemData.of(slot.getStack());
        Target t = new Target();
        t.label = d.name();
        t.exactName = d.name();
        t.itemId = d.id();
        t.itemModel = d.itemModel();
        if (!d.modelData().isEmpty()) t.customModelData = d.modelData().get(0);
        Config.get().targets.add(t);
        Config.save();
        mc.keyboard.setClipboard(d.describe());
        mc.player.sendMessage(Text.literal("§b[AH Sniper]§r Captured " + d.name()
                + ". Set a max price and enable it. Item data is on your clipboard."), false);
    }
}
