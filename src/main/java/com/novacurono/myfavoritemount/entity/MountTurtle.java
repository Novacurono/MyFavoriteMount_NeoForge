package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.Config;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Turtle subclass that can actually be steered by its rider, including vertical swim control
 * while submerged - vanilla turtles have no riding controls at all. See MountAxolotl's class
 * javadoc for the reasoning behind the rider-control hooks/ascend-descend-via-raw-key-state/
 * SwimSpeedMount pieces, all reused verbatim here.
 * <br>
 * Unlike Axolotl (whose own {@code travel()} override already does the right thing for a ridden
 * mount unmodified), Turtle needs {@code travel(Vec3)} overridden here too, fixing two problems
 * in vanilla {@code Turtle#travel()}'s own water branch: it hardcodes
 * {@code moveRelative(0.1F, travelVector)} instead of using {@code this.getSpeed()}, so
 * {@code Config.TURTLE.waterSpeed} had no effect on it at all; and it never calls
 * {@code calculateEntityAnimation()}, so {@code walkAnimation} (which the swim/paddle animation
 * in {@code TurtleModel} is driven directly by) never advances, making a ridden turtle appear
 * motionless in the water regardless of how fast it's actually moving. This override is
 * vanilla's own body otherwise unchanged (same gentle sink-when-idle drift), just with those two
 * fixes - the {@code isGoingHome()}/{@code getHomePos()} half of vanilla's drift condition is
 * dropped since both are package-private on {@code Turtle} and unreachable from here; a summoned
 * mount never actually goes home anyway, so this only ever simplifies to "drift down slightly
 * whenever there's no target" (already true of every managed mount, since MountManager cancels
 * target-setting for all of them).
 * <br>
 * Turtle keeps its default low landSpeed (see Config.TURTLE) so it's slow and awkward out of
 * water, same "clumsy on land, capable swimmer" feel as the axolotl - requested explicitly for
 * this mount.
 * <br>
 * Used exclusively by MountManager for the "turtle" mount; never spawns naturally.
 */
public class MountTurtle extends Turtle implements SwimSpeedMount {

    private static final EntityDataAccessor<Float> DATA_LAND_SPEED_MULT =
            SynchedEntityData.defineId(MountTurtle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WATER_SPEED_MULT =
            SynchedEntityData.defineId(MountTurtle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VERTICAL_SPEED_MULT =
            SynchedEntityData.defineId(MountTurtle.class, EntityDataSerializers.FLOAT);

    private boolean ascending;
    private boolean descending;

    public MountTurtle(EntityType<? extends Turtle> entityType, Level level) {
        super(entityType, level);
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

    // See the class javadoc - vanilla Turtle's own travel() override, with the hardcoded 0.1F
    // speed replaced by this.getSpeed() (so Config.TURTLE.waterSpeed actually takes effect) and
    // an explicit calculateEntityAnimation() call added (so the paddle animation actually plays).
    // Vanilla's own "if (getTarget() == null) drift down slightly" line is deliberately dropped -
    // that's meant to gently settle an AI-driven turtle towards the seafloor once it has nothing
    // left to swim towards, but a managed mount's getTarget() is unconditionally null (target-
    // setting AI is disabled - see MountManager), so that condition is always true here, sinking a
    // ridden turtle even while its rider is just holding still underwater. Axolotl doesn't have
    // this problem since vanilla Axolotl#travel() never had an equivalent idle-drift line to begin
    // with (see MountAxolotl's own travel(), unmodified from vanilla).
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
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;

        // Only let the rider steer vertically while actually submerged - otherwise holding jump
        // near the surface would launch the turtle into the air instead of just breaching it.
        float vertical = 0.0F;
        if (this.isInWater() && (this.ascending || this.descending)) {
            // getRiddenSpeed() uniformly scales this whole vector by waterSpeed while in water, so
            // pre-scale by verticalSpeed/waterSpeed to end up with an independently configurable
            // vertical speed instead of it being locked to the same magnitude as waterSpeed.
            double waterSpeed = Config.TURTLE.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT);
            double verticalSpeed = Config.TURTLE.verticalSpeed.get() * this.entityData.get(DATA_VERTICAL_SPEED_MULT);
            double ratio = waterSpeed > 0.0 ? verticalSpeed / waterSpeed : 0.0;
            vertical = (float) (this.ascending ? ratio : -ratio);
        }
        return new Vec3(strafe, vertical, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        // A single MOVEMENT_SPEED value can't work for both regimes: Turtle.travel() (really,
        // the generic LivingEntity water branch) treats it as a direct swim-relative speed in
        // water, but as a walk-speed multiplier on land - so land and water use separate config
        // values instead of the shared attribute.
        double speed = this.isInWater()
                ? Config.TURTLE.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT)
                : Config.TURTLE.landSpeed.get() * this.entityData.get(DATA_LAND_SPEED_MULT);
        return (float) speed;
    }
}
