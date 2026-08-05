package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.Config;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An Axolotl subclass that can actually be steered by its rider, including vertical swim control
 * while submerged - vanilla axolotls have no riding controls at all.
 * <br>
 * Vanilla {@code Axolotl.travel(Vec3)} already applies full 3D relative movement (including the
 * vertical component) while the axolotl is in water, and falls back to normal ground movement on
 * land - so this class only needs to feed it a rider-driven input vector via
 * {@link #getRiddenInput}; the swim physics themselves are untouched vanilla code.
 * <br>
 * Ascend/descend deliberately do NOT use {@code PlayerRideableJumping} (the horse-style
 * hold-to-charge/release-to-jump mechanic): its {@code onPlayerJump} callback only fires once, on
 * key release, with the accumulated charge - not on every tick the key is held - so it can't
 * represent "keep going up for as long as the key is down" at all (that was the cause of a bug
 * where a single space tap made the axolotl rise forever). Instead
 * {@link com.novacurono.myfavoritemount.MyFavoriteMountClient} reads the raw jump/dive key state
 * every client tick and calls {@link #setAscending}/{@link #setDescending} directly. That has to
 * happen on the client's own local copy of this entity, not via a server round-trip: riding
 * physics only run on whichever side controls the rider (see
 * {@link net.minecraft.world.entity.Entity#isControlledByLocalInstance()}).
 * <br>
 * Used exclusively by MountManager for the "axolotl" mount; never spawns naturally.
 * <br>
 * landSpeed/waterSpeed/verticalSpeed are read live from the static Config (not baked into a
 * vanilla Attribute at summon time like health/scale are), so a rarity multiplier for them can't
 * be "applied once" the way it is for attribute-backed stats - it has to be synced per-instance
 * instead, hence the three DATA_*_MULT accessors below (set once by MountManager on summon).
 */
public class MountAxolotl extends Axolotl implements SwimSpeedMount {

    private static final EntityDataAccessor<Float> DATA_LAND_SPEED_MULT =
            SynchedEntityData.defineId(MountAxolotl.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WATER_SPEED_MULT =
            SynchedEntityData.defineId(MountAxolotl.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VERTICAL_SPEED_MULT =
            SynchedEntityData.defineId(MountAxolotl.class, EntityDataSerializers.FLOAT);

    private boolean ascending;
    private boolean descending;

    public MountAxolotl(EntityType<? extends Axolotl> entityType, Level level) {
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
        // near the surface would launch the axolotl into the air instead of just breaching it.
        float vertical = 0.0F;
        if (this.isInWater() && (this.ascending || this.descending)) {
            // getRiddenSpeed() uniformly scales this whole vector by waterSpeed while in water, so
            // pre-scale by verticalSpeed/waterSpeed to end up with an independently configurable
            // vertical speed instead of it being locked to the same magnitude as waterSpeed.
            double waterSpeed = Config.AXOLOTL.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT);
            double verticalSpeed = Config.AXOLOTL.verticalSpeed.get() * this.entityData.get(DATA_VERTICAL_SPEED_MULT);
            double ratio = waterSpeed > 0.0 ? verticalSpeed / waterSpeed : 0.0;
            vertical = (float) (this.ascending ? ratio : -ratio);
        }
        return new Vec3(strafe, vertical, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        // A single MOVEMENT_SPEED value can't work for both regimes: Axolotl.travel() treats it
        // as a direct swim-relative speed in water, but as a walk-speed multiplier on land (where
        // that same magnitude would be absurdly fast) - so land and water use separate config
        // values instead of the shared attribute.
        double speed = this.isInWater()
                ? Config.AXOLOTL.waterSpeed.get() * this.entityData.get(DATA_WATER_SPEED_MULT)
                : Config.AXOLOTL.landSpeed.get() * this.entityData.get(DATA_LAND_SPEED_MULT);
        return (float) speed;
    }
}
