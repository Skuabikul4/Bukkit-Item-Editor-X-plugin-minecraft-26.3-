package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Effects stored inside a potion, splash/lingering potion or tipped arrow (what you get when drinking / hit). */
public final class PotionEffectsMenu extends PagedMenu {
    private static final int DEFAULT_DURATION = 600; // 30 s
    private static final int MAX_DURATION = 1_728_000;

    private final List<PotionEffectType> all = new ArrayList<>();

    public PotionEffectsMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.potion.title"));
        for (PotionEffectType t : Registry.EFFECT) all.add(t);
        all.sort(Comparator.comparing(Util::keyOf));
    }

    private PotionEffect current(PotionEffectType type) {
        ItemStack it = ctx.item();
        if (it == null || !(it.getItemMeta() instanceof PotionMeta pm)) return null;
        for (PotionEffect e : pm.getCustomEffects()) {
            if (e.getType().equals(type)) return e;
        }
        return null;
    }

    private void put(PotionEffectType type, int amplifier, int duration, boolean particles) {
        ctx.edit(m -> {
            if (!(m instanceof PotionMeta pm)) return;
            pm.removeCustomEffect(type);
            if (amplifier >= 0) {
                pm.addCustomEffect(new PotionEffect(type, Util.clamp(duration, 1, MAX_DURATION),
                        Util.clamp(amplifier, 0, 254), false, particles, true), true);
            }
        });
    }

    @Override
    protected int count() {
        return all.size();
    }

    @Override
    protected ItemStack iconAt(int i) {
        PotionEffectType type = all.get(i);
        PotionEffect cur = current(type);
        String name = Util.pretty(Util.keyOf(type));
        List<Component> lore = new ArrayList<>();
        Component desc = plugin.lang().opt(player, "effect.desc." + Util.shortKey(type).toLowerCase(Locale.ROOT));
        if (desc != null) {
            lore.add(desc);
            lore.add(Component.empty());
        }
        if (cur == null) {
            lore.addAll(l("potion.entry.lore-empty"));
            return Util.potionIcon(type, t("potion.entry.title-off", "name", name), lore);
        }
        lore.addAll(l("potion.entry.lore", "level", cur.getAmplifier() + 1,
                "duration", Util.seconds(cur.getDuration()),
                "particles", t(cur.hasParticles() ? "state.on" : "state.off")));
        ItemStack icon = Util.potionIcon(type,
                t("potion.entry.title", "name", name, "level", cur.getAmplifier() + 1), lore);
        icon.setAmount(Math.max(1, Math.min(64, cur.getAmplifier() + 1)));
        return icon;
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        PotionEffectType type = all.get(i);
        PotionEffect cur = current(type);
        int amp = cur == null ? -1 : cur.getAmplifier();
        int dur = cur == null ? DEFAULT_DURATION : cur.getDuration();
        boolean particles = cur == null || cur.hasParticles();
        ClickType ct = e.getClick();

        switch (ct) {
            case LEFT -> put(type, amp + 1, dur, particles);
            case RIGHT -> {
                if (cur == null) return;
                put(type, amp - 1, dur, particles);
            }
            case SHIFT_LEFT -> {
                if (cur == null) return;
                put(type, amp, dur + 200, particles);
            }
            case SHIFT_RIGHT -> {
                if (cur == null) return;
                put(type, amp, Math.max(20, dur - 200), particles);
            }
            case MIDDLE, DROP -> {
                if (cur == null) return;
                put(type, -1, dur, particles);
            }
            case SWAP_OFFHAND -> {
                if (cur == null) return;
                put(type, amp, dur, !particles);
            }
            case CONTROL_DROP -> {
                if (cur == null) return;
                ask("prompt.potion-duration", Util.seconds(dur), text -> {
                    Double sec = Util.parseDouble(text);
                    if (sec == null || sec <= 0) {
                        player.sendMessage(t("msg.invalid-number", "value", text));
                        return;
                    }
                    put(type, amp, (int) Math.min(MAX_DURATION, Math.round(sec * 20.0)), particles);
                }, () -> new PotionEffectsMenu(ctx));
                return;
            }
            default -> {
                return;
            }
        }
        refresh();
    }

    @Override
    protected void extras() {
        ItemStack it = ctx.item();
        ItemMeta m = it == null ? null : it.getItemMeta();
        if (m instanceof PotionMeta pm && pm.hasBasePotionType() && pm.getBasePotionType() != null) {
            set(47, Util.icon(Material.GLASS_BOTTLE, t("potion.base.title"),
                    l("potion.base.lore", "value", Util.pretty(Util.keyOf(pm.getBasePotionType())))));
        }
        set(51, btn(Material.RED_DYE, "potion.clear"));
        set(48, btn(Material.BOOK, "potion.help"));
    }

    @Override
    protected void extraClick(int slot, InventoryClickEvent e) {
        if (slot == 47) {
            ctx.edit(m -> {
                if (m instanceof PotionMeta pm) pm.setBasePotionType(null);
            });
            refresh();
        } else if (slot == 51) {
            if (!e.getClick().isShiftClick()) {
                player.sendMessage(t("msg.shift-required"));
                return;
            }
            ctx.edit(m -> {
                if (m instanceof PotionMeta pm) pm.clearCustomEffects();
            });
            refresh();
        }
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
