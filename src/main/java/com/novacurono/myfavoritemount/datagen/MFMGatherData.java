package com.novacurono.myfavoritemount.datagen;

import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.datagen.provider.MFMGlobalLootModifierProvider;
import com.novacurono.myfavoritemount.datagen.provider.MFMLootTableProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class MFMGatherData {

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        PackOutput packOutput = gen.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        gen.addProvider(event.includeServer(), new MFMLootTableProvider(packOutput, lookupProvider));
        gen.addProvider(event.includeServer(), new MFMGlobalLootModifierProvider(packOutput, lookupProvider));
    }

    public static ResourceLocation location(String path) {
        return ResourceLocation.fromNamespaceAndPath(MyFavoriteMount.MODID, path);
    }
}
