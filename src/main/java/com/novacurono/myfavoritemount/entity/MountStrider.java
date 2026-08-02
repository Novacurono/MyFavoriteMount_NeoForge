package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Strider subclass that can actually be steered and jumped by its rider with full WASD control -
 * see MountWolf's class javadoc for the detailed reasoning behind the rider-control hooks and the
 * jump fall-damage fix, both reused here verbatim. Vanilla striders are technically already
 * rideable (see {@code Strider#getControllingPassenger()}/{@code getRiddenInput()}), but only
 * while holding a warped fungus on a stick, with forward-only thrust and no jump - this replaces
 * that entirely with the same direct control every other simple mount in this pack gets, same as
 * {@code MountPig}.
 * <br>
 * {@code getRiddenSpeed()} reapplies vanilla's own {@code isSuffocating()} slowdown (0.35x off
 * lava/not near fire, 0.55x while on lava/near fire - see {@code Strider#getRiddenSpeed()}) on top
 * of the raw MOVEMENT_SPEED attribute: unlike the boost-item requirement (fully bypassed, same as
 * {@code MountPig}'s boost factor), this is authentic strider flavour rather than something
 * blocking control, so it's kept - a strider mount should still only be genuinely fast while
 * actually on lava/near fire, not on land. {@code isSuffocating()}/{@code setSuffocating()}
 * themselves are untouched vanilla logic (ticked from {@code aiStep()}, which this class doesn't
 * override), so they keep updating normally without any extra code here.
 * <br>
 * Used exclusively by MountManager for the "strider" mount; never spawns naturally.
 */
public class MountStrider extends Strider implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountStrider(EntityType<? extends Strider> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Strider.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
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
        // See the class javadoc - this is vanilla Strider's own multiplier, just without the
        // steering.boostFactor() term (no boost item requirement on this mount).
        return (float) (this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (this.isSuffocating() ? 0.35 : 0.55));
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
        // Deliberately unconditional (no isControlledByLocalInstance() guard) - this is the one
        // PlayerRideableJumping callback that runs on the server's own authoritative copy of this
        // entity (see MountWolf's javadoc), which is what checkFallDamage() below needs.
        this.jumpOriginY = this.getY();
    }

    @Override
    public void handleStopJump() {
        // No cosmetic wind-down needed.
    }

    // See MountWolf#checkFallDamage - identical logic, reduces fall damage by however far this
    // landing is above the elevation the current jump started from.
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
