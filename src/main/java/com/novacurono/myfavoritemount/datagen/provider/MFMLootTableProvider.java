package com.novacurono.myfavoritemount.datagen.provider;

import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.datagen.MFMGatherData;
import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class MFMLootTableProvider extends LootTableProvider {

    public MFMLootTableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, Set.of(), List.of(
                new SubProviderEntry(MyChestLoot::new, LootContextParamSets.CHEST)
        ), lookupProvider);
    }

    private static class MyChestLoot implements LootTableSubProvider {
        public MyChestLoot(HolderLookup.Provider registries) {
        }

        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> consumer) {
            add("axolotl_whistle", 0.1F, MyFavoriteMount.AXOLOTL_WHISTLE, consumer);
            add("camel_whistle", 0.03F, MyFavoriteMount.CAMEL_WHISTLE, consumer);
            add("cat_whistle", 0.1F, MyFavoriteMount.CAT_WHISTLE, consumer);
            add("cow_whistle", 0.1F, MyFavoriteMount.COW_WHISTLE, consumer);
            add("dolphin_whistle", 0.03F, MyFavoriteMount.DOLPHIN_WHISTLE, consumer);
            add("frog_whistle", 0.01F, MyFavoriteMount.FROG_WHISTLE, consumer);
            add("ghast_whistle", 0.01F, MyFavoriteMount.GHAST_WHISTLE, consumer);
            add("hoglin_whistle", 0.1F, MyFavoriteMount.HOGLIN_WHISTLE, consumer);
            add("horse_whistle", 0.1F, MyFavoriteMount.HORSE_WHISTLE, consumer);
            add("panda_whistle", 0.1F, MyFavoriteMount.PANDA_WHISTLE, consumer);
            add("pig_whistle", 0.1F, MyFavoriteMount.PIG_WHISTLE, consumer);
            add("polar_bear_whistle", 0.1F, MyFavoriteMount.POLAR_BEAR_WHISTLE, consumer);
            add("pufferfish_whistle", 0.01F, MyFavoriteMount.PUFFERFISH_WHISTLE, consumer);
            add("rabbit_whistle", 0.1F, MyFavoriteMount.RABBIT_WHISTLE, consumer);
            add("ravager_whistle", 0.1F, MyFavoriteMount.RAVAGER_WHISTLE, consumer);
            add("sheep_whistle", 0.1F, MyFavoriteMount.SHEEP_WHISTLE, consumer);
            add("silverfish_whistle", 0.1F, MyFavoriteMount.SILVERFISH_WHISTLE, consumer);
            add("sniffer_whistle", 0.1F, MyFavoriteMount.SNIFFER_WHISTLE, consumer);
            add("spider_whistle", 0.1F, MyFavoriteMount.SPIDER_WHISTLE, consumer);
            add("strider_whistle", 0.01F, MyFavoriteMount.STRIDER_WHISTLE, consumer);
            add("wolf_whistle", 0.1F, MyFavoriteMount.WOLF_WHISTLE, consumer);
        }

        private void add(String path, float chance, ItemLike loot, BiConsumer<ResourceKey<LootTable>, LootTable.Builder> consumer) {
            consumer.accept(
                    ResourceKey.create(Registries.LOOT_TABLE, MFMGatherData.location("inject/" + path)),
                    LootTable.lootTable().withPool(
                            LootPool.lootPool()
                                    .when(LootItemRandomChanceCondition.randomChance(chance))
                                    .add(LootItem.lootTableItem(loot).apply(SetMountRarityFunction::new))
                    )
            );
        }
    }
}