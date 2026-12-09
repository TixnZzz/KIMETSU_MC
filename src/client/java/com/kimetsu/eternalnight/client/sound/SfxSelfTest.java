package com.kimetsu.eternalnight.client.sound;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only check of every KIMETSU sound in a singleplayer world. Runs when
 * {@code kimetsu_sfxtest.txt} is in the game folder of a dev run (deleted on
 * start): checks each event is registered, has a sounds.json entry and its .ogg
 * files exist, then plays a tour (UI on the client, world sounds from the
 * integrated server) with subtitles on, screenshots, and quits. Logs lines
 * starting with {@code [sfxtest]}. Does nothing in a real install.
 */
public final class SfxSelfTest {

    private static Boolean enabled;
    private static int t;
    private static boolean subtitlesBefore;
    private static final List<SoundEvent> TOUR = new ArrayList<>();

    private SfxSelfTest() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SfxSelfTest::tick);
    }

    private static void tick(Minecraft mc) {
        if (enabled == null) {
            if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
                enabled = false;
                return;
            }
            if (mc.player == null) {
                return;
            }
            Path marker = mc.gameDirectory.toPath().resolve("kimetsu_sfxtest.txt");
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
        if (t == 40) {
            check(mc);
            subtitlesBefore = mc.options.showSubtitles().get();
            mc.options.showSubtitles().set(true);
            buildTour();
        }
        // One sound every 12 ticks; server sounds go through the integrated server like real casts.
        int step = (t - 60) / 12;
        if (t >= 60 && (t - 60) % 12 == 0 && step < TOUR.size()) {
            SoundEvent event = TOUR.get(step);
            String key = KimetsuSounds.key(event);
            if (key.startsWith("ui/")) {
                ClientSfx.ui(event);
            } else {
                serverPlay(mc, event);
            }
            log("play " + key);
            if (step % 8 == 3) {
                shot(mc, "sfxtest_" + step);
            }
        }
        int end = 60 + TOUR.size() * 12 + 40;
        if (t == end) {
            mc.options.showSubtitles().set(subtitlesBefore);
            log("done");
        }
        if (t == end + 10) {
            mc.stop();
        }
    }

    private static void buildTour() {
        TOUR.clear();
        for (String key : new String[]{"ui/book_open", "ui/page_turn", "ui/click", "ui/slot_pick", "ui/slot_place",
                "ui/charge_tick", "ui/charge_full", "ui/deny", "ui/select", "ui/book_close", "ui/level_up",
                "sheath/draw", "sword/swing", "sword/hit", "sword/swing_heavy", "sword/hit_crit", "sword/hit_light",
                "dash/dash", "dash/evade", "guard/raise", "guard/block", "guard/block_fist", "guard/parry",
                "charge/start_water", "charge/full", "charge/release", "sheath/sheathe",
                "scroll/open", "scroll/gather", "art/learn_water", "art/learn_flame", "art/learn_thread", "art/forget",
                "water/slash", "water/splash", "water/impact", "water/swell", "water/rain", "water/thrust", "water/ripple",
                "flame/slash", "flame/burst", "flame/impact", "flame/roar", "flame/crackle", "flame/ignite",
                "thread/cast", "thread/cut", "thread/cage_rise", "thread/cage_snap", "thread/hiss",
                "blood/burst", "blood/cast"}) {
            TOUR.add(byKey(key));
        }
        for (int slot = 1; slot <= SkillIds.SLOTS; slot++) {
            TOUR.add(KimetsuSounds.form(slot));
            TOUR.add(KimetsuSounds.form(SkillIds.FLAME_BASE + slot));
            TOUR.add(KimetsuSounds.form(SkillIds.THREAD_BASE + slot));
        }
    }

    private static SoundEvent byKey(String key) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(KIMETSUETERNALNIGHT.id("sfx/" + key));
        if (event == null) {
            throw new IllegalStateException("[sfxtest] not registered: " + key);
        }
        return event;
    }

    /** Registry + sounds.json + every .ogg present. */
    private static void check(Minecraft mc) {
        int events = 0;
        int files = 0;
        int bad = 0;
        for (SoundEvent event : BuiltInRegistries.SOUND_EVENT) {
            if (KimetsuSounds.key(event) == null) {
                continue;
            }
            events++;
            WeighedSoundEvents weighed = mc.getSoundManager().getSoundEvent(event.location());
            if (weighed == null) {
                bad++;
                log("MISSING sounds.json entry " + event.location());
                continue;
            }
            // A random variant of the event must point at a real .ogg.
            for (int i = 0; i < 4; i++) {
                var sound = weighed.getSound(net.minecraft.util.RandomSource.create(i));
                if (mc.getResourceManager().getResource(sound.getPath()).isEmpty()) {
                    bad++;
                    log("MISSING file " + sound.getPath());
                }
            }
        }
        files = mc.getResourceManager().listResources("sounds/sfx", id -> id.getPath().endsWith(".ogg")).size();
        log("events=" + events + " ogg_files=" + files + " bad=" + bad);
    }

    private static void serverPlay(Minecraft mc, SoundEvent event) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (player != null) {
                KimetsuSounds.play(player.level(), player, event, 1.0F, 1.0F);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> log("shot " + name));
    }

    private static void log(String message) {
        KIMETSUETERNALNIGHT.LOGGER.info("[sfxtest] {}", message);
    }
}
