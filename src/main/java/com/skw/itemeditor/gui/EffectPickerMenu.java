package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Registry;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Lets the player choose a potion effect type. */
public final class EffectPickerMenu extends PagedMenu {
    private final List<PotionEffectType> all = new ArrayList<>();
    private final Consumer<PotionEffectType> onPick;
    private final Supplier<Menu> back;

    public EffectPickerMenu(EditContext ctx, Consumer<PotionEffectType> onPick, Supplier<Menu> back) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.picker.title"));
        this.onPick = onPick;
        this.back = back;
        for (PotionEffectType t : Registry.EFFECT) all.add(t);
        all.sort(Comparator.comparing(Util::keyOf));
    }

    @Override
    protected int count() {
        return all.size();
    }

    @Override
    protected ItemStack iconAt(int i) {
        PotionEffectType type = all.get(i);
        List<Component> lore = new ArrayList<>();
        Component desc = plugin.lang().opt(player, "effect.desc." + Util.shortKey(type).toLowerCase(Locale.ROOT));
        if (desc != null) {
            lore.add(desc);
            lore.add(Component.empty());
        }
        lore.addAll(l("effects.picker.lore"));
        return Util.potionIcon(type, t("effects.picker.title", "name", Util.pretty(Util.keyOf(type))), lore);
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        onPick.accept(all.get(i));
    }

    @Override
    protected void back() {
        back.get().openLater();
    }
}
