package com.zsluckys.animation;

import com.zsluckys.ZSLuckys;
import com.zsluckys.lucky.Lucky;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class AnimationManager {

    private final ZSLuckys plugin;
    private final NamespacedKey standKey;
    private final Set<LuckyAnimation> running = new HashSet<>();

    public AnimationManager(ZSLuckys plugin) {
        this.plugin = plugin;
        this.standKey = new NamespacedKey(plugin, "lucky-stand");
    }

    public NamespacedKey getStandKey() {
        return standKey;
    }

    public boolean isActive(Player player) {
        for (LuckyAnimation animation : running) {
            if (animation.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                return true;
            }
        }
        return false;
    }

    // Devuelve false si el jugador ya tiene una animación y no se permiten varias
    public boolean start(Player player, Lucky lucky) {
        boolean allowMultiple = plugin.getConfig().getBoolean("settings.allow-multiple-animations", false);
        if (!allowMultiple && isActive(player)) {
            return false;
        }
        LuckyAnimation animation = new LuckyAnimation(plugin, this, player, lucky);
        running.add(animation);
        animation.begin();
        return true;
    }

    void finished(LuckyAnimation animation) {
        running.remove(animation);
    }

    public void stopPlayer(Player player, boolean giveRemaining) {
        for (LuckyAnimation animation : new ArrayList<>(running)) {
            if (animation.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                animation.stop(giveRemaining);
            }
        }
    }

    public void stopAll() {
        for (LuckyAnimation animation : new ArrayList<>(running)) {
            animation.stop(true);
        }
    }

    // Borra ArmorStands de animaciones que quedaron colgadas (crash, etc.)
    public void cleanupLeftoverStands() {
        for (World world : Bukkit.getWorlds()) {
            for (ArmorStand stand : world.getEntitiesByClass(ArmorStand.class)) {
                if (stand.getPersistentDataContainer().has(standKey, PersistentDataType.BYTE)) {
                    stand.remove();
                }
            }
        }
    }
}
