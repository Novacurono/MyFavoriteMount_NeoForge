package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * An Armadillo subclass that can actually be steered and jumped by its rider - see MountWolf's
 * class javadoc for the detailed reasoning behind the rider-control hooks and the jump
 * fall-damage fix, both reused here verbatim.
 * <br>
 * {@code customServerAiStep()} is overridden to a no-op: like Goat/Hoglin, Armadillo has no
 * goalSelector at all - its "roll up when scared" behaviour is Brain-driven, ticked from
 * {@code customServerAiStep()}. Damage-triggered rolling up is already a non-issue for a ridden
 * mount regardless (vanilla's own {@code canStayRolledUp()} excludes passengers/vehicles), but
 * the Brain can also roll it up purely from sensing a nearby threat with no damage involved -
 * disabling the whole step prevents that from ever locking up rider control. This also happens to
 * stop the passive scute-drop timer that also lives in this same method, but that's irrelevant
 * here: this mount never needs to drop its own scute (the whistle's own acquisition hooks into
 * WILD armadillos dropping scutes elsewhere - see the mod's ArmadilloScuteReward class - not this
 * managed one, which is invulnerable and blocked from all interaction anyway).
 * <br>
 * {@code updateWalkAnimation()} is overridden to fix the reported "body shakes side to side while
 * running": vanilla's own {@code ArmadilloAnimation.ARMADILLO_WALK} keyframe animation has a real
 * body ROTATION channel that gently rocks the torso side to side over its 1.4583s loop (up to
 * ±6.89° - a subtle waddle at normal speed) - so the shake isn't a bug in the mount's own code,
 * it's this baked-in rocking motion, played back far faster than vanilla intended. Client-side,
 * {@code ArmadilloModel} drives that playback via {@code HierarchicalModel#animateWalk()}, whose
 * animation-time cursor advances by {@code limbSwing * 50 * 16.5} each frame - 16.5 being by far
 * the highest such multiplier of any Bedrock-animated vanilla mob (Camel 2.0, Sniffer 9.0, Frog
 * 1.5), and {@code limbSwing} accumulates every tick in proportion to actual distance moved
 * (uncapped). A ridden mount sustains continuous near-max-speed movement far more consistently
 * than any wandering AI creature ever does, so it spends far more time at or near that multiplier
 * than a wild armadillo's own intermittent, pathfinding-driven bursts of movement typically do -
 * simply lowering {@code Config.ARMADILLO.speed} (tried first) only linearly softens this, and
 * cutting it enough to visibly help would have made the mount uselessly slow long before the
 * shake became comfortable. Overriding {@code updateWalkAnimation()} instead - scaling down the
 * distance value LivingEntity reports to the animation system by {@link
 * #WALK_ANIMATION_DAMPENING} before forwarding it to the vanilla implementation - throttles the
 * walk-cycle playback rate directly, independently of this mount's actual movement speed, so
 * {@code Config.ARMADILLO.speed} can stay at the standard 0.3 every other simple mount uses.
 * <br>
 * Used exclusively by MountManager for the "armadillo" mount; never spawns naturally.
 */
public class MountArmadillo extends Armadillo implements PlayerRideableJumping {

    // See the class javadoc's updateWalkAnimation() paragraph. Started at 0.2 (still visibly
    // shaky - 0.2 * 16.5 leaves the walk cycle playing back at ~4x real time even before
    // limbSwingAmount saturates), lowered to 0.05 (targets roughly real-time playback instead) to
    // cut it further, as requested.
    private static final float WALK_ANIMATION_DAMPENING = 0.05F;

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    public MountArmadillo(EntityType<? extends Armadillo> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Armadillo.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void customServerAiStep() {
        // Deliberately not calling super - see the class javadoc for why the Brain-driven
        // scared-roll-up AI must never run on this managed mount.
    }

    // See the class javadoc.
    @Override
    protected void updateWalkAnimation(float partialTick) {
        super.updateWalkAnimation(partialTick * WALK_ANIMATION_DAMPENING);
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
