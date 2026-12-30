package com.secret.autototem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;

public final class TotemController {
    private static final int OFFHAND_BUTTON = 40;
    private static final int FIRST_MAIN = 9, FIRST_HOTBAR = 36, END = 45;
    private static final long VERIFY_MS = 600, COMBAT_MS = 10_000, WINDOW_MS = 2_000;
    private static final int MAX_CLICKS_PER_WINDOW = 5;

    private final ModConfig config;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private LocalPlayer lastPlayer;
    private boolean hadTotem, awaiting, refillPending, latched;
    private long verifyAt, backoffUntil, since = -1, combatUntil;
    private int failures;
    private double lastX, lastZ;


    public TotemController(ModConfig config) { this.config = config; }

    public void markCombat() { combatUntil = now() + COMBAT_MS; }

    private static long now() { return System.nanoTime() / 1_000_000L; }

    private void reset() {
        clicks.clear();
        hadTotem = awaiting = refillPending = latched = false;
        backoffUntil = combatUntil = 0;
        since = -1;
        failures = 0;
    }

    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player != lastPlayer) {
            reset();
            lastPlayer = player;
            if (player != null) { lastX = player.getX(); lastZ = player.getZ(); }
        }
        if (player == null || client.gameMode == null) return;

        long now = now();
        double dx = player.getX() - lastX, dz = player.getZ() - lastZ;
        boolean moving = dx * dx + dz * dz > 1.0E-4;
        lastX = player.getX();
        lastZ = player.getZ();
        if (player.hurtTime > 0) combatUntil = now + COMBAT_MS;

        InventoryMenu menu = player.inventoryMenu;

        boolean has = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        boolean popped = hadTotem && !has && player.hurtTime > 0;
        hadTotem = has;


        if (!config.enabled) { since = -1; awaiting = false; refillPending = false; return; }
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) { since = -1; return; }

        float health = player.getHealth() + (config.countAbsorption ? player.getAbsorptionAmount() : 0.0F);
        boolean low = health <= config.hearts * 2.0F;
        if (!low) latched = false;
        if (popped) {
            awaiting = false;
            failures = 0;
            if (config.autoRefill) refillPending = true; else latched = true;
        }
        if (awaiting && now >= verifyAt) {
            awaiting = false;
            if (has) {
                failures = 0;
            } else {
                // server reverted the swap: back off exponentially instead of resending
                failures = Math.min(failures + 1, 4);
                backoffUntil = now + (500L << failures);
            }
        }
        if (has) { refillPending = false; since = -1; return; }
        if (awaiting) { since = -1; return; }

        int slot = findTotem(menu);
        if (slot < 0) { since = -1; return; }

        // danger triggers ignore the threshold and the moving/combat filters
        boolean danger = (config.elytraGuard && player.isFallFlying())
                || (config.fallGuard && !player.onGround() && !player.isFallFlying() && player.fallDistance > 10)
                || (config.crystalGuard && !player.level().getEntitiesOfClass(
                        EndCrystal.class, player.getBoundingBox().inflate(6.0)).isEmpty());

        boolean need = refillPending || danger || (low && !latched
                && (!config.onlyMoving || moving)
                && (!config.onlyCombat || now < combatUntil));
        if (!need) { since = -1; return; }

        boolean screenOk = config.mode == ModConfig.Mode.INVENTORY_OPEN
                ? client.screen instanceof InventoryScreen
                : player.containerMenu == menu;
        if (!screenOk || !menu.getCarried().isEmpty()) { since = -1; return; }
        if (now < backoffUntil) { since = -1; return; }

        if (since < 0) since = now;
        if (now - since < config.delayMs) return;

        while (!clicks.isEmpty() && now - clicks.peekFirst() > WINDOW_MS) clicks.pollFirst();
        if (clicks.size() >= MAX_CLICKS_PER_WINDOW) { backoffUntil = now + 3_000; since = -1; return; }

        client.gameMode.handleInventoryMouseClick(menu.containerId, slot, OFFHAND_BUTTON, ClickType.SWAP, player);
        clicks.addLast(now);
        awaiting = true;
        verifyAt = now + VERIFY_MS;
        since = -1;
    }

    private int findTotem(InventoryMenu menu) {
        return switch (config.priority) {
            case HOTBAR_FIRST -> {
                int s = scan(menu, FIRST_HOTBAR, END);
                yield s >= 0 ? s : scan(menu, FIRST_MAIN, FIRST_HOTBAR);
            }
            case INVENTORY_FIRST -> scan(menu, FIRST_MAIN, END);
            case LAST_SLOT_FIRST -> {
                for (int i = END - 1; i >= FIRST_MAIN; i--) {
                    if (menu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) yield i;
                }
                yield -1;
            }
        };
    }

    private static int scan(InventoryMenu menu, int from, int to) {
        for (int i = from; i < to; i++) {
            if (menu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }
}
