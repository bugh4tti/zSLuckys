package com.zsluckys.lucky;

import java.util.List;

public record Reward(String id, double chance, String name, List<String> commands, String message) {
}
