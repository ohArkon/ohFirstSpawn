package it.oharkon.listeners;

import it.oharkon.ohFirstSpawn;
import it.oharkon.schedulers.PlayerTaskScheduler;
import it.oharkon.schedulers.PlayerTeleporter;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public class PlayerListener implements Listener {

    private final ohFirstSpawn plugin;
    private final PlayerTaskScheduler playerTaskScheduler;
    private final PlayerTeleporter playerTeleporter;

    public PlayerListener(ohFirstSpawn plugin) {
        this.plugin = plugin;
        this.playerTaskScheduler = new PlayerTaskScheduler(plugin);
        this.playerTeleporter = new PlayerTeleporter(plugin, playerTaskScheduler);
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

        playerTeleporter.teleport(player, spawnLocation, () -> {
            if (player.isOnline()) {
                plugin.getConfigManager().playTeleportSound(player);
            }
        });
    }
}
