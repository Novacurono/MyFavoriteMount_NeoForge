package com.novacurono.myfavoritemount.loot;

import com.mojang.serialization.MapCodec;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;
import com.novacurono.myfavoritemount.rarity.MountRarity;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

/**
 * Rolls a random {@link MountRarity} tier and stamps it onto the generated whistle ItemStack via
 * the MOUNT_RARITY data component. Applied as a loot function on the item entry in each mount's
 * {@code inject/<mount>_whistle.json} table, so it only runs on whistles that actually drop (the
 * table's own random_chance condition already gates that).
 */
public record SetMountRarityFunction() implements LootItemFunction {
    public static final MapCodec<SetMountRarityFunction> CODEC = MapCodec.unit(SetMountRarityFunction::new);

    // Same weights for every mount for now: mostly Common, Epic deliberately rare. Public so
    // RaidRewards can roll the same weights for the guaranteed raid-victory ravager whistle,
    // which is handed out directly rather than generated through this loot function.
    public static MountRarity rollRarity(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.02F) {
            return MountRarity.EPIC;
        } else if (roll < 0.10F) {
            return MountRarity.RARE;
        } else if (roll < 0.30F) {
            return MountRarity.UNCOMMON;
        } else {
            return MountRarity.COMMON;
        }
    }

    @Override
    public LootItemFunctionType<SetMountRarityFunction> getType() {
        return ModLootFunctions.SET_MOUNT_RARITY.get();
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        stack.set(ModDataComponents.MOUNT_RARITY.get(), rollRarity(context.getRandom()));
        return stack;
    }
}
