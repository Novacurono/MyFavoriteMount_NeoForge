package com.novacurono.myfavoritemount.network;

import com.novacurono.myfavoritemount.MyFavoriteMount;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent client -> server when the summon keybind is pressed. Carries no data: it simply toggles
 * the sending player's mount (summon if absent, dismount if currently riding it).
 */
public record SummonMountPayload() implements CustomPacketPayload {

    public static final Type<SummonMountPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MyFavoriteMount.MODID, "summon_mount"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SummonMountPayload> STREAM_CODEC =
            StreamCodec.unit(new SummonMountPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
