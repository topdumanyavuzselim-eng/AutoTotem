package com.secret.autototem;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ModConfig {
    public enum Mode { INVENTORY_OPEN, INVENTORY_CLOSED }
    public enum Priority { HOTBAR_FIRST, INVENTORY_FIRST, LAST_SLOT_FIRST }

    public static final Logger LOG = LoggerFactory.getLogger("autototem");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("autototem.json");

    public boolean enabled = true;
    public int hearts = 5;
    public int delayMs = 0;
    public Mode mode = Mode.INVENTORY_CLOSED;
    public Priority priority = Priority.HOTBAR_FIRST;
    public boolean autoRefill = true;
    public boolean onlyMoving = false;
    public boolean onlyCombat = false;
    public boolean elytraGuard = true;
    public boolean fallGuard = true;
    public boolean crystalGuard = false;
    public boolean countAbsorption = false;
    public int menuKey = -1;
    public int toggleKey = -1;

    public static ModConfig load() {
        ModConfig config = null;
        try {
            if (Files.exists(FILE)) {
                config = GSON.fromJson(Files.readString(FILE), ModConfig.class);
            }
        } catch (Exception e) {
            LOG.warn("Config okunamadi, varsayilanlar kullaniliyor", e);
        }
        if (config == null) config = new ModConfig();
        config.hearts = Math.max(1, Math.min(10, config.hearts));
        config.delayMs = Math.max(0, Math.min(1000, config.delayMs));
        if (config.mode == null) config.mode = Mode.INVENTORY_CLOSED;
        if (config.priority == null) config.priority = Priority.HOTBAR_FIRST;
        return config;
    }

    public void save() {
        try {
            Path tmp = FILE.resolveSibling("autototem.json.tmp");
            Files.writeString(tmp, GSON.toJson(this));
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOG.warn("Config kaydedilemedi", e);
        }
    }
}
