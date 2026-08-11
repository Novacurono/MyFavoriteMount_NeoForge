package com.novacurono.myfavoritemount.mount;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import com.novacurono.myfavoritemount.Config;
import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.entity.MountArmadillo;
import com.novacurono.myfavoritemount.entity.MountAxolotl;
import com.novacurono.myfavoritemount.entity.MountBee;
import com.novacurono.myfavoritemount.entity.MountCamel;
import com.novacurono.myfavoritemount.entity.MountCat;
import com.novacurono.myfavoritemount.entity.MountCow;
import com.novacurono.myfavoritemount.entity.MountDolphin;
import com.novacurono.myfavoritemount.entity.MountFox;
import com.novacurono.myfavoritemount.entity.MountFrog;
import com.novacurono.myfavoritemount.entity.MountGhast;
import com.novacurono.myfavoritemount.entity.MountGoat;
import com.novacurono.myfavoritemount.entity.MountHoglin;
import com.novacurono.myfavoritemount.entity.MountHorse;
import com.novacurono.myfavoritemount.entity.MountLlama;
import com.novacurono.myfavoritemount.entity.MountPanda;
import com.novacurono.myfavoritemount.entity.MountPig;
import com.novacurono.myfavoritemount.entity.MountPolarBear;
import com.novacurono.myfavoritemount.entity.MountPufferfish;
import com.novacurono.myfavoritemount.entity.MountRabbit;
import com.novacurono.myfavoritemount.entity.MountRavager;
import com.novacurono.myfavoritemount.entity.MountSheep;
import com.novacurono.myfavoritemount.entity.MountSilverfish;
import com.novacurono.myfavoritemount.entity.MountSniffer;
import com.novacurono.myfavoritemount.entity.MountSpider;
import com.novacurono.myfavoritemount.entity.MountStrider;
import com.novacurono.myfavoritemount.entity.MountTurtle;
import com.novacurono.myfavoritemount.entity.MountWolf;
import com.novacurono.myfavoritemount.entity.StorageMount;
import com.novacurono.myfavoritemount.entity.SwimSpeedMount;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;
import com.novacurono.myfavoritemount.rarity.MountRarity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * Server-side lifecycle of summoned mounts: tracks which mount belongs to which player, handles
 * the summon key toggle (summon / dismount), the optional per-mount summon delay from the config,
 * and instantly despawns the mount the moment its rider dismounts. All mount kinds share the same
 * Curios "mount" slot - whichever whistle is equipped decides what gets summoned.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class MountManager {

    // The identifier of the Curios slot every whistle is worn in (see
    // data/myfavoritemount/curios/slots/mount.json). Shared with MountWhistleItem#canEquip, which
    // is what actually stops a whistle from being placed in any OTHER curio slot in the first
    // place (that slot's own JSON defines no "validators", so without that check Curios would
    // happily accept a whistle in any curio slot at all, from any mod) - findEquipped()/
    // onCurioChange() below only ever look at this specific slot as a second line of defense, not
    // the first.
    private static final String MOUNT_SLOT_ID = "mount";

    private enum MountKind {
        HORSE(MyFavoriteMount.HORSE_WHISTLE, Config.HORSE, MountManager::createHorse),
        WOLF(MyFavoriteMount.WOLF_WHISTLE, Config.WOLF, MountManager::createWolf),
        AXOLOTL(MyFavoriteMount.AXOLOTL_WHISTLE, Config.AXOLOTL, MountManager::createAxolotl),
        PANDA(MyFavoriteMount.PANDA_WHISTLE, Config.PANDA, MountManager::createPanda),
        FROG(MyFavoriteMount.FROG_WHISTLE, Config.FROG, MountManager::createFrog),
        RAVAGER(MyFavoriteMount.RAVAGER_WHISTLE, Config.RAVAGER, MountManager::createRavager),
        POLAR_BEAR(MyFavoriteMount.POLAR_BEAR_WHISTLE, Config.POLAR_BEAR, MountManager::createPolarBear),
        SNIFFER(MyFavoriteMount.SNIFFER_WHISTLE, Config.SNIFFER, MountManager::createSniffer),
        CAT(MyFavoriteMount.CAT_WHISTLE, Config.CAT, MountManager::createCat),
        FOX(MyFavoriteMount.FOX_WHISTLE, Config.FOX, MountManager::createFox),
        RABBIT(MyFavoriteMount.RABBIT_WHISTLE, Config.RABBIT, MountManager::createRabbit),
        LLAMA(MyFavoriteMount.LLAMA_WHISTLE, Config.LLAMA, MountManager::createLlama),
        CAMEL(MyFavoriteMount.CAMEL_WHISTLE, Config.CAMEL, MountManager::createCamel),
        GOAT(MyFavoriteMount.GOAT_WHISTLE, Config.GOAT, MountManager::createGoat),
        PIG(MyFavoriteMount.PIG_WHISTLE, Config.PIG, MountManager::createPig),
        COW(MyFavoriteMount.COW_WHISTLE, Config.COW, MountManager::createCow),
        SHEEP(MyFavoriteMount.SHEEP_WHISTLE, Config.SHEEP, MountManager::createSheep),
        HOGLIN(MyFavoriteMount.HOGLIN_WHISTLE, Config.HOGLIN, MountManager::createHoglin),
        STRIDER(MyFavoriteMount.STRIDER_WHISTLE, Config.STRIDER, MountManager::createStrider),
        BEE(MyFavoriteMount.BEE_WHISTLE, Config.BEE, MountManager::createBee),
        GHAST(MyFavoriteMount.GHAST_WHISTLE, Config.GHAST, MountManager::createGhast),
        SPIDER(MyFavoriteMount.SPIDER_WHISTLE, Config.SPIDER, MountManager::createSpider),
        SILVERFISH(MyFavoriteMount.SILVERFISH_WHISTLE, Config.SILVERFISH, MountManager::createSilverfish),
        ARMADILLO(MyFavoriteMount.ARMADILLO_WHISTLE, Config.ARMADILLO, MountManager::createArmadillo),
        TURTLE(MyFavoriteMount.TURTLE_WHISTLE, Config.TURTLE, MountManager::createTurtle),
        DOLPHIN(MyFavoriteMount.DOLPHIN_WHISTLE, Config.DOLPHIN, MountManager::createDolphin),
        PUFFERFISH(MyFavoriteMount.PUFFERFISH_WHISTLE, Config.PUFFERFISH, MountManager::createPufferfish);

        private final Supplier<? extends Item> item;
        private final Config.CommonMountSettings settings;
        private final BiFunction<ServerLevel, ServerPlayer, Mob> factory;

        MountKind(Supplier<? extends Item> item, Config.CommonMountSettings settings,
                  BiFunction<ServerLevel, ServerPlayer, Mob> factory) {
            this.item = item;
            this.settings = settings;
            this.factory = factory;
        }
    }

    // Captured once when the summon key is pressed (see toggle()) rather than re-read when the
    // delay elapses, so a mid-charge whistle swap can't retroactively change what gets summoned.
    // stack is carried along too so a StorageMount's stored inventory (see
    // Config.InventoryMountSettings) can be read from the exact whistle that was equipped at
    // press time.
    private record EquippedWhistle(MountKind kind, MountRarity rarity, ItemStack stack) {
    }

    private static final class PendingSummon {
        final MountKind kind;
        final MountRarity rarity;
        final ItemStack stack;
        int ticksLeft;

        PendingSummon(MountKind kind, MountRarity rarity, ItemStack stack, int ticksLeft) {
            this.kind = kind;
            this.rarity = rarity;
            this.stack = stack;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<UUID, Mob> ACTIVE_MOUNTS = new HashMap<>();
    private static final Map<UUID, PendingSummon> PENDING_SUMMONS = new HashMap<>();

    // Entity UUIDs of managed mounts currently mid-portal-crossing (see onTravelToDimension/
    // onEntityMount/onEntityJoinLevel) - a mount's own object identity does NOT survive a
    // dimension change even though its UUID does (Entity#changeDimension discards the old Java
    // object and constructs a brand new one via EntityType#create, then NBT-copies everything
    // via restoreFrom()). This set exists purely to bridge that gap: mark the UUID here when the
    // crossing starts, so the dismount it triggers isn't mistaken for the rider actually getting
    // off, then use it again in onEntityJoinLevel to recognize the freshly-recreated entity and
    // re-point ACTIVE_MOUNTS at it instead of the now-discarded original object.
    private static final Set<UUID> DIMENSION_TRANSIT_MOUNTS = new HashSet<>();

    private MountManager() {
    }

    public static void toggle(ServerPlayer player) {
        UUID playerId = player.getUUID();
        Mob activeMount = ACTIVE_MOUNTS.get(playerId);

        if (activeMount != null && !activeMount.isRemoved() && player.getVehicle() == activeMount) {
            player.stopRiding();
            return;
        }

        if (PENDING_SUMMONS.containsKey(playerId)) {
            return;
        }

        EquippedWhistle equipped = findEquipped(player);

        if (equipped == null) {
            player.displayClientMessage(
                    Component.translatable("message.myfavoritemount.no_whistle"), true);
            return;
        }

        int delayTicks = Config.SHARED.getSummonDelayTicks();

        if (delayTicks <= 0) {
            summon(player, equipped.kind(), equipped.rarity(), equipped.stack());
        } else {
            PENDING_SUMMONS.put(playerId,
                    new PendingSummon(equipped.kind(), equipped.rarity(), equipped.stack(), delayTicks));
        }
    }

    // Looks only at the "mount" slot specifically (via findCurios(String...), which returns every
    // item actually equipped in slots with that identifier) instead of the old findFirstCurio(Item)
    // per mount kind, which searched every curio slot the player has, from any mod. That meant a
    // whistle sitting in some unrelated slot (see MountWhistleItem#canEquip's javadoc for how that
    // could happen before this class also started checking the slot specifically) could still be
    // "found" and summoned from there, even though onCurioChange() below would never notice it
    // being unequipped afterward (it only ever watched the "mount" identifier) - leaving the mount
    // permanently stuck summoned. Scoping the lookup here to the same slot onCurioChange() watches
    // keeps both sides of this consistent.
    private static EquippedWhistle findEquipped(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).map(handler -> {
            for (SlotResult result : handler.findCurios(MOUNT_SLOT_ID)) {
                ItemStack stack = result.stack();
                for (MountKind kind : MountKind.values()) {
                    if (stack.is(kind.item.get())) {
                        MountRarity rarity = stack.getOrDefault(ModDataComponents.MOUNT_RARITY.get(), MountRarity.COMMON);
                        return new EquippedWhistle(kind, rarity, stack);
                    }
                }
            }
            return null;
        }).orElse(null);
    }

    private static void summon(ServerPlayer player, MountKind kind, MountRarity rarity, ItemStack whistleStack) {
        dismissTrackedMount(player);

        ServerLevel level = player.serverLevel();
        Mob mount = kind.factory.apply(level, player);

        if (mount == null) {
            return;
        }

        mount.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);

        Config.CommonMountSettings settings = kind.settings;
        AttributeInstance maxHealth = mount.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(settings.health().get() * settings.healthRarity().multiplierFor(rarity));
        }
        AttributeInstance scale = mount.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(settings.scale().get() * settings.scaleRarity().multiplierFor(rarity));
        }
        // Only the ground-walking mounts use the shared MOVEMENT_SPEED/JUMP_STRENGTH attributes;
        // the axolotl reads its own land/water speeds directly from Config.AXOLOTL instead. The
        // frog also uses these two attributes (it keeps the land jump), plus its own verticalSpeed
        // read directly from Config.FROG for the swim-up/down control. Axolotl/Frog's water-side
        // stats aren't attribute-backed at all, so their rarity multipliers are synced onto the
        // entity instead (see MountAxolotl/MountFrog#setSpeedMultipliers).
        if (settings instanceof Config.InventoryMountSettings inventorySettings && mount instanceof StorageMount storageMount) {
            double speedValue = inventorySettings.speed.get() * inventorySettings.speedRarity.multiplierFor(rarity);
            AttributeInstance speed = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(speedValue);
            }
            AttributeInstance jumpStrength = mount.getAttribute(Attributes.JUMP_STRENGTH);
            if (jumpStrength != null) {
                jumpStrength.setBaseValue(
                        inventorySettings.jumpStrength.get() * inventorySettings.jumpStrengthRarity.multiplierFor(rarity));
            }
            // Only the ravager fights its own vanilla aiStep() lerp back toward a hardcoded speed;
            // polar bear/sniffer have no such quirk, so they don't need the equivalent reassertion.
            if (mount instanceof MountRavager mountRavager) {
                mountRavager.setConfiguredSpeed((float) speedValue);
            }
            // Skipping setOwner()/initInventory() entirely when disabled leaves the whistle's
            // CONTAINER component (the actual source of truth) untouched - contents aren't lost,
            // just inaccessible until this setting is turned back on. openStorage() below has its
            // own matching check so the O key can't reach it either while this is false.
            if (Config.SHARED.enableInventories.get()) {
                storageMount.setOwner(player);
                ItemContainerContents contents = whistleStack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
                storageMount.initInventory(inventorySettings.inventorySlots.slotsFor(rarity), contents);
            }
        } else if (settings instanceof Config.MountSettings mountSettings) {
            AttributeInstance speed = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(mountSettings.speed.get() * mountSettings.speedRarity.multiplierFor(rarity));
            }
            AttributeInstance jumpStrength = mount.getAttribute(Attributes.JUMP_STRENGTH);
            if (jumpStrength != null) {
                jumpStrength.setBaseValue(
                        mountSettings.jumpStrength.get() * mountSettings.jumpStrengthRarity.multiplierFor(rarity));
            }
        } else if (settings instanceof Config.FrogSettings frogSettings) {
            AttributeInstance speed = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(frogSettings.speed.get() * frogSettings.speedRarity.multiplierFor(rarity));
            }
            AttributeInstance jumpStrength = mount.getAttribute(Attributes.JUMP_STRENGTH);
            if (jumpStrength != null) {
                jumpStrength.setBaseValue(
                        frogSettings.jumpStrength.get() * frogSettings.jumpStrengthRarity.multiplierFor(rarity));
            }
            if (mount instanceof MountFrog mountFrog) {
                mountFrog.setSpeedMultipliers(
                        (float) frogSettings.waterSpeedRarity.multiplierFor(rarity),
                        (float) frogSettings.verticalSpeedRarity.multiplierFor(rarity));
            }
        } else if (settings instanceof Config.AxolotlSettings axolotlSettings && mount instanceof SwimSpeedMount swimSpeedMount) {
            swimSpeedMount.setSpeedMultipliers(
                    (float) axolotlSettings.landSpeedRarity.multiplierFor(rarity),
                    (float) axolotlSettings.waterSpeedRarity.multiplierFor(rarity),
                    (float) axolotlSettings.verticalSpeedRarity.multiplierFor(rarity));
        }
        mount.setHealth((float) mount.getMaxHealth());
        mount.setInvulnerable(Config.SHARED.invulnerable.get());
        mount.setPersistenceRequired();

        level.addFreshEntity(mount);
        player.startRiding(mount, true);
        ACTIVE_MOUNTS.put(player.getUUID(), mount);
    }

    private static MountHorse createHorse(ServerLevel level, ServerPlayer player) {
        MountHorse horse = MyFavoriteMount.MOUNT_HORSE.get().create(level);

        if (horse == null) {
            return null;
        }
        horse.setVariant(Variant.BLACK);
        horse.setTamed(true);
        horse.setOwnerUUID(player.getUUID());
        // Deliberately no real saddle ItemStack: MixinAbstractHorse forces isSaddled() to true
        // for managed mounts instead, so there is nothing sitting in the horse's inventory that
        // could be pulled out and duplicated on every summon.
        horse.setAge(0);
        return horse;
    }

    private static MountWolf createWolf(ServerLevel level, ServerPlayer player) {
        MountWolf wolf = MyFavoriteMount.MOUNT_WOLF.get().create(level);

        if (wolf == null) {
            return null;
        }
        wolf.tame(player);
        wolf.setAge(0);
        return wolf;
    }

    private static MountAxolotl createAxolotl(ServerLevel level, ServerPlayer player) {
        MountAxolotl axolotl = MyFavoriteMount.MOUNT_AXOLOTL.get().create(level);

        if (axolotl == null) {
            return null;
        }
        axolotl.setVariant(Axolotl.Variant.LUCY);
        axolotl.setAge(0);
        return axolotl;
    }

    private static MountPanda createPanda(ServerLevel level, ServerPlayer player) {
        MountPanda panda = MyFavoriteMount.MOUNT_PANDA.get().create(level);

        if (panda == null) {
            return null;
        }
        panda.setAge(0);
        return panda;
    }

    private static MountFrog createFrog(ServerLevel level, ServerPlayer player) {
        MountFrog frog = MyFavoriteMount.MOUNT_FROG.get().create(level);

        if (frog == null) {
            return null;
        }
        frog.setAge(0);
        return frog;
    }

    private static MountRavager createRavager(ServerLevel level, ServerPlayer player) {
        // Ravager isn't an AgeableMob (no baby variant), so there's no setAge(0) call here unlike
        // the other ground mounts.
        return MyFavoriteMount.MOUNT_RAVAGER.get().create(level);
    }

    private static MountPolarBear createPolarBear(ServerLevel level, ServerPlayer player) {
        MountPolarBear polarBear = MyFavoriteMount.MOUNT_POLAR_BEAR.get().create(level);

        if (polarBear == null) {
            return null;
        }
        polarBear.setAge(0);
        return polarBear;
    }

    private static MountSniffer createSniffer(ServerLevel level, ServerPlayer player) {
        MountSniffer sniffer = MyFavoriteMount.MOUNT_SNIFFER.get().create(level);

        if (sniffer == null) {
            return null;
        }
        sniffer.setAge(0);
        return sniffer;
    }

    private static MountCat createCat(ServerLevel level, ServerPlayer player) {
        MountCat cat = MyFavoriteMount.MOUNT_CAT.get().create(level);

        if (cat == null) {
            return null;
        }
        cat.tame(player);
        cat.setAge(0);
        return cat;
    }

    private static MountFox createFox(ServerLevel level, ServerPlayer player) {
        // Fox isn't a TamableAnimal (no owner concept in vanilla), so there's no .tame() call here
        // unlike createCat()/createWolf().
        MountFox fox = MyFavoriteMount.MOUNT_FOX.get().create(level);

        if (fox == null) {
            return null;
        }
        fox.setAge(0);
        return fox;
    }

    private static MountRabbit createRabbit(ServerLevel level, ServerPlayer player) {
        MountRabbit rabbit = MyFavoriteMount.MOUNT_RABBIT.get().create(level);

        if (rabbit == null) {
            return null;
        }
        // BROWN is also the synced-data default, but set it explicitly so this can never end up
        // as the hostile EVIL ("killer bunny") variant regardless of future changes elsewhere.
        rabbit.setVariant(Rabbit.Variant.BROWN);
        rabbit.setAge(0);
        return rabbit;
    }

    private static MountLlama createLlama(ServerLevel level, ServerPlayer player) {
        // MountLlama's only purpose is disabling the vanilla spit-attack AI (see its class
        // javadoc); riding controls need no custom code at all (Llama extends AbstractHorse, so
        // MixinAbstractHorse's isSaddled()-forcing already makes it fully controllable, exactly
        // like the horse/camel mounts).
        MountLlama llama = MyFavoriteMount.MOUNT_LLAMA.get().create(level);

        if (llama == null) {
            return null;
        }
        llama.setVariant(Llama.Variant.BROWN);
        llama.setTamed(true);
        llama.setOwnerUUID(player.getUUID());
        llama.setAge(0);
        return llama;
    }

    private static MountCamel createCamel(ServerLevel level, ServerPlayer player) {
        MountCamel camel = MyFavoriteMount.MOUNT_CAMEL.get().create(level);

        if (camel == null) {
            return null;
        }
        // Camel.isTamed() is hardcoded to always return true in vanilla, so unlike createLlama()/
        // createWolf()/createCat() there's no explicit taming call here.
        camel.setAge(0);
        return camel;
    }

    private static MountGoat createGoat(ServerLevel level, ServerPlayer player) {
        MountGoat goat = MyFavoriteMount.MOUNT_GOAT.get().create(level);

        if (goat == null) {
            return null;
        }
        goat.setAge(0);
        return goat;
    }

    private static MountPig createPig(ServerLevel level, ServerPlayer player) {
        MountPig pig = MyFavoriteMount.MOUNT_PIG.get().create(level);

        if (pig == null) {
            return null;
        }
        pig.setAge(0);
        return pig;
    }

    private static MountCow createCow(ServerLevel level, ServerPlayer player) {
        MountCow cow = MyFavoriteMount.MOUNT_COW.get().create(level);

        if (cow == null) {
            return null;
        }
        cow.setAge(0);
        return cow;
    }

    private static MountSheep createSheep(ServerLevel level, ServerPlayer player) {
        MountSheep sheep = MyFavoriteMount.MOUNT_SHEEP.get().create(level);

        if (sheep == null) {
            return null;
        }
        // WHITE is also the synced-data default, but set it explicitly for a defined, consistent
        // look regardless of future changes elsewhere (same reasoning as createRabbit()'s BROWN).
        sheep.setColor(DyeColor.WHITE);
        sheep.setAge(0);
        return sheep;
    }

    private static MountHoglin createHoglin(ServerLevel level, ServerPlayer player) {
        MountHoglin hoglin = MyFavoriteMount.MOUNT_HOGLIN.get().create(level);

        if (hoglin == null) {
            return null;
        }
        hoglin.setAge(0);
        return hoglin;
    }

    private static MountStrider createStrider(ServerLevel level, ServerPlayer player) {
        MountStrider strider = MyFavoriteMount.MOUNT_STRIDER.get().create(level);

        if (strider == null) {
            return null;
        }
        strider.setAge(0);
        return strider;
    }

    private static MountBee createBee(ServerLevel level, ServerPlayer player) {
        MountBee bee = MyFavoriteMount.MOUNT_BEE.get().create(level);

        if (bee == null) {
            return null;
        }
        bee.setAge(0);
        return bee;
    }

    private static MountGhast createGhast(ServerLevel level, ServerPlayer player) {
        // Ghast isn't an AgeableMob (no baby variant), so there's no setAge(0) call here unlike
        // the other flying/ground mounts.
        return MyFavoriteMount.MOUNT_GHAST.get().create(level);
    }

    private static MountSpider createSpider(ServerLevel level, ServerPlayer player) {
        // Spider isn't an AgeableMob (no baby variant), so there's no setAge(0) call here unlike
        // the other ground mounts.
        return MyFavoriteMount.MOUNT_SPIDER.get().create(level);
    }

    private static MountSilverfish createSilverfish(ServerLevel level, ServerPlayer player) {
        // Silverfish isn't an AgeableMob (no baby variant), so there's no setAge(0) call here
        // unlike the other ground mounts.
        return MyFavoriteMount.MOUNT_SILVERFISH.get().create(level);
    }

    private static MountArmadillo createArmadillo(ServerLevel level, ServerPlayer player) {
        MountArmadillo armadillo = MyFavoriteMount.MOUNT_ARMADILLO.get().create(level);

        if (armadillo == null) {
            return null;
        }
        armadillo.setAge(0);
        return armadillo;
    }

    private static MountTurtle createTurtle(ServerLevel level, ServerPlayer player) {
        MountTurtle turtle = MyFavoriteMount.MOUNT_TURTLE.get().create(level);

        if (turtle == null) {
            return null;
        }
        turtle.setAge(0);
        return turtle;
    }

    private static MountDolphin createDolphin(ServerLevel level, ServerPlayer player) {
        // Dolphin isn't an AgeableMob (no baby variant), so there's no setAge(0) call here unlike
        // the other ground/swim mounts.
        return MyFavoriteMount.MOUNT_DOLPHIN.get().create(level);
    }

    private static MountPufferfish createPufferfish(ServerLevel level, ServerPlayer player) {
        // Pufferfish isn't an AgeableMob (no baby variant), so there's no setAge(0) call here
        // unlike the other ground/swim mounts. Puff state is locked to STATE_FULL inside
        // MountPufferfish's own constructor, not here.
        return MyFavoriteMount.MOUNT_PUFFERFISH.get().create(level);
    }

    private static void dismissTrackedMount(ServerPlayer player) {
        Mob existing = ACTIVE_MOUNTS.remove(player.getUUID());

        if (existing != null && !existing.isRemoved()) {
            existing.discard();
        }
    }

    // Public: also used by MixinAbstractHorse to force isSaddled()/block the inventory screen.
    public static boolean isManagedMount(Entity entity) {
        return entity instanceof Mob mob && ACTIVE_MOUNTS.containsValue(mob);
    }

    // Looks the whistle back up fresh (rather than trusting a possibly-stale captured reference)
    // so a change made while riding always lands on whatever whistle is actually equipped right
    // now, then writes through Curios' own mutator so its sync/change hooks fire. Shared by every
    // StorageMount kind - each just passes its own whistle item.
    // <br>
    // Scoped to the "mount" slot specifically (see findEquipped()'s own javadoc for why) - this
    // used to be handler.findFirstCurio(whistleItem), searching every curio slot the player has.
    // That mattered here specifically: if a player ever had a second copy of the same whistle
    // sitting in some unrelated slot (from any mod) while a different copy was the one actually
    // worn in "mount" and driving the active mount, the unscoped search could silently write this
    // inventory update onto the WRONG stack.
    public static void writeStorageInventory(ServerPlayer player, Item whistleItem, SimpleContainer inventory) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (SlotResult slotResult : handler.findCurios(MOUNT_SLOT_ID)) {
                if (slotResult.stack().is(whistleItem)) {
                    ItemStack stack = slotResult.stack();
                    stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inventory.getItems()));
                    handler.setEquippedCurio(slotResult.slotContext().identifier(), slotResult.slotContext().index(), stack);
                    break;
                }
            }
        });
    }

    // Managed mounts are fully controlled by the mod (saddle/taming/attributes are all set on
    // summon). Right-clicking one would let players open its inventory (horse) or otherwise mess
    // with it (feeding, sitting, taming clicks), so block all manual interaction with it instead.
    // The ravager's storage inventory has its own dedicated keybind/packet instead of relying on
    // this interaction (see openStorage()) since a rider can never actually raycast-target the
    // entity they're currently sitting on.
    // <br>
    // The one exception: a mount with room for more than one rider (currently only the camel)
    // lets any other player climb on as a passive extra passenger - handled ourselves via
    // startRiding() rather than letting the click fall through to vanilla's own mobInteract, so
    // nothing else (feeding, taming, etc.) can slip through alongside it. That second rider has no
    // control (only getFirstPassenger(), the driver seat, does) and, for the camel specifically,
    // nothing to interact with either way since it carries no storage.
    @SubscribeEvent
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isManagedMount(event.getTarget())) {
            tryAddExtraPassenger(event.getTarget(), event.getEntity());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isManagedMount(event.getTarget())) {
            tryAddExtraPassenger(event.getTarget(), event.getEntity());
            event.setCanceled(true);
        }
    }

    // Entity#canAddPassenger is protected (can't be called from here), and startRiding(..., true)
    // skips that check entirely when forced - so the 2-seat cap has to be enforced explicitly
    // here instead of delegating to vanilla. Camel is currently the only managed mount kind that
    // supports a second rider at all, so this is intentionally specific rather than generic.
    private static void tryAddExtraPassenger(Entity target, Player player) {
        if (target instanceof MountCamel && !target.getPassengers().contains(player) && target.getPassengers().size() < 2) {
            player.startRiding(target, true);
        }
    }

    // Triggered by OpenMountInventoryPayload (see MyFavoriteMountClient's dedicated keybind).
    public static void openStorage(ServerPlayer player) {
        Mob mount = ACTIVE_MOUNTS.get(player.getUUID());

        if (mount instanceof StorageMount storageMount && Config.SHARED.enableInventories.get()) {
            storageMount.openInventoryMenu(player);
        }
    }

    // If a mount's invulnerable setting is disabled and it actually dies in combat, stop any
    // equipment (e.g. the horse's saddle) from dropping into the world.
    @SubscribeEvent
    static void onLivingDrops(LivingDropsEvent event) {
        if (isManagedMount(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // Any mob whose targeting predicate is just "instanceof Enemy" (e.g. iron golems - see
    // IronGolem#registerGoals()) will happily target a managed ravager, since Monster/Ravager
    // implements Enemy regardless of who's riding it. Cancelling this blocks Mob#setTarget from
    // ever actually assigning it, so hostile-to-hostile "defenders" simply never notice it exists.
    @SubscribeEvent
    static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (isManagedMount(event.getNewAboutToBeSetTarget())) {
            event.setCanceled(true);
        }
    }

    // Ravager#aiStep() destroys nearby leaves on horizontal collision, and any sufficiently large
    // entity (Entity#canTrample, easily satisfied by the ravager's size) can turn farmland back to
    // dirt when it lands a jump - both checks are gated behind canEntityGrief(), which this event
    // controls, so forcing it false here for managed mounts stops a ridden ravager from destroying
    // leaves/crops as it walks/jumps around without having to fight the vanilla logic itself.
    @SubscribeEvent
    static void onMobGriefing(EntityMobGriefingEvent event) {
        if (isManagedMount(event.getEntity())) {
            event.setCanGrief(false);
        }
    }

    // Vanilla mounts (see AbstractHorse#causeFallDamage, and the generic passenger-propagation in
    // Entity#causeFallDamage) pass their own fall damage on to their rider, independently of
    // whether the mount itself is invulnerable. Riding a managed mount should never hurt the rider
    // this way, regardless of the mountInvulnerable setting for that mount.
    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FALL) && isManagedMount(event.getEntity().getVehicle())) {
            event.setCanceled(true);
        }
        // Pufferfish mounts are permanently locked to their fully-inflated STATE_FULL (see
        // MountPufferfish's class javadoc), so vanilla's sting-on-touch poison damage
        // (Pufferfish#touch/#playerTouch - both private, unreachable from a subclass override)
        // would otherwise fire against every mob and player that gets near it, constantly, since
        // getPuffState() > 0 never becomes false. Both routes deal damage via
        // damageSources().mobAttack(this) and only apply their poison MobEffect if hurt() actually
        // returns true, so cancelling the damage here suppresses the sting entirely - mob and
        // player alike - without having to touch Pufferfish's own private methods at all.
        if (event.getSource().getEntity() instanceof MountPufferfish) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_SUMMONS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<Map.Entry<UUID, PendingSummon>> iterator = PENDING_SUMMONS.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, PendingSummon> entry = iterator.next();
            PendingSummon pending = entry.getValue();
            pending.ticksLeft--;

            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());

            if (pending.ticksLeft <= 0) {
                iterator.remove();

                if (player != null) {
                    summon(player, pending.kind, pending.rarity, pending.stack);
                }
            } else if (player != null) {
                // Actionbar countdown while the summon is charging up; only relevant when
                // summonDelaySeconds is configured above 0 for this mount.
                String secondsLeft = String.format(Locale.ROOT, "%.1f", pending.ticksLeft / 20.0);
                player.displayClientMessage(
                        Component.translatable("message.myfavoritemount.summoning", secondsLeft), true);
            }
        }
    }

    @SubscribeEvent
    static void onEntityMount(EntityMountEvent event) {
        if (!event.isDismounting() || !(event.getEntityMounting() instanceof Player player)) {
            return;
        }
        Mob mount = ACTIVE_MOUNTS.get(player.getUUID());

        if (mount != null && event.getEntityBeingMounted() == mount) {
            // Entity#changeDimension dismounts every passenger (see onTravelToDimension's javadoc)
            // before recreating the vehicle in the destination level - that dismount fires this
            // same event, but it isn't the rider actually getting off, so it must NOT discard the
            // mount or drop the tracking entry: onEntityJoinLevel re-points ACTIVE_MOUNTS at the
            // freshly recreated entity once it appears (or, if the crossing fails/is cancelled for
            // any reason and no new entity ever shows up, this stale entry simply lingers no more
            // harmfully than the original bug this replaced).
            if (DIMENSION_TRANSIT_MOUNTS.contains(mount.getUUID())) {
                return;
            }
            ACTIVE_MOUNTS.remove(player.getUUID());
            mount.discard();
        }
    }

    // First half of the dimension-change fix (see DIMENSION_TRANSIT_MOUNTS's javadoc): fires at
    // the very top of Entity#changeDimension, before the mount dismounts its rider or anything
    // else happens, so this always runs before the onEntityMount dismount it's guarding against.
    @SubscribeEvent
    static void onTravelToDimension(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof Mob mob && isManagedMount(mob)) {
            DIMENSION_TRANSIT_MOUNTS.add(mob.getUUID());
        }
    }

    // Second half of the dimension-change fix: the entity that just joined the destination level
    // is a brand new Java object (not the one summon() originally created), but restoreFrom()
    // already NBT-copied everything standard (UUID, health, attributes, tamed/variant/color
    // state, invulnerable/persistence flags) onto it - the only things that DON'T survive that
    // copy are our own plain Java fields that were deliberately never written to NBT
    // (StorageMount's owner/inventory - see MountRavager's fields for why), so those need
    // reapplying by hand here, exactly like summon() originally set them up.
    @SubscribeEvent
    static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !DIMENSION_TRANSIT_MOUNTS.remove(mob.getUUID())) {
            return;
        }
        for (Map.Entry<UUID, Mob> entry : ACTIVE_MOUNTS.entrySet()) {
            if (!entry.getValue().getUUID().equals(mob.getUUID())) {
                continue;
            }
            entry.setValue(mob);

            if (mob instanceof StorageMount storageMount && event.getLevel() instanceof ServerLevel serverLevel) {
                ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    storageMount.setOwner(player);
                    // Re-read the whistle fresh (same as summon()) rather than trusting anything
                    // captured before the crossing - the player could only have gotten here still
                    // wearing the whistle that matches this exact mount, so kind/rarity always
                    // resolve back to this same InventoryMountSettings.
                    EquippedWhistle equipped = findEquipped(player);
                    if (equipped != null && equipped.kind().settings instanceof Config.InventoryMountSettings inventorySettings) {
                        ItemContainerContents contents =
                                equipped.stack().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
                        storageMount.initInventory(inventorySettings.inventorySlots.slotsFor(equipped.rarity()), contents);
                    }
                }
            }
            break;
        }
    }

    // Unequipping the whistle mid-ride (dragging it out of the Curios screen, swapping in a
    // different whistle, it getting dropped on death, etc.) should dismiss the mount immediately
    // rather than leaving the player stuck riding a mount their gear no longer justifies. Curios
    // doesn't hook the mutation itself - it diffs stack contents once a tick and fires this
    // notification after the fact - so the check has to distinguish a genuine change (stack ->
    // empty, or swapped for a different whistle) from this mod's own inventory component writing
    // back onto the still-equipped whistle in place (same whistle, only its CONTAINER component
    // changes, see MountManager#writeStorageInventory), which must NOT dismiss the mount. Compare
    // both stacks with CONTAINER stripped so that self-write-back is the only case treated as "no
    // real change".
    @SubscribeEvent
    static void onCurioChange(CurioChangeEvent event) {
        if (!MOUNT_SLOT_ID.equals(event.getIdentifier()) || event.getFrom().isEmpty()) {
            return;
        }
        if (!event.getTo().isEmpty()) {
            ItemStack from = event.getFrom().copy();
            ItemStack to = event.getTo().copy();
            from.remove(DataComponents.CONTAINER);
            to.remove(DataComponents.CONTAINER);
            if (ItemStack.isSameItemSameComponents(from, to)) {
                return;
            }
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            dismissTrackedMount(player);
        }
    }

    @SubscribeEvent
    static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING_SUMMONS.remove(player.getUUID());
            dismissTrackedMount(player);
        }
    }
}
