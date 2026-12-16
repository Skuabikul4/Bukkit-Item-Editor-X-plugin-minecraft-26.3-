package com.skw.itemeditor;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** Per-player settings (language, sounds) and a few global toggles, stored in data.yml. */
public final class PlayerSettings {
    private final ItemEditorPlugin plugin;
    private final File file;
    private YamlConfiguration cfg;

    public PlayerSettings(ItemEditorPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    public void load() {
        cfg = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    public void save() {
        try {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save data.yml: " + e.getMessage());
        }
    }

    public String language(UUID id) {
        return cfg.getString("players." + id + ".lang");
    }

    public void setLanguage(UUID id, String code) {
        cfg.set("players." + id + ".lang", code);
        save();
    }

    public boolean sounds(UUID id) {
        return cfg.getBoolean("players." + id + ".sounds", plugin.getConfig().getBoolean("default-sounds", true));
    }

    public void setSounds(UUID id, boolean on) {
        cfg.set("players." + id + ".sounds", on);
        save();
    }

    public boolean unsafeEnchants() {
        return cfg.getBoolean("global.unsafe-enchantments", plugin.getConfig().getBoolean("unsafe-enchantments", true));
    }

    public void setUnsafeEnchants(boolean on) {
        cfg.set("global.unsafe-enchantments", on);
        save();
    }
}
