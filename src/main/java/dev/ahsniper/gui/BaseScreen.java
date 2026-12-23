package dev.ahsniper.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Dark panel layout and small widget helpers. */
abstract class BaseScreen extends Screen {
    protected static final int WHITE = 0xFFFFFFFF, GREY = 0xFFAAB2C0, ACCENT = 0xFF4FD1C5;
    protected final Screen parent;
    protected int left, top, panelWidth;

    BaseScreen(String title, Screen parent) {
        super(Text.literal(title));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(420, width - 10);
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - 232) / 2);
    }

    protected ButtonWidget button(int x, int y, int w, String label, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(x, y, w, 18).build());
    }

    protected ButtonWidget cycle(int x, int y, int w, Supplier<String> label, Runnable action) {
        ButtonWidget[] ref = new ButtonWidget[1];
        ref[0] = button(x, y, w, label.get(), () -> {
            action.run();
            ref[0].setMessage(Text.literal(label.get()));
        });
        return ref[0];
    }

    protected void field(int x, int y, int w, String value, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.empty());
        f.setMaxLength(512);
        f.setText(value);
        f.setChangedListener(onChange);
        addDrawableChild(f);
    }

    protected void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(left, top, left + panelWidth, top + 232, 0xE0151922);
        ctx.fill(left, top, left + panelWidth, top + 2, ACCENT);
        super.render(ctx, mouseX, mouseY, delta);
        drawContent(ctx);
    }

    protected abstract void drawContent(DrawContext ctx);

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
