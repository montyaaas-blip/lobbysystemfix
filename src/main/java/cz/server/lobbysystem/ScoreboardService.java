package cz.server.lobbysystem;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Postranní scoreboard poskládaný čistě z config.yml (title + lines, s placeholdery).
 * Každý sledovaný hráč má svůj vlastní Scoreboard objekt, pravidelně se překresluje
 * podle scoreboard.refresh-ticks.
 */
public final class ScoreboardService {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final String OBJECTIVE_NAME = "lobbysystem";
    private static final String[] SPACER_CODES =
            {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "a", "b", "c", "d", "e", "f"};

    private final LobbySystemPlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private BukkitTask task;

    public ScoreboardService(LobbySystemPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        long interval = Math.max(1L, plugin.getConfig().getLong("scoreboard.refresh-ticks", 20L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, interval, interval);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** Zapne (a hned vykreslí), nebo vypne scoreboard pro daného hráče. */
    public void apply(Player player, boolean active) {
        if (!active || !plugin.getConfig().getBoolean("scoreboard.enabled", true)) {
            remove(player);
            return;
        }
        Scoreboard board = boards.computeIfAbsent(player.getUniqueId(), id -> {
            Scoreboard fresh = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective objective = fresh.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY,
                    plugin.text(plugin.getConfig().getString("scoreboard.title", "<white>Server")));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            return fresh;
        });
        player.setScoreboard(board);
        render(player, board);
    }

    public void remove(Player player) {
        Scoreboard removed = boards.remove(player.getUniqueId());
        if (removed == null) {
            return;
        }
        if (player.getScoreboard() == removed) {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            if (manager != null) {
                player.setScoreboard(manager.getMainScoreboard());
            }
        }
    }

    private void refreshAll() {
        for (Map.Entry<UUID, Scoreboard> entry : new HashMap<>(boards).entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null && player.isOnline()) {
                render(player, entry.getValue());
            }
        }
    }

    private void render(Player player, Scoreboard board) {
        Objective objective = board.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            return;
        }
        objective.displayName(plugin.text(plugin.getConfig().getString("scoreboard.title", "<white>Server")));

        for (String entry : new ArrayList<>(board.getEntries())) {
            board.resetScores(entry);
        }

        // Vanilla sidebar zobrazí max. 15 řádků - víc config klidně mít může, ale
        // zobrazí se jen prvních 15.
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        int score = Math.min(lines.size(), 15);
        for (int index = 0; index < lines.size() && index < 15; index++) {
            String rendered = applyPlaceholders(lines.get(index), player);
            String legacy = LEGACY.serialize(plugin.text(rendered));
            objective.getScore(uniqueEntry(legacy, index)).setScore(score);
            score--;
        }
    }

    /**
     * Scoreboard "entry" musí být napříč celou tabulkou jedinečný - i když dva řádky
     * vypadají stejně (nebo jsou oba prázdné), přidáme na konec neviditelnou
     * barevnou příponu podle pořadí řádku, aby se nikdy nepřepsaly.
     */
    private String uniqueEntry(String legacyText, int index) {
        String suffix = "§" + SPACER_CODES[index % SPACER_CODES.length] + "§r";
        String text = legacyText == null ? "" : legacyText;
        int limit = 40 - suffix.length();
        if (text.length() > limit) {
            text = text.substring(0, Math.max(0, limit));
        }
        return text + suffix;
    }

    private String applyPlaceholders(String line, Player player) {
        String date = new SimpleDateFormat("d.M.yyyy").format(new Date());
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        return line
                .replace("{player}", player.getName())
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{world}", player.getWorld().getName())
                .replace("{date}", date)
                .replace("{time}", time);
    }
}
