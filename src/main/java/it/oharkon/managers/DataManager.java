package it.oharkon.managers;

import it.oharkon.ohFirstSpawn;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DataManager {

    private final ohFirstSpawn plugin;
    private final Set<UUID> processedPlayers;
    private final Object persistenceLock = new Object();

    public DataManager(ohFirstSpawn plugin) {
        this.plugin = plugin;
        this.processedPlayers = ConcurrentHashMap.newKeySet();
        loadData();
    }

    private void loadData() {
        List<String> playersList;
        synchronized (plugin.getConfigurationLock()) {
            FileConfiguration config = plugin.getConfig();
            playersList = config.contains("players") ? new ArrayList<>(config.getStringList("players")) : List.of();
        }

        for (String uuidString : playersList) {
            try {
                processedPlayers.add(UUID.fromString(uuidString));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void saveData() {
        synchronized (persistenceLock) {
            List<String> players = processedPlayers.stream()
                    .map(UUID::toString)
                    .sorted(Comparator.naturalOrder())
                    .toList();

            synchronized (plugin.getConfigurationLock()) {
                plugin.getConfig().set("players", players);
                plugin.saveConfig();
            }
        }
    }

    public boolean isFirstTime(UUID playerUUID) {
        return !processedPlayers.contains(playerUUID);
    }

    public void markAsProcessed(UUID playerUUID) {
        if (processedPlayers.add(playerUUID)) {
            saveData();
        }
    }

    public int getTotalProcessedPlayers() {
        return processedPlayers.size();
    }
}
