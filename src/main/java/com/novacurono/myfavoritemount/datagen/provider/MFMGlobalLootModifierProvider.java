package com.novacurono.myfavoritemount.datagen.provider;

import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.datagen.MFMGatherData;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.AddTableLootModifier;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class MFMGlobalLootModifierProvider extends GlobalLootModifierProvider {

    public MFMGlobalLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, MyFavoriteMount.MODID);
    }

    @Override
    protected void start() {
        this.addTable("axolotl_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/end_city_treasure"),
                mcTable("chests/underwater_ruin_big"),
                mcTable("chests/underwater_ruin_small"),
                mcTable("chests/shipwreck_treasure"),
                mcTable("chests/shipwreck_supply"),
                mcTable("chests/shipwreck_map"),
                mcTable("chests/buried_treasure")
        ).build());
        this.addTable("camel_whistle_loot", AnyOfCondition.anyOf(
                mcTable("archaeology/desert_pyramid"),
                mcTable("archaeology/desert_well")
        ).build());
        this.addTable("cat_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/village/village_armorer"),
                mcTable("chests/village/village_butcher"),
                mcTable("chests/village/village_cartographer"),
                mcTable("chests/village/village_desert_house"),
                mcTable("chests/village/village_fisher"),
                mcTable("chests/village/village_fletcher"),
                mcTable("chests/village/village_mason"),
                mcTable("chests/village/village_plains_house"),
                mcTable("chests/village/village_savanna_house"),
                mcTable("chests/village/village_shepherd"),
                mcTable("chests/village/village_snowy_house"),
                mcTable("chests/village/village_taiga_house"),
                mcTable("chests/village/village_tannery"),
                mcTable("chests/village/village_temple"),
                mcTable("chests/village/village_toolsmith"),
                mcTable("chests/village/village_weaponsmith")
        ).build());
        this.addTable("cow_whistle_loot", mcTable("entities/cow").build());
        this.addTable("dolphin_whistle_loot", AnyOfCondition.anyOf(
                mcTable("archaeology/ocean_ruin_warm"),
                mcTable("archaeology/ocean_ruin_cold")
        ).build());
        this.addTable("frog_whistle_loot", mcTable("gameplay/fishing").build());
        this.addTable("ghast_whistle_loot", mcTable("entities/ghast").build());
        this.addTable("hoglin_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/bastion_bridge"),
                mcTable("chests/bastion_hoglin_stable"),
                mcTable("chests/bastion_other"),
                mcTable("chests/bastion_treasure")
        ).build());
        this.addTable("horse_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/village/village_armorer"),
                mcTable("chests/village/village_butcher"),
                mcTable("chests/village/village_cartographer"),
                mcTable("chests/village/village_desert_house"),
                mcTable("chests/village/village_fisher"),
                mcTable("chests/village/village_fletcher"),
                mcTable("chests/village/village_mason"),
                mcTable("chests/village/village_plains_house"),
                mcTable("chests/village/village_savanna_house"),
                mcTable("chests/village/village_shepherd"),
                mcTable("chests/village/village_snowy_house"),
                mcTable("chests/village/village_taiga_house"),
                mcTable("chests/village/village_tannery"),
                mcTable("chests/village/village_temple"),
                mcTable("chests/village/village_toolsmith"),
                mcTable("chests/village/village_weaponsmith"),
                mcTable("chests/abandoned_mineshaft"),
                mcTable("chests/woodland_mansion")
        ).build());
        this.addTable("panda_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/jungle_temple"),
                mcTable("chests/jungle_temple_dispenser")
        ).build());
        this.addTable("pig_whistle_loot", mcTable("entities/pig").build());
        this.addTable("polar_bear_whistle_loot", mcTable("chests/igloo_chest").build());
        this.addTable("pufferfish_whistle_loot", mcTable("gameplay/fishing").build());
        this.addTable("rabbit_whistle_loot", mcTable("entities/rabbit").build());
        this.addTable("ravager_whistle_loot", mcTable("entities/ravager").build());
        this.addTable("sheep_whistle_loot", AnyOfCondition.anyOf(
                mcTable("entities/sheep/white"),
                mcTable("entities/sheep/orange"),
                mcTable("entities/sheep/magenta"),
                mcTable("entities/sheep/light_blue"),
                mcTable("entities/sheep/yellow"),
                mcTable("entities/sheep/lime"),
                mcTable("entities/sheep/pink"),
                mcTable("entities/sheep/gray"),
                mcTable("entities/sheep/light_gray"),
                mcTable("entities/sheep/cyan"),
                mcTable("entities/sheep/purple"),
                mcTable("entities/sheep/blue"),
                mcTable("entities/sheep/brown"),
                mcTable("entities/sheep/green"),
                mcTable("entities/sheep/red"),
                mcTable("entities/sheep/black")
        ).build());
        this.addTable("silverfish_whistle_loot", mcTable("entities/silverfish").build());
        this.addTable("sniffer_whistle_loot", mcTable("gameplay/sniffer_digging").build());
        this.addTable("spider_whistle_loot", mcTable("entities/witch").build());
        this.addTable("strider_whistle_loot", mcTable("gameplay/piglin_bartering").build());
        this.addTable("wolf_whistle_loot", AnyOfCondition.anyOf(
                mcTable("chests/desert_pyramid"),
                mcTable("chests/stronghold_corridor"),
                mcTable("chests/stronghold_crossing"),
                mcTable("chests/stronghold_library"),
                mcTable("chests/simple_dungeon")
        ).build());
    }


    private void addTable(String path, LootItemCondition... conditions) {
        this.add(path, new AddTableLootModifier(conditions, createKey("inject/" + path.replace("_loot", ""))), List.of());
    }

    private ResourceKey<LootTable> createKey(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, MFMGatherData.location(path));
    }

    private LootTableIdCondition.Builder mcTable(String path) {
        return LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace(path));
    }
}
