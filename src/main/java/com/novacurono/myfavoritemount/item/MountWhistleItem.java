package com.novacurono.myfavoritemount.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Worn in the Curios "mount" slot. Which mount gets summoned depends on which whistle is equipped
 * (see MountManager); this class is shared by all whistle items and only needs to occupy the slot.
 */
public class MountWhistleItem extends Item implements ICurioItem {
    public MountWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                 TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId() + ".tooltip")
                .withStyle(ChatFormatting.GRAY));
    }
}
