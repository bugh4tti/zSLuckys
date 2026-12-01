package com.zsluckys.lucky;

import org.bukkit.inventory.ItemStack;

import java.util.List;

public record Reward(String id, double chance, String name, List<String> commands, List<ItemStack> items, String message) {
}
