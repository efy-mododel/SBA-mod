package net.hydra.jojomod.entity.visages.mobs;

import net.hydra.jojomod.access.IPlayerEntity;
import net.hydra.jojomod.entity.visages.JojoNPC;
import net.hydra.jojomod.event.index.PowerTypes;
import net.hydra.jojomod.item.ModItems;
import net.hydra.jojomod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * Gyro Zeppeli, master of the Spin.
 * He teaches the Spin technique to worthy students
 * for a modest fee of 20 emeralds.
 */
public class GyroNPC extends JojoNPC {

    /**How many emeralds Gyro demands for teaching the Spin*/
    public static final int TEACH_COST = 20;

    public GyroNPC(EntityType<? extends JojoNPC> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /**
     * Gyro appears in the wild near the great deserts and by the villages.
     * Which biomes he spawns in is configured by the biome modifiers -
     * this only decides whether the spawn attempt itself is allowed.
     */
    public static boolean checkGyroSpawnRules(EntityType<GyroNPC> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWNER || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        return Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    public ItemStack getBasis(){
        if (!getTrueBasis().isEmpty()){
            return getTrueBasis();
        }
        return ModItems.GYRO_MASK.getDefaultInstance();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        //client reacts instantly, the server does the actual deal
        if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            teachSpin(serverPlayer);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    /**Takes 20 emeralds from the player and teaches him the Spin*/
    private void teachSpin(ServerPlayer player) {
        IPlayerEntity ipe = (IPlayerEntity) player;
        if (ipe.sba$hasSpin()) {
            player.displayClientMessage(Component.translatable("message.roundabout.gyro_already_knows"), true);
            return;
        }
        if (player.getAbilities().instabuild) {
            grantSpin(player, ipe);
            return;
        }
        int emeralds = countEmeralds(player);
        if (emeralds < TEACH_COST) {
            player.displayClientMessage(Component.translatable("message.roundabout.gyro_not_enough_emeralds", TEACH_COST), true);
            this.level().playSound(null, this.blockPosition(), ModSounds.IRON_BALL_BOUNCE_EVENT, SoundSource.PLAYERS,
                    1.0F, 0.6F);
            return;
        }
        int remaining = TEACH_COST;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
        grantSpin(player, ipe);
    }

    private int countEmeralds(ServerPlayer player) {
        int emeralds = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                emeralds += stack.getCount();
            }
        }
        return emeralds;
    }

    private void grantSpin(ServerPlayer player, IPlayerEntity ipe) {
        ipe.sba$setSpin(true);
        //switch him to the Spin right away, no penalty for learning it properly
        ((IPlayerEntity) player).roundabout$setPower((byte) PowerTypes.SPIN.ordinal());
        player.displayClientMessage(Component.translatable("message.roundabout.gyro_learned_spin"), true);

        this.level().playSound(null, this.blockPosition(), ModSounds.TUSK_SHOCKWAVE_EVENT, SoundSource.PLAYERS,
                1.2F, 1.05F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.6, 0.9, 0.6, 0.18);
        }
    }
}
