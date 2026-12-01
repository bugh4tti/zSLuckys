package com.zsluckys.listener;

import com.zsluckys.ZSLuckys;
import com.zsluckys.gui.LuckyGUI;
import com.zsluckys.lucky.Lucky;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class LuckyListener implements Listener {

    private final ZSLuckys plugin;

    public LuckyListener(ZSLuckys plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        String id = plugin.getLuckyManager().getIdFromItem(item);
        if (id == null) return;

        // Evita que la cabeza se coloque como bloque
        event.setCancelled(true);

        Player player = event.getPlayer();
        Lucky lucky = plugin.getLuckyManager().get(id);
        if (lucky == null) {
            plugin.send(player, "unknown-lucky", "%id%", id);
            return;
        }
        if (lucky.rewards.isEmpty()) {
            plugin.send(player, "no-rewards");
            return;
        }
        if (!plugin.getAnimationManager().start(player, lucky)) {
            plugin.send(player, "already-active");
            return;
        }

        // Consume 1 lucky
        if (item.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        } else {
            item.setAmount(item.getAmount() - 1);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getAnimationManager().stopPlayer(event.getPlayer(), true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getAnimationManager().stopPlayer(event.getEntity(), true);
    }

    // ------------------------------------------------------------ menú edit

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof LuckyGUI gui)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;
        if (!event.getClickedInventory().equals(event.getView().getTopInventory())) return;

        gui.handleClick(player, event.getSlot(), event.getClick());
    }

    @EventHandler
    public void onGuiDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof LuckyGUI) {
            event.setCancelled(true);
        }
    }
}
