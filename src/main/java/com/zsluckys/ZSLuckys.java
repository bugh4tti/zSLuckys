package com.zsluckys;

import com.zsluckys.animation.AnimationManager;
import com.zsluckys.command.LuckyCommand;
import com.zsluckys.listener.LuckyListener;
import com.zsluckys.lucky.LuckyManager;
import com.zsluckys.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;

public final class ZSLuckys extends JavaPlugin {

    private static ZSLuckys instance;
    private LuckyManager luckyManager;
    private AnimationManager animationManager;
    private FileConfiguration messages;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        loadMessages();

        luckyManager = new LuckyManager(this);
        luckyManager.load();

        animationManager = new AnimationManager(this);
        animationManager.cleanupLeftoverStands();

        getServer().getPluginManager().registerEvents(new LuckyListener(this), this);

        LuckyCommand command = new LuckyCommand(this);
        if (getCommand("lucky") != null) {
            getCommand("lucky").setExecutor(command);
            getCommand("lucky").setTabCompleter(command);
        }

        getLogger().info("zSLuckys activado.");
    }

    @Override
    public void onDisable() {
        if (animationManager != null) {
            animationManager.stopAll();
        }
    }

    public void reloadAll() {
        reloadConfig();
        loadMessages();
        luckyManager.load();
    }

    private void loadMessages() {
        File file = new File(getDataFolder(), "messages.yml");
        if (!file.exists()) {
            saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
    }

    // ------------------------------------------------------------ mensajes

    public String msg(String key, String... replacements) {
        String text = messages.getString(key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return Text.color(text);
    }

    public void send(CommandSender to, String key, String... replacements) {
        to.sendMessage(Text.color(messages.getString("prefix", "")) + msg(key, replacements));
    }

    public List<String> msgList(String key) {
        return Text.color(messages.getStringList(key));
    }

    // -------------------------------------------------------------- getters

    public static ZSLuckys getInstance() {
        return instance;
    }

    public LuckyManager getLuckyManager() {
        return luckyManager;
    }

    public AnimationManager getAnimationManager() {
        return animationManager;
    }
}
