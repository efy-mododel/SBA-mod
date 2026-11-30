package net.hydra.jojomod.powers.power_types;

import com.google.common.collect.Lists;
import net.hydra.jojomod.Roundabout;
import net.hydra.jojomod.client.StandIcons;
import net.hydra.jojomod.entity.projectile.SteelBallEntity;
import net.hydra.jojomod.event.AbilityIconInstance;
import net.hydra.jojomod.event.index.PowerIndex;
import net.hydra.jojomod.event.powers.ModDamageTypes;
import net.hydra.jojomod.powers.GeneralPowers;
import net.hydra.jojomod.sound.ModSounds;
import net.hydra.jojomod.stand.powers.elements.PowerContext;
import net.hydra.jojomod.util.MainUtil;
import net.hydra.jojomod.util.S2CPacketUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.joml.Vector2i;

import java.util.List;

/**
 * The Spin, taught by Gyro Zeppeli.
 * A steel ball driven by ferocious rotation.
 * SKILL 1 throws a steel ball, SKILL 1 + crouch throws a piercing charged shot,
 * SKILL 2 releases the golden spin - a burst of rotating force around the user.
 */
public class SpinGeneralPowers extends PunchingGeneralPowers {

    public SpinGeneralPowers(LivingEntity self) {
        super(self);
    }
    public SpinGeneralPowers() {
        super(null);
    }
    @Override
    public GeneralPowers generatePowers(LivingEntity entity){
        return new SpinGeneralPowers(entity);
    }

    public static final byte SPIN_THROW = PowerIndex.POWER_1;
    public static final byte SPIN_THROW_CHARGED = PowerIndex.POWER_1_SNEAK;
    public static final byte GOLDEN_SPIN = PowerIndex.POWER_2;

    public static final int SPIN_THROW_COOLDOWN = 40;
    public static final int SPIN_THROW_CHARGED_COOLDOWN = 120;
    public static final int GOLDEN_SPIN_COOLDOWN = 400;

    @Override
    public Component getPowerName(){
        return Component.translatable("text.roundabout.powers.spin");
    }
    @Override
    public Component getPowerTagName(){
        return Component.translatable("text.roundabout.powers.spin_select");
    }

    @Override
    public void powerActivate(PowerContext context) {
        if (self instanceof Player) {
            switch (context) {
                case SKILL_1_NORMAL -> clientThrow(false);
                case SKILL_1_CROUCH -> clientThrow(true);
                case SKILL_2_NORMAL -> clientGoldenSpin();
                default -> { }
            }
        }
    }

    /**Client-side cooldown check before asking the server to throw*/
    public void clientThrow(boolean charged){
        if (charged) {
            if (!onCooldown(PowerIndex.GENERAL_1_SNEAK)) {
                this.tryPower(SPIN_THROW_CHARGED, true);
            }
        } else {
            if (!onCooldown(PowerIndex.GENERAL_1)) {
                this.tryPower(SPIN_THROW, true);
            }
        }
    }

    public void clientGoldenSpin(){
        if (!onCooldown(PowerIndex.GENERAL_2)) {
            this.tryPower(GOLDEN_SPIN, true);
        }
    }

    @Override
    public float getBrawlPunchStrength(Entity entity){
        if (this.getReducedDamage(entity)){
            return 1.1F;
        }
        return 3.4F;
    }

    @Override
    public boolean setPowerOther(int move, int lastMove) {
        if (move == SPIN_THROW) {
            throwBall(false);
        } else if (move == SPIN_THROW_CHARGED) {
            throwBall(true);
        } else if (move == GOLDEN_SPIN) {
            doGoldenSpin();
        }
        return super.setPowerOther(move, lastMove);
    }

    /**Spawns a spinning steel ball - client asks the server, server does the work*/
    public void throwBall(boolean charged){
        if (self.level().isClientSide()) {
            self.swing(InteractionHand.MAIN_HAND, true);
            tryPowerPacket(charged ? SPIN_THROW_CHARGED : SPIN_THROW);
            return;
        }
        Level level = self.level();
        SteelBallEntity ball = new SteelBallEntity(level, self);
        ball.setAbilityThrow(true);
        float power = charged ? 3.2F : 2.4F;
        ball.shootFromRotation(self, self.getXRot(), self.getYRot(), -0.5F, power, 0.8F);
        if (charged) {
            ball.setPierceLevel((byte) 2);
            ball.setCritArrow(true);
        } else {
            ball.setPierceLevel((byte) 0);
        }

        level.addFreshEntity(ball);
        self.swing(InteractionHand.MAIN_HAND, true);

        syncCooldown(charged ? PowerIndex.GENERAL_1_SNEAK : PowerIndex.GENERAL_1,
                charged ? SPIN_THROW_CHARGED_COOLDOWN : SPIN_THROW_COOLDOWN);

        level.playSound(null, self.blockPosition(), ModSounds.TUSK_SPIN_THROW_EVENT, SoundSource.PLAYERS,
                1.5F, charged ? 0.7F : 0.95F + (float) (Math.random() * 0.15F));
    }

    /**Sets a cooldown on both sides*/
    private void syncCooldown(byte cooldownByte, int cooldown){
        setCooldown(cooldownByte, cooldown);
        if (self instanceof ServerPlayer SP) {
            S2CPacketUtil.sendCooldownSyncPacket(SP, cooldownByte, cooldown);
        }
    }

    /**The golden spin - a burst of rotating force centered on the user*/
    public void doGoldenSpin(){
        if (self.level().isClientSide()) {
            tryPowerPacket(GOLDEN_SPIN);
            return;
        }
        Level level = self.level();
        ServerLevel sl = (ServerLevel) level;
        AABB box = self.getBoundingBox().inflate(6.0, 3.0, 6.0);
        List<Entity> nearby = sl.getEntities(self, box);
        for (Entity entity : nearby) {
            if (entity instanceof LivingEntity LE) {
                Vec3 direction = entity.position().subtract(self.position());
                Vec3 knockDirection;
                if (direction.lengthSqr() < 1.0E-4) {
                    knockDirection = new Vec3(0, 0.3, 1);
                } else {
                    knockDirection = direction.normalize();
                }
                entity.hurt(ModDamageTypes.of(level, ModDamageTypes.MARTIAL_ARTS, self), 16.0F);
                MainUtil.takeKnockback(entity, 1.5F, (float) knockDirection.x, 0.55F, (float) knockDirection.z);
                MainUtil.makeBleed(LE, 0, 80, self);
            }
        }

        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                self.getX(), self.getY() + 1.1, self.getZ(), 55, 1.3, 1.1, 1.3, 0.32);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW,
                self.getX(), self.getY() + 1.1, self.getZ(), 30, 0.9, 0.9, 0.9, 0.25);

        level.playSound(null, self.blockPosition(), ModSounds.TUSK_SHOCKWAVE_EVENT, SoundSource.PLAYERS, 2.0F, 0.8F);

        //a little hop for the caster
        self.setDeltaMovement(self.getDeltaMovement().x, 0.42, self.getDeltaMovement().z);
        self.hurtMarked = true;

        syncCooldown(PowerIndex.GENERAL_2, GOLDEN_SPIN_COOLDOWN);
    }

    @Override
    public List<AbilityIconInstance> drawGUIIcons(GuiGraphics context, float delta, int mouseX, int mouseY, int leftPos, int topPos, byte level, boolean bypas){
        List<AbilityIconInstance> $$1 = Lists.newArrayList();
        $$1.add(drawSingleGUIIcon(context,18,leftPos+20,topPos+80,0, "ability.roundabout.spin_punch",
                "instruction.roundabout.press_attack", StandIcons.SPIN_PUNCH,0,level,bypas));
        $$1.add(drawSingleGUIIcon(context,18,leftPos+20, topPos+99,0, "ability.roundabout.spin_guard",
                "instruction.roundabout.hold_block", StandIcons.SPIN_GUARD,0,level,bypas));
        $$1.add(drawSingleGUIIcon(context,18,leftPos+39,topPos+80,0, "ability.roundabout.spin_throw",
                "instruction.roundabout.press_skill", StandIcons.SPIN_THROW,1,level,bypas));
        $$1.add(drawSingleGUIIcon(context,18,leftPos+39,topPos+99,0, "ability.roundabout.spin_throw_charged",
                "instruction.roundabout.press_skill_crouch", StandIcons.SPIN_THROW_CHARGED,1,level,bypas));
        $$1.add(drawSingleGUIIcon(context,18,leftPos+58,topPos+80,0, "ability.roundabout.golden_spin",
                "instruction.roundabout.press_skill", StandIcons.GOLDEN_SPIN,2,level,bypas));

        return $$1;
    }

    @Override
    public Vector2i getCoords(){
        return new Vector2i(0,0);
    }

    @Override
    public ResourceLocation getSource(){
        return SPIN_HEADER;
    }

    public static final ResourceLocation SPIN_HEADER = new ResourceLocation(Roundabout.MOD_ID,
            "textures/gui/icons/powers/spin/spin_header.png");
}
