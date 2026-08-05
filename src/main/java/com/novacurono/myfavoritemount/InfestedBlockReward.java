package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.InfestedBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * A small chance for a silverfish whistle to drop when a player breaks an infested ("monster egg")
 * block. Vanilla spawns the silverfish directly inside InfestedBlock#spawnAfterBreak
 * (level.addFreshEntity(new Silverfish(...))), entirely bypassing the loot table system, so unlike
 * this mod's other loot sources there's no loot table id to hook via the usual neoforge:add_table
 * mechanism - BlockEvent.BreakEvent (left uncancelled here) is the closest generic hook, firing for
 * any block break including infested ones.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class InfestedBlockReward {

    private static final float CHANCE = 0.1F;

    private InfestedBlockReward() {
    }

    @SubscribeEvent
    static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide() || !(event.getState().getBlock() instanceof InfestedBlock)) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.SILVERFISH_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(player.getRandom()));
        player.getInventory().placeItemBackInInventory(whistle);
    }
}
