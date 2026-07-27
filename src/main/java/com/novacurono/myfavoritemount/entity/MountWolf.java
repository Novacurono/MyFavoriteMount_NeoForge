package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Wolf subclass that can actually be steered and jumped by its rider - vanilla wolves have no
 * riding controls at all. Movement/jump hooks are adapted from {@code AbstractHorse}, since rider
 * control ({@code getControllingPassenger}/{@code getRiddenInput}/{@code getRiddenSpeed}/
 * {@code tickRidden}) is a generic LivingEntity mechanism, not something horses have exclusively.
 * <br>
 * {@code checkFallDamage()} is overridden together with {@code handleStartJump()} so that landing
 * from this mount's own jump doesn't hurt it, while a genuine fall (e.g. walking off a ledge) still
 * does. {@code handleStartJump} is the only one of the three {@link PlayerRideableJumping} callbacks
 * vanilla actually replays on the server's own authoritative copy of a ridden vehicle (in response
 * to {@code ServerboundPlayerCommandPacket.Action.START_RIDING_JUMP}) - {@code onPlayerJump} is
 * client-only, and the jump's {@code setDeltaMovement} impulse itself
 * (in {@code tickRidden}, gated by {@code isControlledByLocalInstance()}) never runs server-side
 * either - so it's the only place that can reliably record "we just jumped" before the server's own
 * {@code checkFallDamage} (fed from the rider's reported vehicle-position deltas) sees the landing.
 * Used exclusively by MountManager for the "dog" mount; never spawns naturally.
 */
public class MountWolf extends Wolf implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountWolf(EntityType<? extends Wolf> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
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
        // Deliberately unconditional (no isControlledByLocalInstance() guard) - this is the one
        // PlayerRideableJumping callback that runs on the server's own authoritative copy of this
        // entity (see class javadoc), which is what checkFallDamage() below needs.
        this.jumpOriginY = this.getY();
    }

    @Override
    public void handleStopJump() {
        // No cosmetic wind-down needed.
    }

    // Reduces (not just cancels) fall damage by however far this landing is above the elevation
    // the current jump started from, so jumping up and coming back down near the takeoff point
    // doesn't hurt, but falling further below it afterward (e.g. off a cliff mid-jump) still does,
    // proportional to that excess. See class javadoc for why handleStartJump is what sets
    // jumpOriginY instead of the jump impulse code in tickRidden.
    // <br>
    // The extra `this.fallDistance > 0.0F` check matters: the very first onGround==true call the
    // server processes after handleStartJump fires is *not* the landing - it's one last "still on
    // the ground" position report from before the jump's upward velocity has actually been
    // integrated into position (there's always a structural one-tick-plus gap between the jump
    // request packet and the mount's own physics tick actually moving it up). Without this guard,
    // that spurious call would consume/clear jumpOriginY before the real landing ever happens,
    // silently disabling the whole reduction on every single jump. fallDistance is still exactly
    // 0 on that spurious call (nothing has accumulated yet), so requiring it to be positive here
    // reliably tells a real landing (after actually falling) apart from that pre-jump report.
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
