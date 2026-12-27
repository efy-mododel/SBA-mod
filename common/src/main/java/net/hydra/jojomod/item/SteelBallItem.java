package net.hydra.jojomod.item;

import net.hydra.jojomod.client.ClientUtil;
import net.hydra.jojomod.entity.projectile.IronBallEntity;
import net.hydra.jojomod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Steel ball. Three right-clicks in quick succession launch it.
 * Sneak + right-click opens the Gyro dialogue window (client only).
 */
public class SteelBallItem extends Item {
    public static final int PRESSES_TO_LAUNCH = 3;
    /** Presses further apart than this many ticks start the count over. */
    public static final int PRESS_WINDOW_TICKS = 30;
    public static final int LAUNCH_COOLDOWN_TICKS = 20;
    private static final String TAG_PRESSES = "steelBallPresses";
    private static final String TAG_LAST_PRESS = "steelBallLastPress";

    public SteelBallItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                ClientUtil.openGyroDialogueScreen();
            }
            return InteractionResultHolder.success(stack);
        }
        if (player.isShiftKeyDown() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }

        var tag = stack.getOrCreateTag();
        long now = level.getGameTime();
        int presses = tag.getInt(TAG_PRESSES);
        if (now - tag.getLong(TAG_LAST_PRESS) > PRESS_WINDOW_TICKS) {
            presses = 0;
        }
        presses++;

        if (presses >= PRESSES_TO_LAUNCH) {
            tag.putInt(TAG_PRESSES, 0);
            launch(level, player);
            player.getCooldowns().addCooldown(this, LAUNCH_COOLDOWN_TICKS);
        } else {
            tag.putInt(TAG_PRESSES, presses);
            tag.putLong(TAG_LAST_PRESS, now);
            if (player instanceof ServerPlayer) {
                player.displayClientMessage(Component.translatable(
                        "item.roundabout.steel_ball.charge", presses, PRESSES_TO_LAUNCH), true);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.IRON_BALL_BOUNCE_EVENT, SoundSource.PLAYERS, 0.6F, 1.0F + 0.2F * presses);
        }
        return InteractionResultHolder.success(stack);
    }

    private void launch(Level level, Player player) {
        IronBallEntity ball = new IronBallEntity(level, player, new ItemStack(this));
        ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.6F, 1.0F);
        level.addFreshEntity(ball);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.IRON_BALL_IMPACT_EVENT, SoundSource.PLAYERS, 1.5F, 0.8F);
    }
}
