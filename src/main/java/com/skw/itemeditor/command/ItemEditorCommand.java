package com.skw.itemeditor.command;

import com.skw.itemeditor.ItemEditorPlugin;
import com.skw.itemeditor.gui.AdvancedEditor;
import com.skw.itemeditor.gui.EditContext;
import com.skw.itemeditor.gui.MainMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /itemeditor [advanced|guide|lang <code>|reload] */
public final class ItemEditorCommand implements TabExecutor {
    private final ItemEditorPlugin plugin;

    public ItemEditorCommand(ItemEditorPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        var lang = plugin.lang();
        if (!sender.hasPermission("itemeditor.use")) {
            sender.sendMessage(lang.c(sender, "msg.no-permission"));
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "reload" -> {
                if (!sender.hasPermission("itemeditor.admin")) {
                    sender.sendMessage(lang.c(sender, "msg.no-permission"));
                    return true;
                }
                plugin.reloadAll();
                sender.sendMessage(lang.c(sender, "msg.reloaded"));
            }
            case "lang" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(lang.c(sender, "msg.player-only"));
                    return true;
                }
                if (args.length < 2 || !lang.available().contains(args[1].toLowerCase(Locale.ROOT))) {
                    sender.sendMessage(lang.c(sender, "msg.lang-unknown", "list", String.join(", ", lang.available())));
                    return true;
                }
                String code = args[1].toLowerCase(Locale.ROOT);
                plugin.settings().setLanguage(p.getUniqueId(), code);
                p.sendMessage(lang.c(p, "msg.lang-set", "code", lang.name(code)));
            }
            case "guide" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(lang.c(sender, "msg.player-only"));
                    return true;
                }
                AdvancedEditor.guide(plugin, p, null);
            }
            case "advanced", "adv", "" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(lang.c(sender, "msg.player-only"));
                    return true;
                }
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    p.sendMessage(lang.c(p, "msg.hold-item"));
                    return true;
                }
                EditContext ctx = new EditContext(plugin, p, p.getInventory().getHeldItemSlot());
                if (sub.isEmpty()) new MainMenu(ctx).open();
                else AdvancedEditor.open(ctx, null, List.of());
            }
            default -> {
                for (var line : lang.l(sender, "msg.help")) sender.sendMessage(line);
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("advanced", "guide", "lang", "reload", "help")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("lang")) {
            for (String c : plugin.lang().available()) {
                if (c.startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(c);
            }
        }
        return out;
    }
}
