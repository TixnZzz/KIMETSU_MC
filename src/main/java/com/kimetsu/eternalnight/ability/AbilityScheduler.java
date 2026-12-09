package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Minimal server tick scheduler for multi-hit forms.
 *
 * <p>Everything runs on the server thread because it is driven from
 * {@code ServerTickEvents.END_SERVER_TICK}.</p>
 */
public final class AbilityScheduler {

    private record Task(MinecraftServer server, long runAt, Runnable action) {
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private AbilityScheduler() {
    }

    public static void schedule(MinecraftServer server, int delayTicks, Runnable action) {
        if (server == null) {
            return;
        }

        TASKS.add(new Task(server, server.getTickCount() + Math.max(0, delayTicks), action));
    }

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) {
            return;
        }

        long now = server.getTickCount();

        // Collect due tasks first: a task may schedule follow-up steps, and
        // adding to TASKS while iterating it would throw.
        List<Task> due = new ArrayList<>();
        Iterator<Task> iterator = TASKS.iterator();

        while (iterator.hasNext()) {
            Task task = iterator.next();

            if (task.server() == server && task.runAt() <= now) {
                iterator.remove();
                due.add(task);
            }
        }

        for (Task task : due) {
            try {
                task.action().run();
            } catch (RuntimeException exception) {
                KIMETSUETERNALNIGHT.LOGGER.warn("Scheduled ability step failed", exception);
            }
        }
    }

    public static void clear(MinecraftServer server) {
        TASKS.removeIf(task -> task.server() == server);
    }
}
