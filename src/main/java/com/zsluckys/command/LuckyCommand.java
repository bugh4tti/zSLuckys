package com.zsluckys.command;

import com.zsluckys.ZSLuckys;
import com.zsluckys.gui.LuckyGUI;
import com.zsluckys.lucky.Lucky;
import com.zsluckys.lucky.Reward;
import com.zsluckys.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class LuckyCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "zsluckys.admin";
    private static final List<String> SUBCOMMANDS = List.of(
            "help", "give", "list", "create", "delete", "save", "edit", "test", "reward", "reload");
    private static final List<String> REWARD_ACTIONS = List.of(
            "add", "additem", "remove", "setname", "list");

    private final ZSLuckys plugin;

    public LuckyCommand(ZSLuckys plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            plugin.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            help(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> give(sender, args);
            case "list" -> list(sender);
            case "create" -> create(sender, args);
            case "delete" -> delete(sender, args);
            case "save" -> save(sender, args);
            case "edit" -> edit(sender, args);
            case "test" -> test(sender, args);
            case "reward" -> reward(sender, args);
            case "reload" -> {
                plugin.reloadAll();
                plugin.send(sender, "reloaded");
            }
            default -> help(sender);
        }
        return true;
    }

    // ------------------------------------------------------------ subcomandos

    private void help(CommandSender sender) {
        for (String line : plugin.msgList("help")) {
            sender.sendMessage(line);
        }
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.send(sender, "usage", "%usage%", "/lucky give <jugador> <id> [cantidad]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.send(sender, "offline-player", "%player%", args[1]);
            return;
        }
        Lucky lucky = plugin.getLuckyManager().get(args[2]);
        if (lucky == null) {
            plugin.send(sender, "unknown-lucky", "%id%", args[2]);
            return;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(2304, Integer.parseInt(args[3])));
            } catch (NumberFormatException e) {
                plugin.send(sender, "invalid-number", "%value%", args[3]);
                return;
            }
        }

        int remaining = amount;
        while (remaining > 0) {
            int stackAmount = Math.min(64, remaining);
            ItemStack stack = plugin.getLuckyManager().createItem(lucky, stackAmount);
            for (ItemStack left : target.getInventory().addItem(stack).values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), left);
            }
            remaining -= stackAmount;
        }

        plugin.send(sender, "given", "%amount%", String.valueOf(amount), "%id%", lucky.id, "%player%", target.getName());
        plugin.send(target, "received", "%amount%", String.valueOf(amount), "%name%", lucky.name);
    }

    private void list(CommandSender sender) {
        plugin.send(sender, "list-header", "%count%", String.valueOf(plugin.getLuckyManager().all().size()));
        for (Lucky lucky : plugin.getLuckyManager().all()) {
            plugin.send(sender, "list-line", "%id%", lucky.id, "%name%", lucky.name);
        }
    }

    private void create(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.send(sender, "usage", "%usage%", "/lucky create <id>");
            return;
        }
        String id = args[1].toLowerCase();
        if (!id.matches("[a-z0-9_-]+")) {
            plugin.send(sender, "invalid-id");
            return;
        }
        if (plugin.getLuckyManager().get(id) != null) {
            plugin.send(sender, "already-exists", "%id%", id);
            return;
        }
        plugin.getLuckyManager().create(id);
        plugin.send(sender, "created", "%id%", id);
    }

    private void delete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.send(sender, "usage", "%usage%", "/lucky delete <id>");
            return;
        }
        Lucky lucky = plugin.getLuckyManager().get(args[1]);
        if (lucky == null) {
            plugin.send(sender, "unknown-lucky", "%id%", args[1]);
            return;
        }
        plugin.getLuckyManager().delete(lucky.id);
        plugin.send(sender, "deleted", "%id%", lucky.id);
    }

    // Guarda el ítem de la mano en el lucky (lo crea si no existe)
    private void save(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "only-player");
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, "usage", "%usage%", "/lucky save <id>");
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            plugin.send(sender, "hold-item");
            return;
        }

        String id = args[1].toLowerCase();
        Lucky lucky = plugin.getLuckyManager().get(id);
        if (lucky == null) {
            if (!id.matches("[a-z0-9_-]+")) {
                plugin.send(sender, "invalid-id");
                return;
            }
            lucky = plugin.getLuckyManager().create(id);
        }
        plugin.getLuckyManager().saveFromItem(lucky, hand);
        plugin.send(sender, "saved", "%id%", lucky.id);
    }

    private void edit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "only-player");
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, "usage", "%usage%", "/lucky edit <id>");
            return;
        }
        Lucky lucky = plugin.getLuckyManager().get(args[1]);
        if (lucky == null) {
            plugin.send(sender, "unknown-lucky", "%id%", args[1]);
            return;
        }
        new LuckyGUI(plugin, lucky).open(player);
    }

    private void test(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "only-player");
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, "usage", "%usage%", "/lucky test <id>");
            return;
        }
        Lucky lucky = plugin.getLuckyManager().get(args[1]);
        if (lucky == null) {
            plugin.send(sender, "unknown-lucky", "%id%", args[1]);
            return;
        }
        if (lucky.rewards.isEmpty()) {
            plugin.send(sender, "no-rewards");
            return;
        }
        if (!plugin.getAnimationManager().start(player, lucky)) {
            plugin.send(sender, "already-active");
        }
    }

    // /lucky reward add <id> <rewardId> <chance> <comando...>
    // /lucky reward additem <id> <rewardId> <chance>   (ítem de tu mano)
    // /lucky reward setname <id> <rewardId> <nombre...>
    // /lucky reward remove <id> <rewardId>
    // /lucky reward list <id>
    private void reward(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.send(sender, "usage", "%usage%", "/lucky reward <add|additem|setname|remove|list> <id> ...");
            return;
        }
        String action = args[1].toLowerCase();
        Lucky lucky = plugin.getLuckyManager().get(args[2]);
        if (lucky == null) {
            plugin.send(sender, "unknown-lucky", "%id%", args[2]);
            return;
        }

        switch (action) {
            case "list" -> sendRewardList(plugin, sender, lucky);

            case "remove" -> {
                if (args.length < 4) {
                    plugin.send(sender, "usage", "%usage%", "/lucky reward remove <id> <rewardId>");
                    return;
                }
                if (lucky.rewards.remove(args[3]) == null) {
                    plugin.send(sender, "reward-unknown", "%reward%", args[3], "%id%", lucky.id);
                    return;
                }
                plugin.getLuckyManager().save(lucky);
                plugin.send(sender, "reward-removed", "%reward%", args[3], "%id%", lucky.id);
            }

            case "add" -> {
                if (args.length < 6) {
                    plugin.send(sender, "usage", "%usage%", "/lucky reward add <id> <rewardId> <chance> <comando>");
                    return;
                }
                String rewardId = args[3];
                double chance;
                try {
                    chance = Double.parseDouble(args[4]);
                } catch (NumberFormatException e) {
                    plugin.send(sender, "invalid-number", "%value%", args[4]);
                    return;
                }
                String commandLine = String.join(" ", Arrays.copyOfRange(args, 5, args.length));

                // Si la recompensa ya existe, se le suma el comando y se actualiza la chance
                Reward old = lucky.rewards.get(rewardId);
                List<String> commands = old != null ? new ArrayList<>(old.commands()) : new ArrayList<>();
                List<ItemStack> items = old != null ? new ArrayList<>(old.items()) : new ArrayList<>();
                commands.add(commandLine);
                String name = old != null ? old.name() : rewardId;
                String message = old != null ? old.message() : "&aGanaste: &f%reward%";

                lucky.rewards.put(rewardId, new Reward(rewardId, chance, name, commands, items, message));
                plugin.getLuckyManager().save(lucky);
                plugin.send(sender, "reward-added", "%reward%", rewardId, "%id%", lucky.id);
            }

            case "additem" -> {
                if (!(sender instanceof Player player)) {
                    plugin.send(sender, "only-player");
                    return;
                }
                if (args.length < 5) {
                    plugin.send(sender, "usage", "%usage%", "/lucky reward additem <id> <rewardId> <chance>");
                    return;
                }
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.send(sender, "hold-item");
                    return;
                }
                String rewardId = args[3];
                double chance;
                try {
                    chance = Double.parseDouble(args[4]);
                } catch (NumberFormatException e) {
                    plugin.send(sender, "invalid-number", "%value%", args[4]);
                    return;
                }

                // Si la recompensa ya existe, se le suma el ítem y se actualiza la chance
                Reward old = lucky.rewards.get(rewardId);
                List<String> commands = old != null ? new ArrayList<>(old.commands()) : new ArrayList<>();
                List<ItemStack> items = old != null ? new ArrayList<>(old.items()) : new ArrayList<>();
                items.add(hand.clone());
                String name = old != null ? old.name() : itemName(hand);
                String message = old != null ? old.message() : "&aGanaste: &f%reward%";

                lucky.rewards.put(rewardId, new Reward(rewardId, chance, name, commands, items, message));
                plugin.getLuckyManager().save(lucky);
                plugin.send(sender, "reward-item-added", "%reward%", rewardId, "%id%", lucky.id);
            }

            case "setname" -> {
                if (args.length < 5) {
                    plugin.send(sender, "usage", "%usage%", "/lucky reward setname <id> <rewardId> <nombre>");
                    return;
                }
                Reward old = lucky.rewards.get(args[3]);
                if (old == null) {
                    plugin.send(sender, "reward-unknown", "%reward%", args[3], "%id%", lucky.id);
                    return;
                }
                String newName = String.join(" ", Arrays.copyOfRange(args, 4, args.length));
                lucky.rewards.put(old.id(), new Reward(old.id(), old.chance(), newName,
                        old.commands(), old.items(), old.message()));
                plugin.getLuckyManager().save(lucky);
                plugin.send(sender, "reward-renamed", "%reward%", old.id(), "%name%", newName);
            }

            default -> plugin.send(sender, "usage", "%usage%", "/lucky reward <add|additem|setname|remove|list> <id> ...");
        }
    }

    public static void sendRewardList(ZSLuckys plugin, CommandSender sender, Lucky lucky) {
        plugin.send(sender, "reward-header", "%id%", lucky.id);
        for (Reward reward : lucky.rewards.values()) {
            plugin.send(sender, "reward-line",
                    "%reward%", reward.id(),
                    "%chance%", String.valueOf(reward.chance()),
                    "%commands%", String.valueOf(reward.commands().size()),
                    "%items%", String.valueOf(reward.items().size()));
        }
    }

    // Nombre que se muestra en el mensaje "Ganaste: ..." (se puede cambiar con setname)
    private String itemName(ItemStack item) {
        String base;
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            base = Text.uncolor(meta.getDisplayName());
        } else {
            StringBuilder sb = new StringBuilder();
            for (String word : item.getType().name().toLowerCase().split("_")) {
                if (word.isEmpty()) continue;
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            base = sb.toString();
        }
        return item.getAmount() > 1 ? "&f" + item.getAmount() + "x &r" + base : base;
    }

    // ------------------------------------------------------------ tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) return List.of();

        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "give" -> {
                if (args.length == 2) {
                    return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), args[1]);
                }
                if (args.length == 3) return filter(luckyIds(), args[2]);
                if (args.length == 4) return filter(List.of("1", "16", "64"), args[3]);
            }
            case "delete", "save", "edit", "test" -> {
                if (args.length == 2) return filter(luckyIds(), args[1]);
            }
            case "reward" -> {
                if (args.length == 2) return filter(REWARD_ACTIONS, args[1]);
                if (args.length == 3) return filter(luckyIds(), args[2]);
                if (args.length == 4 && (args[1].equalsIgnoreCase("remove") || args[1].equalsIgnoreCase("setname"))) {
                    Lucky lucky = plugin.getLuckyManager().get(args[2]);
                    if (lucky != null) return filter(new ArrayList<>(lucky.rewards.keySet()), args[3]);
                }
                if (args.length == 5 && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("additem"))) {
                    return filter(List.of("10", "25", "50"), args[4]);
                }
            }
            default -> {
            }
        }
        return List.of();
    }

    private List<String> luckyIds() {
        return plugin.getLuckyManager().all().stream().map(l -> l.id).collect(Collectors.toList());
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(lower)).collect(Collectors.toList());
    }
    }
