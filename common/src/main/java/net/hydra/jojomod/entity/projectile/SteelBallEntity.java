package net.hydra.jojomod.entity.projectile;

import net.hydra.jojomod.entity.ModEntities;
import net.hydra.jojomod.event.index.PowerTypes;
import net.hydra.jojomod.event.powers.ModDamageTypes;
import net.hydra.jojomod.item.ModItems;
import net.hydra.jojomod.sound.ModSounds;
import net.hydra.jojomod.util.MainUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Gyro Zeppeli's steel ball.
 * Heavy, spinning throwable that bounces off surfaces a few times.
 * Thrown straight from the steel ball item it drops back as an item when it
 * settles so it can be picked up again; thrown by the Spin ability it vanishes.
 */
public class SteelBallEntity extends AbstractArrow {

    private static final int MAX_BOUNCES = 4;
    private static final int MAX_LIFETIME = 400;

    public SteelBallEntity(EntityType<? extends SteelBallEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public SteelBallEntity(Level level, LivingEntity shooter) {
        super(ModEntities.STEEL_BALL, shooter, level);
        this.pickup = Pickup.DISALLOWED;
    }

    /**Ability throws vanish instead of dropping the item*/
    private boolean abilityThrow = false;
    public void setAbilityThrow(boolean abilityThrow) {
        this.abilityThrow = abilityThrow;
    }

    private int bounceCount = 0;
    private int lifetime = 0;
    /**entities already pierced, so a charged shot never double hits*/
    private final java.util.Set<Integer> piercedIds = new java.util.HashSet<>();

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("AbilityThrow", this.abilityThrow);
        tag.putInt("BounceCount", this.bounceCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.abilityThrow = tag.getBoolean("AbilityThrow");
        this.bounceCount = tag.getInt("BounceCount");
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.STEEL_BALL);
    }

    private void settle() {
        if (!this.level().isClientSide() && !this.abilityThrow) {
            ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(),
                    new ItemStack(ModItems.STEEL_BALL));
            item.setPickUpDelay(8);
            this.level().addFreshEntity(item);
        }
        this.discard();
    }

    @Override
    public void tick() {
        this.inGround = false; //it bounces instead of sticking
        super.tick();
        lifetime++;
        if (!this.level().isClientSide()) {
            if (lifetime > MAX_LIFETIME || bounceCount >= MAX_BOUNCES
                    || (lifetime > 60 && this.getDeltaMovement().lengthSqr() < 0.01)) {
                settle();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        Entity entity = entityHitResult.getEntity();
        if (this.getPierceLevel() > 0) {
            if (piercedIds.contains(entity.getId())) {
                return;
            }
            if (piercedIds.size() >= this.getPierceLevel()) {
                settle();
                return;
            }
            piercedIds.add(entity.getId());
        }
        Entity owner = this.getOwner();
        float power = 7.0F;
        if (owner instanceof Player PE && PowerTypes.getPowerType(PE) == PowerTypes.SPIN.ordinal()) {
            power += 4.0F; //a spin-trained throw hits much harder
        }
        if (this.bounceCount > 0) {
            power += 2.0F; //momentum from the bounce
        }
        DamageSource damageSource = owner == null
                ? ModDamageTypes.of(this.level(), ModDamageTypes.IRON_BALL, this, this)
                : ModDamageTypes.of(this.level(), ModDamageTypes.IRON_BALL, this, owner);
        if (owner instanceof LivingEntity living) {
            living.setLastHurtMob(entity);
        }

        if (entity.hurt(damageSource, power)) {
            this.level().playSound(null, this.blockPosition(), ModSounds.IRON_BALL_IMPACT_EVENT, SoundSource.PLAYERS,
                    2F, (float) (1.03F + Math.random() * 0.2F));
            if (entity instanceof LivingEntity livingEntity) {
                Vec3 between = this.position().subtract(entity.position()).normalize();
                MainUtil.takeKnockback(entity, 3.2F, between.x, -0.15F, between.z);
                MainUtil.makeBleed(livingEntity, 0, 60, owner);
            }
        } else {
            this.level().playSound(null, this.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS,
                    1F, 0.9F + (float) (Math.random() * 0.2F));
        }
        if (this.getPierceLevel() <= 0) {
            settle();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        if (this.level().isClientSide()) {
            return;
        }
        this.level().playSound(null, this.blockPosition(), ModSounds.IRON_BALL_BOUNCE_EVENT, SoundSource.PLAYERS,
                2F, (float) (1.2F / (this.random.nextFloat() * 0.2F + 0.9F)));

        BlockState state = this.level().getBlockState(hitResult.getBlockPos());
        state.onProjectileHit(this.level(), state, hitResult, this);

        if (bounceCount >= MAX_BOUNCES) {
            settle();
            return;
        }
        Vec3 velocity = this.getDeltaMovement();
        Vec3 normal = Vec3.atLowerCornerOf(hitResult.getDirection().getNormal());

        //reflect like a superball, losing energy on every bounce
        this.setDeltaMovement(velocity.subtract(normal.scale(2 * velocity.dot(normal))).scale(0.6));
        this.setPos(hitResult.getLocation().add(normal.scale(0.5)));

        this.inGround = false;
        this.shakeTime = 0;
        bounceCount++;
    }
}
