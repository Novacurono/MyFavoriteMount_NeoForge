package com.novacurono.myfavoritemount.item;

import java.util.List;

import com.novacurono.myfavoritemount.rarity.ModDataComponents;
import com.novacurono.myfavoritemount.rarity.MountRarity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Worn in the Curios "mount" slot. Which mount gets summoned depends on which whistle is equipped
 * (see MountManager); this class is shared by all whistle items and only needs to occupy the slot.
 * <br>
 * Rarity is a per-ItemStack property (see MountRarity/ModDataComponents), not a separate item per
 * tier - whistles found in loot roll a random tier (see SetMountRarityFunction), and MountManager
 * reads it back off the equipped stack to scale the summoned mount's stats.
 * <br>
 * {@code canEquip()} restricts this item to the "mount" slot specifically. Without it, Curios'
 * default is to accept any {@code ICurioItem} in any curio slot that exists - our own slot's own
 * JSON (data/myfavoritemount/curios/slots/mount.json) defines no "validators" of its own either -
 * so a whistle could otherwise be worn in an unrelated slot added by some other mod entirely. That
 * let a whistle get "found" and summoned from there (MountManager used to search every slot for
 * it), but never noticed being unequipped again (MountManager only ever watched the "mount"
 * identifier for that) - leaving the mount stuck permanently summoned. See MountManager's own
 * MOUNT_SLOT_ID for the matching slot-identifier constant on that side.
 */
public class MountWhistleItem extends Item implements ICurioItem {
    private static final String MOUNT_SLOT_ID = "mount";

    public MountWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return MOUNT_SLOT_ID.equals(slotContext.identifier());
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
