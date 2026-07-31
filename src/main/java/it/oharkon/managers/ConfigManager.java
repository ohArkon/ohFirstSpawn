package it.oharkon.managers;

import it.oharkon.ohFirstSpawn;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ConfigManager {

    private final ohFirstSpawn plugin;
    private FileConfiguration config;
    private volatile Settings settings;

    public ConfigManager(ohFirstSpawn plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        this.config = plugin.getConfig();
        refreshSettings();
    }

    public void reloadConfig() {
        synchronized (plugin.getConfigurationLock()) {
            plugin.reloadConfig();
            this.config = plugin.getConfig();
            refreshSettings();
        }
    }

    public void setSpawnLocation(Location location) {
        synchronized (plugin.getConfigurationLock()) {
            config.set("spawn.world", Objects.requireNonNull(location.getWorld()).getName());
            config.set("spawn.x", location.getX());
            config.set("spawn.y", location.getY());
            config.set("spawn.z", location.getZ());
            config.set("spawn.yaw", location.getYaw());
            config.set("spawn.pitch", location.getPitch());
            plugin.saveConfig();
            refreshSettings();
        }

        if (isDebugEnabled()) {
            plugin.getLogger().info("Spawn salvato: " + formatLocation(location));
        }
    }

    public Location getSpawnLocation() {
        Settings currentSettings = settings;
        if (!currentSettings.hasSpawnConfigured()) {
            return null;
        }

        try {
            World world = Bukkit.getWorld(currentSettings.worldName());

            if (world == null) {
                if (isDebugEnabled()) {
                    plugin.getLogger().warning("Mondo spawn non trovato: " + currentSettings.worldName());
                }
                return null;
            }

            return new Location(
                    world,
                    currentSettings.x(),
                    currentSettings.y(),
                    currentSettings.z(),
                    currentSettings.yaw(),
                    currentSettings.pitch()
            );
        } catch (Exception e) {
            plugin.getLogger().warning("Errore nel caricamento spawn: " + e.getMessage());
            return null;
        }
    }

    public boolean hasSpawnConfigured() {
        return settings.hasSpawnConfigured();
    }

    public String getMessage(String key) {
        String message = settings.messages().getOrDefault(key, "&cMessaggio non trovato: " + key);
        return message.replace('&', '§');
    }

    public String getMessage(String key, String... placeholders) {
        String message = getMessage(key);

        for (int i = 0; i < placeholders.length; i += 2) {
            if (i + 1 < placeholders.length) {
                message = message.replace("{" + placeholders[i] + "}", placeholders[i + 1]);
            }
        }

        return message;
    }

    public void sendMessage(Player player, String key, String... placeholders) {
        player.sendMessage(getMessage(key, placeholders));
    }

    public int getTeleportDelay() {
        return settings.teleportDelay();
    }

    public boolean isDebugEnabled() {
        return settings.debugEnabled();
    }

    public boolean isPlaySoundsEnabled() {
        return settings.playSounds();
    }

    public Sound getTeleportSound() {
        return settings.teleportSound();
    }

    public void playTeleportSound(Player player) {
        if (isPlaySoundsEnabled()) {
            try {
                player.playSound(player.getLocation(), getTeleportSound(), 1.0f, 1.0f);
            } catch (Exception e) {
                if (isDebugEnabled()) {
                    plugin.getLogger().warning("Error playing sound for " + player.getName() + ": " + e.getMessage());
                }
            }
        }
    }

    public boolean shouldTeleportAllPlayers() {
        return settings.teleportAllPlayers();
    }

    private void refreshSettings() {
        String worldName = config.getString("spawn.world", "");
        Sound teleportSound = parseSound(config.getString("settings.teleport-sound", "ENTITY_ENDERMAN_TELEPORT"));
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messagesSection = config.getConfigurationSection("messages");

        if (messagesSection != null) {
            for (String key : messagesSection.getKeys(false)) {
                String value = messagesSection.getString(key);
                if (value != null) {
                    messages.put(key, value);
                }
            }
        }

        settings = new Settings(
                worldName,
                config.getDouble("spawn.x"),
                config.getDouble("spawn.y"),
                config.getDouble("spawn.z"),
                (float) config.getDouble("spawn.yaw"),
                (float) config.getDouble("spawn.pitch"),
                Math.max(0, config.getInt("settings.teleport-delay", 20)),
                config.getBoolean("settings.play-sounds", true),
                teleportSound,
                config.getBoolean("settings.teleport-join-players", false),
                config.getBoolean("settings.debug", false),
                Map.copyOf(messages)
        );
    }

    private Sound parseSound(String soundName) {
        try {
            return Sound.valueOf(soundName);
        } catch (IllegalArgumentException | NullPointerException exception) {
            plugin.getLogger().warning("Suono non valido nel config: " + soundName);
            return Sound.ENTITY_ENDERMAN_TELEPORT;
        }
    }

    private String formatLocation(Location loc) {
        return String.format("%.1f, %.1f, %.1f in %s (yaw: %.1f, pitch: %.1f)",
                loc.getX(), loc.getY(), loc.getZ(), Objects.requireNonNull(loc.getWorld()).getName(), loc.getYaw(), loc.getPitch());
    }

    private record Settings(
            String worldName,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            int teleportDelay,
            boolean playSounds,
            Sound teleportSound,
            boolean teleportAllPlayers,
            boolean debugEnabled,
            Map<String, String> messages
    ) {
        private boolean hasSpawnConfigured() {
            return !worldName.isEmpty();
        }
    }
}
