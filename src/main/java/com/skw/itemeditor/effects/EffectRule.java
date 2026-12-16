package com.skw.itemeditor.effects;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

/** One effect rule stored on an item. */
public final class EffectRule {
    public String id = newId();
    public Trigger trigger = Trigger.HOLD_MAIN;
    public String effectKey = "minecraft:speed";
    public int amplifier = 0;          // level - 1
    public int durationTicks = 200;    // ignored by passive triggers
    public int chance = 100;           // 1..100
    public int cooldownTicks = 0;      // ignored by passive triggers
    public boolean particles = true;

    public static String newId() {
        return UUID.randomUUID().toString().substring(0, 6);
    }

    public PotionEffectType type() {
        NamespacedKey k = NamespacedKey.fromString(effectKey);
        return k == null ? null : Registry.EFFECT.get(k);
    }

    public EffectRule copy() {
        EffectRule r = new EffectRule();
        r.id = id;
        r.trigger = trigger;
        r.effectKey = effectKey;
        r.amplifier = amplifier;
        r.durationTicks = durationTicks;
        r.chance = chance;
        r.cooldownTicks = cooldownTicks;
        r.particles = particles;
        return r;
    }

    public String serialize() {
        return String.join(";", id, trigger.name(), effectKey, String.valueOf(amplifier),
                String.valueOf(durationTicks), String.valueOf(chance), String.valueOf(cooldownTicks),
                particles ? "1" : "0");
    }

    public static EffectRule parse(String s) {
        try {
            String[] p = s.split(";");
            if (p.length < 8) return null;
            EffectRule r = new EffectRule();
            r.id = p[0];
            r.trigger = Trigger.valueOf(p[1]);
            r.effectKey = p[2];
            r.amplifier = Integer.parseInt(p[3]);
            r.durationTicks = Integer.parseInt(p[4]);
            r.chance = Integer.parseInt(p[5]);
            r.cooldownTicks = Integer.parseInt(p[6]);
            r.particles = p[7].equals("1");
            return r;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
