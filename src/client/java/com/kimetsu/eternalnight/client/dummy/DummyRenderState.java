package com.kimetsu.eternalnight.client.dummy;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class DummyRenderState extends LivingEntityRenderState {
    /** Hurt ticks left (10 → 0), with partial tick, for the sway. */
    public float hurt;
}
