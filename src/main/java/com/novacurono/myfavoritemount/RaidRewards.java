package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Guarantees a ravager whistle to every "hero of the village" the moment a raid is won. Vanilla
 * itself applies the Hero of the Village effect to each hero right when a raid's status flips to
 * VICTORY (Raid#tick()), so listening for that effect being added is a reliable, mixin-free way to
 * detect the exact moment without tracking raid state ourselves - Raid's own hero-tracking set has
 * no public getter, but we don't need one since vanilla already iterates it for us and applies the
 * effect to each hero individually, giving us one event per recipient for free.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class RaidRewards {

    private RaidRewards() {
    }

    @SubscribeEvent
    static void onMobEffectAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() != MobEffects.HERO_OF_THE_VILLAGE) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack whistle = new ItemStack(MyFavoriteMount.RAVAGER_WHISTLE.get());
            whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(player.getRandom()));
            player.getInventory().placeItemBackInInventory(whistle);
        }
    }
}
