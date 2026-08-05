package com.novacurono.myfavoritemount.entity;

/**
 * Implemented by mounts whose land/water/vertical swim speeds are read live from a
 * {@code Config.AxolotlSettings}-shaped config object rather than baked into a vanilla Attribute
 * at summon time (health/scale are attribute-backed and don't need this) - a rarity multiplier
 * for them can't be "applied once" the way it is for attribute-backed stats, so it has to be
 * synced onto the entity instance instead. See MountAxolotl's class javadoc for the fuller
 * reasoning; MountManager#summon calls this generically for any mount kind using
 * {@code Config.AxolotlSettings}, the same way {@link StorageMount} is dispatched generically for
 * {@code Config.InventoryMountSettings}.
 */
public interface SwimSpeedMount {

    void setSpeedMultipliers(float landSpeedMult, float waterSpeedMult, float verticalSpeedMult);
}
