package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.entity.MountArmadillo;
import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A small chance for an armadillo whistle to drop when a player brushes a scute off a wild
 * armadillo - deliberately NOT the passive regrowth-timer path (Armadillo#customServerAiStep()),
 * only the brush interaction itself. Brushing is entirely hardcoded
 * (Armadillo#brushOffScute() calls spawnAtLocation() directly whenever the armadillo isn't a
 * baby, no further gating), never going through the loot table system, so - same as
 * CowMilkingReward/SheepShearingReward before them - this piggybacks on
 * PlayerInteractEvent.EntityInteract (fired before the actual brushing happens) without
 * cancelling it, so the real scute still gets brushed off normally alongside this bonus reward.
 * <br>
 * Explicitly excludes {@link MountArmadillo} instances (our own managed armadillo mount) even
 * though MountManager's own onEntityInteract handler already cancels all interaction with managed
 * mounts on this same event - that cancellation isn't guaranteed to run before this listener, so
 * the exclusion is checked directly here instead of relying on event.isCanceled() ordering.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class ArmadilloScuteReward {

    private static final float CHANCE = 0.1F;

    private ArmadilloScuteReward() {
    }

    @SubscribeEvent
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getTarget() instanceof Armadillo armadillo) || armadillo instanceof MountArmadillo || armadillo.isBaby()) {
            return;
        }
        ItemStack itemStack = event.getEntity().getItemInHand(event.getHand());
        if (!itemStack.is(Items.BRUSH)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.ARMADILLO_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(player.getRandom()));
        player.getInventory().placeItemBackInInventory(whistle);
    }
}
