package it.oharkon.listeners;

import it.oharkon.ohFirstSpawn;
import it.oharkon.schedulers.PlayerTaskScheduler;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;
import java.util.logging.Level;

public class PlayerListener implements Listener {

    private final ohFirstSpawn plugin;
    private final PlayerTaskScheduler playerTaskScheduler;

    public PlayerListener(ohFirstSpawn plugin) {
        this.plugin = plugin;
        this.playerTaskScheduler = new PlayerTaskScheduler(plugin);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();

        boolean isFirstTime = plugin.getDataManager().isFirstTime(playerUUID);
        boolean teleportAllPlayers = plugin.getConfigManager().shouldTeleportAllPlayers();

        if (isFirstTime || teleportAllPlayers) {

            if (isFirstTime) {
                plugin.getDataManager().markAsProcessed(playerUUID);
            }

            int delay = plugin.getConfigManager().getTeleportDelay();
            playerTaskScheduler.runDelayed(player, delay, () -> teleportToSpawn(player));
        }
    }

    private void teleportToSpawn(Player player) {
        if (!player.isOnline()) {
            return;
        }

        if (!plugin.getConfigManager().hasSpawnConfigured()) {
            return;
        }

        Location spawnLocation = plugin.getConfigManager().getSpawnLocation();

        if (spawnLocation == null) {
            return;
        }

        try {
            if (player.teleport(spawnLocation)) {
                plugin.getConfigManager().playTeleportSound(player);
            }
        } catch (RuntimeException exception) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().log(Level.WARNING, "Unable to teleport " + player.getName() + " to first spawn.", exception);
            }
        }
    }
}
