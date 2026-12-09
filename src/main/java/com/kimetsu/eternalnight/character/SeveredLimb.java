package com.kimetsu.eternalnight.character;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A cut-off arm (ported from the P6 spike, D-016a/b, plan 8A): flies off the
 * shoulder, tumbles, lands and lies on a growing blood pool for ~30 s, then
 * goes away. Drawn with the owner's own arm and skin. Not saved, cannot be hit.
 */
public class SeveredLimb extends Entity {

    private static final EntityDataAccessor<Integer> SIDE =
            SynchedEntityData.defineId(SeveredLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(SeveredLimb.class, EntityDataSerializers.INT);

    /** Ticks before it is removed (plan: ~30 s). */
    public static final int LIFETIME = 600;

    /** Client: tick it first touched the ground, -1 while flying. */
    public int landedTick = -1;

    /** Client: skin cache filled by the renderer (owner may be gone later). */
    public Object clientSkin;

    public SeveredLimb(EntityType<? extends SeveredLimb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIDE, 0);
        builder.define(OWNER, -1);
    }

    /** 0 = right arm, 1 = left arm. */
    public int side() {
        return entityData.get(SIDE);
    }

    public void setSide(int side) {
        entityData.set(SIDE, side);
    }

    /** Entity id of the player the arm came from. */
    public int ownerId() {
        return entityData.get(OWNER);
    }

    public void setOwnerId(int id) {
        entityData.set(OWNER, id);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement().add(0.0, -0.04, 0.0);
        setDeltaMovement(v);
        move(MoverType.SELF, v);
        float drag = onGround() ? 0.5F : 0.98F;
        setDeltaMovement(getDeltaMovement().multiply(drag, 0.98, drag));
        if (onGround() && landedTick < 0) {
            landedTick = tickCount;
        }
        if (level().isClientSide()) {
            clientBlood();
        } else if (tickCount > LIFETIME) {
            discard();
        }
    }

    private void clientBlood() {
        Level level = level();
        if (landedTick < 0 && tickCount < 40) {
            level.addParticle(new DustParticleOptions(0x9A1020, 1.2F), getX(), getY() + 0.1, getZ(), 0, 0, 0);
            if (tickCount % 2 == 0) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_CONCRETE.defaultBlockState()),
                        getX(), getY() + 0.1, getZ(), 0, 0, 0);
            }
        } else if (tickCount < 120 && tickCount % 6 == 0) {
            level.addParticle(new DustParticleOptions(0x7A0F1E, 0.9F), getX(), getY() + 0.12, getZ(), 0, 0, 0);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
