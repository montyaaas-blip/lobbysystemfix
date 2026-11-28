package cz.server.lobbysystem;

import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

/** Uvítání - titulek a pár řádků v chatu při vstupu do nastaveného světa. */
public final class WelcomeListener {

    private final LobbySystemPlugin plugin;

    public WelcomeListener(LobbySystemPlugin plugin) {
        this.plugin = plugin;
    }

    public void welcome(Player player) {
        if (!plugin.getConfig().getBoolean("welcome.enabled", true)) {
            return;
        }
        var ph = LobbySystemPlugin.ph("player", player.getName());

        String titleText = plugin.getConfig().getString("welcome.title", "");
        String subtitleText = plugin.getConfig().getString("welcome.subtitle", "");
        if (!titleText.isEmpty() || !subtitleText.isEmpty()) {
            Title.Times times = Title.Times.times(
                    Duration.ofMillis(plugin.getConfig().getLong("welcome.title-fade-in-ticks", 10) * 50L),
                    Duration.ofMillis(plugin.getConfig().getLong("welcome.title-stay-ticks", 40) * 50L),
                    Duration.ofMillis(plugin.getConfig().getLong("welcome.title-fade-out-ticks", 10) * 50L));
            player.showTitle(Title.title(
                    plugin.text(titleText.isEmpty() ? " " : titleText, ph),
                    plugin.text(subtitleText.isEmpty() ? " " : subtitleText, ph),
                    times));
        }

        for (String line : plugin.getConfig().getStringList("welcome.messages")) {
            player.sendMessage(plugin.text(line, ph));
        }
    }
}
