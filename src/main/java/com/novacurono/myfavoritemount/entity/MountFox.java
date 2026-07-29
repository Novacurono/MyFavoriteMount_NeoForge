package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Fox subclass that can actually be steered and jumped by its rider - see MountWolf's javadoc
 * for the detailed reasoning behind the rider-control hooks and the jump fall-damage fix, both
 * reused here verbatim.
 * <br>
 * {@code registerGoals()} is overridden to a no-op: vanilla Fox registers panic/breed/sleep/
 * berry-eating/item-hoarding goals that would otherwise fight the rider's input. Unlike the other
 * goal-based mounts, Fox's predator-hunting targets (chickens/rabbits/fish/turtle eggs) are wired
 * up separately via {@code setTargetGoals()}, called only from {@code finalizeSpawn()} (natural
 * spawning - MountManager creates this mount via {@code EntityType#create()} instead, which never
 * calls it) or from loading persisted NBT - since this is a summoned, never-saved-across-restarts
 * mount in normal use, that path is never hit either.
 * <br>
 * Note: vanilla Fox's {@code aiStep()} unconditionally zeroes the rider's movement input whenever
 * {@code isSleeping()} is true - but that flag is only ever set by the now-disabled SleepGoal (its
 * setter/backing flag are all package-private in vanilla, so this mount can't force it directly
 * even if it wanted to), and this mount is never naturally spawned or reloaded from saved NBT, so
 * it can never end up sleeping in practice.
 * <br>
 * Used exclusively by MountManager for the "fox" mount; never spawns naturally.
 */
public class MountFox extends Fox implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountFox(EntityType<? extends Fox> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Fox.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla panic/breed/
        // sleep/hunting AI must never run on this managed mount.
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
