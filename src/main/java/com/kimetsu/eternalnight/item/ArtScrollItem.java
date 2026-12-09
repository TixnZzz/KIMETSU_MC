package com.kimetsu.eternalnight.item;

import com.kimetsu.eternalnight.ability.ArtScrolls;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Art scroll. A learn scroll ({@code art} = water / flame / thread) swaps the
 * player's skill art for its own; the blank scroll ({@code art} = none) forgets it.
 *
 * <p>Two ways to read it: right click with it in hand, or right click it in the
 * inventory (client sends {@link com.kimetsu.eternalnight.ability.ArtScrollPayload}).
 * Both start the same short ritual in {@link ArtScrolls}: clip
 * {@code misc.scroll_use}, element VFX, then the art changes and one scroll is
 * used up (not in creative).</p>
 */
public class ArtScrollItem extends Item {

    private final String art;

    public ArtScrollItem(String art, Properties properties) {
        super(properties);
        this.art = art;
    }

    /** water / flame / thread, or none for the blank scroll. */
    public String art() {
        return art;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            ArtScrolls.begin(serverPlayer, player.getItemInHand(hand));
        }
        // CONSUME: no hand swing, so the scroll clip keeps the arms.
        return InteractionResult.CONSUME;
    }
}
