package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * A small chance for a goat whistle to drop alongside a goat horn, the same way a horn is
 * obtained - by getting an adult goat to ram into a block that knocks its horn off. That drop is
 * entirely hardcoded (Goat#dropHorn() spawns an ItemEntity directly) and never goes through the
 * loot table system at all, so unlike this mod's other loot sources there's no loot table id to
 * hook via the usual neoforge:add_table mechanism - reacting to the goat horn's own ItemEntity
 * joining the level is the only available trigger.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class GoatHornWhistleDrop {

    private static final float CHANCE = 0.1F;

    private GoatHornWhistleDrop() {
    }

    @SubscribeEvent
    static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof ItemEntity itemEntity) || !itemEntity.getItem().is(Items.GOAT_HORN)) {
            return;
        }
        if (level.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.GOAT_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(level.getRandom()));
        level.addFreshEntity(new ItemEntity(level, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), whistle));
    }
}
