package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.entity.MountTurtle;
import com.novacurono.myfavoritemount.loot.SetMountRarityFunction;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * A small chance for a turtle whistle to drop when a turtle egg hatches. Hatching is entirely
 * hardcoded (TurtleEggBlock#randomTick constructs a baby Turtle directly and calls
 * level.addFreshEntity(turtle)), never going through the loot table system, so unlike this mod's
 * other loot sources there's no loot table id to hook via the usual neoforge:add_table mechanism -
 * reacting to the freshly-hatched baby Turtle joining the level is the only available trigger.
 * <br>
 * There's no dedicated "egg hatched" event in NeoForge (its only baby-related hook,
 * BabyEntitySpawnEvent, fires exclusively from breeding, never from egg hatching), so
 * "not loaded from disk and is a baby turtle" is the closest available proxy - it will also fire
 * for a freshly-bred baby turtle, which is an accepted imprecision (breeding a turtle is itself a
 * reasonable, deliberate action worth rewarding too, not a bug).
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class TurtleEggHatchReward {

    private static final float CHANCE = 0.1F;

    private TurtleEggHatchReward() {
    }

    @SubscribeEvent
    static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof Turtle turtle) || turtle instanceof MountTurtle || !turtle.isBaby()) {
            return;
        }
        if (level.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        ItemStack whistle = new ItemStack(MyFavoriteMount.TURTLE_WHISTLE.get());
        whistle.set(ModDataComponents.MOUNT_RARITY.get(), SetMountRarityFunction.rollRarity(level.getRandom()));
        level.addFreshEntity(new ItemEntity(level, turtle.getX(), turtle.getY(), turtle.getZ(), whistle));
    }
}
