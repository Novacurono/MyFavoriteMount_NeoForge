package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Goat subclass that can actually be steered and jumped by its rider - see MountWolf's javadoc
 * for the detailed reasoning behind the rider-control hooks and the jump fall-damage fix, both
 * reused here verbatim (Goat, like Wolf/Cat/Fox/Rabbit, has zero native riding controls and no
 * JUMP_STRENGTH attribute of its own - everything has to be built from scratch).
 * <br>
 * {@code customServerAiStep()} is overridden to a no-op instead of {@code registerGoals()}: Goat
 * has no goalSelector/targetSelector goals at all - its ramming and long-jump behaviour is
 * entirely Brain-driven (see {@code GoatAi}), ticked from {@code customServerAiStep()} exactly
 * like {@code MountFrog}/{@code MountSniffer} disable their own Brain AI, and for a more important
 * reason than usual here: the vanilla ram behaviour ({@code RamTarget.tick()}) directly calls
 * {@code hurt()}/{@code knockback()} on whatever living entity it finds nearby - including the
 * rider - completely independently of movement/travel(), so unlike goal-driven pathing (which
 * {@code LivingEntity#aiStep()} already routes away from while ridden) this could otherwise hurt
 * or fling the rider even while they're doing nothing but sitting there.
 * <br>
 * Used exclusively by MountManager for the "goat" mount; never spawns naturally.
 */
public class MountGoat extends Goat implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountGoat(EntityType<? extends Goat> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Goat.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void customServerAiStep() {
        // Deliberately not calling super - see the class javadoc for why the vanilla Brain AI
        // (ramming in particular) must never run on this managed mount.
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();

        if (this.isControlledByLocalInstance() && this.onGround()) {
            this.isJumping = false;

            if (this.playerJumpPendingScale > 0.0F) {
                Vec3 delta = this.getDeltaMovement();
                this.setDeltaMovement(delta.x, this.getJumpPower(this.playerJumpPendingScale), delta.z);
                this.isJumping = true;
                this.hasImpulse = true;
                CommonHooks.onLivingJump(this);
            }
            this.playerJumpPendingScale = 0.0F;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;

        if (forward <= 0.0F) {
            forward *= 0.25F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public boolean canJump() {
        return true;
    }

    @Override
    public void onPlayerJump(int jumpPower) {
        if (jumpPower < 0) {
            jumpPower = 0;
        }
        this.playerJumpPendingScale = jumpPower >= 90 ? 1.0F : 0.4F + 0.4F * jumpPower / 90.0F;
    }

    @Override
    public void handleStartJump(int jumpPower) {
        // Deliberately unconditional (no isControlledByLocalInstance() guard) - see MountWolf's
        // javadoc for why this is the callback that must set jumpOriginY.
        this.jumpOriginY = this.getY();
    }

    @Override
    public void handleStopJump() {
        // No cosmetic wind-down needed.
    }

    // See MountWolf#checkFallDamage - identical logic, reduces fall damage by however far this
    // landing is above the elevation the current jump started from. Goat also has its own flat -10
    // fall-damage reduction baked into calculateFallDamage(), which stacks harmlessly on top.
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (onGround && this.fallDistance > 0.0F && !Double.isNaN(this.jumpOriginY)) {
            double descentBelowJumpOrigin = this.jumpOriginY - this.getY();
            this.fallDistance = (float) Math.max(0.0, Math.min(this.fallDistance, descentBelowJumpOrigin));
            this.jumpOriginY = Double.NaN;
        }
        super.checkFallDamage(y, onGround, state, pos);
    }
}
