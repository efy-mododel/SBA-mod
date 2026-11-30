package net.hydra.jojomod.item;

import net.hydra.jojomod.entity.projectile.SteelBallEntity;
import net.hydra.jojomod.sound.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Gyro Zeppeli's steel ball.
 * Hold and release to throw it. The ball is never consumed -
 * it drops back to the ground and can be picked up again.
 */
public class SteelBallItem extends Item {

    public static final int THROW_THRESHOLD_TIME = 8;
    public static final float SHOOT_POWER = 2.3F;

    public SteelBallItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        if (livingEntity instanceof Player player) {
            int usedTicks = this.getUseDuration(stack) - timeCharged;
            if (usedTicks >= THROW_THRESHOLD_TIME) {
                if (!level.isClientSide) {
                    SteelBallEntity ball = new SteelBallEntity(level, player);
                    ball.shootFromRotation(player, player.getXRot(), player.getYRot(), -0.5F, SHOOT_POWER, 1.0F);
                    if (usedTicks >= 25) {
                        ball.setCritArrow(true);
                    }
                    level.addFreshEntity(ball);
                    level.playSound(null, ball, ModSounds.TUSK_SPIN_THROW_EVENT, SoundSource.PLAYERS, 1.25F, 0.85F);
                }
                player.awardStat(Stats.ITEM_USED.get(this));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
}
