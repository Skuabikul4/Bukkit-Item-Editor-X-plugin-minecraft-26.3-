package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import com.skw.itemeditor.effects.EffectRule;
import com.skw.itemeditor.effects.RuleStore;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** List of the effect rules stored on the item. */
public final class EffectsMenu extends PagedMenu {
    private List<EffectRule> rules = new ArrayList<>();

    public EffectsMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.effects.title"));
    }

    @Override
    protected void render() {
        rules = RuleStore.read(ctx.item());
        super.render();
    }

    @Override
    protected int count() {
        return rules.size();
    }

    static String describeEffect(EffectRule r) {
        return Util.pretty(r.effectKey);
    }

    @Override
    protected ItemStack iconAt(int i) {
        EffectRule r = rules.get(i);
        boolean passive = r.trigger.passive();
        return Util.potionIcon(r.type(),
                t("effects.rule.title", "effect", describeEffect(r), "level", r.amplifier + 1),
                l(passive ? "effects.rule.lore-passive" : "effects.rule.lore",
                        "trigger", t("trigger." + r.trigger.key() + ".name"),
                        "duration", Util.seconds(r.durationTicks),
                        "chance", r.chance,
                        "cooldown", Util.seconds(r.cooldownTicks)));
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        if (e.getClick() == ClickType.SHIFT_RIGHT) {
            ctx.edit(m -> {
                List<EffectRule> l = RuleStore.read(m);
                if (i < l.size()) l.remove(i);
                RuleStore.write(m, l);
            });
            refresh();
        } else {
            new RuleEditorMenu(ctx, i).openLater();
        }
    }

    @Override
    protected void extras() {
        set(47, btn(Material.LIME_DYE, "effects.add"));
        set(51, btn(Material.RED_DYE, "effects.clear"));
    }

    @Override
    protected void extraClick(int slot, InventoryClickEvent e) {
        if (slot == 47) {
            int max = plugin.getConfig().getInt("max-rules-per-item", 27);
            if (RuleStore.read(ctx.item()).size() >= max) {
                player.sendMessage(t("msg.max-rules", "max", max));
                return;
            }
            new EffectPickerMenu(ctx, type -> {
                EffectRule r = new EffectRule();
                r.effectKey = Util.keyOf(type);
                int[] index = {0};
                ctx.edit(m -> {
                    List<EffectRule> l = RuleStore.read(m);
                    l.add(r);
                    index[0] = l.size() - 1;
                    RuleStore.write(m, l);
                });
                new RuleEditorMenu(ctx, index[0]).openLater();
            }, () -> new EffectsMenu(ctx)).openLater();
        } else if (slot == 51) {
            if (!e.getClick().isShiftClick()) {
                player.sendMessage(t("msg.shift-required"));
                return;
            }
            ctx.edit(m -> RuleStore.write(m, new ArrayList<>()));
            refresh();
        }
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
