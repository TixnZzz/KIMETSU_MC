package com.kimetsu.eternalnight.dash;

/**
 * One player's dash bookkeeping (server owned, also used by the client to
 * predict). Charges work like a small stamina bar: each dash spends one, and
 * they refill one at a time. Time is game ticks. No Minecraft types.
 */
public final class DashState {

    public enum Result { OK, NO_CHARGE, TOO_SOON, AIR_LIMIT }

    private int charges = -1;          // -1 = full on first use
    private long rechargeFrom;         // tick the next charge started filling
    private long lastDash = Long.MIN_VALUE / 2;
    private int airDashes;

    /** Charges right now (refills lazily). */
    public int charges(long now, DashConfig cfg) {
        refill(now, cfg);
        return charges;
    }

    /** Ticks until the next charge is back, 0 when full. */
    public int rechargeRemaining(long now, DashConfig cfg) {
        refill(now, cfg);
        if (charges >= cfg.maxCharges()) {
            return 0;
        }
        return (int) Math.max(0L, rechargeFrom + cfg.rechargeTicks() - now);
    }

    public Result request(long now, boolean onGround, DashConfig cfg) {
        refill(now, cfg);
        if (onGround) {
            airDashes = 0;
        }
        if (now - lastDash < Math.max(cfg.minIntervalTicks(), cfg.lockTicks())) {
            return Result.TOO_SOON;
        }
        if (charges <= 0) {
            return Result.NO_CHARGE;
        }
        if (!onGround && airDashes >= cfg.maxAirDashes()) {
            return Result.AIR_LIMIT;
        }
        if (charges >= cfg.maxCharges()) {
            rechargeFrom = now;
        }
        charges--;
        lastDash = now;
        if (!onGround) {
            airDashes++;
        }
        return Result.OK;
    }

    /** Landing gives the air dash back (the server calls it every tick on ground). */
    public void landed() {
        airDashes = 0;
    }

    /** Ticks since the last dash started. */
    public long sinceDash(long now) {
        return now - lastDash;
    }

    /** Body is busy with the dash: no skill, swing, guard or hold. */
    public boolean locked(long now, DashConfig cfg) {
        return sinceDash(now) < cfg.lockTicks();
    }

    /** Invulnerable to entity hits (dodge window). */
    public boolean invulnerable(long now, DashConfig cfg) {
        long t = sinceDash(now);
        return t >= cfg.iframeStartTicks() && t < cfg.iframeStartTicks() + cfg.iframeTicks();
    }

    /** Server truth for the client's mirror. */
    public void set(int charges, int rechargeRemaining, long now, DashConfig cfg) {
        this.charges = charges;
        this.rechargeFrom = now - (cfg.rechargeTicks() - rechargeRemaining);
    }

    public void reset() {
        charges = -1;
        lastDash = Long.MIN_VALUE / 2;
        airDashes = 0;
    }

    private void refill(long now, DashConfig cfg) {
        if (charges < 0) {
            charges = cfg.maxCharges();
            rechargeFrom = now;
            return;
        }
        while (charges < cfg.maxCharges() && now - rechargeFrom >= cfg.rechargeTicks()) {
            charges++;
            rechargeFrom += cfg.rechargeTicks();
        }
        if (charges >= cfg.maxCharges()) {
            rechargeFrom = now;
        }
    }
}
