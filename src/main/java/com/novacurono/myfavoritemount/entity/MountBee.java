package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Bee subclass that can actually be steered and flown by its rider in full 3D - vanilla bees
 * have no riding controls at all.
 * <br>
 * Unlike every other mount in this pack, this one needs no custom {@code travel()} override and
 * no jump fall-damage fix to get real flight: {@code Bee} already implements
 * {@link net.minecraft.world.entity.animal.FlyingAnimal}, which vanilla
 * {@code LivingEntity#travel(Vec3)} specifically checks for to use flight-appropriate friction on
 * the vertical axis (the same damping factor as horizontal movement, instead of the fixed 0.98F
 * used for ordinary ground mobs) - and that same method skips gravity entirely whenever
 * {@code isNoGravity()} is true, which the constructor below sets unconditionally (a managed bee
 * mount is never NOT flying for its whole brief lifetime, so there's no "gravity back on" case to
 * handle). Between those two, vanilla's existing ridden-passenger code path already provides
 * genuine 3D flight once fed a 3-axis input vector via {@link #getRiddenInput} - no bespoke
 * physics needed, unlike a fully custom flight implementation would require. {@code Bee} also
 * already overrides {@code checkFallDamage} to a no-op, so no fall-damage fix is needed either.
 * <br>
 * Ascend/descend deliberately do NOT use {@code PlayerRideableJumping} - see MountAxolotl's class
 * javadoc for why (its {@code onPlayerJump} only fires once on key release, not continuously while
 * held). {@link com.novacurono.myfavoritemount.MyFavoriteMountClient} reads the raw jump/dive key
 * state every client tick and calls {@link #setAscending}/{@link #setDescending} directly, exactly
 * like the axolotl and frog mounts.
 * <br>
 * {@code isAngry()} is overridden to always return {@code false}: vanilla Bee's sting-attack goal
 * only ever fires once the bee is angry (see {@code Bee.BeeAttackGoal#canUse()}), which is
 * normally unreachable here anyway (a managed mount is invulnerable and blocked from all
 * interaction, so it can never actually get provoked) - but permanently forcing this false
 * neuters that goal outright anyway for the same reason every other potentially-dangerous mount's
 * AI is (see MountLlama/MountGoat/MountHoglin). This is deliberately NOT done by overriding
 * {@code registerGoals()} to a no-op (the usual pattern for those other mounts): unlike them, Bee
 * caches a direct field reference to one of its own goal instances ({@code beePollinateGoal}, set
 * inside {@code registerGoals()}) and dereferences it unconditionally elsewhere in its own tick
 * logic, so skipping {@code super.registerGoals()} entirely crashes with an NPE the moment that
 * code runs. {@code isAngry()} is a public default method on {@code NeutralMob} (which {@code Bee}
 * implements), so overriding it here is safe and doesn't touch goal registration at all -
 * {@code super.registerGoals()} runs completely unmodified.
 * <br>
 * Used exclusively by MountManager for the "bee" mount; never spawns naturally.
 */
public class MountBee extends Bee {

    private boolean ascending;
    private boolean descending;

    public MountBee(EntityType<? extends Bee> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
    }

    @Override
    public boolean isAngry() {
        // See the class javadoc for why this - not overriding registerGoals() - is how the
        // sting-attack AI is neutered on this managed mount.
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
