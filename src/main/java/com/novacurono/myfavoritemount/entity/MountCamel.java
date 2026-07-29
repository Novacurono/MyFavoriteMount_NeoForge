package com.novacurono.myfavoritemount.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Camel subclass whose only purpose is the jump fall-damage-reduction fix - see MountWolf's
 * class javadoc for the detailed reasoning. Riding/dash controls need no custom code at all:
 * vanilla Camel already extends AbstractHorse and fully implements its own steering and dash
 * mechanic natively - the existing MixinAbstractHorse (forces isSaddled()=true for managed
 * mounts) is all that's needed to make it controllable, same as the horse/llama mounts.
 * <br>
 * {@code handleStartJump()} still calls {@code super.handleStartJump()} (needed for Camel's own
 * dash sound/animation) and just adds the jumpOriginY bookkeeping the fix needs on top.
 * <br>
 * No storage inventory (unlike Ravager/PolarBear/Sniffer) - removed by request; a second rider is
 * still allowed to climb on (see MountManager#tryAddExtraPassenger), matching vanilla Camel's own
 * two-seat support, but there is no inventory left for anyone to interact with either way.
 * <br>
 * Used exclusively by MountManager for the "camel" mount; never spawns naturally.
 */
public class MountCamel extends Camel {

    private double jumpOriginY = Double.NaN;

    public MountCamel(EntityType<? extends Camel> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void handleStartJump(int jumpPower) {
        super.handleStartJump(jumpPower);
        this.jumpOriginY = this.getY();
    }

    // See MountWolf#checkFallDamage - identical logic, reduces fall damage by however far this
    // landing is above the elevation the current dash-jump started from.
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
