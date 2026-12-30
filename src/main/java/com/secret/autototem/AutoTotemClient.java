package com.secret.autototem;

import com.mojang.blaze3d.platform.InputConstants;
import com.secret.autototem.gui.TotemScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;

public final class AutoTotemClient implements ClientModInitializer {
    private static ModConfig config;
    private static boolean menuDown, toggleDown;
    private TotemController controller;
    private int errors;

    public static ModConfig config() {
        if (config == null) config = ModConfig.load();
        return config;
    }

    /** Stops the key that just closed the menu from reopening it. */
    public static void swallowMenuKey() { menuDown = true; }

    public static String keyName(int key) {
        return key < 0 ? "Yok" : InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    @Override
    public void onInitializeClient() {
        controller = new TotemController(config());

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) controller.markCombat();
            return InteractionResult.PASS;
        });
    }

    private void tick(Minecraft client) {
        if (errors >= 20) return;
        try {
            handleKeys(client);
            controller.tick(client);
        } catch (RuntimeException e) {
            if (errors++ == 0) ModConfig.LOG.error("Auto Totem tick hatasi", e);
        }
    }

    private void handleKeys(Minecraft client) {
        boolean menu = isDown(client, config.menuKey);
        boolean toggle = isDown(client, config.toggleKey);
        boolean inGame = client.player != null && client.screen == null;
        if (inGame && toggle && !toggleDown) {
            config.enabled = !config.enabled;
            config.save();
        }
        boolean openMenu = inGame && menu && !menuDown;
        menuDown = menu;
        toggleDown = toggle;
        if (openMenu) client.setScreen(new TotemScreen());
    }

    private static boolean isDown(Minecraft client, int key) {
        return key >= 0 && InputConstants.isKeyDown(client.getWindow().getWindow(), key);
    }
}
