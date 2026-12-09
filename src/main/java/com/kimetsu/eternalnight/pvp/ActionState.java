package com.kimetsu.eternalnight.pvp;

/**
 * One player's action timing on the server: what they are locked in, when the
 * next skill may start, the last accepted melee hit, a buffered skill press,
 * and the step epoch that cancels the rest of a cut-off skill.
 *
 * <p>Pure logic in game ticks (no Minecraft types) so it is unit tested.
 * Rules (PvP):</p>
 * <ul>
 *   <li>A skill holds the player for its whole move ({@code skill.lock.N}): no
 *       other skill, no melee, no guard until it ends, then a short global
 *       cooldown before the next skill.</li>
 *   <li>A skill pressed in the last {@code skill.buffer_ticks} is kept and fires
 *       on the first free tick (latest press wins). Earlier presses are dropped.</li>
 *   <li>Melee needs a charged swing and a minimum gap; a hit holds skills for
 *       {@code melee.recovery_ticks} (short, so melee into skill flows via the buffer).</li>
 *   <li>A stagger (perfect-blocked) cuts the running skill: later steps of the
 *       move do not run, and the player is locked for {@code stagger.lock_ticks}.</li>
 * </ul>
 */
public final class ActionState {

    public enum Kind { NONE, SKILL, STAGGER, CHARGE }

    public enum SkillResult { ALLOW, BUFFERED, LOCKED, RATE_LIMITED }

    public enum MeleeResult { ALLOW, LOCKED, TOO_SOON, NOT_CHARGED }

    private Kind kind = Kind.NONE;
    private long lockStart;
    private long lockUntil;
    private long skillReadyAt;
    private long lastMelee = Long.MIN_VALUE / 4;
    private int pendingForm;
    private int chargeForm;
    private int epoch;
    private int rateSecond = -1;
    private int rateCount;

    // ------------------------------------------------------------------ queries

    public boolean locked(long now) {
        return now < lockUntil;
    }

    public Kind kind(long now) {
        return locked(now) ? kind : Kind.NONE;
    }

    public int lockRemaining(long now) {
        return (int) Math.max(0L, lockUntil - now);
    }

    public int lockTotal() {
        return (int) Math.max(0L, lockUntil - lockStart);
    }

    public int skillWait(long now) {
        return (int) Math.max(0L, skillReadyAt - now);
    }

    public int pendingForm() {
        return pendingForm;
    }

    /** Form being charged (held key), or 0. */
    public int chargeForm() {
        return chargeForm;
    }

    /** Changes when a running skill is cut; scheduled steps from an older epoch are dropped. */
    public int epoch() {
        return epoch;
    }

    // ------------------------------------------------------------------ skill

    /**
     * A skill request. {@code replay} = the buffered press firing now (not a new
     * packet, so it does not count against the rate limit).
     */
    public SkillResult requestSkill(long now, int formId, ActionConfig cfg, boolean replay) {
        if (!replay && !rateOk(now, cfg)) {
            return SkillResult.RATE_LIMITED;
        }
        if (chargeForm != 0) {
            // Charging holds the player: only releasing that same form may cast.
            return formId == chargeForm ? SkillResult.ALLOW : SkillResult.LOCKED;
        }
        if (now >= skillReadyAt) {
            return SkillResult.ALLOW;
        }
        if (skillReadyAt - now <= cfg.skillBufferTicks()) {
            pendingForm = formId;
            return SkillResult.BUFFERED;
        }
        return SkillResult.LOCKED;
    }

    /** The skill really started (all checks passed). */
    public void onSkillCast(long now, int formId, ActionConfig cfg) {
        kind = Kind.SKILL;
        lockStart = now;
        lockUntil = now + cfg.skillLock(formId);
        skillReadyAt = lockUntil + cfg.skillGlobalCooldownTicks();
        pendingForm = 0;
        chargeForm = 0;
    }

    // ------------------------------------------------------------------ charge

    /**
     * A charge key went down. Allowed only when a skill could start right now
     * (no lock, no global cooldown, nothing buffered). While charging the
     * player is locked like in a skill (no melee, guard or other skill) for at
     * most {@code holdLimitTicks}; the release or the auto-release ends it.
     */
    public boolean beginCharge(long now, int formId, int holdLimitTicks) {
        if (formId <= 0 || chargeForm != 0 || locked(now) || now < skillReadyAt || pendingForm != 0) {
            return false;
        }
        chargeForm = formId;
        kind = Kind.CHARGE;
        lockStart = now;
        // +2: the release packet may arrive a tick after the auto-release limit.
        lockUntil = now + Math.max(1, holdLimitTicks) + 2;
        return true;
    }

    /** The charge ends without a cast (cancel, sword lost). Frees the player at once. */
    public void cancelCharge(long now) {
        if (chargeForm == 0) {
            return;
        }
        chargeForm = 0;
        if (kind == Kind.CHARGE) {
            kind = Kind.NONE;
            lockUntil = Math.min(lockUntil, now);
        }
    }

    /** The buffered form if it may fire now (and forgets it), else 0. */
    public int takeDue(long now) {
        if (pendingForm == 0 || now < skillReadyAt) {
            return 0;
        }
        int form = pendingForm;
        pendingForm = 0;
        return form;
    }

    private boolean rateOk(long now, ActionConfig cfg) {
        int second = (int) Math.floorDiv(now, 20L);
        if (second != rateSecond) {
            rateSecond = second;
            rateCount = 0;
        }
        return ++rateCount <= cfg.maxUseFormPerSecond();
    }

    // ------------------------------------------------------------------ melee

    /**
     * A melee hit. {@code charge} = attack strength 0..1 (the server already
     * added the ping tolerance). Only an allowed hit moves the timers.
     */
    public MeleeResult requestMelee(long now, double charge, ActionConfig cfg) {
        if (locked(now)) {
            return MeleeResult.LOCKED;
        }
        if (now - lastMelee < cfg.meleeMinIntervalTicks()) {
            return MeleeResult.TOO_SOON;
        }
        if (charge + 1.0E-6 < cfg.meleeMinCharge()) {
            return MeleeResult.NOT_CHARGED;
        }
        lastMelee = now;
        skillReadyAt = Math.max(skillReadyAt, now + cfg.meleeRecoveryTicks());
        return MeleeResult.ALLOW;
    }

    // ------------------------------------------------------------------ interrupts

    /** Staggered (perfect-blocked). Returns true if a running skill was cut. */
    public boolean stagger(long now, ActionConfig cfg) {
        // A charge is always broken by a stagger (it is not a committed move yet).
        boolean charging = chargeForm != 0;
        chargeForm = 0;
        if (charging && kind == Kind.CHARGE) {
            kind = Kind.NONE;
            lockUntil = now;
        }
        boolean cut = kind(now) == Kind.SKILL && cfg.staggerInterruptsSkill();
        if (cut) {
            epoch++;
        }
        pendingForm = 0;
        if (cfg.staggerLockTicks() <= 0) {
            if (cut) {
                kind = Kind.NONE;
                lockUntil = now;
                skillReadyAt = now;
            }
            return cut;
        }
        long until = now + cfg.staggerLockTicks();
        if (cut || kind(now) != Kind.SKILL) {
            kind = Kind.STAGGER;
            lockStart = now;
            lockUntil = cut ? until : Math.max(lockUntil, until);
            skillReadyAt = cut ? lockUntil : Math.max(skillReadyAt, lockUntil);
        } else {
            lockUntil = Math.max(lockUntil, until);
            skillReadyAt = Math.max(skillReadyAt, lockUntil);
        }
        return cut;
    }

    /** Death or respawn: drop everything; steps still queued are dropped too. */
    public void reset() {
        epoch++;
        kind = Kind.NONE;
        lockStart = 0;
        lockUntil = 0;
        skillReadyAt = 0;
        pendingForm = 0;
        chargeForm = 0;
    }
}
