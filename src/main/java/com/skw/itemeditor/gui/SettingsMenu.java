package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/** Language, sounds and (for admins) global toggles. */
public final class SettingsMenu extends Menu {

    public SettingsMenu(EditContext ctx) {
        super(ctx, 4, ctx.plugin.lang().c(ctx.player, "menu.settings.title"));
    }

    private boolean admin() {
        return player.hasPermission("itemeditor.admin");
    }

    @Override
    protected void render() {
        fill();
        String current = plugin.lang().code(player);

        List<Component> lore = new ArrayList<>(l("settings.language.lore", "value", plugin.lang().name(current)));
        for (String code : plugin.lang().available()) {
            boolean sel = code.equals(current);
            lore.add(Component.text((sel ? "▶ " : "  ") + plugin.lang().name(code) + " (" + code + ")",
                    sel ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        }
        set(10, Util.icon(Material.WRITABLE_BOOK, t("settings.language.title"), lore));

        boolean sounds = plugin.settings().sounds(player.getUniqueId());
        set(12, Util.icon(sounds ? Material.NOTE_BLOCK : Material.GRAY_DYE, t("settings.sounds.title"),
                l("settings.sounds.lore", "value", t(sounds ? "state.on" : "state.off"))));

        if (admin()) {
            boolean unsafe = plugin.settings().unsafeEnchants();
            set(14, Util.icon(Material.ENCHANTING_TABLE, t("settings.unsafe.title"),
                    l("settings.unsafe.lore", "value", t(unsafe ? "state.on" : "state.off"))));
            set(16, btn(Material.REPEATER, "settings.reload"));
        } else {
            set(14, btn(Material.BARRIER, "settings.admin-only"));
        }

        set(27, backButton());
        set(31, Util.icon(Material.BARRIER, t("gui.close"), l("gui.close-lore")));
    }

    @Override
    public void click(InventoryClickEvent e) {
        switch (e.getRawSlot()) {
            case 10 -> {
                List<String> codes = new ArrayList<>(plugin.lang().available());
                int idx = Math.max(0, codes.indexOf(plugin.lang().code(player)));
                idx = Math.floorMod(idx + (e.getClick().isRightClick() ? -1 : 1), codes.size());
                plugin.settings().setLanguage(player.getUniqueId(), codes.get(idx));
                new SettingsMenu(ctx).openLater(); // title is language dependent
            }
            case 12 -> {
                plugin.settings().setSounds(player.getUniqueId(), !plugin.settings().sounds(player.getUniqueId()));
                refresh();
            }
            case 14 -> {
                if (!admin()) return;
                plugin.settings().setUnsafeEnchants(!plugin.settings().unsafeEnchants());
                refresh();
            }
            case 16 -> {
                if (!admin()) return;
                plugin.reloadAll();
                player.sendMessage(t("msg.reloaded"));
                new SettingsMenu(ctx).openLater();
            }
            case 27 -> new MainMenu(ctx).openLater();
            case 31 -> player.closeInventory();
            default -> { }
        }
    }
}
