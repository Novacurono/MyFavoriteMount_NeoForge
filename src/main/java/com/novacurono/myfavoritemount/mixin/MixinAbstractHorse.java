package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.novacurono.myfavoritemount.entity.MountCamel;
import com.novacurono.myfavoritemount.entity.MountHorse;
import com.novacurono.myfavoritemount.entity.MountLlama;

import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * Managed mounts (see MountManager) never carry a real saddle ItemStack: player control only
 * requires {@link AbstractHorse#isSaddled()} to report true, so we force that for managed mounts
 * instead of putting an item in their inventory. This closes off the horse-inventory duplication
 * exploit (e.g. pressing the "open vehicle inventory" key while riding) at the source, since there
 * is never an actual item to take out even if the inventory screen were opened.
 * <br>
 * The check is a plain {@code instanceof} against {@link MountHorse}/{@link MountLlama}/
 * {@link MountCamel} - our managed horse-family mounts each have their own dedicated entity class
 * (used for the jump fall-damage fix and, for Llama, disabling the spit attack), so class identity
 * alone is enough to tell a managed mount apart from a genuinely wild/tamed vanilla horse, llama,
 * or camel, with no network sync needed: the client already knows an entity's exact Java class
 * from its EntityType, the same way it knows any other entity's type.
 * <br>
 * This used to be a client-unsafe {@code MountManager.isManagedMount()} check (broken - its backing
 * map is server-only, so it silently never matched on any client), then a "has a Player passenger"
 * heuristic (worked around the sync problem, but over-matched: it also forced isSaddled()=true and
 * blocked the inventory screen on any genuinely player-ridden wild horse/llama/camel, breaking
 * normal taming/saddling). The instanceof check has neither problem.
 */
@Mixin(AbstractHorse.class)
public abstract class MixinAbstractHorse {

    @Inject(method = "isSaddled", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$forceSaddled(CallbackInfoReturnable<Boolean> cir) {
        if (myfavoritemount$isManagedMount()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "openCustomInventoryScreen", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$blockInventoryScreen(Player player, CallbackInfo ci) {
        if (myfavoritemount$isManagedMount()) {
            ci.cancel();
        }
    }

    private boolean myfavoritemount$isManagedMount() {
        Object self = (AbstractHorse) (Object) this;
        return self instanceof MountHorse || self instanceof MountLlama || self instanceof MountCamel;
    }
}
