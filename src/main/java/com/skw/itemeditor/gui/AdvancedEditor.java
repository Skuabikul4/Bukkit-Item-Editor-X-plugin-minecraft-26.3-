package com.skw.itemeditor.gui;

import com.skw.itemeditor.DialogPrompts;
import com.skw.itemeditor.ItemEditorPlugin;
import com.skw.itemeditor.ItemScript;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The advanced editor: the whole item as text in one dialog, plus the copyable variable guide. */
public final class AdvancedEditor {
    private AdvancedEditor() {}

    /**
     * Opens the editor dialog.
     *
     * @param text   text to show; null to generate it from the item
     * @param errors problems of the previous attempt, shown above the field
     */
    public static void open(EditContext ctx, String text, List<Component> errors) {
        ItemEditorPlugin plugin = ctx.plugin;
        Player p = ctx.player;
        ItemStack item = ctx.item();
        if (item == null) {
            p.sendMessage(plugin.lang().c(p, "msg.item-gone"));
            return;
        }
        String initial = text != null ? text : ItemScript.export(plugin, item);

        List<Component> body = new ArrayList<>();
        if (!errors.isEmpty()) {
            body.add(plugin.lang().c(p, "adv.errors"));
            for (Component e : errors) body.add(Component.text("• ", NamedTextColor.RED).append(e));
            body.add(Component.empty());
        }
        body.addAll(plugin.lang().l(p, "adv.body"));

        DialogPrompts.Extra guideBtn = new DialogPrompts.Extra(plugin.lang().c(p, "adv.guide-button"),
                current -> guide(plugin, p, () -> open(ctx, current, List.of())));

        plugin.dialogs().show(p, plugin.lang().c(p, "adv.title"), body, initial, 12000, 560, 60, 300,
                plugin.lang().c(p, "adv.apply"), plugin.lang().c(p, "gui.cancel"), List.of(guideBtn),
                submitted -> {
                    ItemStack current = ctx.item();
                    if (current == null) {
                        p.sendMessage(plugin.lang().c(p, "msg.item-gone"));
                        return;
                    }
                    ItemScript.Result r = ItemScript.apply(plugin, p, current, submitted);
                    if (!r.errors().isEmpty()) {
                        open(ctx, submitted, r.errors());
                        return;
                    }
                    ctx.setItem(r.item());
                    p.sendMessage(plugin.lang().c(p, "adv.applied"));
                    new MainMenu(ctx).open();
                },
                () -> new MainMenu(ctx).open());
    }

    /**
     * Shows the guide with every variable. The big text field holds the full reference so it can be
     * selected and copied (Ctrl+A, Ctrl+C). A clickable chat line also copies the whole guide.
     *
     * @param back what to do on "Back"; may be null
     */
    public static void guide(ItemEditorPlugin plugin, Player p, Runnable back) {
        String text = ItemScript.guide(plugin, p);
        List<Component> body = plugin.lang().l(p, "guide.body");
        p.sendMessage(plugin.lang().c(p, "guide.copy-link")
                .clickEvent(ClickEvent.copyToClipboard(text)));
        plugin.dialogs().show(p, plugin.lang().c(p, "guide.title"), body, text, 30000, 620, null, 330,
                plugin.lang().c(p, "adv.back"), plugin.lang().c(p, "adv.close"), List.of(),
                ignored -> {
                    if (back != null) back.run();
                },
                () -> {});
    }
}
