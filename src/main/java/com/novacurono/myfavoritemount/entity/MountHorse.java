package com.novacurono.myfavoritemount.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Horse subclass whose only purpose is the jump fall-damage-reduction fix - see MountWolf's
 * class javadoc for the detailed reasoning, and MountCamel's javadoc for why
 * {@code super.handleStartJump()} still has to be called (here it's AbstractHorse's own
 * stand-sliding/jump-sound logic, which Horse doesn't override itself). Riding controls need no
 * custom code at all: vanilla Horse already extends AbstractHorse and fully implements its own
 * steering natively - the existing MixinAbstractHorse (forces isSaddled()=true for managed mounts)
 * is all that's needed to make it controllable, same as the llama/camel mounts.
 * <br>
 * Used exclusively by MountManager for the "horse" mount; never spawns naturally.
 */
public class MountHorse extends Horse {

    private double jumpOriginY = Double.NaN;

    public MountHorse(EntityType<? extends Horse> entityType, Level level) {
        super(entityType, level);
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
