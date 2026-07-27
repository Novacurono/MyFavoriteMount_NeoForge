package com.novacurono.myfavoritemount.rarity;

import com.novacurono.myfavoritemount.MyFavoriteMount;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MyFavoriteMount.MODID);

    // Which rarity tier a given mount whistle ItemStack rolled - see MountRarity. Persists to NBT
    // and syncs to the client automatically (needed for both the colored name and the tooltip).
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MountRarity>> MOUNT_RARITY =
            DATA_COMPONENT_TYPES.register("mount_rarity", () -> DataComponentType.<MountRarity>builder()
                    .persistent(MountRarity.CODEC)
                    .networkSynchronized(MountRarity.STREAM_CODEC)
                    .build());

    private ModDataComponents() {
    }
}
