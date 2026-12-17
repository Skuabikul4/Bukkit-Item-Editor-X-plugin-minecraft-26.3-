package com.skw.itemeditor;

import com.skw.itemeditor.command.ItemEditorCommand;
import com.skw.itemeditor.effects.EffectEngine;
import com.skw.itemeditor.effects.RuleStore;
import com.skw.itemeditor.gui.MenuListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class ItemEditorPlugin extends JavaPlugin {
    private Lang lang;
    private PlayerSettings settings;
    private DialogPrompts dialogs;
    private EffectEngine engine;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RuleStore.init(this);
        lang = new Lang(this);
        lang.load();
        settings = new PlayerSettings(this);
        dialogs = new DialogPrompts(this);
        engine = new EffectEngine(this);

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(engine, this);
        getServer().getPluginManager().registerEvents(new ItemFrameSupport(this), this);

        ItemEditorCommand cmd = new ItemEditorCommand(this);
        PluginCommand pc = getCommand("itemeditor");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        engine.start();
    }

    @Override
    public void onDisable() {
        if (engine != null) engine.stop();
        if (settings != null) settings.save();
    }

    public void reloadAll() {
        reloadConfig();
        settings.load();
        lang.load();
        engine.restart();
    }

    public Lang lang() {
        return lang;
    }

    public PlayerSettings settings() {
        return settings;
    }

    public DialogPrompts dialogs() {
        return dialogs;
    }
}
