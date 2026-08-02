package it.oharkon.schedulers;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.CompletionStage;
import java.util.logging.Level;

/**
 * Uses asynchronous teleportation on Folia while retaining the Bukkit
 * teleport behavior on traditional server implementations.
 */
public final class PlayerTeleporter {

    private final Plugin plugin;
    private final PlayerTaskScheduler playerTaskScheduler;
    private final Method teleportAsync;

    public PlayerTeleporter(Plugin plugin, PlayerTaskScheduler playerTaskScheduler) {
        this.plugin = plugin;
        this.playerTaskScheduler = playerTaskScheduler;
        this.teleportAsync = playerTaskScheduler.isFolia() ? findTeleportAsync() : null;

        if (playerTaskScheduler.isFolia() && teleportAsync == null) {
            plugin.getLogger().severe("Folia was detected, but teleportAsync is unavailable.");
        }
    }

    public void teleport(Player player, Location destination, Runnable onSuccess) {
        String playerName = player.getName();

        if (!playerTaskScheduler.isFolia()) {
            teleportSynchronously(player, playerName, destination, onSuccess);
            return;
        }

        if (teleportAsync == null) {
            return;
        }

        try {
            Object result = teleportAsync.invoke(player, destination);
            if (!(result instanceof CompletionStage<?> teleportResult)) {
                plugin.getLogger().severe("Folia teleportAsync returned an unsupported result.");
                return;
            }

            teleportResult.whenComplete((success, throwable) -> {
                if (throwable != null) {
                    logFailure(playerName, throwable);
                } else if (Boolean.TRUE.equals(success)) {
                    playerTaskScheduler.run(player, onSuccess);
                }
            });
        } catch (IllegalAccessException exception) {
            logFailure(playerName, exception);
        } catch (InvocationTargetException exception) {
            logFailure(playerName, exception.getCause() == null ? exception : exception.getCause());
        }
    }

    private void teleportSynchronously(Player player, String playerName, Location destination, Runnable onSuccess) {
        try {
            if (player.teleport(destination)) {
                onSuccess.run();
            }
        } catch (RuntimeException exception) {
            logFailure(playerName, exception);
        }
    }

    private Method findTeleportAsync() {
        try {
            return Player.class.getMethod("teleportAsync", Location.class);
        } catch (NoSuchMethodException exception) {
            return null;
        }
    }

    private void logFailure(String playerName, Throwable throwable) {
        plugin.getLogger().log(Level.WARNING, "Unable to teleport " + playerName + " to first spawn.", throwable);
    }
}
