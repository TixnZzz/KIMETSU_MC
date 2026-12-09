package com.kimetsu.eternalnight.dummy;

import com.mojang.math.Transformation;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Straw training dummy (makiwara). Takes every hit from a player, never dies,
 * never drops loot. Each hit pops a floating damage number; the attacker's
 * action bar and the dummy's name show hit, total and DPS for the current
 * combo (resets after 4 s without hits).
 *
 * <p>Damage is the real final hit: whatever the player's attack (stats,
 * sword, crit, enchantments) or a breathing form deals, minus the armor the
 * dummy wears (none by default). Sneak and punch it with an empty hand to
 * pick it up.</p>
 */
public class TrainingDummy extends LivingEntity {

    public static final String POPUP_TAG = "kimetsu_dummy_popup";

    private static final long COMBO_RESET_TICKS = 80;
    private static final int POPUP_LIFE = 18;

    private record Popup(Display.TextDisplay display, long born, float scale) {
    }

    private final List<Popup> popups = new ArrayList<>();
    private float total;
    private int hits;
    private long firstHitTick = -1;
    private long lastHitTick = -1;
    private boolean cleanedOldPopups;

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
        setCustomName(idleName());
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ------------------------------------------------------------------
    // Damage
    // ------------------------------------------------------------------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard(); // /kill and the void still remove it
            return true;
        }
        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player player)) {
            return false; // fire, fall, mobs: ignored
        }
        if (player.isShiftKeyDown() && source.getDirectEntity() == player && player.getMainHandItem().isEmpty()) {
            pickUp(player);
            return true;
        }

        float dealt = getDamageAfterMagicAbsorb(source, getDamageAfterArmorAbsorb(source, amount));
        record(level, player, dealt);
        level.broadcastDamageEvent(this, source);
        return true;
    }

    private void record(ServerLevel level, Player player, float dealt) {
        long now = level.getGameTime();
        if (lastHitTick < 0 || now - lastHitTick > COMBO_RESET_TICKS) {
            total = 0;
            hits = 0;
            firstHitTick = now;
        }
        total += dealt;
        hits++;
        lastHitTick = now;

        String dps = hits > 1 ? fmt(total / ((now - firstHitTick) / 20.0F)) : "-";
        // Name tag only: the action bar sits under the skill bar while a sword is held.
        setCustomName(Component.literal("DPS " + dps + "  ·  Total " + fmt(total) + "  ·  Hits " + hits)
                .withStyle(ChatFormatting.GOLD));

        spawnPopup(level, player, dealt);
    }

    private void spawnPopup(ServerLevel level, Player player, float dealt) {
        Display.TextDisplay text = EntityType.TEXT_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (text == null) {
            return;
        }
        int color = dealt < 4.0F ? 0xF2E6C8 : (dealt < 8.0F ? 0xFFC83C : 0xFF5A5F);
        text.setText(Component.literal(fmt(dealt)).withStyle(s -> s.withColor(TextColor.fromRgb(color)).withBold(true)));
        text.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        text.setBackgroundColor(0);
        text.setFlags(Display.TextDisplay.FLAG_SHADOW);
        text.addTag(POPUP_TAG);
        // In front of the dummy toward the attacker, at chest height, so the
        // number never sits on the DPS name tag.
        double dx = player.getX() - getX();
        double dz = player.getZ() - getZ();
        double len = Math.max(1.0E-3, Math.sqrt(dx * dx + dz * dz));
        double side = (random.nextDouble() - 0.5) * 0.9;
        double px = getX() + dx / len * 0.55 - dz / len * side;
        double pz = getZ() + dz / len * 0.55 + dx / len * side;
        text.snapTo(px, getY() + 1.05 + random.nextDouble() * 0.25, pz);
        float scale = 0.9F + Math.min(1.0F, dealt / 20.0F) * 0.9F;
        text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                new Vector3f(scale, scale, scale), new Quaternionf()));
        level.addFreshEntity(text);
        popups.add(new Popup(text, level.getGameTime(), scale));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (!cleanedOldPopups) {
            // Popups left behind by an unload mid-animation.
            cleanedOldPopups = true;
            for (Display.TextDisplay old : level.getEntitiesOfClass(Display.TextDisplay.class,
                    getBoundingBox().inflate(3.0), e -> e.getTags().contains(POPUP_TAG))) {
                old.discard();
            }
        }

        long now = level.getGameTime();
        Iterator<Popup> it = popups.iterator();
        while (it.hasNext()) {
            Popup popup = it.next();
            long age = now - popup.born();
            if (age == 1) {
                // Float up and grow a little; the client interpolates it smoothly.
                Display.TextDisplay d = popup.display();
                float s = popup.scale() * 1.15F;
                d.setTransformationInterpolationDelay(0);
                d.setTransformationInterpolationDuration(POPUP_LIFE - 2);
                d.setTransformation(new Transformation(new Vector3f(0, 0.55F, 0), new Quaternionf(),
                        new Vector3f(s, s, s), new Quaternionf()));
            }
            if (age >= POPUP_LIFE || popup.display().isRemoved()) {
                popup.display().discard();
                it.remove();
            }
        }

        if (lastHitTick >= 0 && now - lastHitTick > COMBO_RESET_TICKS) {
            lastHitTick = -1;
            setCustomName(idleName());
        }
        if (getHealth() < getMaxHealth()) {
            setHealth(getMaxHealth());
        }
    }

    private void pickUp(Player player) {
        if (!player.getAbilities().instabuild) {
            ItemStack stack = new ItemStack(KimetsuDummy.ITEM);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        playSound(SoundEvents.ARMOR_STAND_BREAK, 1.0F, 1.0F);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        for (Popup popup : popups) {
            popup.display().discard();
        }
        popups.clear();
        super.remove(reason);
    }

    // ------------------------------------------------------------------
    // Behaviour: a post in the ground
    // ------------------------------------------------------------------

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMOR_STAND_BREAK;
    }

    private static Component idleName() {
        return Component.literal("Training Dummy");
    }

    private static String fmt(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
