package com.skw.itemeditor;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.GlowItemFrame;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * The special "invisible" flag of item frames. The flag is stored on the item; when that item is placed
 * the resulting frame is made invisible.
 */
public final class ItemFrameSupport implements Listener {
    private final ItemEditorPlugin plugin;
    private final NamespacedKey key;

    private static ItemFrameSupport instance;

    public ItemFrameSupport(ItemEditorPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "invisible_frame");
        instance = this;
    }

    public static boolean appliesTo(Material m) {
        return m == Material.ITEM_FRAME || m == Material.GLOW_ITEM_FRAME;
    }

    public static boolean isInvisible(ItemMeta meta) {
        if (instance == null || meta == null) return false;
        Byte b = meta.getPersistentDataContainer().get(instance.key, PersistentDataType.BYTE);
        return b != null && b == 1;
    }

    public static void setInvisible(ItemMeta meta, boolean on) {
        if (instance == null) return;
        if (on) meta.getPersistentDataContainer().set(instance.key, PersistentDataType.BYTE, (byte) 1);
        else meta.getPersistentDataContainer().remove(instance.key);
    }

    private boolean marked(ItemStack it, Material wanted) {
        return it != null && it.getType() == wanted && it.hasItemMeta() && isInvisible(it.getItemMeta());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(HangingPlaceEvent e) {
        if (!(e.getEntity() instanceof ItemFrame frame)) return;
        Player p = e.getPlayer();
        if (p == null) return;
        Material wanted = frame instanceof GlowItemFrame ? Material.GLOW_ITEM_FRAME : Material.ITEM_FRAME;
        if (!marked(p.getInventory().getItemInMainHand(), wanted)
                && !marked(p.getInventory().getItemInOffHand(), wanted)) return;
        // one tick later, when the frame is fully spawned
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (frame.isValid()) frame.setVisible(false);
        });
    }
}
