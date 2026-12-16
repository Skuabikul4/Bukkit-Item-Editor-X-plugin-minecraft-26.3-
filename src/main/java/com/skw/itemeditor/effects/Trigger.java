package com.skw.itemeditor.effects;

import org.bukkit.Material;

import java.util.Locale;

/** When an effect rule fires. */
public enum Trigger {
    // passive: refreshed continuously while the condition holds
    HOLD_MAIN(true, Material.IRON_SWORD),
    HOLD_OFF(true, Material.SHIELD),
    EQUIPPED(true, Material.IRON_CHESTPLATE),
    // actions
    HIT_TARGET(false, Material.DIAMOND_SWORD),       // you hit something -> the victim gets the effect
    HIT_SELF(false, Material.GOLDEN_APPLE),          // you hit something -> you get the effect
    HURT_SELF(false, Material.TOTEM_OF_UNDYING),     // you get hit -> you get the effect
    HURT_ATTACKER(false, Material.CACTUS),           // you get hit -> the attacker gets the effect
    INTERACT_SELF(false, Material.STICK),            // right click -> you get the effect
    INTERACT_TARGET(false, Material.LEAD),           // right click an entity -> it gets the effect
    INTERACTED_BY(false, Material.BELL),             // someone right clicks you -> they get the effect
    KILL_SELF(false, Material.SKELETON_SKULL);       // you kill something -> you get the effect

    private final boolean passive;
    private final Material icon;

    Trigger(boolean passive, Material icon) {
        this.passive = passive;
        this.icon = icon;
    }

    public boolean passive() {
        return passive;
    }

    public Material icon() {
        return icon;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Trigger next() {
        Trigger[] v = values();
        return v[(ordinal() + 1) % v.length];
    }

    public Trigger prev() {
        Trigger[] v = values();
        return v[(ordinal() + v.length - 1) % v.length];
    }

    /** Accepts the exact name plus a few short aliases. */
    public static Trigger parse(String s) {
        String k = s.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        switch (k) {
            case "HOLD" -> { return HOLD_MAIN; }
            case "OFFHAND" -> { return HOLD_OFF; }
            case "EQUIP", "WEAR", "ARMOR" -> { return EQUIPPED; }
            case "HIT" -> { return HIT_TARGET; }
            case "HURT", "DAMAGED" -> { return HURT_SELF; }
            case "CLICK", "USE" -> { return INTERACT_SELF; }
            case "KILL" -> { return KILL_SELF; }
            default -> {
                try {
                    return valueOf(k);
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        }
    }
}
