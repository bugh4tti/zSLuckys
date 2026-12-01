package com.zsluckys.animation;

import com.zsluckys.ZSLuckys;
import com.zsluckys.lucky.Lucky;
import com.zsluckys.lucky.Reward;
import com.zsluckys.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public class LuckyAnimation extends BukkitRunnable {

    private final ZSLuckys plugin;
    private final AnimationManager manager;
    private final Player player;
    private final Lucky lucky;
    private final ArmorStand[] stands;
    private final List<Reward> rewards = new ArrayList<>();
    private final Particle particle;

    private int tick = 0;
    private int broken = 0;
    private boolean ended = false;

    public LuckyAnimation(ZSLuckys plugin, AnimationManager manager, Player player, Lucky lucky) {
        this.plugin = plugin;
        this.manager = manager;
        this.player = player;
        this.lucky = lucky;
        this.stands = new ArmorStand[Math.max(1, lucky.heads)];
        this.particle = parseParticle(lucky.particle);

        // Las recompensas se sortean al empezar, una por cabeza
        for (int i = 0; i < stands.length; i++) {
            rewards.add(plugin.getLuckyManager().roll(lucky));
        }
    }

    public Player getPlayer() {
        return player;
    }

    // ------------------------------------------------------------- inicio

    void begin() {
        ItemStack head = plugin.getLuckyManager().head(lucky.headTexture);
        World world = player.getWorld();

        for (int i = 0; i < stands.length; i++) {
            ArmorStand stand = world.spawn(positionFor(i), ArmorStand.class);
            stand.setVisible(false);
            stand.setGravity(false);
            stand.setMarker(true);
            stand.setSmall(true);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setBasePlate(false);
            stand.setPersistent(false);
            stand.getPersistentDataContainer().set(manager.getStandKey(), PersistentDataType.BYTE, (byte) 1);
            if (stand.getEquipment() != null) {
                stand.getEquipment().setHelmet(head.clone());
            }
            stands[i] = stand;
        }

        playSound(lucky.spawnSound, player.getLocation(), 1f);
        runTaskTimer(plugin, 1L, 1L);
    }

    // ---------------------------------------------------------------- tick

    @Override
    public void run() {
        if (ended) {
            cancel();
            return;
        }
        if (!player.isOnline() || player.isDead()) {
            stop(true);
            return;
        }

        tick++;

        for (int i = 0; i < stands.length; i++) {
            ArmorStand stand = stands[i];
            if (stand == null) continue;

            if (!stand.getWorld().equals(player.getWorld())) {
                stop(true);
                return;
            }

            stand.teleport(positionFor(i));
            if (tick % 4 == 0) {
                spawnParticle(stand.getLocation().add(0, 0.4, 0), 1);
            }
        }

        // Fase 3: cuando terminaron de bajar, se rompe una cada breakDelay ticks
        int breakStart = lucky.floatTime + lucky.descendTime;
        if (tick >= breakStart && (tick - breakStart) % lucky.breakDelay == 0) {
            breakNext();
        }
    }

    // Altura actual: arriba (fase 1) -> baja suave (fase 2) -> cadera (fase 3)
    private double currentHeight() {
        if (tick <= lucky.floatTime) {
            return lucky.height;
        }
        int elapsed = tick - lucky.floatTime;
        if (lucky.descendTime <= 0 || elapsed >= lucky.descendTime) {
            return lucky.endHeight;
        }
        double t = (double) elapsed / lucky.descendTime;
        t = t * t * (3 - 2 * t); // suaviza el movimiento
        return lucky.height + (lucky.endHeight - lucky.height) * t;
    }

    // Posición de la cabeza i alrededor del jugador (sigue al jugador y gira)
    private Location positionFor(int index) {
        Location base = player.getLocation();
        double angle = Math.toRadians(tick * lucky.speed + (360.0 / stands.length) * index);
        double x = Math.cos(angle) * lucky.radius;
        double z = Math.sin(angle) * lucky.radius;
        double y = currentHeight() + Math.sin(Math.toRadians(tick * 8 + index * 40)) * 0.1;

        Location loc = base.clone().add(x, y, z);
        loc.setYaw((float) ((tick * 10) % 360));
        loc.setPitch(0f);
        return loc;
    }

    // --------------------------------------------------------------- romper

    private void breakNext() {
        int index = -1;
        for (int i = 0; i < stands.length; i++) {
            if (stands[i] != null) {
                index = i;
                break;
            }
        }
        if (index == -1) {
            finish();
            return;
        }

        ArmorStand stand = stands[index];
        Location loc = stand.getLocation().add(0, 0.4, 0);
        stand.remove();
        stands[index] = null;

        spawnParticle(loc, lucky.particleCount);
        playSound(lucky.breakSound, loc, Math.min(2f, 0.8f + 0.1f * broken));

        broken++;
        giveReward(rewards.get(index));

        if (broken >= stands.length) {
            finish();
        }
    }

    private void giveReward(Reward reward) {
        if (reward == null) return;

        // Comandos
        for (String command : reward.commands()) {
            String cmd = command.replace("%player%", player.getName());
            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }

        // Ítems guardados (se entrega una copia exacta; si no entra, cae al piso)
        for (ItemStack item : reward.items()) {
            for (ItemStack left : player.getInventory().addItem(item.clone()).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }

        if (reward.message() != null && !reward.message().isBlank()) {
            String message = reward.message()
                    .replace("%reward%", reward.name())
                    .replace("%player%", player.getName());
            player.sendMessage(Text.color(message));
        }
    }

    // ------------------------------------------------------------------ fin

    private void finish() {
        if (ended) return;
        ended = true;
        cancel();
        playSound(lucky.finishSound, player.getLocation(), 1f);
        manager.finished(this);
    }

    // Corta la animación; si giveRemaining es true entrega lo que faltaba
    public void stop(boolean giveRemaining) {
        if (ended) return;
        ended = true;
        try {
            cancel();
        } catch (IllegalStateException ignored) {
        }

        boolean give = giveRemaining
                && plugin.getConfig().getBoolean("settings.give-rewards-on-stop", true)
                && player.isOnline();

        for (int i = 0; i < stands.length; i++) {
            if (stands[i] != null) {
                stands[i].remove();
                stands[i] = null;
                if (give) {
                    giveReward(rewards.get(i));
                }
            }
        }
        manager.finished(this);
    }

    // -------------------------------------------------------------- efectos

    private void spawnParticle(Location loc, int count) {
        if (count <= 0 || loc.getWorld() == null) return;
        try {
            loc.getWorld().spawnParticle(particle, loc, count, 0.25, 0.25, 0.25, 0.05);
        } catch (IllegalArgumentException e) {
            loc.getWorld().spawnParticle(Particle.CLOUD, loc, count, 0.25, 0.25, 0.25, 0.05);
        }
    }

    // El sonido va como texto, así podés usar sonidos de resource pack
    private void playSound(String sound, Location loc, float pitch) {
        if (sound == null || sound.isBlank() || loc.getWorld() == null) return;
        loc.getWorld().playSound(loc, sound, SoundCategory.PLAYERS, 1f, pitch);
    }

    private Particle parseParticle(String name) {
        try {
            return Particle.valueOf(name.toUpperCase());
        } catch (Exception e) {
            return Particle.CLOUD;
        }
    }
            }
