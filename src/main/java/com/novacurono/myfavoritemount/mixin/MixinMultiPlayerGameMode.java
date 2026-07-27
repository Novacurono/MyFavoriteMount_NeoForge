package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.novacurono.myfavoritemount.mount.MountManager;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;

/**
 * Vanilla's inventory keybind (E) doesn't just always open the player's own inventory: the client
 * checks {@code isServerControlledInventory()} first, which is true whenever the ridden vehicle
 * implements {@link net.minecraft.world.entity.HasCustomInventoryScreen} - true for every
 * {@code AbstractHorse}, including our managed horse mount - and if so sends a
 * "open vehicle inventory" request to the server instead of opening the player's own inventory
 * locally. Since MixinAbstractHorse blocks that vehicle-inventory screen outright (to close the
 * old saddle-duplication exploit), riding the horse mount silently ate the E key entirely instead
 * of falling back to the player's own inventory - unlike the wolf/panda/frog mounts, which aren't
 * AbstractHorse subclasses and were never treated as "server controlled" in the first place. This
 * makes the managed horse mount specifically report "not server controlled" too, so E opens the
 * player's own inventory exactly like it does on the other mounts.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinMultiPlayerGameMode {

    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$skipServerControlledInventory(CallbackInfoReturnable<Boolean> cir) {
        var player = Minecraft.getInstance().player;
        if (player != null && MountManager.isManagedMount(player.getVehicle())) {
            cir.setReturnValue(false);
        }
    }
}
