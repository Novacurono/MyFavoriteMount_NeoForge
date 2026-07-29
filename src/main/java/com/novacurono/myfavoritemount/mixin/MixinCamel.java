package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.player.Player;

/**
 * Unlike Horse/Llama, {@code Camel} completely overrides {@code AbstractHorse#openCustomInventoryScreen}
 * with its own body that never calls {@code super} - so MixinAbstractHorse's injection into the
 * AbstractHorse copy of that method is never reached for Camel instances at all, letting its
 * saddle-equip screen leak through for managed camels. This mixin patches Camel's own override the
 * same way, for the same reason (see MixinAbstractHorse's javadoc for why a Player-passenger check
 * is used instead of {@code MountManager.isManagedMount()}, which is always false client-side).
 */
@Mixin(Camel.class)
public abstract class MixinCamel {

    @Inject(method = "openCustomInventoryScreen", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$blockInventoryScreen(Player player, CallbackInfo ci) {
        for (Entity passenger : ((Camel) (Object) this).getPassengers()) {
            if (passenger instanceof Player) {
                ci.cancel();
                return;
            }
        }
    }
}
