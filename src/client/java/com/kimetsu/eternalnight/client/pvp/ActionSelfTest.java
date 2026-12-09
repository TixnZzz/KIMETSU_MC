package com.kimetsu.eternalnight.client.pvp;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.pvp.mixin.MinecraftAttackInvoker;
import com.kimetsu.eternalnight.player.FormCooldowns;
import com.kimetsu.eternalnight.pvp.ActionServer;
import com.kimetsu.eternalnight.pvp.ActionState;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;

/**
 * Dev-only end-to-end check of the action rules in a singleplayer world.
 * Runs when {@code kimetsu_pvptest.txt} is in the game folder of a dev run
 * (deleted on start). Logs lines starting with {@code [pvptest]} and
 * screenshots the HUD bar; quits at the end. Does nothing in a real install.
 */
final class ActionSelfTest {

    private static Boolean enabled;
    private static int t;
    private static int[] base = new int[2];

    private ActionSelfTest() {
    }

    static void tick(Minecraft mc) {
        if (enabled == null) {
            if (mc.player == null || !FabricLoader.getInstance().isDevelopmentEnvironment()) {
                if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
                    enabled = false;
                }
                return;
            }
            Path marker = mc.gameDirectory.toPath().resolve("kimetsu_pvptest.txt");
            enabled = Files.exists(marker);
            if (enabled) {
                try {
                    Files.delete(marker);
                } catch (Exception ignored) {
                    // run once anyway
                }
                log("start");
            }
        }
        if (!enabled || mc.player == null || mc.level == null) {
            return;
        }
        t++;
        Husk husk = target(mc);
        if (husk != null && t >= 60) {
            look(mc, husk);
        }

        switch (t) {
            case 20 -> {
                log("alive=" + mc.player.isAlive() + " screen=" + mc.screen);
                if (!mc.player.isAlive()) {
                    mc.player.respawn();
                }
                mc.setScreen(null);
            }
            case 40 -> {
                cmd(mc, "gamemode survival");
                cmd(mc, "time set day");
                cmd(mc, "kill @e[tag=kpvp]");
                cmd(mc, "item replace entity @s hotbar.0 with kimetsu-eternal-night:nichirin_sword");
                cmd(mc, "execute positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0");
                cmd(mc, "effect give @s minecraft:resistance 60 4 true");
                cmd(mc, "fill ~-4 ~ ~-4 ~4 ~4 ~8 minecraft:air");
                cmd(mc, "fill ~-4 ~-1 ~-4 ~4 ~-1 ~8 minecraft:smooth_stone");
                mc.player.getInventory().setSelectedSlot(0);
            }
            case 50 -> cmd(mc, "summon minecraft:husk ~ ~ ~2.6 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"kpvp\"],"
                    + "attributes:[{id:\"minecraft:max_health\",base:1000}],Health:1000f}");
            case 70 -> {
                log("target=" + husk + " player=" + mc.player.position() + " hit=" + mc.hitResult);
                server(mc, (server, sp) -> log("server: entities tagged=" + sp.level().getEntities(
                        (Entity) null, sp.getBoundingBox().inflate(16), e -> e.getTags().contains("kpvp"))));
            }
            case 78, 90 -> log("aim t=" + t + " hit=" + (mc.hitResult == null ? null : mc.hitResult.getType())
                    + " yaw=" + mc.player.getYRot() + " pitch=" + mc.player.getXRot()
                    + " charge=" + mc.player.getAttackStrengthScale(0));
            case 79 -> snapshot(mc, "before spam");
            case 120 -> report(mc, "A legit client, click every tick for 40 ticks (client gate + buffer)");
            case 170 -> report(mc, "B hacked client, raw attack packet every tick for 40 ticks");
            case 200 -> {
                log("C cast form 1 -> " + ClientSkillMode.pressForm(mc, 1));
            }
            case 203 -> log("C press form 2 during lock -> sent=" + ClientSkillMode.pressForm(mc, 2)
                    + " clientSkillWait=" + ActionClient.skillWait());
            case 205 -> shot(mc, "pvptest_skill_lock.png");
            case 204 -> server(mc, (server, sp) -> {
                ActionState s = ActionServer.peek(sp);
                long now = sp.level().getGameTime();
                log("C server state: " + (s == null ? "none" : s.kind(now) + " lock=" + s.lockRemaining(now)
                        + " wait=" + s.skillWait(now)) + " cd=" + Arrays.toString(FormCooldowns.remaining(sp.getUUID(), now)));
            });
            case 212 -> {
                log("C melee during lock, raw packet");
                snapshot(mc, "before lock melee");
                if (husk != null) {
                    mc.gameMode.attack(mc.player, husk);
                }
            }
            case 214 -> report(mc, "C melee during skill");
            case 215 -> log("C press form 3 near end -> sent=" + ClientSkillMode.pressForm(mc, 3)
                    + " clientSkillWait=" + ActionClient.skillWait() + " pending=" + ActionClient.pendingForm());
            case 217 -> shot(mc, "pvptest_buffer.png");
            case 245 -> cooldowns(mc, "C after buffer (want 1>0, 2=0, 3>0)");
            case 280 -> log("D cast form 10 -> " + ClientSkillMode.pressForm(mc, 10));
            case 286 -> server(mc, (server, sp) -> {
                ActionServer.onStaggered(sp);
                ActionState s = ActionServer.peek(sp);
                long now = sp.level().getGameTime();
                log("D stagger at +6: kind=" + s.kind(now) + " lock=" + s.lockRemaining(now)
                        + " epoch=" + s.epoch());
            });
            case 289 -> shot(mc, "pvptest_stagger.png");
            case 292 -> log("D client kind=" + ActionClient.kind() + " lock=" + ActionClient.lockRemaining());
            case 330 -> {
                cmd(mc, "kill @e[tag=kpvp]");
                log("done");
            }
            case 350 -> mc.stop();
            default -> {
            }
        }

        if (t >= 80 && t < 120) {
            ((MinecraftAttackInvoker) mc).kimetsu$startAttack();
        }
        if (t == 125) {
            snapshot(mc, "before hacked");
        }
        if (t >= 130 && t < 170 && husk != null) {
            mc.gameMode.attack(mc.player, husk);
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    private static Husk target(Minecraft mc) {
        return mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(8.0)).stream()
                .findFirst().orElse(null);
    }

    private static void look(Minecraft mc, Entity e) {
        Vec3 to = new Vec3(e.getX(), e.getEyeY() - 0.1, e.getZ()).subtract(mc.player.getEyePosition());
        float yaw = (float) (Math.toDegrees(Math.atan2(-to.x, to.z)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
    }

    private static void snapshot(Minecraft mc, String what) {
        server(mc, (server, sp) -> base = new int[]{ActionServer.meleeAllowed, ActionServer.meleeDropped});
    }

    private static void report(Minecraft mc, String what) {
        server(mc, (server, sp) -> log(what + ": server allowed=" + (ActionServer.meleeAllowed - base[0])
                + " dropped=" + (ActionServer.meleeDropped - base[1])));
    }

    private static void cooldowns(Minecraft mc, String what) {
        server(mc, (server, sp) -> log(what + ": "
                + Arrays.toString(FormCooldowns.remaining(sp.getUUID(), sp.level().getGameTime()))));
    }

    private interface ServerStep {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void server(Minecraft mc, ServerStep step) {
        MinecraftServer server = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        if (server != null) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) {
                    step.run(server, sp);
                }
            });
        }
    }

    private static void cmd(Minecraft mc, String command) {
        mc.player.connection.sendCommand(command);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> log("shot " + name));
    }

    private static void log(String message) {
        KIMETSUETERNALNIGHT.LOGGER.info("[pvptest] {}", message);
    }
}
