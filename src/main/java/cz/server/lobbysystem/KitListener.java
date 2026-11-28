package cz.server.lobbysystem;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Sada neztratitelných itemů v inventáři, celá postavená z config.yml (sekce "items").
 * Každý kus poznáme podle skrytého tagu (PersistentDataContainer), takže ho jde
 * bezpečně chránit proti zahození/přesunutí a rozpoznat kliknutí na něj.
 */
public final class KitListener implements Listener {

    private final LobbySystemPlugin plugin;
    private final NamespacedKey indexKey;

    public KitListener(LobbySystemPlugin plugin) {
        this.plugin = plugin;
        this.indexKey = new NamespacedKey(plugin, "kit-index");
    }

    /** Dá hráči kit (a smaže starý, kdyby byl), nebo mu ho naopak sebere. */
    public void apply(Player player, boolean active) {
        clearKit(player);
        if (!active) {
            return;
        }
        List<?> definitions = plugin.getConfig().getList("items", List.of());
        int index = 0;
        for (Object raw : definitions) {
            if (raw instanceof ConfigurationSection section) {
                giveItem(player, section, index);
            } else if (raw instanceof java.util.Map<?, ?> map) {
                giveItem(player, toSection(map), index);
            }
            index++;
        }
    }

    public void remove(Player player) {
        clearKit(player);
    }

    private ConfigurationSection toSection(java.util.Map<?, ?> map) {
        org.bukkit.configuration.MemoryConfiguration memory = new org.bukkit.configuration.MemoryConfiguration();
        for (var entry : map.entrySet()) {
            memory.set(String.valueOf(entry.getKey()), entry.getValue());
        }
        return memory;
    }

    private void giveItem(Player player, ConfigurationSection def, int index) {
        Material material = Material.matchMaterial(def.getString("material", "STONE"));
        if (material == null) {
            material = Material.STONE;
        }
        int slot = Math.max(0, Math.min(35, def.getInt("slot", 0)));

        ItemStack stack = new ItemStack(material);
        List<String> loreLines = def.getStringList("lore");
        String name = def.getString("name", "");
        ItemMeta meta = stack.getItemMeta();
        if (!name.isEmpty()) {
            meta.displayName(plugin.text(name).decoration(TextDecoration.ITALIC, false));
        }
        if (!loreLines.isEmpty()) {
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(plugin.text(line).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
        }
        meta.getPersistentDataContainer().set(indexKey, PersistentDataType.INTEGER, index);
        stack.setItemMeta(meta);

        PlayerInventory inventory = player.getInventory();
        ItemStack current = inventory.getItem(slot);
        if (current != null && !current.getType().isAir() && !isKitItem(current)) {
            inventory.setItem(slot, null);
            for (ItemStack leftover : inventory.addItem(current).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }
        inventory.setItem(slot, stack);
    }

    private void clearKit(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (isKitItem(inventory.getItem(i))) {
                inventory.setItem(i, null);
            }
        }
    }

    private boolean isKitItem(ItemStack stack) {
        return kitIndex(stack) != null;
    }

    private Integer kitIndex(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        return meta.getPersistentDataContainer().get(indexKey, PersistentDataType.INTEGER);
    }

    // ------------------------------------------------------------------
    // Akce po kliknutí pravým tlačítkem
    // ------------------------------------------------------------------

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        Integer index = kitIndex(item);
        if (index == null) {
            return;
        }
        event.setCancelled(true);

        List<?> definitions = plugin.getConfig().getList("items", List.of());
        if (index < 0 || index >= definitions.size()) {
            return;
        }
        Object raw = definitions.get(index);
        ConfigurationSection def = raw instanceof ConfigurationSection section ? section
                : raw instanceof java.util.Map<?, ?> map ? toSection(map) : null;
        if (def == null) {
            return;
        }

        Player player = event.getPlayer();
        String action = def.getString("action", "message");
        switch (action.toLowerCase(java.util.Locale.ROOT)) {
            case "command" -> {
                String command = def.getString("command", "");
                if (!command.isEmpty()) {
                    Bukkit.dispatchCommand(player, command);
                }
            }
            case "console" -> {
                String command = def.getString("command", "");
                if (!command.isEmpty()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
                }
            }
            default -> {
                String message = def.getString("message", "");
                if (!message.isEmpty()) {
                    player.sendMessage(plugin.text(message));
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Ochrana - nejde zahodit, přesunout ani přehodit do druhé ruky
    // ------------------------------------------------------------------

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        boolean touchesKit = isKitItem(event.getCurrentItem()) || isKitItem(event.getCursor());
        if (!touchesKit && event.getClick() == org.bukkit.event.inventory.ClickType.NUMBER_KEY) {
            touchesKit = isKitItem(player.getInventory().getItem(event.getHotbarButton()));
        }
        if (touchesKit) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isKitItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (isKitItem(event.getMainHandItem()) || isKitItem(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }
}
