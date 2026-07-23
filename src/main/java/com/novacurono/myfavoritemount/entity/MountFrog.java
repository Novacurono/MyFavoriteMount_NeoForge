package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.Config;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Frog subclass that can actually be steered and jumped by its rider - vanilla frogs have no
 * riding controls at all. Movement/jump hooks mirror MountWolf/MountPanda/AbstractHorse: rider
 * control is a generic LivingEntity mechanism, and the horse-style hold-to-charge/release-to-jump
 * behaviour of {@link PlayerRideableJumping} is exactly what we want here for the land hop.
 * <br>
 * On top of that it also gets an axolotl-style vertical swim control while submerged (hold jump to
 * rise, hold Ctrl to dive) - see {@link MountAxolotl} for why that uses raw per-tick key state
 * from {@link com.novacurono.myfavoritemount.MyFavoriteMountClient} instead of
 * {@link PlayerRideableJumping}. Unlike the axolotl, Frog does not override {@code travel()} with
 * custom physics: vanilla {@code LivingEntity.travel()} already has a generic water-swimming
 * branch that runs {@code moveRelative} with the full 3D {@link #getRiddenInput} vector (including
 * its vertical component) whenever the entity is in water, so feeding a non-zero y here is enough.
 * <br>
 * {@code customServerAiStep()} is overridden to a no-op: vanilla Frog runs a Brain-driven AI
 * (FrogAi) that can independently decide to do its own autonomous long jump at any time, setting
 * {@code Pose.LONG_JUMPING} for the duration (see {@code LongJumpMidJump}, which keeps that pose
 * for as long as {@code !onGround()} holds, up to 100 ticks). A frog floating/swimming in water is
 * never "on ground", so if that AI jump ever starts while submerged the pose - and the jump
 * animation layered on top of it in {@code FrogModel#setupAnim} - gets stuck for seconds, looking
 * like the frog is frozen mid-leap. This is a summoned, fully rider-controlled mount, so the
 * autonomous AI serves no purpose here and is simply disabled outright.
 * <br>
 * {@code tick()} is overridden to keep the vanilla "legs back" water-idle animation
 * ({@code swimIdleAnimationState}) active for the entire time this mount is submerged, not just
 * while stationary - vanilla only plays it while {@code !walkAnimation.isMoving()}, which drops
 * out as soon as the rider steers, making a mounted frog constantly flicker between the idle pose
 * and the paddling walk-cycle while actively swimming.
 * <br>
 * Used exclusively by MountManager for the "frog" mount; never spawns naturally.
 */
public class MountFrog extends Frog implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private boolean ascending;
    private boolean descending;

    public MountFrog(EntityType<? extends Frog> entityType, Level level) {
        super(entityType, level);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    public void setAscending(boolean ascending) {
        this.ascending = ascending;
    }

    public void setDescending(boolean descending) {
        this.descending = descending;
    }

    @Override
    protected void customServerAiStep() {
        // Deliberately not calling super - see the class javadoc for why the vanilla Brain AI
        // (in particular its autonomous long jump) must never run on this managed mount.
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && this.isInWaterOrBubble()) {
            this.swimIdleAnimationState.animateWhen(true, this.tickCount);
        }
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

        if (this.isInWater()) {
            // Vanilla LivingEntity#travel()'s water-swimming branch only blends the
            // MOVEMENT_SPEED attribute in when WATER_MOVEMENT_EFFICIENCY > 0 (frogs have 0), so
            // "speed" has no effect here - waterSpeed/verticalSpeed scale the steering input
            // vector directly instead, independently of land speed.
            double waterSpeed = Config.FROG.waterSpeed.get();
            strafe *= (float) waterSpeed;
            forward *= (float) waterSpeed;

            // Only let the rider steer vertically while actually submerged - otherwise holding
            // jump near the surface would launch the frog into the air instead of just breaching it.
            float vertical = 0.0F;
            if (this.ascending || this.descending) {
                double verticalSpeed = Config.FROG.verticalSpeed.get();
                vertical = (float) (this.ascending ? verticalSpeed : -verticalSpeed);
            }
            return new Vec3(strafe, vertical, forward);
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
        // Actual jump physics run in tickRidden once grounded; nothing to do here.
    }

    @Override
    public void handleStopJump() {
        // No cosmetic wind-down needed.
    }
}
