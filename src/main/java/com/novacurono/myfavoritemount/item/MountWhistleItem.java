package com.novacurono.myfavoritemount.item;

import java.util.List;

import com.novacurono.myfavoritemount.rarity.ModDataComponents;
import com.novacurono.myfavoritemount.rarity.MountRarity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Worn in the Curios "mount" slot. Which mount gets summoned depends on which whistle is equipped
 * (see MountManager); this class is shared by all whistle items and only needs to occupy the slot.
 * <br>
 * Rarity is a per-ItemStack property (see MountRarity/ModDataComponents), not a separate item per
 * tier - whistles found in loot roll a random tier (see SetMountRarityFunction), and MountManager
 * reads it back off the equipped stack to scale the summoned mount's stats.
 */
public class MountWhistleItem extends Item implements ICurioItem {
    public MountWhistleItem(Properties properties) {
        super(properties);
    }

    private static MountRarity getRarity(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.MOUNT_RARITY.get(), MountRarity.COMMON);
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(getRarity(stack).getColor());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                 TooltipFlag flag) {
        tooltip.add(getRarity(stack).getDisplayName());
        tooltip.add(Component.translatable(this.getDescriptionId() + ".tooltip")
                .withStyle(ChatFormatting.GRAY));
    }
}
