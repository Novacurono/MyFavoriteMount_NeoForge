package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Rabbit subclass that can actually be steered and jumped by its rider - see MountWolf's javadoc
 * for the detailed reasoning behind the rider-control hooks and the jump fall-damage fix, both
 * reused here verbatim. No swim/dive controls (unlike MountAxolotl/MountFrog) - just a simple
 * ground mount like MountWolf/MountCat/MountFox, only with a much higher default jumpStrength (see
 * Config, matching the frog's jump height) since rabbits are meant to be jumpy.
 * <br>
 * {@code registerGoals()} is overridden to a no-op like every other simple mount, but Rabbit needs
 * an extra note: unlike Wolf/Cat, Rabbit's own hop-based locomotion is NOT purely goal-driven - it
 * uses a dedicated {@code RabbitJumpControl}/{@code RabbitMoveControl} pair that's ticked
 * unconditionally every server AI step regardless of registerGoals(). However, both only ever
 * trigger a hop in response to {@code moveControl.hasWanted()} (i.e. an active goal-issued
 * movement target) or the "killer bunny" targeting branch - neither of which can ever become true
 * with goals disabled and a non-EVIL variant, so the net effect is still fully inert, just via a
 * different mechanism than the other simple mounts. MountManager also never calls
 * {@code setVariant(Variant.EVIL)}, so the killer-bunny attack goals (registered imperatively
 * inside {@code setVariant()}, not {@code registerGoals()}) are never added in the first place.
 * <br>
 * {@code tickRidden()} periodically triggers a small automatic hop (reusing vanilla
 * {@code Rabbit#startJumping()}/{@code #getJumpPower()} unmodified) whenever the rider is actively
 * steering it and it's on the ground - {@code RabbitModel#setupAnim()} poses the legs purely from
 * {@code entity.getJumpCompletion()} (the {@code jumpTicks}/{@code jumpDuration} hop-progress
 * counter {@code startJumping()} resets) and never reads {@code limbSwing}/{@code limbSwingAmount}
 * at all, unlike every walking quadruped model - so without this, a ridden rabbit's legs would
 * stay frozen in their idle pose and it would visibly slide across the ground instead of hopping,
 * regardless of how fast it's actually moving. This only layers a periodic vertical bounce (and
 * the pose animation that comes with it) on top of the normal continuous horizontal travel() this
 * mount already had - it doesn't change movement speed/feel, just how it reads visually while
 * moving. {@link #HOP_COOLDOWN_TICKS} matches {@code Rabbit}'s own default
 * {@code jumpDelayTicks} pacing (10 ticks between hops at a normal, non-panicked pace), and this
 * mechanism is independent of - and takes a back seat to, in any given tick - the separate charged
 * jump-key mechanic below.
 * <br>
 * Used exclusively by MountManager for the "rabbit" mount; never spawns naturally.
 */
public class MountRabbit extends Rabbit implements PlayerRideableJumping {

    // See the class javadoc's tickRidden() paragraph. Started at 10 (vanilla Rabbit's own default
    // jumpDelayTicks pacing), lowered to 4 for noticeably more frequent hops, as requested.
    private static final int HOP_COOLDOWN_TICKS = 4;

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;
    private int hopCooldownTicks;

    public MountRabbit(EntityType<? extends Rabbit> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Rabbit.createAttributes().add(Attributes.JUMP_STRENGTH, 1.4);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla panic/breed/
        // avoid/garden-raiding AI (and, for a stray EVIL variant, attack AI) must never run on this
        // managed mount.
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        // Unconditional, every tick - see the class javadoc: Rabbit's own moveControl keeps
        // snapping yaw toward world origin (0,0,0) in the background even with goals disabled, and
        // this overwrites that stale value before it can ever be observed by anything else.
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
            } else if (this.hopCooldownTicks > 0) {
                this.hopCooldownTicks--;
            } else if (Math.abs(travelVector.x) > 1.0E-5 || Math.abs(travelVector.z) > 1.0E-5) {
                // See the class javadoc - a small automatic locomotion hop, layered on top of the
                // normal continuous travel() this mount already had, purely so RabbitModel's
                // jump-driven pose animation actually plays while it moves.
                this.startJumping();
                Vec3 delta = this.getDeltaMovement();
                this.setDeltaMovement(delta.x, this.getJumpPower(), delta.z);
                this.hasImpulse = true;
                CommonHooks.onLivingJump(this);
                this.hopCooldownTicks = HOP_COOLDOWN_TICKS;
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
    // landing is above the elevation the current jump started from. Matters even more here than
    // for the other mounts, since this mount's jump is meant to go high.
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
