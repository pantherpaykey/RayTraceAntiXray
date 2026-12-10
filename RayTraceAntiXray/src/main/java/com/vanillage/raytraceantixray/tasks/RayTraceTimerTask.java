package com.vanillage.raytraceantixray.tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import com.vanillage.raytraceantixray.data.PlayerData;
import java.util.function.Consumer;
import java.util.logging.Level;

import com.vanillage.raytraceantixray.RayTraceAntiXray;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;


public final class RayTraceTimerTask implements Consumer<ScheduledTask> {
    private final RayTraceAntiXray plugin;

    public RayTraceTimerTask(RayTraceAntiXray plugin) {
        this.plugin = plugin;
    }

    @Override
    public void accept(ScheduledTask scheduledTask) {
        boolean timingsEnabled = plugin.isTimingsEnabled();
        long start = timingsEnabled ? System.currentTimeMillis() : 0L;

        try {
            List<PlayerData> pending = null;
            for (PlayerData data : plugin.getPlayerData().values()) {
                if (data.getCallable() instanceof RayTraceCallable trace && !trace.needsTrace()) {
                    continue;
                }
                if (pending == null) {
                    pending = new ArrayList<>();
                }
                pending.add(data);
            }
            if (pending != null) {
                plugin.getExecutorService().invokeAll(pending);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RejectedExecutionException e) {
            if (plugin.isRunning()) {
                plugin.getLogger().log(Level.WARNING, "Ray trace pool rejected a tick (shutdown or saturated)", e);
            }
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "Error while scheduling ray trace tasks", t);
        }

        if (timingsEnabled) {
            long stop = System.currentTimeMillis();
            plugin.getLogger().info((stop - start) + "ms per ray trace tick.");
        }
    }
}
