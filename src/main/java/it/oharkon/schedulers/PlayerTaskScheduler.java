package it.oharkon.schedulers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Schedules player-bound work on the correct thread model without requiring
 * Paper/Folia classes to be present on Spigot servers.
 */
public final class PlayerTaskScheduler {

    private static final String FOLIA_SERVER_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";
    private static final String ENTITY_SCHEDULER_CLASS = "io.papermc.paper.threadedregions.scheduler.EntityScheduler";

    private final Plugin plugin;
    private final boolean folia;
    private final FoliaScheduler foliaScheduler;

    public PlayerTaskScheduler(Plugin plugin) {
        this.plugin = plugin;
        this.folia = isFolia();
        this.foliaScheduler = folia ? FoliaScheduler.create() : null;

        if (folia && foliaScheduler == null) {
            plugin.getLogger().severe("Folia was detected, but its entity scheduler API is unavailable.");
        }
    }

    public void runDelayed(Player player, long delayTicks, Runnable task) {
        long safeDelay = Math.max(0L, delayTicks);

        if (!folia) {
            Bukkit.getScheduler().runTaskLater(plugin, task, safeDelay);
            return;
        }

        if (foliaScheduler == null) {
            return;
        }

        try {
            foliaScheduler.runDelayed(player, plugin, task, safeDelay);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().log(Level.SEVERE, "Unable to schedule a player task on Folia; task was not run.", exception);
        }
    }

    private static boolean isFolia() {
        try {
            Class.forName(FOLIA_SERVER_CLASS);
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    private static final class FoliaScheduler {

        private final Method getEntityScheduler;
        private final Method runDelayed;

        private FoliaScheduler(Method getEntityScheduler, Method runDelayed) {
            this.getEntityScheduler = getEntityScheduler;
            this.runDelayed = runDelayed;
        }

        private static FoliaScheduler create() {
            try {
                Class<?> entitySchedulerClass = Class.forName(ENTITY_SCHEDULER_CLASS);
                Method getEntityScheduler = Class.forName("org.bukkit.entity.Entity").getMethod("getScheduler");
                Method runDelayed = entitySchedulerClass.getMethod(
                        "runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class
                );
                return new FoliaScheduler(getEntityScheduler, runDelayed);
            } catch (ClassNotFoundException | NoSuchMethodException exception) {
                return null;
            }
        }

        private void runDelayed(Player player, Plugin plugin, Runnable task, long delayTicks)
                throws InvocationTargetException, IllegalAccessException {
            Object scheduler = getEntityScheduler.invoke(player);
            Consumer<Object> scheduledTask = ignored -> task.run();
            runDelayed.invoke(scheduler, plugin, scheduledTask, null, delayTicks);
        }
    }
}
