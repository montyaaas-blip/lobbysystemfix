package cz.server.lobbysystem;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class LobbyCommand implements CommandExecutor, TabCompleter {

    private final LobbySystemPlugin plugin;
    private final ScoreboardService scoreboard;
    private final DoubleJumpListener doubleJump;
    private final KitListener kit;
    private final WelcomeListener welcome;

    public LobbyCommand(LobbySystemPlugin plugin, ScoreboardService scoreboard, DoubleJumpListener doubleJump,
                         KitListener kit, WelcomeListener welcome) {
        this.plugin = plugin;
        this.scoreboard = scoreboard;
        this.doubleJump = doubleJump;
        this.kit = kit;
        this.welcome = welcome;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("/lobbysystem reload - znovu načte config.yml");
            sender.sendMessage("/lobbysystem apply - znovu na tebe použije scoreboard/double jump/kit podle configu");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                if (!sender.hasPermission("lobbysystem.admin")) {
                    sender.sendMessage("Na to nemáš oprávnění.");
                    return true;
                }
                plugin.reloadConfig();
                scoreboard.start();
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    plugin.applyAll(player);
                }
                sender.sendMessage("LobbySystem: config.yml znovu načten.");
            }
            case "apply" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Tento příkaz může použít jen hráč.");
                    return true;
                }
                plugin.applyAll(player);
                player.sendMessage(plugin.text("<green>Hotovo."));
            }
            default -> sender.sendMessage("Použití: /lobbysystem <reload|apply>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("reload", "apply").stream().filter(o -> o.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
