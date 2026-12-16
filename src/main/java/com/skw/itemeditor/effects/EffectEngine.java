package com.skw.itemeditor.effects;

import com.skw.itemeditor.ItemEditorPlugin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Applies the effect rules stored on items: passive ticker plus combat / interaction listeners. */
public final class EffectEngine implements Listener {
    private final ItemEditorPlugin plugin;
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Map<PotionEffectType, Integer>> applied = new HashMap<>();
    private BukkitTask task;

    public EffectEngine(ItemEditorPlugin plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ lifecycle

    public void start() {
        int interval = Math.max(1, plugin.getConfig().getInt("passive-interval-ticks", 10));
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 20L, interval);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Player p : plugin.getServer().getOnlinePlayers()) reconcile(p, new HashMap<>());
        applied.clear();
    }

    public void restart() {
        stop();
        start();
    }

    // ------------------------------------------------------------------ passive effects

    private int passiveDuration() {
        return Math.max(20, plugin.getConfig().getInt("passive-duration-ticks", 240));
    }

    private void tick() {
        int dur = passiveDuration();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            Map<PotionEffectType, EffectRule> best = new HashMap<>();
            PlayerInventory inv = p.getInventory();
            collect(inv.getItemInMainHand(), Trigger.HOLD_MAIN, best);
            collect(inv.getItemInOffHand(), Trigger.HOLD_OFF, best);
            for (ItemStack a : inv.getArmorContents()) collect(a, Trigger.EQUIPPED, best);

            Map<PotionEffectType, Integer> prev = applied.getOrDefault(p.getUniqueId(), Map.of());
            Map<PotionEffectType, Integer> now = new HashMap<>();

            for (Map.Entry<PotionEffectType, EffectRule> en : best.entrySet()) {
                PotionEffectType type = en.getKey();
                EffectRule r = en.getValue();
                PotionEffect existing = p.getPotionEffect(type);
                if (existing != null) {
                    Integer prevAmp = prev.get(type);
                    boolean ours = prevAmp != null && existing.getAmplifier() == prevAmp && existing.getDuration() <= dur;
                    if (!ours) {
                        if (existing.getAmplifier() > r.amplifier) continue;
                        if (existing.getAmplifier() == r.amplifier && existing.getDuration() > dur) continue;
                    }
                }
                p.addPotionEffect(new PotionEffect(type, dur, r.amplifier, false, r.particles, true));
                now.put(type, r.amplifier);
            }
            reconcile(p, now);
        }
    }

    private void collect(ItemStack item, Trigger trigger, Map<PotionEffectType, EffectRule> best) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;
        for (EffectRule r : RuleStore.read(item)) {
            if (r.trigger != trigger) continue;
            PotionEffectType t = r.type();
            if (t == null) continue;
            EffectRule cur = best.get(t);
            if (cur == null || r.amplifier > cur.amplifier) best.put(t, r);
        }
    }

    /** Removes passive effects we applied last cycle that are no longer backed by an item. */
    private void reconcile(Player p, Map<PotionEffectType, Integer> now) {
        UUID id = p.getUniqueId();
        Map<PotionEffectType, Integer> prev = applied.getOrDefault(id, Map.of());
        int dur = passiveDuration();
        for (Map.Entry<PotionEffectType, Integer> en : prev.entrySet()) {
            if (now.containsKey(en.getKey())) continue;
            PotionEffect cur = p.getPotionEffect(en.getKey());
            if (cur != null && cur.getAmplifier() == en.getValue() && cur.getDuration() <= dur) {
                p.removePotionEffect(en.getKey());
            }
        }
        if (now.isEmpty()) applied.remove(id);
        else applied.put(id, now);
    }

    // ------------------------------------------------------------------ action effects

    private List<ItemStack> gear(LivingEntity e) {
        List<ItemStack> list = new ArrayList<>();
        EntityEquipment eq = e.getEquipment();
        if (eq == null) return list;
        list.add(eq.getItemInMainHand());
        list.add(eq.getItemInOffHand());
        list.add(eq.getHelmet());
        list.add(eq.getChestplate());
        list.add(eq.getLeggings());
        list.add(eq.getBoots());
        return list;
    }

    private void fire(LivingEntity owner, LivingEntity recipient, ItemStack item, Trigger trigger) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta() || recipient == null) return;
        for (EffectRule r : RuleStore.read(item)) {
            if (r.trigger == trigger) apply(owner, recipient, r);
        }
    }

    private void apply(LivingEntity owner, LivingEntity recipient, EffectRule r) {
        PotionEffectType t = r.type();
        if (t == null) return;
        if (r.chance < 100 && ThreadLocalRandom.current().nextInt(100) >= r.chance) return;
        if (r.cooldownTicks > 0) {
            long now = System.currentTimeMillis();
            Map<String, Long> m = cooldowns.computeIfAbsent(owner.getUniqueId(), k -> new HashMap<>());
            Long last = m.get(r.id);
            if (last != null && now - last < r.cooldownTicks * 50L) return;
            m.put(r.id, now);
        }
        recipient.addPotionEffect(new PotionEffect(t, Math.max(1, r.durationTicks), r.amplifier, false, r.particles, true));
    }

    private LivingEntity attackerOf(org.bukkit.entity.Entity damager) {
        if (damager instanceof LivingEntity le) return le;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof LivingEntity le) return le;
        return null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getCause() == EntityDamageEvent.DamageCause.THORNS) return;
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        LivingEntity attacker = attackerOf(e.getDamager());
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;

        EntityEquipment ae = attacker.getEquipment();
        if (ae != null) {
            ItemStack hand = ae.getItemInMainHand();
            fire(attacker, victim, hand, Trigger.HIT_TARGET);
            fire(attacker, attacker, hand, Trigger.HIT_SELF);
        }
        for (ItemStack g : gear(victim)) {
            fire(victim, victim, g, Trigger.HURT_SELF);
            fire(victim, attacker, g, Trigger.HURT_ATTACKER);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        fire(p, p, p.getInventory().getItemInMainHand(), Trigger.INTERACT_SELF);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (e instanceof PlayerInteractAtEntityEvent) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (!(e.getRightClicked() instanceof LivingEntity target)) return;
        Player p = e.getPlayer();
        fire(p, target, p.getInventory().getItemInMainHand(), Trigger.INTERACT_TARGET);
        for (ItemStack g : gear(target)) fire(target, p, g, Trigger.INTERACTED_BY);
    }

    @EventHandler(ignoreCancelled = true)
    public void onKill(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null) return;
        fire(killer, killer, killer.getInventory().getItemInMainHand(), Trigger.KILL_SELF);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        reconcile(p, new HashMap<>());
        applied.remove(p.getUniqueId());
        cooldowns.remove(p.getUniqueId());
    }
}
