package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Cat subclass that can actually be steered and jumped by its rider - see MountWolf's javadoc
 * for the detailed reasoning behind the rider-control hooks and the jump fall-damage fix, both
 * reused here verbatim.
 * <br>
 * {@code registerGoals()} is overridden to a no-op: vanilla Cat registers begging/bed-sleeping/
 * owner-following/prey-hunting goals (turtle eggs, rabbits) that would otherwise fight the rider's
 * input. {@code Cat.reassessTameGoals()} also adds an "avoid non-owner players" goal from outside
 * registerGoals() while untamed, but MountManager tames this mount immediately on summon (like
 * MountWolf), so that goal is never re-added once tame. {@code customServerAiStep()}'s
 * crouch/sprint pose logic and {@code tick()}'s purring/lie-down interpolation are both driven
 * entirely by flags that only goals ever set, so they're already inert with goals disabled - no
 * separate override needed for those, unlike Sniffer's Brain-driven AI.
 * <br>
 * Used exclusively by MountManager for the "cat" mount; never spawns naturally.
 */
public class MountCat extends Cat implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountCat(EntityType<? extends Cat> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cat.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla begging/
        // sleeping/hunting AI must never run on this managed mount.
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
