package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A small chance for a fox whistle to drop when a player picks berries off a sweet berry bush.
 * Picking berries (right-clicking a bush at age 2 or 3 without breaking it) bypasses the loot
 * table system entirely - vanilla spawns the berries via a direct popResource() call inside
 * SweetBerryBushBlock#useWithoutItem, so there's no loot table id for this mod's usual
 * neoforge:add_table mechanism to hook. Reacting to the interaction event directly is the only
 * option, so the gating conditions here (age > 1, main hand) intentionally mirror vanilla's own
 * check in that method.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class BerryBushRewards {

    private static final float CHANCE = 0.01F;

    private BerryBushRewards() {
    }

    @SubscribeEvent
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!state.is(Blocks.SWEET_BERRY_BUSH) || state.getValue(BlockStateProperties.AGE_3) <= 1) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.FOX_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(player.getRandom()));
        player.getInventory().placeItemBackInInventory(whistle);
    }
}
