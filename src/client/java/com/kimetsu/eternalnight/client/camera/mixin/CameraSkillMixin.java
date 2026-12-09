package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.client.camera.SkillCamera;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Third-person only: scales the zoom-out distance and lifts the camera.
 * The distance goes through vanilla {@code getMaxZoom}, so walls still stop it.
 */
@Mixin(Camera.class)
public abstract class CameraSkillMixin {

    @Shadow private BlockGetter level;
    @Shadow private Entity entity;
    @Shadow private float partialTickTime;

    @Shadow public abstract Vec3 getPosition();

    @Shadow protected abstract void setPosition(double x, double y, double z);

    @ModifyArg(method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float kimetsu$skillDistance(float distance) {
        if (!SkillCamera.isActive() || entity == null || entity != Minecraft.getInstance().player) {
            return distance;
        }
        float lift = SkillCamera.lift(partialTickTime);
        if (lift > 0.01F && level != null) {
            Vec3 from = getPosition();
            BlockHitResult hit = level.clip(new ClipContext(from, from.add(0, lift + 0.3, 0),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
            double room = hit.getType() == HitResult.Type.MISS ? lift : hit.getLocation().distanceTo(from) - 0.3;
            if (room > 0) {
                setPosition(from.x, from.y + Math.min(lift, room), from.z);
            }
        }
        return distance * SkillCamera.distance(partialTickTime);
    }
}
