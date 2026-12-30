package com.secret.autototem.gui;

import com.secret.autototem.AutoTotemClient;
import com.secret.autototem.ModConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;

/** Opened from Mod Menu. Only picks the key that opens the settings menu. */
public final class KeybindScreen extends Screen {
    private final Screen parent;
    private final ModConfig config = AutoTotemClient.config();
    private Button keyButton;
    private boolean capturing;

    public KeybindScreen(Screen parent) {
        super(Component.literal("Auto Totem - Menü Tuşu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        keyButton = addRenderableWidget(Button.builder(label(), b -> {
            capturing = true;
            b.setMessage(Component.literal("> bir tuşa basın (ESC: kaldır) <"));
        }).bounds(width / 2 - 110, height / 2 - 12, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Tamam"), b -> onClose())
                .bounds(width / 2 - 60, height / 2 + 20, 120, 20).build());
    }

    private Component label() {
        return Component.literal("Menü tuşu: " + AutoTotemClient.keyName(config.menuKey));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!capturing) return super.keyPressed(keyCode, scanCode, modifiers);
        int key = keyCode == InputConstants.KEY_ESCAPE ? -1 : keyCode;
        config.menuKey = key;
        if (key >= 0 && config.toggleKey == key) config.toggleKey = -1;
        capturing = false;
        keyButton.setMessage(label());
        config.save();
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
