package com.kimetsu.eternalnight.client.glow;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;

import net.minecraft.resources.ResourceLocation;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

/**
 * Dev-only GPU timer (-Dkimetsu.gputime=true): GL_TIME_ELAPSED around all in-mod END_MAIN
 * passes (skill light, glow, screen fx), logged as the average over 120 frames.
 * shortcut: assumes the OpenGL backend runs passes immediately (true in 1.21.10), remove when the backend changes.
 */
public final class GpuTimer {

    private static final String NS = "kimetsu-eternal-night";
    private static final int FRAMES = 120;
    private static final int[] QUERIES = new int[3];
    private static int frame;
    private static long sumNs;
    private static int samples;
    private static boolean open;

    private GpuTimer() {}

    /** Phases: timer start → colored_light → glow_composite → {@code lastPhase} → timer end. */
    public static void register(String lastPhase) {
        if (!Boolean.getBoolean("kimetsu.gputime")) return;
        ResourceLocation start = ResourceLocation.fromNamespaceAndPath(NS, "gpu_timer_start");
        ResourceLocation end = ResourceLocation.fromNamespaceAndPath(NS, "gpu_timer_end");
        WorldRenderEvents.END_MAIN.addPhaseOrdering(Event.DEFAULT_PHASE, start);
        WorldRenderEvents.END_MAIN.addPhaseOrdering(start, ResourceLocation.fromNamespaceAndPath(NS, "colored_light"));
        WorldRenderEvents.END_MAIN.addPhaseOrdering(ResourceLocation.fromNamespaceAndPath(NS, lastPhase), end);
        WorldRenderEvents.END_MAIN.register(start, ctx -> begin());
        WorldRenderEvents.END_MAIN.register(end, ctx -> end());
    }

    private static void begin() {
        if (QUERIES[0] == 0) GL15.glGenQueries(QUERIES);
        int q = QUERIES[frame % QUERIES.length];
        // Read the query issued 3 frames ago (done by now, no stall).
        if (frame >= QUERIES.length && GL15.glGetQueryObjecti(q, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            sumNs += GL33.glGetQueryObjecti64(q, GL15.GL_QUERY_RESULT);
            samples++;
        }
        GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, q);
        open = true;
    }

    private static void end() {
        if (!open) return;
        GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
        open = false;
        if (++frame % FRAMES == 0 && samples > 0) {
            org.slf4j.LoggerFactory.getLogger("kimetsu-gpu").info("[kimetsu gpu] in-mod passes avg {} ms over {} frames (quality {})",
                    String.format(java.util.Locale.ROOT, "%.3f", sumNs / 1e6 / samples), samples, GfxConfig.quality());
            sumNs = 0;
            samples = 0;
        }
    }
}
