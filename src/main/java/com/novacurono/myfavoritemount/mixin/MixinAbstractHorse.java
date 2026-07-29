package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * Managed mounts (see MountManager) never carry a real saddle ItemStack: player control only
 * requires {@link AbstractHorse#isSaddled()} to report true, so we force that for managed mounts
 * instead of putting an item in their inventory. This closes off the horse-inventory duplication
 * exploit (e.g. pressing the "open vehicle inventory" key while riding) at the source, since there
 * is never an actual item to take out even if the inventory screen were opened.
 * <br>
 * Deliberately NOT using {@code MountManager.isManagedMount()} here (as an earlier version of this
 * mixin did): {@code isSaddled()} is called client-side too - it gates
 * {@code AbstractHorse#getControllingPassenger()}, which the RIDER's own client needs locally to
 * know it actually has movement control, and it gates the vanilla saddle render layer for anyone
 * watching. {@code MountManager}'s {@code ACTIVE_MOUNTS} map only ever gets populated server-side
 * (from the summon key's network handler), so on every client it's permanently empty - a
 * client-side check against it silently never matches, which was breaking steering and saddle
 * rendering entirely for the horse/llama/camel mounts specifically (the only ones that rely on
 * vanilla's isSaddled()-gated control path rather than a custom getControllingPassenger()
 * override). Checking for a Player passenger instead works identically on both sides, since
 * passenger/vehicle state is synced to every client.
 * <br>
 * Known trade-off: this also affects a genuinely player-saddled wild horse/llama/camel (not one of
 * ours), since there's no client-visible way to tell them apart without adding real network sync.
 * In practice this is harmless for {@code isSaddled()} (already true there anyway) and only matters
 * for {@code openCustomInventoryScreen()}, where a player riding their own real horse would no
 * longer be able to open its inventory while mounted - an acceptable, narrow trade-off against
 * actually fixing the mod's own mounts.
 */
@Mixin(AbstractHorse.class)
public abstract class MixinAbstractHorse {

    @Inject(method = "isSaddled", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$forceSaddled(CallbackInfoReturnable<Boolean> cir) {
        if (myfavoritemount$hasPlayerPassenger()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "openCustomInventoryScreen", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$blockInventoryScreen(Player player, CallbackInfo ci) {
        if (myfavoritemount$hasPlayerPassenger()) {
            ci.cancel();
        }
    }

    private boolean myfavoritemount$hasPlayerPassenger() {
        for (Entity passenger : ((AbstractHorse) (Object) this).getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }
}
