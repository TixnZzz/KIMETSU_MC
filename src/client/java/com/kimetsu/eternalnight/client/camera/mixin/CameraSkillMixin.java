package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.camera.CameraMath;
import com.kimetsu.eternalnight.client.camera.CameraRig;
import com.kimetsu.eternalnight.client.camera.CameraSettings;
import com.kimetsu.eternalnight.client.camera.SkillCamera;
import com.kimetsu.eternalnight.client.camera.UltSide;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third-person only (vanilla calls {@code getMaxZoom} only for a detached camera):
 * cinematic rig distance and pivot, skill pull-out and lift, ULT side shift, and
 * soft wall handling. Walls still stop the camera through vanilla {@code getMaxZoom}.
 * Player yaw and pitch are never touched, so aim stays at the eyes.
 */
@Mixin(Camera.class)
public abstract class CameraSkillMixin {

    @Shadow private BlockGetter level;
    @Shadow private Entity entity;
    @Shadow private float partialTickTime;
    @Shadow private float xRot;
    @Shadow private float yRot;

    @Unique private float kimetsu$wanted = -1;

    @Shadow public abstract Vec3 getPosition();

    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Unique
    private boolean kimetsu$applies() {
        return entity != null && entity == Minecraft.getInstance().player
                && (CameraSettings.rig() || SkillCamera.isActive());
    }

    @ModifyArg(method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float kimetsu$distance(float vanilla) {
        kimetsu$wanted = -1;
        if (!kimetsu$applies()) {
            return vanilla;
        }
        float pt = partialTickTime;
        // Pivot: above the head (rig) plus the skill lift.
        float lift = CameraRig.pivotLift() + SkillCamera.lift(pt);
        if (lift > 0.01F) {
            kimetsu$shift(new Vec3(0, lift, 0));
        }
        double yaw = Math.toRadians(yRot);
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        // Over the shoulder: the player sits off centre, angled like a third-person action game.
        float shoulder = CameraSettings.shoulder();
        // ULT: shift the pivot to the freer side and turn the view a little back toward the player.
        float ult = SkillCamera.ult(pt);
        if (ult > 0.01F && level != null) {
            int side = UltSide.choose(level, entity, getPosition(), right, CameraMath.ULT_SIDE);
            // The ULT shift takes over from the shoulder offset (no double shift).
            float total = shoulder * (1 - ult) + side * CameraMath.ULT_SIDE * ult;
            kimetsu$shift(right.scale(total));
            setRotation(yRot - side * CameraMath.ULT_YAW * ult, xRot);
        } else if (Math.abs(shoulder) > 0.01F) {
            kimetsu$shift(right.scale(shoulder));
        }
        // vanilla = 4 x entity scale x camera-distance attribute: keep that scale.
        float scale = vanilla / 4F;
        kimetsu$wanted = SkillCamera.distance(pt) * scale;
        return kimetsu$wanted;
    }

    @ModifyExpressionValue(method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float kimetsu$soften(float limited) {
        return kimetsu$wanted > 0 ? CameraRig.smooth(limited, kimetsu$wanted) : limited;
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void kimetsu$record(BlockGetter area, Entity focused, boolean detached, boolean reverse,
                                float partialTick, CallbackInfo ci) {
        if (detached && focused == Minecraft.getInstance().player) {
            CameraRig.cameraAt(getPosition());
        } else {
            CameraRig.firstPerson();
        }
    }

    /** Moves the camera by {@code delta}, stopping 0.3 short of any block. */
    @Unique
    private void kimetsu$shift(Vec3 delta) {
        double len = delta.length();
        if (len < 1.0E-4 || level == null) {
            return;
        }
        Vec3 from = getPosition();
        Vec3 dir = delta.scale(1 / len);
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(len + 0.3)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        double room = hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(from) - 0.3;
        if (room > 0) {
            Vec3 to = from.add(dir.scale(Math.min(len, room)));
            setPosition(to.x, to.y, to.z);
        }
    }
}
