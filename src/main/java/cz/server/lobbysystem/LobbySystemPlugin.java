package cz.server.lobbysystem;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * LobbySystem - jeden samostatný plugin, který se stará o všechno, co má v lobby
 * (nebo jiných nastavených světech) fungovat: postranní scoreboard, double jump,
 * sadu neztratitelných itemů v inventáři a uvítání. Všechno se nastavuje v
 * config.yml, včetně toho, ve kterých světech to má platit.
 */
public final class LobbySystemPlugin extends JavaPlugin {

    public static final MiniMessage MM = MiniMessage.miniMessage();

    private ScoreboardService scoreboardService;
    private DoubleJumpListener doubleJumpListener;
    private KitListener kitListener;
    private WelcomeListener welcomeListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        scoreboardService = new ScoreboardService(this);
        doubleJumpListener = new DoubleJumpListener(this);
        kitListener = new KitListener(this);
        welcomeListener = new WelcomeListener(this);

        getServer().getPluginManager().registerEvents(new WorldGateListener(this,
                scoreboardService, doubleJumpListener, kitListener, welcomeListener), this);
        getServer().getPluginManager().registerEvents(doubleJumpListener, this);
        getServer().getPluginManager().registerEvents(kitListener, this);

        scoreboardService.start();

        PluginCommand command = getCommand("lobbysystem");
        if (command != null) {
            LobbyCommand handler = new LobbyCommand(this, scoreboardService, doubleJumpListener,
                    kitListener, welcomeListener);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        // Pro hráče, co už byli online při startu/reloadu pluginu (např. /reload)
        for (Player player : getServer().getOnlinePlayers()) {
            applyAll(player);
        }
    }

    @Override
    public void onDisable() {
        if (scoreboardService != null) {
            scoreboardService.stop();
            for (Player player : getServer().getOnlinePlayers()) {
                scoreboardService.remove(player);
            }
        }
        if (doubleJumpListener != null) {
            for (Player player : getServer().getOnlinePlayers()) {
                doubleJumpListener.remove(player);
            }
        }
        if (kitListener != null) {
            for (Player player : getServer().getOnlinePlayers()) {
                kitListener.remove(player);
            }
        }
    }

    /** Zapne/vypne všechny moduly pro hráče podle toho, jestli stojí v nastaveném světě. */
    public void applyAll(Player player) {
        boolean active = inConfiguredWorld(player);
        scoreboardService.apply(player, active);
        doubleJumpListener.apply(player, active);
        kitListener.apply(player, active);
        if (active) {
            welcomeListener.welcome(player);
        }
    }

    /** Je hráč ve světě, kde má podle config.yml tenhle systém fungovat? */
    public boolean inConfiguredWorld(Player player) {
        List<String> worlds = getConfig().getStringList("worlds");
        return worlds.isEmpty() || worlds.contains(player.getWorld().getName());
    }

    // ---- Pomocné metody pro text ----

    public Component text(String miniMessage, TagResolver... resolvers) {
        return MM.deserialize(miniMessage, resolvers);
    }

    public static TagResolver ph(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }
}
