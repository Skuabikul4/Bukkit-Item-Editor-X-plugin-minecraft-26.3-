package com.skw.itemeditor.gui;

import com.skw.itemeditor.AttributeHelper;
import com.skw.itemeditor.Util;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One modifier per attribute. Left/right: +1/-1, shift: +-0.1, middle: remove,
 * Q: change slot, F: change operation, Ctrl+Q: type an exact value.
 */
public final class AttributesMenu extends PagedMenu {
    private final List<Attribute> all = new ArrayList<>();

    public AttributesMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.attributes.title"));
        for (Attribute a : Registry.ATTRIBUTE) all.add(a);
        all.sort(Comparator.comparing(Util::keyOf));
    }

    private AttributeModifier current(Attribute a) {
        ItemStack it = ctx.item();
        ItemMeta m = it == null ? null : it.getItemMeta();
        return m == null ? null : AttributeHelper.first(plugin, m, a);
    }

    @Override
    protected int count() {
        return all.size();
    }

    @Override
    protected ItemStack iconAt(int i) {
        Attribute a = all.get(i);
        AttributeModifier m = current(a);
        String name = Util.pretty(Util.keyOf(a));
        if (m == null) {
            return Util.icon(Material.STICK, t("attr.entry.title", "name", name),
                    l("attr.entry.lore-empty"));
        }
        return Util.icon(Material.DIAMOND_SWORD, t("attr.entry.title", "name", name),
                l("attr.entry.lore", "amount", AttributeHelper.num(m.getAmount()),
                        "op", t("op." + Util.opName(m.getOperation())),
                        "slot", t("slot." + Util.slotName(m.getSlotGroup()))));
    }

    private void apply(Attribute a, double amount, AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        ctx.edit(meta -> AttributeHelper.set(plugin, meta, a, amount, op, slot));
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        Attribute a = all.get(i);
        AttributeModifier m = current(a);
        double amount = m == null ? 0 : m.getAmount();
        AttributeModifier.Operation op = m == null ? AttributeModifier.Operation.ADD_NUMBER : m.getOperation();
        EquipmentSlotGroup slot = m == null ? EquipmentSlotGroup.ANY : m.getSlotGroup();
        ClickType ct = e.getClick();

        switch (ct) {
            case LEFT -> apply(a, round(amount + 1), op, slot);
            case RIGHT -> apply(a, round(amount - 1), op, slot);
            case SHIFT_LEFT -> apply(a, round(amount + 0.1), op, slot);
            case SHIFT_RIGHT -> apply(a, round(amount - 0.1), op, slot);
            case MIDDLE -> ctx.edit(meta -> AttributeHelper.strip(plugin, meta, a));
            case DROP -> {
                if (m == null) return;
                int idx = (Util.SLOTS.indexOf(slot) + 1) % Util.SLOTS.size();
                apply(a, amount, op, Util.SLOTS.get(idx));
            }
            case SWAP_OFFHAND -> {
                if (m == null) return;
                AttributeModifier.Operation[] ops = AttributeModifier.Operation.values();
                apply(a, amount, ops[(op.ordinal() + 1) % ops.length], slot);
            }
            case CONTROL_DROP -> {
                ask("prompt.attr", AttributeHelper.num(amount), text -> {
                    Double v = Util.parseDouble(text);
                    if (v == null) {
                        player.sendMessage(t("msg.invalid-number", "value", text));
                        return;
                    }
                    apply(a, v, op, slot);
                }, () -> new AttributesMenu(ctx));
                return;
            }
            default -> {
                return;
            }
        }
        refresh();
    }

    private static double round(double d) {
        return Math.round(d * 1000.0) / 1000.0;
    }

    @Override
    protected void extras() {
        set(47, btn(Material.BOOK, "attr.help"));
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
