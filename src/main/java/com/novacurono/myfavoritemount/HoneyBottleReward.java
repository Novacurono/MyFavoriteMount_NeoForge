package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A small chance for a bee whistle to drop when a player collects honey (a bottle, not
 * honeycomb/shears) from a full beehive or bee nest. Like BerryBushRewards, this bypasses the
 * loot table system entirely - vanilla constructs the honey bottle directly inside
 * BeehiveBlock#useItemOn rather than going through a loot table, so there's no loot table id for
 * this mod's usual neoforge:add_table mechanism to hook. The gating conditions here (honey level
 * >= 5, holding a glass bottle, main hand) intentionally mirror vanilla's own check in that
 * method, deliberately excluding the shears/honeycomb branch since only honey collection was
 * requested.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class HoneyBottleReward {

    private static final float CHANCE = 0.01F;

    private HoneyBottleReward() {
    }

    @SubscribeEvent
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if ((!state.is(Blocks.BEEHIVE) && !state.is(Blocks.BEE_NEST)) || state.getValue(BeehiveBlock.HONEY_LEVEL) < 5) {
            return;
        }
        if (!event.getEntity().getItemInHand(event.getHand()).is(Items.GLASS_BOTTLE)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.BEE_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(player.getRandom()));
        player.getInventory().placeItemBackInInventory(whistle);
    }
}
