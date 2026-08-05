package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Ghast subclass that can actually be steered and flown by its rider in full 3D - vanilla
 * ghasts have no riding controls at all.
 * <br>
 * Unlike {@link MountBee} (which reuses {@code LivingEntity#travel()}'s FlyingAnimal-aware branch
 * plus {@code setNoGravity(true)}), {@code Ghast} extends {@code FlyingMob}, which overrides
 * {@code travel(Vec3)} completely with its own physics that never apply gravity at all in the
 * first place (no {@code isNoGravity()} check involved) - so this class doesn't need
 * {@code setNoGravity()} or to implement {@code FlyingAnimal}; feeding a 3-axis input vector via
 * {@link #getRiddenInput} through that inherited {@code travel()} override is already everything
 * flight needs, exactly the same as every ground mount just feeds its own {@code travel()}.
 * <br>
 * {@code createAttributes()} adds {@code Attributes.MOVEMENT_SPEED}, which vanilla Ghast doesn't
 * have at all (it moves entirely via goal-driven AI, never a rider-controlled speed value) - see
 * {@link #getRiddenSpeed}.
 * <br>
 * {@code travel(Vec3)} is overridden too: {@code FlyingMob#travel()} (inherited otherwise) already
 * gates correctly on {@code isControlledByLocalInstance()}, but its airborne-and-not-on-ground
 * branch - the one that actually matters here, since a ridden ghast spends essentially all its
 * time in that branch - calls {@code moveRelative(0.02F, travelVector)} with a hardcoded constant
 * instead of {@code this.getSpeed()}, so {@code Config.GHAST.speed} (and its rarity multiplier)
 * had literally zero effect on how fast this mount actually flew - the same category of bug fixed
 * in MountDolphin/MountTurtle/MountPufferfish, just living in {@code FlyingMob} instead of an
 * aquatic superclass this time.
 * <br>
 * Naively substituting {@code this.getSpeed()} straight in for that {@code 0.02F} (the first thing
 * tried) produced absurdly fast flight even at a perfectly ordinary ground-mount-style speed like
 * 0.3 - because unlike this same method's on-ground branch (which multiplies its motionScale by a
 * {@code f1} correction factor derived from the ground friction specifically to cancel out the
 * amplification below), the airborne branch's {@code setDeltaMovement(...scale(f))} decay
 * (f = 0.91, applied every tick after every {@code moveRelative()} impulse) has no such
 * compensation - each tick's impulse keeps compounding against only a 9% loss, so the terminal
 * (steady-state) speed of a repeated impulse-then-decay sequence settles at
 * {@code impulse * f / (1 - f)}, i.e. roughly 10x the impulse itself for f = 0.91. Solving that
 * relation for the impulse that makes terminal speed equal {@code this.getSpeed()} directly (so
 * the configured value means approximately the same thing - "blocks/tick" - as it does for every
 * ground mount) gives {@link #AIR_SPEED_CORRECTION} = (1 - f) / f, applied as a multiplier on
 * {@code this.getSpeed()} below.
 * <br>
 * Otherwise this override is {@code FlyingMob#travel()}'s body unchanged; the water/lava/on-ground
 * branches are untouched (Ghast is meant to fly, so those see negligible use on a ridden one).
 * <br>
 * Ascend/descend deliberately do NOT use {@code PlayerRideableJumping} - see MountAxolotl's class
 * javadoc for why. {@link com.novacurono.myfavoritemount.MyFavoriteMountClient} reads the raw
 * jump/dive key state every client tick and calls {@link #setAscending}/{@link #setDescending}
 * directly, exactly like the axolotl/frog/bee mounts.
 * <br>
 * {@code registerGoals()} is overridden to a no-op: unlike Bee, none of Ghast's goals cache a
 * direct field reference dereferenced elsewhere in its own code (confirmed by decompiled source
 * review before writing this), so skipping {@code super.registerGoals()} entirely is safe here -
 * it disables both the autonomous float-around wandering (irrelevant/unwanted on a
 * rider-controlled mount) and the fireball attack, whose {@code GhastShootFireballGoal} only ever
 * fires at a target set by the targetSelector's {@code NearestAttackableTargetGoal} - which never
 * runs either, since it's registered in this same method. Same reasoning as
 * MountLlama/MountGoat/MountHoglin.
 * <br>
 * Used exclusively by MountManager for the "ghast" mount; never spawns naturally.
 */
public class MountGhast extends Ghast {

    // See the class javadoc's travel() paragraph - cancels the airborne branch's own 0.91 decay
    // amplification so this.getSpeed() maps to roughly its own value in actual blocks/tick,
    // instead of ~10x that.
    private static final float AIR_FRICTION = 0.91F;
    private static final float AIR_SPEED_CORRECTION = (1.0F - AIR_FRICTION) / AIR_FRICTION;

    private boolean ascending;
    private boolean descending;

    public MountGhast(EntityType<? extends Ghast> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Ghast.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla float-around/
        // fireball AI must never run on this managed mount.
    }

    // Vanilla Ghast overrides this to true (hostile mobs are removed on Peaceful difficulty via
    // Mob#checkDespawn()) - a managed mount must never auto-despawn out from under its rider
    // regardless of difficulty, so this forces it back to Mob's own default of false.
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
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

    // See the class javadoc - vanilla FlyingMob's own travel() override, with the airborne branch's
    // hardcoded 0.02F replaced by this.getSpeed() so Config.GHAST.speed actually takes effect.
    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance()) {
            if (this.isInWater()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.8F));
            } else if (this.isInLava()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
            } else {
                BlockPos ground = getBlockPosBelowThatAffectsMyMovement();
                float f = AIR_FRICTION;
                if (this.onGround()) {
                    f = this.level().getBlockState(ground).getFriction(this.level(), ground, this) * AIR_FRICTION;
                }

                float f1 = 0.16277137F / (f * f * f);
                f = AIR_FRICTION;
                if (this.onGround()) {
                    f = this.level().getBlockState(ground).getFriction(this.level(), ground, this) * AIR_FRICTION;
                }

                this.moveRelative(this.onGround() ? 0.1F * f1 : this.getSpeed() * AIR_SPEED_CORRECTION, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale((double) f));
            }
        }

        this.calculateEntityAnimation(false);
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

        float vertical = 0.0F;
        if (this.ascending != this.descending) {
            vertical = this.ascending ? 1.0F : -1.0F;
        }
        return new Vec3(strafe, vertical, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }
}
