package com.kimetsu.eternalnight.sound;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.SkillIds;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every KIMETSU sound event ({@code kimetsu-eternal-night:sfx/<category>/<thing>}).
 * Files: {@code assets/kimetsu-eternal-night/sounds/sfx}: water, flame, thread and the
 * shared events come from {@code tools/audio/build_sfx.py}; the data-driven arts from
 * {@code tools/audio/breath} and {@code tools/audio/bda} via {@code tools/audio/install_sfx.py}.
 * Mix numbers come from {@link SfxConfig}. Server plays go through {@link #play}; client-only plays
 * (UI, own swing) through {@code client/sound/ClientSfx}.
 */
public final class KimetsuSounds {

    private static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();
    private static final Map<SoundEvent, String> KEYS = new java.util.IdentityHashMap<>();

    // sword ------------------------------------------------------------------
    public static final SoundEvent SWORD_SWING = reg("sword/swing");
    public static final SoundEvent SWORD_SWING_HEAVY = reg("sword/swing_heavy");
    public static final SoundEvent SWORD_HIT = reg("sword/hit");
    public static final SoundEvent SWORD_HIT_CRIT = reg("sword/hit_crit");
    public static final SoundEvent SWORD_HIT_LIGHT = reg("sword/hit_light");
    public static final SoundEvent SHEATH_DRAW = reg("sheath/draw");
    public static final SoundEvent SHEATH_SHEATHE = reg("sheath/sheathe");
    // movement / defence -----------------------------------------------------
    public static final SoundEvent DASH = reg("dash/dash");
    public static final SoundEvent DASH_EVADE = reg("dash/evade");
    public static final SoundEvent GUARD_RAISE = reg("guard/raise");
    public static final SoundEvent GUARD_BLOCK = reg("guard/block");
    public static final SoundEvent GUARD_BLOCK_FIST = reg("guard/block_fist");
    public static final SoundEvent GUARD_PARRY = reg("guard/parry");
    // charge -----------------------------------------------------------------
    public static final SoundEvent CHARGE_START_WATER = reg("charge/start_water");
    public static final SoundEvent CHARGE_START_FLAME = reg("charge/start_flame");
    public static final SoundEvent CHARGE_START_THREAD = reg("charge/start_thread");
    public static final SoundEvent CHARGE_FULL = reg("charge/full");
    public static final SoundEvent CHARGE_RELEASE = reg("charge/release");
    // water ------------------------------------------------------------------
    public static final SoundEvent WATER_SLASH = reg("water/slash");
    public static final SoundEvent WATER_SPLASH = reg("water/splash");
    public static final SoundEvent WATER_IMPACT = reg("water/impact");
    public static final SoundEvent WATER_SWELL = reg("water/swell");
    public static final SoundEvent WATER_RAIN = reg("water/rain");
    public static final SoundEvent WATER_THRUST = reg("water/thrust");
    public static final SoundEvent WATER_RIPPLE = reg("water/ripple");
    // flame ------------------------------------------------------------------
    public static final SoundEvent FLAME_SLASH = reg("flame/slash");
    public static final SoundEvent FLAME_BURST = reg("flame/burst");
    public static final SoundEvent FLAME_IMPACT = reg("flame/impact");
    public static final SoundEvent FLAME_ROAR = reg("flame/roar");
    public static final SoundEvent FLAME_CRACKLE = reg("flame/crackle");
    public static final SoundEvent FLAME_IGNITE = reg("flame/ignite");
    // thread / blood ---------------------------------------------------------
    public static final SoundEvent THREAD_CAST = reg("thread/cast");
    public static final SoundEvent THREAD_CUT = reg("thread/cut");
    public static final SoundEvent THREAD_CAGE_RISE = reg("thread/cage_rise");
    public static final SoundEvent THREAD_CAGE_SNAP = reg("thread/cage_snap");
    public static final SoundEvent THREAD_HISS = reg("thread/hiss");
    public static final SoundEvent BLOOD_BURST = reg("blood/burst");
    public static final SoundEvent BLOOD_CAST = reg("blood/cast");
    // scrolls / arts ---------------------------------------------------------
    public static final SoundEvent SCROLL_OPEN = reg("scroll/open");
    public static final SoundEvent SCROLL_GATHER = reg("scroll/gather");
    public static final SoundEvent ART_LEARN_WATER = reg("art/learn_water");
    public static final SoundEvent ART_LEARN_FLAME = reg("art/learn_flame");
    public static final SoundEvent ART_LEARN_THREAD = reg("art/learn_thread");
    public static final SoundEvent ART_FORGET = reg("art/forget");
    // UI (client only) -------------------------------------------------------
    public static final SoundEvent UI_BOOK_OPEN = reg("ui/book_open");
    public static final SoundEvent UI_BOOK_CLOSE = reg("ui/book_close");
    public static final SoundEvent UI_PAGE_TURN = reg("ui/page_turn");
    public static final SoundEvent UI_CLICK = reg("ui/click");
    public static final SoundEvent UI_DENY = reg("ui/deny");
    public static final SoundEvent UI_SELECT = reg("ui/select");
    public static final SoundEvent UI_CHARGE_TICK = reg("ui/charge_tick");
    public static final SoundEvent UI_CHARGE_FULL = reg("ui/charge_full");
    public static final SoundEvent UI_SLOT_PICK = reg("ui/slot_pick");
    public static final SoundEvent UI_SLOT_PLACE = reg("ui/slot_place");
    public static final SoundEvent UI_LEVEL_UP = reg("ui/level_up");

    private static final SoundEvent[] WATER_FORMS = forms("water");
    private static final SoundEvent[] FLAME_FORMS = forms("flame");
    private static final SoundEvent[] THREAD_FORMS = forms("thread");

    // data-driven arts (SkillIds.BREATHS: 12 breathings, then the Blood Demon Arts)
    private static final ArtSounds[] ARTS = arts();
    private static final SoundEvent[][] BREATH_FORMS = breathForms();

    /** Element sounds of one data-driven art. */
    public record ArtSounds(SoundEvent cast, SoundEvent slash, SoundEvent move, SoundEvent impact, SoundEvent finisher) {
    }

    private KimetsuSounds() {
    }

    private static SoundEvent reg(String path) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(KIMETSUETERNALNIGHT.id("sfx/" + path));
        ALL.put(path, event);
        KEYS.put(event, path);
        return event;
    }

    private static SoundEvent[] forms(String style) {
        SoundEvent[] out = new SoundEvent[SkillIds.SLOTS + 1];
        for (int slot = 1; slot <= SkillIds.SLOTS; slot++) {
            out[slot] = reg(style + "/form_" + slot);
        }
        return out;
    }

    private static ArtSounds[] arts() {
        ArtSounds[] out = new ArtSounds[SkillIds.BREATHS.length];
        for (int i = 0; i < out.length; i++) {
            String art = SkillIds.BREATHS[i];
            out[i] = new ArtSounds(reg(art + "/cast"), reg(art + "/slash"), reg(art + "/move"),
                    reg(art + "/impact"), reg(art + "/finisher"));
        }
        return out;
    }

    /** Signature sounds of the twelve breathings (Blood Demon Arts have none: they play their cast sound). */
    private static SoundEvent[][] breathForms() {
        SoundEvent[][] out = new SoundEvent[SkillIds.DEMON_FIRST][];
        for (int i = 0; i < out.length; i++) {
            out[i] = forms(SkillIds.BREATHS[i]);
        }
        return out;
    }

    /** Element sounds of a data-driven art, by index in {@link SkillIds#BREATHS}. */
    public static ArtSounds art(int index) {
        return ARTS[index];
    }

    public static void register() {
        ALL.values().forEach(event -> Registry.register(BuiltInRegistries.SOUND_EVENT, event.location(), event));
        KIMETSUETERNALNIGHT.LOGGER.info("[sfx] {} sound events", ALL.size());
    }

    /** Config key of an event ({@code sword/hit}); null for a non-KIMETSU sound. */
    public static String key(SoundEvent event) {
        return KEYS.get(event);
    }

    /** Signature cast sound of a skill id (water, thread, flame and the twelve breathings), or null. */
    public static SoundEvent form(int skillId) {
        int slot = SkillIds.slot(skillId);
        if (slot < 1 || slot > SkillIds.SLOTS || SkillIds.isDemonArt(skillId)) {
            return null; // data-driven Blood Demon Arts play their element cast sound (BreathEngine)
        }
        int breath = SkillIds.breathIndex(skillId);
        if (breath >= 0) {
            return BREATH_FORMS[breath][slot];
        }
        return SkillIds.isThread(skillId) ? THREAD_FORMS[slot]
                : SkillIds.isFlame(skillId) ? FLAME_FORMS[slot] : WATER_FORMS[slot];
    }

    // ------------------------------------------------------------------ play (server)

    /** At the player, heard by everyone near (the player included). */
    public static void play(ServerLevel level, Player player, SoundEvent event, float volume, float pitch) {
        at(level, null, player.getX(), player.getY(), player.getZ(), event, volume, pitch);
    }

    public static void at(ServerLevel level, Vec3 pos, SoundEvent event, float volume, float pitch) {
        at(level, null, pos.x, pos.y, pos.z, event, volume, pitch);
    }

    /** {@code except}: a player who already played it locally (client prediction), or null. */
    public static void at(ServerLevel level, Player except, double x, double y, double z,
                          SoundEvent event, float volume, float pitch) {
        float v = volume(event, volume);
        if (v <= 0.0F) {
            return;
        }
        level.playSound(except, x, y, z, event, SoundSource.PLAYERS, v, pitch(event, pitch, level.random));
    }

    /** The form's signature, played on the cast tick. */
    public static void formCast(ServerLevel level, Player player, int skillId) {
        SoundEvent event = form(skillId);
        if (event != null) {
            play(level, player, event, 1.0F, 1.0F);
        }
    }

    // ------------------------------------------------------------------ mix (shared with client)

    public static float volume(SoundEvent event, float volume) {
        String key = key(event);
        return key == null ? volume : (float) (volume * SfxConfig.get().volume(key));
    }

    public static float pitch(SoundEvent event, float pitch, RandomSource random) {
        String key = key(event);
        if (key == null) {
            return pitch;
        }
        SfxConfig cfg = SfxConfig.get();
        double spread = cfg.pitchVariation() * (random.nextFloat() * 2.0F - 1.0F);
        return (float) (pitch * cfg.pitch(key) * (1.0D + spread));
    }
}
