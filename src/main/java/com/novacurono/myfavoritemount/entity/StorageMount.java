package com.novacurono.myfavoritemount.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Implemented by managed mount kinds that carry a Curios-whistle-backed storage inventory
 * (currently Ravager/PolarBear/Sniffer), so MountManager can drive summon-time setup and the
 * storage keybind without a growing instanceof chain per mount kind.
 */
public interface StorageMount {
    void setOwner(ServerPlayer owner);

    void initInventory(int slots, ItemContainerContents contents);

    void openInventoryMenu(ServerPlayer player);
}
