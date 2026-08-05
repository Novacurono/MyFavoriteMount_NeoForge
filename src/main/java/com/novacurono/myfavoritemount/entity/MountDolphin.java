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
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Dolphin subclass that can actually be steered by its rider, including vertical swim control
 * while submerged - vanilla dolphins have no riding controls at all. See MountAxolotl's class
 * javadoc for the reasoning behind the rider-control hooks/ascend-descend-via-raw-key-state/
 * SwimSpeedMount pieces, all reused verbatim here.
 * <br>
 * Unlike Axolotl (whose own {@code travel()} override already does the right thing for a ridden
 * mount unmodified), Dolphin needs {@code travel(Vec3)} overridden here too: vanilla
 * {@code Dolphin#travel()} gates its own fast, gently-sinking water branch on
 * {@code this.isEffectiveAi()} (== {@code !level().isClientSide}) instead of
 * {@code isControlledByLocalInstance()}. That distinction is invisible for a wild, AI-driven
 * dolphin (the server is always both), but wrong for a player-ridden one:
 * {@code isControlledByLocalInstance()} is {@code true} specifically on the RIDER's own client
 * (see {@code Entity#isControlledByLocalInstance()} - it resolves to
 * {@code player.isLocalPlayer()} whenever there's a Player controlling passenger, ignoring
 * {@code isEffectiveAi()} entirely in that case), which is exactly where this movement needs to
 * run - but {@code isEffectiveAi()} is unconditionally {@code false} on every client regardless
 * of riding, so a ridden dolphin's own branch never fires there at all and it falls through to
 * the generic {@code LivingEntity} water branch instead. That branch both throttles horizontal
 * speed to a small hardcoded baseline (it only blends in a custom speed when
 * {@code Attributes.WATER_MOVEMENT_EFFICIENCY > 0}, which Dolphin doesn't have) and applies full
 * gravity every tick (vanilla Dolphin's own branch only adds a tiny constant drift) - exactly
 * "slow and constantly sinking". This override is Dolphin's own {@code travel()} body verbatim,
 * just gated on {@code isControlledByLocalInstance()} instead.
 * <br>
 * Dolphin's default landSpeed (see Config.DOLPHIN) is set to the lowest value the config schema
 * allows - "completely useless on land" as requested - while its default waterSpeed/verticalSpeed
 * are noticeably higher than the axolotl/turtle mounts', reflecting "a good swimmer".
 * <br>
 * {@code tickRidden()} caps how fast the rider's yaw actually turns the mount instead of snapping
 * to it instantly like every other mount - see {@link #MAX_TURN_DEGREES_PER_TICK}'s own javadoc
 * for why that's specifically needed here (high speed + momentum-based turning).
 * <br>
 * The constructor calls {@code setNoAi(true)}. This is the fix for the main reported "jerks from
 * side to side" symptom, and it's needed for a reason specific to Dolphin among all the mounts in
 * this pack: vanilla {@code Dolphin#tick()} (not a goal - unconditional code run every tick,
 * <i>after</i> this tick's rider-driven {@code tickRidden()}/{@code travel()} already ran via
 * {@code aiStep()}) checks {@code if (this.isNoAi()) { ...skip... } else if
 * (!isInWaterRainOrBubble()) { ...decay "moistness", and if onGround(): add a RANDOM
 * horizontal+vertical velocity impulse, set yRot to a RANDOM value, and setOnGround(false)... }}.
 * That's vanilla's "flailing back towards water" behavior for a stranded wild dolphin - completely
 * reasonable there, but on a *ridden* dolphin it fires every single tick it's out of water and
 * touching ground (exactly where a "useless on land" mount spends its time) and immediately
 * overwrites this tick's correct rider-set rotation/velocity with a random one, which is what
 * actually reads as constant side-to-side jerking rather than a one-off glitch.
 * {@code isNoAi()} is checked first thing in that same method (skipping the random-flail branch
 * entirely when true), and as a bonus also disables Dolphin's normal goalSelector AI (jumping for
 * fun, chasing away Guardians, following boats, attacking...) from ever fighting the rider for
 * control - the same outcome the rest of this pack's mounts get via a {@code registerGoals()} or
 * {@code customServerAiStep()} no-op, just reached differently here since those don't touch
 * {@code tick()}'s own hardcoded logic.
 * <br>
 * Used exclusively by MountManager for the "dolphin" mount; never spawns naturally.
 */
public class MountDolphin extends Dolphin implements SwimSpeedMount {

    // Every other mount in this pack snaps yRot straight to the rider's own yaw every tick with
    // no cap, which works fine at their walking-ish speeds - but Dolphin's water speed is high
    // enough (see Config.DOLPHIN) that an instant, uncapped facing change combined with the
    // momentum-based physics in travel() below (each tick ADDS a new impulse in whatever
    // direction it's currently facing to the existing, still-decaying velocity, rather than
    // setting velocity outright) made quick rider turns visibly jerk the whole mount sideways -
    // the newly-added impulse and the still-decaying old-direction momentum pull it two different
    // ways for a tick or two. Capping the turn rate keeps consecutive ticks' impulses closely
    // aligned, which fixes that without touching movement speed at all.
    private static final float MAX_TURN_DEGREES_PER_TICK = 15.0F;

    private static final EntityDataAccessor<Float> DATA_LAND_SPEED_MULT =
            SynchedEntityData.defineId(MountDolphin.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WATER_SPEED_MULT =
            SynchedEntityData.defineId(MountDolphin.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VERTICAL_SPEED_MULT =
            SynchedEntityData.defineId(MountDolphin.class, EntityDataSerializers.FLOAT);

    private boolean ascending;
    private boolean descending;

    public MountDolphin(EntityType<? extends Dolphin> entityType, Level level) {
        super(entityType, level);
        // See the class javadoc - stops vanilla Dolphin.tick()'s random out-of-water "flail
        // towards water" behavior (the actual jerking cause) and Dolphin's own goal AI, both of
        // which would otherwise fight the rider for control.
        this.setNoAi(true);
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

    // See the class javadoc - vanilla Dolphin's own travel() override, just gated on
    // isControlledByLocalInstance() instead of isEffectiveAi() so it actually runs on the
    // rider's own client. Vanilla's own "if (getTarget() == null) drift down slightly" line is
    // deliberately dropped - that's meant to gently settle an AI-driven dolphin towards the
    // seafloor once it has nothing left to swim towards, but a managed mount's getTarget() is
    // unconditionally null (target-setting AI is disabled - see MountManager), so that condition
    // is always true here, sinking a ridden dolphin even while its rider is just holding still
    // underwater. Axolotl doesn't have this problem since vanilla Axolotl#travel() never had an
    // equivalent idle-drift line to begin with (see MountAxolotl's own travel(), unmodified from
    // vanilla).
    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        // See MAX_TURN_DEGREES_PER_TICK's javadoc - capped, not snapped straight to the rider's
        // yaw like every other mount's tickRidden().
        float yRot = Mth.approachDegrees(this.getYRot(), player.getYRot(), MAX_TURN_DEGREES_PER_TICK);
        this.setRot(yRot, player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;

        // Only let the rider steer vertically while actually submerged - otherwise holding jump
        // near the surface would launch the dolphin into the air instead of just breaching it.
        float vertical = 0.0F;
        if (this.isInWater() && (this.ascending || this.descending)) {
            // getRiddenSpeed() uniformly scales this whole vector by waterSpeed while in water, so
            // pre-scale by verticalSpeed/waterSpeed to end up with an independently configurable
            // vertical speed instead of it being locked to the same magnitude as waterSpeed.
            double waterSpeed = Config.DOLPHIN.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT);
            double verticalSpeed = Config.DOLPHIN.verticalSpeed.get() * this.entityData.get(DATA_VERTICAL_SPEED_MULT);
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
                ? Config.DOLPHIN.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT)
                : Config.DOLPHIN.landSpeed.get() * this.entityData.get(DATA_LAND_SPEED_MULT);
        return (float) speed;
    }
}
