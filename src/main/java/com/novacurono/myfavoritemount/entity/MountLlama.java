package com.novacurono.myfavoritemount.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Llama subclass whose only purpose is disabling {@code registerGoals()} - vanilla Llama
 * registers a spit {@code RangedAttackGoal} plus targeting goals ({@code LlamaAttackWolfGoal}/
 * {@code LlamaHurtByTargetGoal}) that don't require movement to fire, so unlike goal-driven
 * movement (which {@code LivingEntity#aiStep()} already routes away from whenever a Player is the
 * controlling passenger), the spit attack can still trigger while a player is riding it - e.g. an
 * untamed wolf wandering within range, or anything that damages the llama.
 * <br>
 * Also carries the jump fall-damage-reduction fix - see MountWolf's class javadoc for the detailed
 * reasoning, and MountCamel's javadoc for why {@code super.handleStartJump()} still has to be
 * called (here it's AbstractHorse's own stand-sliding/jump-sound logic, which Llama doesn't
 * override itself).
 * <br>
 * No other overrides are needed: Llama extends AbstractHorse, so steering already works via the
 * existing MixinAbstractHorse (forces isSaddled()=true for managed mounts), the same as the horse/
 * camel mounts.
 * <br>
 * Used exclusively by MountManager for the "llama" mount; never spawns naturally.
 */
public class MountLlama extends Llama {

    private double jumpOriginY = Double.NaN;

    public MountLlama(EntityType<? extends Llama> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla spit-attack/
        // targeting AI must never run on this managed mount.
    }

    @Override
    public void handleStartJump(int jumpPower) {
        super.handleStartJump(jumpPower);
        this.jumpOriginY = this.getY();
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
