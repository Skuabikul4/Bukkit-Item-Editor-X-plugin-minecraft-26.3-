package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import com.skw.itemeditor.effects.EffectRule;
import com.skw.itemeditor.effects.RuleStore;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/** Edits a single effect rule: trigger, effect, level, duration, chance, cooldown, particles. */
public final class RuleEditorMenu extends Menu {
    private final int index;

    public RuleEditorMenu(EditContext ctx, int index) {
        super(ctx, 4, ctx.plugin.lang().c(ctx.player, "menu.rule.title"));
        this.index = index;
    }

    private EffectRule rule() {
        ItemStack it = ctx.item();
        if (it == null) return null;
        List<EffectRule> l = RuleStore.read(it);
        return index < l.size() ? l.get(index) : null;
    }

    private void update(Consumer<EffectRule> fn) {
        ctx.edit(m -> {
            List<EffectRule> l = RuleStore.read(m);
            if (index < l.size()) {
                fn.accept(l.get(index));
                RuleStore.write(m, l);
            }
        });
        refresh();
    }

    @Override
    protected void render() {
        fill();
        EffectRule r = rule();
        if (r == null) {
            set(13, backButton());
            return;
        }
        boolean passive = r.trigger.passive();

        set(4, Util.potionIcon(r.type(), t("rule.preview.title", "effect", EffectsMenu.describeEffect(r), "level", r.amplifier + 1), null));

        set(10, Util.icon(r.trigger.icon(), t("rule.trigger.title"),
                l("rule.trigger.lore", "trigger", t("trigger." + r.trigger.key() + ".name"),
                        "desc", t("trigger." + r.trigger.key() + ".desc"))));
        set(11, Util.potionIcon(r.type(), t("rule.effect.title"),
                l("rule.effect.lore", "value", EffectsMenu.describeEffect(r))));
        set(12, btn(Material.EXPERIENCE_BOTTLE, "rule.level", "value", r.amplifier + 1));

        if (passive) {
            set(13, btn(Material.GRAY_DYE, "rule.duration-passive"));
            set(14, btn(Material.GRAY_DYE, "rule.chance-passive"));
            set(15, btn(Material.GRAY_DYE, "rule.cooldown-passive"));
        } else {
            set(13, btn(Material.CLOCK, "rule.duration", "value", Util.seconds(r.durationTicks)));
            set(14, btn(Material.RABBIT_FOOT, "rule.chance", "value", r.chance));
            set(15, btn(Material.HOPPER, "rule.cooldown", "value", Util.seconds(r.cooldownTicks)));
        }
        set(16, btn(r.particles ? Material.LIME_DYE : Material.GRAY_DYE, "rule.particles",
                "value", t(r.particles ? "state.on" : "state.off")));

        set(27, backButton());
        set(31, btn(Material.BARRIER, "rule.delete"));
    }

    @Override
    public void click(InventoryClickEvent e) {
        EffectRule r = rule();
        if (r == null) {
            new EffectsMenu(ctx).openLater();
            return;
        }
        ClickType ct = e.getClick();
        int raw = e.getRawSlot();
        int maxLevel = Math.max(1, plugin.getConfig().getInt("max-effect-level", 255));

        switch (raw) {
            case 10 -> update(x -> x.trigger = ct.isRightClick() ? x.trigger.prev() : x.trigger.next());
            case 11 -> new EffectPickerMenu(ctx, type -> {
                ctx.edit(m -> {
                    List<EffectRule> l = RuleStore.read(m);
                    if (index < l.size()) {
                        l.get(index).effectKey = Util.keyOf(type);
                        RuleStore.write(m, l);
                    }
                });
                new RuleEditorMenu(ctx, index).openLater();
            }, () -> new RuleEditorMenu(ctx, index)).openLater();
            case 12 -> {
                int d = step(ct, 1, 5);
                if (d != 0) update(x -> x.amplifier = Util.clamp(x.amplifier + 1 + d, 1, maxLevel) - 1);
            }
            case 13 -> {
                if (r.trigger.passive()) return;
                if (ct == ClickType.MIDDLE) {
                    ask("prompt.duration", Util.seconds(r.durationTicks), text -> {
                        Double sec = Util.parseDouble(text);
                        if (sec == null || sec <= 0) {
                            player.sendMessage(t("msg.invalid-number", "value", text));
                            return;
                        }
                        int ticks = (int) Math.min(1_728_000L, Math.round(sec * 20.0));
                        ctx.edit(m -> {
                            List<EffectRule> l = RuleStore.read(m);
                            if (index < l.size()) {
                                l.get(index).durationTicks = Math.max(1, ticks);
                                RuleStore.write(m, l);
                            }
                        });
                    }, () -> new RuleEditorMenu(ctx, index));
                    return;
                }
                int d = step(ct, 1, 10);
                if (d != 0) update(x -> x.durationTicks = Util.clamp(x.durationTicks + d * 20, 1, 1_728_000));
            }
            case 14 -> {
                if (r.trigger.passive()) return;
                int d = step(ct, 5, 1);
                if (d != 0) update(x -> x.chance = Util.clamp(x.chance + d, 1, 100));
            }
            case 15 -> {
                if (r.trigger.passive()) return;
                int d = step(ct, 1, 10);
                if (d != 0) update(x -> x.cooldownTicks = Util.clamp(x.cooldownTicks + d * 20, 0, 72_000));
            }
            case 16 -> update(x -> x.particles = !x.particles);
            case 27 -> new EffectsMenu(ctx).openLater();
            case 31 -> {
                ctx.edit(m -> {
                    List<EffectRule> l = RuleStore.read(m);
                    if (index < l.size()) l.remove(index);
                    RuleStore.write(m, l);
                });
                new EffectsMenu(ctx).openLater();
            }
            default -> { }
        }
    }

    /** left = +normal, right = -normal, shift-left = +big, shift-right = -big. */
    private static int step(ClickType ct, int normal, int big) {
        return switch (ct) {
            case LEFT -> normal;
            case RIGHT -> -normal;
            case SHIFT_LEFT -> big;
            case SHIFT_RIGHT -> -big;
            default -> 0;
        };
    }
}
