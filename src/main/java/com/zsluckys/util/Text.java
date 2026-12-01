package com.zsluckys.util;

import net.md_5.bungee.api.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    // Acepta #RRGGBB y &#RRGGBB (ej: #FDFF00&lM)
    private static final Pattern HEX = Pattern.compile("&?#([A-Fa-f0-9]{6})");

    private Text() {
    }

    public static String color(String input) {
        if (input == null) return "";
        Matcher matcher = HEX.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String replacement = ChatColor.of("#" + matcher.group(1)).toString();
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    public static List<String> color(List<String> input) {
        List<String> out = new ArrayList<>();
        if (input == null) return out;
        for (String line : input) {
            out.add(color(line));
        }
        return out;
    }

    // Convierte los § de un ítem a & para guardarlo en el yml
    public static String uncolor(String input) {
        if (input == null) return "";
        return input.replace('§', '&');
    }
}
