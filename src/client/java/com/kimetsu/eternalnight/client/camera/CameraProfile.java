package com.kimetsu.eternalnight.client.camera;

import java.util.ArrayList;
import java.util.List;

/**
 * One cinematic camera move for a skill, in server ticks from the cast.
 *
 * <p>Keys hold three values that the camera eases between (ease in-out, so
 * every key is a soft stop): {@code dist} = third-person distance multiplier
 * (1 = vanilla 4 blocks), {@code fov} = FOV multiplier, {@code lift} = blocks
 * the camera rises. The first key is always (0, 1, 1, 0) and the last key must
 * be back at rest. Punches are short FOV kicks on heavy hits (decay, no shake).
 *
 * <p>Comfort limits (enforced): dist 0.8..1.6, fov 0.9..1.12, lift 0..1,
 * no change faster than 2 ticks between keys.
 */
public final class CameraProfile {

    public record Key(float tick, float dist, float fov, float lift) {
    }

    public record Punch(float tick, float fov, float length) {
    }

    final List<Key> keys;
    final List<Punch> punches;
    final float length;

    private CameraProfile(List<Key> keys, List<Punch> punches) {
        this.keys = List.copyOf(keys);
        this.punches = List.copyOf(punches);
        float end = keys.get(keys.size() - 1).tick();
        for (Punch p : punches) {
            end = Math.max(end, p.tick() + p.length());
        }
        this.length = end;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<Key> keys = new ArrayList<>();
        private final List<Punch> punches = new ArrayList<>();

        private Builder() {
            keys.add(new Key(0, 1, 1, 0));
        }

        /** Ease to these values by {@code tick}. */
        public Builder key(float tick, float dist, float fov, float lift) {
            Key last = keys.get(keys.size() - 1);
            float t = Math.max(tick, last.tick() + 2);
            keys.add(new Key(t, clamp(dist, 0.8F, 1.6F), clamp(fov, 0.9F, 1.12F), clamp(lift, 0, 1)));
            return this;
        }

        /** Stay at the last values until {@code tick}. */
        public Builder hold(float tick) {
            Key last = keys.get(keys.size() - 1);
            return key(tick, last.dist(), last.fov(), last.lift());
        }

        /** Short FOV kick at a hit tick: {@code fov} is added to the multiplier (-0.08..0.08). */
        public Builder punch(float tick, float fov, float length) {
            punches.add(new Punch(tick, clamp(fov, -0.08F, 0.08F), Math.max(3, length)));
            return this;
        }

        /** Ease back to rest by {@code tick} and build. */
        public CameraProfile restBy(float tick) {
            key(tick, 1, 1, 0);
            return new CameraProfile(keys, punches);
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
