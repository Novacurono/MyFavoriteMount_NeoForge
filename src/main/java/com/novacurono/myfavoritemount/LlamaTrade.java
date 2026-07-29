package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * Adds the llama whistle as a rare wandering trader trade. Built as a plain lambda ItemListing
 * (rather than NeoForge's BasicItemListing helper) specifically so the rarity roll happens fresh
 * every time an offer is generated, matching every other source of whistles instead of baking in
 * one fixed rarity for the lifetime of the trade pool.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class LlamaTrade {

    private LlamaTrade() {
    }

    @SubscribeEvent
    static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add((trader, random) -> {
            ItemStack whistle = new ItemStack(MyFavoriteMount.LLAMA_WHISTLE.get());
            whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(random));
            return new MerchantOffer(new ItemCost(Items.EMERALD, 36), whistle, 1, 20, 0.05F);
        });
    }
}
