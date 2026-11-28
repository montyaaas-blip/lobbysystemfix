package cz.server.lobbysystem;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Hlídá, jestli je hráč v některém z nastavených světů, a podle toho zapíná nebo
 * vypíná jednotlivé moduly (scoreboard, double jump, kit). Jediné místo, které
 * rozhoduje o přechodu mezi "v lobby" / "mimo lobby".
 */
public final class WorldGateListener implements Listener {

    private final LobbySystemPlugin plugin;
    private final ScoreboardService scoreboard;
    private final DoubleJumpListener doubleJump;
    private final KitListener kit;
    private final WelcomeListener welcome;

    public WorldGateListener(LobbySystemPlugin plugin, ScoreboardService scoreboard,
                              DoubleJumpListener doubleJump, KitListener kit, WelcomeListener welcome) {
        this.plugin = plugin;
        this.scoreboard = scoreboard;
        this.doubleJump = doubleJump;
        this.kit = kit;
        this.welcome = welcome;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // o tik později - ať má hráč dotaženou inventuru a svět stabilní
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                plugin.applyAll(player);
            }
        }, 1L);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.applyAll(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                boolean active = plugin.inConfiguredWorld(player);
                scoreboard.apply(player, active);
                doubleJump.apply(player, active);
                kit.apply(player, active);
            }
        }, 2L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        scoreboard.remove(player);
        doubleJump.remove(player);
        kit.remove(player);
    }
}
