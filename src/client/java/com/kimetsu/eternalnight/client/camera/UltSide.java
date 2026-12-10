package com.kimetsu.eternalnight.client.camera;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Picks the ULT shift side once per cast: the side with more room, right on a tie. */
public final class UltSide {

    private UltSide() {
    }

    public static int choose(BlockGetter level, Entity entity, Vec3 pivot, Vec3 right, double want) {
        int side = SkillCamera.ultSide();
        if (side != 0) {
            return side;
        }
        double r = room(level, entity, pivot, right, want + 0.5);
        double l = room(level, entity, pivot, right.scale(-1), want + 0.5);
        side = l > r + 0.25 ? -1 : 1;
        SkillCamera.ultSide(side);
        return side;
    }

    private static double room(BlockGetter level, Entity entity, Vec3 from, Vec3 dir, double len) {
        var hit = level.clip(new ClipContext(from, from.add(dir.scale(len)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(from);
    }
}
