package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.Config;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Pufferfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Pufferfish subclass that can actually be steered by its rider, including vertical swim control
 * while submerged - vanilla pufferfish have no riding controls at all. See MountAxolotl's class
 * javadoc for the reasoning behind the rider-control hooks/ascend-descend-via-raw-key-state/
 * SwimSpeedMount pieces, all reused verbatim here. Like MountDolphin (explicitly requested to be
 * built the same way - "purely aquatic, useless on land"), this fixes the exact same category of
 * vanilla bugs found in Dolphin, just in Pufferfish's own superclass, {@code AbstractFish}:
 * <br>
 * {@code AbstractFish#travel()} gates its own water-swimming branch on {@code isEffectiveAi()}
 * (always false on every client, ridden or not) instead of {@code isControlledByLocalInstance()},
 * so on a ridden fish it never runs where needed and falls through to the slow, sinking generic
 * {@code LivingEntity} water branch instead - identical bug to Dolphin's, see MountDolphin's class
 * javadoc for the full explanation. It also hardcodes {@code moveRelative(0.01F, ...)} instead of
 * using {@code this.getSpeed()}, so {@code Config.PUFFERFISH.waterSpeed} would otherwise have no
 * effect, and never calls {@code calculateEntityAnimation()}. {@code travel(Vec3)} below is
 * vanilla's own body, fixed the same three ways as MountDolphin/MountTurtle.
 * <br>
 * {@code aiStep()} is overridden to fix a related but differently-shaped bug: {@code AbstractFish
 * #aiStep()} unconditionally (not gated by {@code isNoAi()} at all, unlike Dolphin's equivalent)
 * checks {@code !isInWater() && onGround() && verticalCollision} at its very top and, if true,
 * launches the fish into the air with a random impulse - vanilla's "flop back towards water"
 * behavior, and exactly the kind of per-tick random corruption of rider-driven movement that made
 * MountDolphin jerk before its own fix. Since this specific check can't be reached through
 * {@code isNoAi()} the way Dolphin's could, it's suppressed more directly: clearing
 * {@code this.verticalCollision} right before calling {@code super.aiStep()} makes that one check
 * see "no collision" for this tick, and the flag gets freshly recomputed from this tick's actual
 * movement further down the same call (inside {@code travel()} above), so this only ever
 * suppresses that one read.
 * <br>
 * The constructor calls {@code setNoAi(true)} (stops Pufferfish's own puff/deflate-toggle goal and
 * AbstractFish's panic/avoid-player/random-swim goals from ever fighting the rider for control -
 * same reasoning as MountDolphin) and locks {@code setPuffState(Pufferfish.STATE_FULL)}, so this
 * mount is always fully inflated as requested; since nothing else ever calls
 * {@code setPuffState()} again (the toggle goal never runs), it stays that way permanently.
 * {@code Pufferfish#getDefaultDimensions()} multiplies the base size by 1.0 at STATE_FULL (0.5/0.7
 * at the smaller states), so locking it here also means Config.PUFFERFISH's scale isn't fighting a
 * second, vanilla-driven size multiplier.
 * <br>
 * {@code tickRidden()} caps the turn rate the same way MountDolphin's does, for the same reason:
 * {@code travel()}'s momentum-based physics (each tick ADDS a steering impulse to the still-
 * decaying existing velocity rather than setting it outright) can make an instant, uncapped facing
 * change visibly jerk the mount on a quick turn.
 * <br>
 * Being permanently at STATE_FULL also means {@code getPuffState() > 0} (vanilla's own sting-on-
 * touch condition) is always true, so without further changes this mount would constantly poison
 * every mob and player that gets near it - see MountManager#onIncomingDamage for how that's
 * suppressed (Pufferfish#touch/#playerTouch are both private, so the fix lives there instead of
 * here).
 * <br>
 * Used exclusively by MountManager for the "pufferfish" mount; never spawns naturally.
 */
public class MountPufferfish extends Pufferfish implements SwimSpeedMount {

    // See the class javadoc's tickRidden() paragraph - same reasoning/value as MountDolphin's.
    private static final float MAX_TURN_DEGREES_PER_TICK = 15.0F;

    private static final EntityDataAccessor<Float> DATA_LAND_SPEED_MULT =
            SynchedEntityData.defineId(MountPufferfish.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WATER_SPEED_MULT =
            SynchedEntityData.defineId(MountPufferfish.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VERTICAL_SPEED_MULT =
            SynchedEntityData.defineId(MountPufferfish.class, EntityDataSerializers.FLOAT);

    private boolean ascending;
    private boolean descending;

    public MountPufferfish(EntityType<? extends Pufferfish> entityType, Level level) {
        super(entityType, level);
        // See the class javadoc for both of these.
        this.setNoAi(true);
        this.setPuffState(Pufferfish.STATE_FULL);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LAND_SPEED_MULT, 1.0F);
        builder.define(DATA_WATER_SPEED_MULT, 1.0F);
        builder.define(DATA_VERTICAL_SPEED_MULT, 1.0F);
    }

    @Override
    public void setSpeedMultipliers(float landSpeedMult, float waterSpeedMult, float verticalSpeedMult) {
        this.entityData.set(DATA_LAND_SPEED_MULT, landSpeedMult);
        this.entityData.set(DATA_WATER_SPEED_MULT, waterSpeedMult);
        this.entityData.set(DATA_VERTICAL_SPEED_MULT, verticalSpeedMult);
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

    // See the class javadoc - suppresses AbstractFish's out-of-water "flop" for this tick only.
    @Override
    public void aiStep() {
        this.verticalCollision = false;
        super.aiStep();
    }

    // See the class javadoc - vanilla AbstractFish's own travel() override, just gated on
    // isControlledByLocalInstance() instead of isEffectiveAi(), using this.getSpeed() instead of a
    // hardcoded constant, and with an explicit calculateEntityAnimation() call added. Vanilla's own
    // "if (getTarget() == null) drift down slightly" line is deliberately dropped - that's meant
    // to gently settle an AI-driven fish towards the seafloor once it has nothing left to swim
    // towards, but a managed mount's getTarget() is unconditionally null (target-setting AI is
    // disabled - see MountManager), so that condition is always true here, sinking a ridden
    // pufferfish even while its rider is just holding still underwater. Axolotl doesn't have this
    // problem since vanilla Axolotl#travel() never had an equivalent idle-drift line to begin with
    // (see MountAxolotl's own travel(), unmodified from vanilla).
    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
            this.calculateEntityAnimation(false);
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        // See MAX_TURN_DEGREES_PER_TICK's javadoc reference above.
        float yRot = Mth.approachDegrees(this.getYRot(), player.getYRot(), MAX_TURN_DEGREES_PER_TICK);
        this.setRot(yRot, player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;

        // Only let the rider steer vertically while actually submerged - otherwise holding jump
        // near the surface would launch the pufferfish into the air instead of just breaching it.
        float vertical = 0.0F;
        if (this.isInWater() && (this.ascending || this.descending)) {
            // getRiddenSpeed() uniformly scales this whole vector by waterSpeed while in water, so
            // pre-scale by verticalSpeed/waterSpeed to end up with an independently configurable
            // vertical speed instead of it being locked to the same magnitude as waterSpeed.
            double waterSpeed = Config.PUFFERFISH.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT);
            double verticalSpeed = Config.PUFFERFISH.verticalSpeed.get() * this.entityData.get(DATA_VERTICAL_SPEED_MULT);
            double ratio = waterSpeed > 0.0 ? verticalSpeed / waterSpeed : 0.0;
            vertical = (float) (this.ascending ? ratio : -ratio);
        }
        return new Vec3(strafe, vertical, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        // A single MOVEMENT_SPEED value can't work for both regimes: the generic LivingEntity
        // water branch treats it as a direct swim-relative speed in water, but as a walk-speed
        // multiplier on land - so land and water use separate config values instead of the
        // shared attribute.
        double speed = this.isInWater()
                ? Config.PUFFERFISH.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT)
                : Config.PUFFERFISH.landSpeed.get() * this.entityData.get(DATA_LAND_SPEED_MULT);
        return (float) speed;
    }
}
