package com.kimetsu.eternalnight.client.vfx.proto;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * PROTOTYPE visual approval pack (docs/FRAMEWORK_PLAN.md VP-1, VP-3).
 *
 * <p>Client-only preview. No packets, no damage, no item, no gameplay: dev runs
 * get {@code /kvfx katana [0-2]}, {@code /kvfx blood} and {@code /kvfx clear}.
 * Shapes are sized by the D-010 rule (3 to 8 blocks).</p>
 */
public final class PrototypeVfx {

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final List<Pending> QUEUE = new ArrayList<>();
    private static long clock;

    private PrototypeVfx() {
    }

    public static void register() {
        ProtoStrokeRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ProtoStrokeRenderer.tick();

            if (!client.isPaused()) {
                clock++;
                runDue();
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());

        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                    ClientCommandManager.literal("kvfx")
                            .then(ClientCommandManager.literal("katana")
                                    .executes(ctx -> {
                                        katana(ctx.getSource().getPlayer(), 0);
                                        return 1;
                                    })
                                    .then(ClientCommandManager.argument("variant", IntegerArgumentType.integer(0, 2))
                                            .executes(ctx -> {
                                                katana(ctx.getSource().getPlayer(), IntegerArgumentType.getInteger(ctx, "variant"));
                                                return 1;
                                            })))
                            .then(ClientCommandManager.literal("blood")
                                    .executes(ctx -> {
                                        bloodArt(ctx.getSource().getPlayer());
                                        return 1;
                                    }))
                            .then(ClientCommandManager.literal("clear")
                                    .executes(ctx -> {
                                        clear();
                                        return 1;
                                    }))));
        }

        ProtoCapture.register();
    }

    public static void clear() {
        QUEUE.clear();
        ProtoStrokeRenderer.clear();
    }

    // -------------------------------------------------------------------------
    // VP-1: Standard Katana normal-attack trail
    // -------------------------------------------------------------------------

    /**
     * One thin steel arc in front of the player, about 5 blocks long, 5 ticks.
     * Variant 0 = high right to low left, 1 = flat left to right, 2 = low left to high right
     * (the three hits of a basic combo).
     */
    public static void katana(Player player, int variant) {
        Vec3 forward = flatForward(player);
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 center = player.getEyePosition().add(forward.scale(0.4D)).subtract(0.0D, 0.35D, 0.0D);

        float tilt = switch (variant) {
            case 1 -> 0.0F;
            case 2 -> -30.0F;
            default -> 35.0F;
        };
        // Diagonal axis of the swing plane: right side tipped up (or down) by the tilt.
        double t = Math.toRadians(tilt);
        Vec3 across = right.scale(Math.cos(t)).add(UP.scale(Math.sin(t)));
        boolean leftToRight = variant != 0;

        double radius = 1.9D;
        int points = 9;
        List<Vec3> arc = new ArrayList<>(points);

        for (int i = 0; i < points; i++) {
            double f = i / (double) (points - 1);
            double a = Math.toRadians(Mth.lerp(f, 75.0D, -75.0D)) * (leftToRight ? -1.0D : 1.0D);
            arc.add(center.add(forward.scale(radius * Math.cos(a))).add(across.scale(radius * Math.sin(a))));
        }

        ProtoStrokeRenderer.add(VfxPalette.STEEL, ProtoStrokeRenderer.BODY, arc, 0.42F, 5, 0.18F);
    }

    // -------------------------------------------------------------------------
    // VP-3: Demon Blood Art, Akaza-style martial shockwave
    // -------------------------------------------------------------------------

    /**
     * Straight punch shockwave with stacked rings, then an eight-point compass star
     * cracked into the ground. Straight and radial lines only, so it reads apart from
     * Water's curves. Reach 5.5 blocks forward, ground radius 3.6.
     */
    public static void bloodArt(Player player) {
        Vec3 forward = flatForward(player);
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 fist = player.getEyePosition().add(forward.scale(0.9D)).subtract(0.0D, 0.25D, 0.0D);
        Vec3 feet = player.position().add(0.0D, 0.02D, 0.0D);
        VfxPalette blood = VfxPalette.BLOOD;

        // Punch line: a straight thrust with a tiny lift in the middle.
        Vec3 end = fist.add(forward.scale(5.5D));
        List<Vec3> thrust = List.of(fist, fist.add(forward.scale(2.0D)).add(0.0D, 0.06D, 0.0D), fist.add(forward.scale(4.0D)).add(0.0D, 0.03D, 0.0D), end);
        ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.BODY, thrust, 0.62F, 7, 0.45F);

        // Shock rings stacked along the punch, each a tick later and wider.
        for (int i = 0; i < 3; i++) {
            Vec3 at = fist.add(forward.scale(1.2D + 1.4D * i));
            float radius = 0.8F + 0.45F * i;
            later(i, () -> ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.RING, List.of(at, at.add(forward)), radius, 8, 0.0F));
        }

        later(2, () -> ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.BURST, List.of(end), 0.7F, 8, 0.0F));

        // Ground compass: 8 spokes, long on the main axes, short between, with a crossbar on the long ones.
        later(2, () -> {
            for (int k = 0; k < 8; k++) {
                double angle = k * Math.PI / 4.0D;
                Vec3 dir = forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
                Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
                boolean main = k % 2 == 0;
                double length = main ? 3.6D : 2.2D;

                ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.FLAT,
                        List.of(feet.add(dir.scale(0.6D)), feet.add(dir.scale(length))), main ? 0.34F : 0.24F, 14, 0.0F);

                if (main) {
                    Vec3 bar = feet.add(dir.scale(length * 0.68D));
                    ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.FLAT,
                            List.of(bar.subtract(side.scale(0.5D)), bar.add(side.scale(0.5D))), 0.2F, 14, 0.0F);
                }
            }

            ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.RING, List.of(feet, feet.add(UP)), 3.4F, 12, 0.0F);
            ProtoStrokeRenderer.add(blood, ProtoStrokeRenderer.RING, List.of(feet, feet.add(UP)), 1.3F, 9, 0.0F);
        });
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static Vec3 flatForward(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    private static void later(int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
        } else {
            QUEUE.add(new Pending(clock + ticks, action));
        }
    }

    private static void runDue() {
        if (QUEUE.isEmpty()) {
            return;
        }

        List<Pending> due = new ArrayList<>();
        QUEUE.removeIf(p -> {
            if (p.at <= clock) {
                due.add(p);
                return true;
            }
            return false;
        });
        due.forEach(p -> p.action.run());
    }

    private record Pending(long at, Runnable action) {
    }
}
