package com.zsluckys.lucky;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Lucky {

    public final String id;

    // Ítem que se entrega al jugador
    public Material material = Material.PLAYER_HEAD;
    public String itemTexture = "";
    public String name;
    public List<String> lore = new ArrayList<>();

    // Animación
    public String headTexture = "";
    public int heads = 5;
    public double radius = 1.8;
    public double height = 1.3;       // altura mientras flotan arriba
    public double endHeight = 0.6;    // altura final (cadera) donde se rompen
    public double speed = 6.0;
    public int floatTime = 100;       // ticks flotando arriba antes de bajar (100 = 5s)
    public int descendTime = 30;      // ticks que tardan en bajar a la cadera
    public int breakDelay = 50;       // ticks entre cada rotura (50 = 2.5s)
    public String particle = "CLOUD";
    public int particleCount = 25;
    public String spawnSound = "entity.experience_orb.pickup";
    public String breakSound = "entity.item.break";
    public String finishSound = "entity.player.levelup";

    public final Map<String, Reward> rewards = new LinkedHashMap<>();

    public Lucky(String id) {
        this.id = id;
        this.name = "&e&lLucky " + id;
        this.lore.add("&7Click derecho para abrir");
    }
}
