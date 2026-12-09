package com.kimetsu.eternalnight.ability;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * One breathing form.
 *
 * <p>A form is pure server logic: validation, cooldown and resource checks happen
 * in {@link AbilityHandler} before {@link #cast} is called. The client only ever
 * sends a form id.</p>
 */
public interface BreathForm {

    /** 1-based id used by the network payload and the form wheel. */
    int id();

    /** Translation key of the display name. */
    String nameKey();

    /** Cooldown applied after a successful cast. */
    int cooldownTicks();

    void cast(ServerLevel level, ServerPlayer player);
}
