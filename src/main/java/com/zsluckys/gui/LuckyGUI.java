package com.zsluckys.gui;

import com.zsluckys.ZSLuckys;
import com.zsluckys.command.LuckyCommand;
import com.zsluckys.lucky.Lucky;
import com.zsluckys.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class LuckyGUI implements InventoryHolder {

    private static final List<String> PARTICLES = List.of(
            "CLOUD", "CRIT", "FLAME", "END_ROD", "HEART", "NOTE", "SOUL", "SNOWFLAKE");

    private final ZSLuckys plugin;
    private final Lucky lucky;
    private final Inventory inventory;

    public LuckyGUI(ZSLuckys plugin, Lucky lucky) {
        this.plugin = plugin;
        this.lucky = lucky;
        this.inventory = Bukkit.createInventory(this, 27, Text.color("&8Editar lucky: " + lucky.id));
        render();
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    // --------------------------------------------------------------- dibujo

    public void render() {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();
        fm.setDisplayName(" ");
        filler.setItemMeta(fm);
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, filler);
        }

        // Vista previa del ítem
        ItemStack preview = plugin.getLuckyManager().createItem(lucky, 1);
        ItemMeta pm = preview.getItemMeta();
        List<String> pl = pm.getLore() != null ? new ArrayList<>(pm.getLore()) : new ArrayList<>();
        pl.add("");
        pl.add(Text.color("&eClick izq: &fguardar el ítem de tu mano"));
        pl.add(Text.color("&7(nombre, lore con hex y textura)"));
        pm.setLore(pl);
        preview.setItemMeta(pm);
        inventory.setItem(10, preview);

        inventory.setItem(11, button(Material.ARMOR_STAND, "&eCantidad de cabezas",
                "&7Actual: &f" + lucky.heads, "", "&8Izq: +1 | Der: -1", "&8Shift: x5"));
        inventory.setItem(12, button(Material.COMPASS, "&eRadio de giro",
                "&7Actual: &f" + round1(lucky.radius), "", "&8Izq: +0.2 | Der: -0.2"));
        inventory.setItem(13, button(Material.LADDER, "&eAltura al flotar",
                "&7Actual: &f" + round1(lucky.height), "", "&8Izq: +0.2 | Der: -0.2"));
        inventory.setItem(14, button(Material.REPEATER, "&eVelocidad de giro",
                "&7Actual: &f" + round1(lucky.speed), "", "&8Izq: +1 | Der: -1"));
        inventory.setItem(15, button(Material.CLOCK, "&eTiempo entre cada rotura",
                "&7Actual: &f" + seconds(lucky.breakDelay) + "s &8(" + lucky.breakDelay + " ticks)",
                "", "&8Izq: +0.25s | Der: -0.25s", "&8Shift: x5"));
        inventory.setItem(16, button(Material.COMPARATOR, "&eTiempo flotando arriba",
                "&7Actual: &f" + seconds(lucky.floatTime) + "s &8(" + lucky.floatTime + " ticks)",
                "", "&8Izq: +0.5s | Der: -0.5s", "&8Shift: x5"));

        inventory.setItem(19, button(Material.PLAYER_HEAD, "&eCabeza de la animación",
                "&7Textura: &f" + (lucky.headTexture == null || lucky.headTexture.isBlank() ? "sin definir (Steve)" : "definida"),
                "", "&8Click: usar la cabeza de tu mano"));
        inventory.setItem(20, button(Material.BLAZE_POWDER, "&ePartícula",
                "&7Partícula: &f" + lucky.particle, "&7Cantidad: &f" + lucky.particleCount,
                "", "&8Izq: cambiar partícula", "&8Der: +5 cantidad | Shift+Der: -5"));
        inventory.setItem(21, button(Material.LEATHER_LEGGINGS, "&eAltura final (cadera)",
                "&7Actual: &f" + round1(lucky.endHeight), "", "&8Izq: +0.1 | Der: -0.1", "&8Shift: x5"));
        inventory.setItem(22, button(Material.CHEST, "&eRecompensas",
                "&7Cantidad: &f" + lucky.rewards.size(), "", "&8Click: ver la lista en el chat",
                "&8Editar con /lucky reward add|remove"));
        inventory.setItem(23, button(Material.FEATHER, "&eTiempo de bajada",
                "&7Actual: &f" + seconds(lucky.descendTime) + "s &8(" + lucky.descendTime + " ticks)",
                "", "&8Izq: +0.25s | Der: -0.25s", "&8Shift: x5"));
        inventory.setItem(24, button(Material.LIME_DYE, "&aProbar lucky",
                "&7Inicia la animación en vos", "&c(entrega las recompensas reales)"));
        inventory.setItem(26, button(Material.BARRIER, "&cEliminar lucky",
                "&7Shift + click para eliminar"));
    }

    // --------------------------------------------------------------- clicks

    public void handleClick(Player player, int slot, ClickType click) {
        switch (slot) {
            case 10 -> {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.send(player, "hold-item");
                    return;
                }
                plugin.getLuckyManager().saveFromItem(lucky, hand);
                plugin.send(player, "saved", "%id%", lucky.id);
                render();
            }
            case 11 -> {
                lucky.heads = clamp(lucky.heads + dir(click), 1, 12);
                saveAndRender();
            }
            case 12 -> {
                lucky.radius = clamp(round1(lucky.radius + dir(click) * 0.2), 0.5, 5.0);
                saveAndRender();
            }
            case 13 -> {
                lucky.height = clamp(round1(lucky.height + dir(click) * 0.2), 0.0, 4.0);
                saveAndRender();
            }
            case 14 -> {
                lucky.speed = clamp(round1(lucky.speed + dir(click)), 0.0, 30.0);
                saveAndRender();
            }
            case 15 -> {
                lucky.breakDelay = clamp(lucky.breakDelay + dir(click) * 5, 1, 400);
                saveAndRender();
            }
            case 16 -> {
                lucky.floatTime = clamp(lucky.floatTime + dir(click) * 10, 0, 1200);
                saveAndRender();
            }
            case 19 -> setHeadFromHand(player);
            case 20 -> {
                switch (click) {
                    case LEFT, SHIFT_LEFT -> {
                        int idx = PARTICLES.indexOf(lucky.particle.toUpperCase());
                        lucky.particle = PARTICLES.get((idx + 1) % PARTICLES.size());
                    }
                    case RIGHT -> lucky.particleCount = clamp(lucky.particleCount + 5, 0, 200);
                    case SHIFT_RIGHT -> lucky.particleCount = clamp(lucky.particleCount - 5, 0, 200);
                    default -> {
                        return;
                    }
                }
                saveAndRender();
            }
            case 21 -> {
                lucky.endHeight = clamp(round1(lucky.endHeight + dir(click) * 0.1), -0.5, 3.0);
                saveAndRender();
            }
            case 22 -> {
                player.closeInventory();
                LuckyCommand.sendRewardList(plugin, player, lucky);
            }
            case 23 -> {
                lucky.descendTime = clamp(lucky.descendTime + dir(click) * 5, 0, 400);
                saveAndRender();
            }
            case 24 -> {
                player.closeInventory();
                if (lucky.rewards.isEmpty()) {
                    plugin.send(player, "no-rewards");
                    return;
                }
                if (!plugin.getAnimationManager().start(player, lucky)) {
                    plugin.send(player, "already-active");
                }
            }
            case 26 -> {
                if (click.isShiftClick()) {
                    plugin.getLuckyManager().delete(lucky.id);
                    player.closeInventory();
                    plugin.send(player, "deleted", "%id%", lucky.id);
                } else {
                    plugin.send(player, "delete-hint");
                }
            }
            default -> {
            }
        }
    }

    private void setHeadFromHand(Player player) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.PLAYER_HEAD
                && hand.getItemMeta() instanceof SkullMeta skull
                && skull.getOwnerProfile() != null) {
            URL skin = skull.getOwnerProfile().getTextures().getSkin();
            if (skin != null) {
                lucky.headTexture = skin.toString();
                plugin.send(player, "head-saved");
                saveAndRender();
                return;
            }
        }
        plugin.send(player, "head-invalid");
    }

    // -------------------------------------------------------------- helpers

    private void saveAndRender() {
        plugin.getLuckyManager().save(lucky);
        render();
    }

    private int dir(ClickType click) {
        return switch (click) {
            case LEFT -> 1;
            case SHIFT_LEFT -> 5;
            case RIGHT -> -1;
            case SHIFT_RIGHT -> -5;
            default -> 0;
        };
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String seconds(int ticks) {
        return String.valueOf(Math.round(ticks / 20.0 * 100.0) / 100.0);
    }

    private ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Text.color(name));
        List<String> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Text.color(line));
        }
        meta.setLore(lines);
        item.setItemMeta(meta);
        return item;
    }
        }
