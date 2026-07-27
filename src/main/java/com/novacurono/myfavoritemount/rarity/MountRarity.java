package com.novacurono.myfavoritemount.rarity;

import java.util.function.IntFunction;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * A mount whistle's rarity tier - stored per-ItemStack via the MOUNT_RARITY data component (see
 * ModDataComponents), not as a separate item per tier or per mount. Deliberately not reusing/
 * extending vanilla {@link net.minecraft.world.item.Rarity}: its UNCOMMON/RARE colors (yellow/
 * aqua) don't match what was asked for here (green/blue), and those vanilla constants are shared
 * by every other item in the game, so recoloring them would repaint unrelated vanilla items too.
 */
public enum MountRarity implements StringRepresentable {
    COMMON(0, "common", ChatFormatting.WHITE),
    UNCOMMON(1, "uncommon", ChatFormatting.GREEN),
    RARE(2, "rare", ChatFormatting.BLUE),
    EPIC(3, "epic", ChatFormatting.LIGHT_PURPLE);

    public static final Codec<MountRarity> CODEC = StringRepresentable.fromEnum(MountRarity::values);
    public static final IntFunction<MountRarity> BY_ID =
            ByIdMap.continuous(MountRarity::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, MountRarity> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, MountRarity::id);

    private final int id;
    private final String serializedName;
    private final ChatFormatting color;

    MountRarity(int id, String serializedName, ChatFormatting color) {
        this.id = id;
        this.serializedName = serializedName;
        this.color = color;
    }

    public int id() {
        return this.id;
    }

    public ChatFormatting getColor() {
        return this.color;
    }

    public Component getDisplayName() {
        return Component.translatable("rarity.myfavoritemount." + this.serializedName).withStyle(this.color);
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }
}
