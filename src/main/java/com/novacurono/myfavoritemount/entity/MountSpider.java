package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Spider subclass that can actually be steered and jumped by its rider - see MountWolf's class
 * javadoc for the detailed reasoning behind the rider-control hooks and the jump fall-damage fix,
 * both reused here verbatim.
 * <br>
 * Wall-climbing needs one small fix on top of vanilla's own mechanism. {@code Spider.tick()} only
 * updates its synced climbing flag ({@code setClimbing(horizontalCollision)}) when
 * {@code !level().isClientSide} - reasonable for a wild, AI-driven spider (the server is always
 * the authority that runs its {@code travel()} physics), but wrong for a player-ridden one: riding
 * physics run on whichever side is {@link net.minecraft.world.entity.Entity#isControlledByLocalInstance()}
 * - the RIDER's own client, not the server (see MountAxolotl's class javadoc for the fuller
 * explanation of that split) - so the server-only-updated flag is exactly backwards for this case:
 * the client computing {@code travel()} (and therefore needing an up-to-date
 * {@code onClimbable()}) never gets to set it locally, and only sees it via laggy network sync of
 * a value the server barely even computes correctly for a vehicle it isn't simulating physics for.
 * {@code tick()} is overridden here to also update the flag directly whenever this instance is
 * locally controlled, so the client that actually needs it has an accurate value with no sync
 * delay - the vanilla server-side branch is left untouched (still runs via {@code super.tick()}).
 * <br>
 * {@code registerGoals()} is overridden to a no-op: unlike Bee, no goal instance Spider registers
 * is cached to a field dereferenced elsewhere (confirmed by decompiled source review before
 * writing this), so skipping {@code super.registerGoals()} entirely is safe - it disables the
 * attack/targeting AI so this managed mount can never autonomously attack the rider or bystanders,
 * same reasoning as MountLlama/MountGoat/MountHoglin.
 * <br>
 * {@code shouldDespawnInPeaceful()} is forced to false: vanilla {@code Monster} (which Spider
 * extends) defaults this to true, which would otherwise despawn this managed mount out from under
 * its rider the moment the world's difficulty is set to Peaceful - see MountGhast's class javadoc
 * for the fuller explanation of this fix.
 * <br>
 * Used exclusively by MountManager for the "spider" mount; never spawns naturally.
 */
public class MountSpider extends Spider implements PlayerRideableJumping {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountSpider(EntityType<? extends Spider> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla attack/
        // targeting AI must never run on this managed mount.
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isControlledByLocalInstance()) {
            this.setClimbing(this.horizontalCollision);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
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
