package com.novacurono.myfavoritemount.network;

import com.novacurono.myfavoritemount.MyFavoriteMount;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent client -> server when the open-mount-storage keybind is pressed. Carries no data: the
 * server already knows which mount (if any) is currently ridden by the sending player.
 * <br>
 * A dedicated keybind is used instead of right-click-to-interact because a player can never
 * actually target the entity they are riding with a raycast - their eye position sits at (or
 * past) the mount's own hitbox, so a normal interact click never lands on it while mounted.
 */
public record OpenMountInventoryPayload() implements CustomPacketPayload {

    public static final Type<OpenMountInventoryPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MyFavoriteMount.MODID, "open_mount_inventory"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMountInventoryPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenMountInventoryPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
