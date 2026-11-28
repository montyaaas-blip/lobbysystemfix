package cz.server.lobbysystem;

import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Double jump: hráč ve SURVIVAL/ADVENTURE má dočasně povolený let (setAllowFlight),
 * ale neumí reálně vzlétnout. Když klient pošle dvojím zmáčknutím mezerníku
 * "chci létat" (PlayerToggleFlightEvent), tenhle let zrušíme a místo něj hráče
 * jen odrazíme nahoru/dopředu.
 */
public final class DoubleJumpListener implements Listener {

    private final LobbySystemPlugin plugin;
    private final Set<UUID> enabledFor = new HashSet<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public DoubleJumpListener(LobbySystemPlugin plugin) {
        this.plugin = plugin;
    }

    /** Zapne, nebo vypne double jump pro daného hráče. */
    public void apply(Player player, boolean active) {
        FileConfiguration config = plugin.getConfig();
        boolean canFly = active && config.getBoolean("doublejump.enabled", true) && isGroundedMode(player);

        if (canFly) {
            player.setAllowFlight(true);
            enabledFor.add(player.getUniqueId());
        } else {
            disable(player);
        }
    }

    public void remove(Player player) {
        disable(player);
        cooldowns.remove(player.getUniqueId());
    }

    private void disable(Player player) {
        if (enabledFor.remove(player.getUniqueId()) && isGroundedMode(player)) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
    }

    private boolean isGroundedMode(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }

    @EventHandler
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!event.isFlying() || !enabledFor.contains(player.getUniqueId()) || !isGroundedMode(player)) {
            return;
        }

        // Hráč nemá reálně létat, jen se jednou odrazit.
        event.setCancelled(true);
        player.setFlying(false);

        FileConfiguration config = plugin.getConfig();
        long now = System.currentTimeMillis();
        long readyAt = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now < readyAt) {
            return;
        }
        cooldowns.put(player.getUniqueId(), now + Math.max(0, config.getLong("doublejump.cooldown-ms", 1000L)));

        Vector direction = player.getLocation().getDirection().setY(0);
        if (direction.lengthSquared() > 1.0E-6) {
            direction.normalize().multiply(config.getDouble("doublejump.forward-velocity", 1.0));
        } else {
            direction = new Vector(0, 0, 0);
        }
        direction.setY(config.getDouble("doublejump.up-velocity", 0.9));
        player.setVelocity(direction);

        if (config.getBoolean("doublejump.sound", true)) {
            player.playSound(player.getLocation(), Sound.ENTITY_BAT_TAKEOFF, 0.7f, 1.4f);
        }
        if (config.getBoolean("doublejump.particles", true)) {
            player.spawnParticle(Particle.CLOUD, player.getLocation(), 12, 0.3, 0.05, 0.3, 0.02);
        }
        String message = config.getString("doublejump.message", "");
        if (message != null && !message.isEmpty()) {
            player.sendMessage(plugin.text(message));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL
                || !(event.getEntity() instanceof Player player)) {
            return;
        }
        if (enabledFor.contains(player.getUniqueId()) && plugin.getConfig().getBoolean("doublejump.no-fall-damage", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                apply(player, plugin.inConfiguredWorld(player));
            }
        }, 1L);
    }
}
