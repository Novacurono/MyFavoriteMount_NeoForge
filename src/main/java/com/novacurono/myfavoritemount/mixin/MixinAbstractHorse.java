package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.novacurono.myfavoritemount.mount.MountManager;

import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * Managed mounts (see MountManager) never carry a real saddle ItemStack: player control only
 * requires {@link AbstractHorse#isSaddled()} to report true, so we force that for managed mounts
 * instead of putting an item in their inventory. This closes off the horse-inventory duplication
 * exploit (e.g. pressing the "open vehicle inventory" key while riding) at the source, since there
 * is never an actual item to take out even if the inventory screen were opened.
 */
@Mixin(AbstractHorse.class)
public abstract class MixinAbstractHorse {

    @Inject(method = "isSaddled", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$forceSaddled(CallbackInfoReturnable<Boolean> cir) {
        if (MountManager.isManagedMount((AbstractHorse) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "openCustomInventoryScreen", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$blockInventoryScreen(Player player, CallbackInfo ci) {
        if (MountManager.isManagedMount((AbstractHorse) (Object) this)) {
            ci.cancel();
        }
    }
}
