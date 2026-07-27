package com.novacurono.myfavoritemount.loot;

import com.novacurono.myfavoritemount.MyFavoriteMount;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModLootFunctions {
    public static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, MyFavoriteMount.MODID);

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<SetMountRarityFunction>> SET_MOUNT_RARITY =
            LOOT_FUNCTIONS.register("set_mount_rarity",
                    () -> new LootItemFunctionType<>(SetMountRarityFunction.CODEC));

    private ModLootFunctions() {
    }
}
