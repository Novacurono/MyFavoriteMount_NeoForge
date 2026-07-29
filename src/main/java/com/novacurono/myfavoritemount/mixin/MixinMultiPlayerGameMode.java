package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * Vanilla's inventory keybind (E) doesn't just always open the player's own inventory: the client
 * checks {@code isServerControlledInventory()} first, which is true whenever the ridden vehicle
 * implements {@link net.minecraft.world.entity.HasCustomInventoryScreen} - true for every
 * {@code AbstractHorse}, including our managed horse/llama/camel mounts - and if so sends a
 * "open vehicle inventory" request to the server instead of opening the player's own inventory
 * locally. Since MixinAbstractHorse blocks that vehicle-inventory screen outright (to close the
 * old saddle-duplication exploit), riding one of those mounts would otherwise silently eat the E
 * key entirely instead of falling back to the player's own inventory - unlike the wolf/panda/frog
 * mounts, which aren't AbstractHorse subclasses and were never treated as "server controlled" in
 * the first place. This makes those managed mounts specifically report "not server controlled"
 * too, so E opens the player's own inventory exactly like it does on the other mounts.
 * <br>
 * Deliberately checking {@code instanceof AbstractHorse} here rather than
 * {@code MountManager.isManagedMount()} (as an earlier version of this mixin did) - see
 * MixinAbstractHorse's javadoc for why that check is always false on every client (its backing map
 * is server-only) and silently disabled this fix entirely. If {@code player.getVehicle()} returns
 * a value at all, the local player is by definition already its passenger, so no extra check is
 * needed here the way MixinAbstractHorse needs one for arbitrary (possibly bystander-viewed)
 * horses.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinMultiPlayerGameMode {

    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$skipServerControlledInventory(CallbackInfoReturnable<Boolean> cir) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof AbstractHorse) {
            cir.setReturnValue(false);
        }
    }
}
