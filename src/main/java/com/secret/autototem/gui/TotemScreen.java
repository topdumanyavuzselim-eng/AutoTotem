package com.secret.autototem.gui;

import com.secret.autototem.AutoTotemClient;
import com.secret.autototem.ModConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public final class TotemScreen extends Screen {
    private static final int W = 150, H = 20;
    private final ModConfig config = AutoTotemClient.config();
    private Button toggleKeyButton;
    private boolean capturing;

    public TotemScreen() {
        super(Component.literal("Auto Totem"));
    }

    @Override
    protected void init() {
        capturing = false;
        cycle(0, 0, () -> "Auto Totem: " + onOff(config.enabled), () -> config.enabled = !config.enabled);
        cycle(1, 0, () -> "Mod: " + (config.mode == ModConfig.Mode.INVENTORY_OPEN ? "Envanter Açık" : "Envanter Kapalı"),
                () -> config.mode = next(config.mode, ModConfig.Mode.values()));

        addRenderableWidget(new IntSlider(x(0), y(1), 1, 10, config.hearts,
                v -> "Can eşiği: " + v + " kalp", v -> config.hearts = v));
        cycle(1, 1, () -> "Öncelik: " + switch (config.priority) {
            case HOTBAR_FIRST -> "Hotbar";
            case INVENTORY_FIRST -> "Envanter";
            case LAST_SLOT_FIRST -> "Son slot";
        }, () -> config.priority = next(config.priority, ModConfig.Priority.values()));

        EditBox box = new EditBox(font, x(1), y(2), W, H, Component.literal("Gecikme (ms)"));
        IntSlider delay = addRenderableWidget(new IntSlider(x(0), y(2), 0, 1000, config.delayMs,
                v -> "Gecikme: " + v + " ms", v -> {
                    config.delayMs = v;
                    box.setValue(Integer.toString(v));
                }));
        box.setMaxLength(4);
        box.setValue(Integer.toString(config.delayMs));
        box.setResponder(text -> {
            if (!text.matches("\\d{1,4}")) return;
            config.delayMs = Math.min(Integer.parseInt(text), 1000);
            delay.set(config.delayMs);
        });
        addRenderableWidget(box);

        cycle(0, 3, () -> "Auto Refill: " + onOff(config.autoRefill), () -> config.autoRefill = !config.autoRefill);
        cycle(1, 3, () -> "Sadece hareketliyken: " + onOff(config.onlyMoving), () -> config.onlyMoving = !config.onlyMoving);
        cycle(0, 4, () -> "Sadece savaşta: " + onOff(config.onlyCombat), () -> config.onlyCombat = !config.onlyCombat);

        cycle(0, 5, () -> "Elytra koruması: " + onOff(config.elytraGuard), () -> config.elytraGuard = !config.elytraGuard);
        cycle(1, 5, () -> "Düşme koruması: " + onOff(config.fallGuard), () -> config.fallGuard = !config.fallGuard);
        cycle(0, 6, () -> "Kristal koruması: " + onOff(config.crystalGuard), () -> config.crystalGuard = !config.crystalGuard);
        cycle(1, 6, () -> "Absorption say: " + onOff(config.countAbsorption), () -> config.countAbsorption = !config.countAbsorption);
        toggleKeyButton = addRenderableWidget(Button.builder(toggleLabel(), b -> {
            capturing = true;
            b.setMessage(Component.literal("> tuş (ESC: kaldır) <"));
        }).bounds(x(1), y(4), W, H).build());
        addRenderableWidget(Button.builder(Component.literal("Tamam"), b -> onClose())
                .bounds(width / 2 - W / 2, y(7), W, H).build());
    }

    private int x(int column) { return width / 2 - W - 3 + column * (W + 6); }
    private int y(int row) { return 26 + row * 22; }
    private static String onOff(boolean b) { return b ? "Açık" : "Kapalı"; }
    private static <T extends Enum<T>> T next(T value, T[] all) { return all[(value.ordinal() + 1) % all.length]; }
    private Component toggleLabel() {
        return Component.literal("Aç/Kapa tuşu: " + AutoTotemClient.keyName(config.toggleKey));
    }

    private void cycle(int column, int row, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x(column), y(row), W, H).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (capturing) {
            int key = keyCode == InputConstants.KEY_ESCAPE ? -1 : keyCode;
            if (key < 0 || key != config.menuKey) config.toggleKey = key;
            capturing = false;
            toggleKeyButton.setMessage(toggleLabel());
            return true;
        }
        if (keyCode == config.menuKey && !(getFocused() instanceof EditBox)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        AutoTotemClient.swallowMenuKey();
        config.save();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static final class IntSlider extends AbstractSliderButton {
        private final int min, max;
        private final IntFunction<String> label;
        private final IntConsumer onChange;

        IntSlider(int x, int y, int min, int max, int current, IntFunction<String> label, IntConsumer onChange) {
            super(x, y, W, H, Component.empty(), (current - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.label = label;
            this.onChange = onChange;
            updateMessage();
        }

        private int current() { return min + (int) Math.round(value * (max - min)); }

        void set(int v) {
            value = (v - min) / (double) (max - min);
            updateMessage();
        }

        @Override
        protected void updateMessage() { setMessage(Component.literal(label.apply(current()))); }

        @Override
        protected void applyValue() { onChange.accept(current()); }
    }
}
