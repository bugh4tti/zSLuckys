package com.zsluckys.lucky;

import com.zsluckys.ZSLuckys;
import com.zsluckys.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LuckyManager {

    private static final Pattern SKIN_URL = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"");

    private final ZSLuckys plugin;
    private final File file;
    private final NamespacedKey luckyKey;
    private final Map<String, Lucky> luckys = new LinkedHashMap<>();

    public LuckyManager(ZSLuckys plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "items.yml");
        this.luckyKey = new NamespacedKey(plugin, "lucky-id");
    }

    // ---------------------------------------------------------------- carga

    public void load() {
        luckys.clear();
        if (!file.exists()) {
            plugin.saveResource("items.yml", false);
        }
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("luckys");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) continue;
            String id = key.toLowerCase();
            luckys.put(id, read(id, section));
        }
        plugin.getLogger().info("Se cargaron " + luckys.size() + " luckys.");
    }

    private Lucky read(String id, ConfigurationSection s) {
        Lucky l = new Lucky(id);

        ConfigurationSection item = s.getConfigurationSection("item");
        if (item != null) {
            Material mat = Material.matchMaterial(item.getString("material", "PLAYER_HEAD"));
            l.material = mat != null ? mat : Material.PLAYER_HEAD;
            l.itemTexture = item.getString("texture", "");
            l.name = item.getString("name", l.name);
            l.lore = new ArrayList<>(item.getStringList("lore"));
        }

        ConfigurationSection an = s.getConfigurationSection("animation");
        if (an != null) {
            l.headTexture = an.getString("head-texture", "");
            l.heads = Math.max(1, an.getInt("heads", 5));
            l.radius = an.getDouble("radius", 1.8);
            l.height = an.getDouble("height", 1.3);
            l.endHeight = an.getDouble("end-height", 0.6);
            l.speed = an.getDouble("speed", 6.0);
            l.floatTime = Math.max(0, an.getInt("float-time", 100));
            l.descendTime = Math.max(0, an.getInt("descend-time", 30));
            l.breakDelay = Math.max(1, an.getInt("break-delay", 50));
            l.particle = an.getString("particle", "CLOUD");
            l.particleCount = Math.max(0, an.getInt("particle-count", 25));
            l.spawnSound = an.getString("sounds.spawn", l.spawnSound);
            l.breakSound = an.getString("sounds.break", l.breakSound);
            l.finishSound = an.getString("sounds.finish", l.finishSound);
        }

        ConfigurationSection rs = s.getConfigurationSection("rewards");
        if (rs != null) {
            for (String rid : rs.getKeys(false)) {
                ConfigurationSection r = rs.getConfigurationSection(rid);
                if (r == null) continue;

                // Ítems guardados tal cual (encantamientos, lore, nombre, etc.)
                List<ItemStack> items = new ArrayList<>();
                for (Object o : r.getList("items", new ArrayList<>())) {
                    if (o instanceof ItemStack stack) {
                        items.add(stack);
                    }
                }

                l.rewards.put(rid, new Reward(
                        rid,
                        r.getDouble("chance", 1),
                        r.getString("name", rid),
                        new ArrayList<>(r.getStringList("commands")),
                        items,
                        r.getString("message", "")
                ));
            }
        }
        return l;
    }

    // ------------------------------------------------------------ guardado

    public void save(Lucky l) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        String p = "luckys." + l.id + ".";

        yml.set(p + "item.material", l.material.name());
        yml.set(p + "item.texture", l.itemTexture);
        yml.set(p + "item.name", l.name);
        yml.set(p + "item.lore", l.lore);

        yml.set(p + "animation.head-texture", l.headTexture);
        yml.set(p + "animation.heads", l.heads);
        yml.set(p + "animation.radius", l.radius);
        yml.set(p + "animation.height", l.height);
        yml.set(p + "animation.end-height", l.endHeight);
        yml.set(p + "animation.speed", l.speed);
        yml.set(p + "animation.float-time", l.floatTime);
        yml.set(p + "animation.descend-time", l.descendTime);
        yml.set(p + "animation.break-delay", l.breakDelay);
        yml.set(p + "animation.spawn-delay", null); // clave vieja, ya no se usa
        yml.set(p + "animation.particle", l.particle);
        yml.set(p + "animation.particle-count", l.particleCount);
        yml.set(p + "animation.sounds.spawn", l.spawnSound);
        yml.set(p + "animation.sounds.break", l.breakSound);
        yml.set(p + "animation.sounds.finish", l.finishSound);

        yml.set(p + "rewards", null);
        for (Reward r : l.rewards.values()) {
            String rp = p + "rewards." + r.id() + ".";
            yml.set(rp + "chance", r.chance());
            yml.set(rp + "name", r.name());
            yml.set(rp + "message", r.message());
            yml.set(rp + "commands", r.commands());
            yml.set(rp + "items", r.items());
        }

        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar items.yml: " + e.getMessage());
        }
    }

    public Lucky create(String id) {
        Lucky l = new Lucky(id.toLowerCase());
        l.rewards.put("ejemplo", new Reward("ejemplo", 100, "&b1 Diamante",
                new ArrayList<>(List.of("give %player% diamond 1")),
                new ArrayList<>(),
                "&aGanaste: &f%reward%"));
        luckys.put(l.id, l);
        save(l);
        return l;
    }

    public void delete(String id) {
        luckys.remove(id.toLowerCase());
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        yml.set("luckys." + id.toLowerCase(), null);
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar items.yml: " + e.getMessage());
        }
    }

    // Guarda nombre, lore, material y textura del ítem de la mano en el lucky
    public void saveFromItem(Lucky l, ItemStack hand) {
        l.material = hand.getType();
        ItemMeta meta = hand.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName()) {
                l.name = Text.uncolor(meta.getDisplayName());
            }
            List<String> lore = new ArrayList<>();
            if (meta.hasLore() && meta.getLore() != null) {
                for (String line : meta.getLore()) {
                    lore.add(Text.uncolor(line));
                }
            }
            l.lore = lore;
            if (meta instanceof SkullMeta skull && skull.getOwnerProfile() != null) {
                URL skin = skull.getOwnerProfile().getTextures().getSkin();
                if (skin != null) {
                    l.itemTexture = skin.toString();
                }
            }
        }
        save(l);
    }

    // --------------------------------------------------------------- ítems

    public Lucky get(String id) {
        return id == null ? null : luckys.get(id.toLowerCase());
    }

    public Collection<Lucky> all() {
        return luckys.values();
    }

    public ItemStack createItem(Lucky l, int amount) {
        ItemStack item = new ItemStack(l.material, Math.max(1, amount));
        if (l.material == Material.PLAYER_HEAD) {
            applyTexture(item, l.itemTexture);
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(l.name));
            meta.setLore(Text.color(l.lore));
            meta.getPersistentDataContainer().set(luckyKey, PersistentDataType.STRING, l.id);
            item.setItemMeta(meta);
        }
        return item;
    }

    public String getIdFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(luckyKey, PersistentDataType.STRING);
    }

    // Cabeza usada en la animación
    public ItemStack head(String texture) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        applyTexture(item, texture);
        return item;
    }

    private void applyTexture(ItemStack item, String texture) {
        if (texture == null || texture.isBlank()) return;
        if (!(item.getItemMeta() instanceof SkullMeta meta)) return;
        URL url = resolveSkinUrl(texture.trim());
        if (url == null) return;

        UUID uuid = UUID.nameUUIDFromBytes(url.toString().getBytes(StandardCharsets.UTF_8));
        PlayerProfile profile = Bukkit.createPlayerProfile(uuid, "zsluckys");
        PlayerTextures textures = profile.getTextures();
        textures.setSkin(url);
        profile.setTextures(textures);
        meta.setOwnerProfile(profile);
        item.setItemMeta(meta);
    }

    private URL resolveSkinUrl(String texture) {
        try {
            if (texture.startsWith("http")) {
                return new URL(texture);
            }
            String json = new String(Base64.getDecoder().decode(texture), StandardCharsets.UTF_8);
            Matcher m = SKIN_URL.matcher(json);
            if (m.find()) {
                return new URL(m.group(1));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // ------------------------------------------------------------ recompensas

    public Reward roll(Lucky l) {
        double total = 0;
        for (Reward r : l.rewards.values()) {
            total += Math.max(0, r.chance());
        }
        if (total <= 0) return null;

        double pick = ThreadLocalRandom.current().nextDouble(total);
        double acc = 0;
        for (Reward r : l.rewards.values()) {
            acc += Math.max(0, r.chance());
            if (pick < acc) return r;
        }
        return null;
    }
            }
