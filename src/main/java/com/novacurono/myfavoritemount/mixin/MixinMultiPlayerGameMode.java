package com.novacurono.myfavoritemount.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.novacurono.myfavoritemount.entity.MountCamel;
import com.novacurono.myfavoritemount.entity.MountHorse;
import com.novacurono.myfavoritemount.entity.MountLlama;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;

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
 * Checking {@code instanceof MountHorse}/{@code MountLlama}/{@code MountCamel} specifically (rather
 * than any {@code AbstractHorse}, as an earlier version of this mixin did) so a genuinely tamed
 * wild horse/llama/camel still opens ITS OWN inventory with E, exactly like vanilla - only our own
 * managed mounts (whose inventory screen MixinAbstractHorse/MixinCamel actually block) need this
 * "fall back to the player's own inventory instead" behaviour. See MixinAbstractHorse's javadoc for
 * why a plain instanceof check is reliable on the client with no network sync needed.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinMultiPlayerGameMode {

    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void myfavoritemount$skipServerControlledInventory(CallbackInfoReturnable<Boolean> cir) {
        var player = Minecraft.getInstance().player;
        Entity vehicle = player != null ? player.getVehicle() : null;
        if (vehicle instanceof MountHorse || vehicle instanceof MountLlama || vehicle instanceof MountCamel) {
            cir.setReturnValue(false);
        }
    }
}
