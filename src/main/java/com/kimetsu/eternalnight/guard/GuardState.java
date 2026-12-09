package com.kimetsu.eternalnight.guard;

/**
 * One player's guard, server side. Ticks are server game ticks.
 * Pure Java so the timing rules are unit tested.
 */
public final class GuardState {

    private static final long LONG_AGO = Long.MIN_VALUE / 4;

    private boolean guarding;
    private boolean sword;
    private long startTick = LONG_AGO;
    private long releaseTick = LONG_AGO;
    private long lastPerfectTick = LONG_AGO;
    private boolean perfectArmed;

    /**
     * Guard goes up. The perfect window only opens when the guard was down
     * for at least {@code perfect.rearm_ticks}, so mashing the key never
     * keeps a perfect window open.
     *
     * @return true if the state changed
     */
    public boolean press(long now, boolean holdingSword, GuardConfig config) {
        if (guarding) {
            return false;
        }
        guarding = true;
        sword = holdingSword;
        startTick = now;
        perfectArmed = now - releaseTick >= config.perfectRearmTicks();
        return true;
    }

    /** @return true if the state changed */
    public boolean release(long now) {
        if (!guarding) {
            return false;
        }
        guarding = false;
        releaseTick = now;
        return true;
    }

    /** The weapon changed while guarding (sword guard and fist guard differ). */
    public boolean setSword(boolean holdingSword) {
        if (sword == holdingSword) {
            return false;
        }
        sword = holdingSword;
        return true;
    }

    public void onPerfect(long now) {
        lastPerfectTick = now;
    }

    public boolean guarding() {
        return guarding;
    }

    public boolean sword() {
        return sword;
    }

    public long startTick() {
        return startTick;
    }

    public boolean perfectArmed() {
        return perfectArmed;
    }

    public long lastPerfectTick() {
        return lastPerfectTick;
    }

    /** 0 = no guard, 1 = sword guard, 2 = fist guard (wire value of {@link GuardStatePayload}). */
    public int stance() {
        return !guarding ? GuardStatePayload.NONE : sword ? GuardStatePayload.SWORD : GuardStatePayload.FIST;
    }
}
