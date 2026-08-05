package com.novacurono.myfavoritemount;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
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
import com.novacurono.myfavoritemount.item.MountWhistleItem;
import com.novacurono.myfavoritemount.loot.ModLootFunctions;
import com.novacurono.myfavoritemount.mount.MountManager;
import com.novacurono.myfavoritemount.network.OpenMountInventoryPayload;
import com.novacurono.myfavoritemount.network.SummonMountPayload;
import com.novacurono.myfavoritemount.rarity.ModDataComponents;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(MyFavoriteMount.MODID)
public class MyFavoriteMount {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "myfavoritemount";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Create a Deferred Register to hold Items which will all be registered under the "myfavoritemount" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Whistles worn in the Curios "mount" slot; pressing the summon key with one equipped calls
    // the matching mount. All of them share the same slot - only one can be equipped at a time.
    public static final DeferredItem<MountWhistleItem> HORSE_WHISTLE = ITEMS.registerItem(
            "horse_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> WOLF_WHISTLE = ITEMS.registerItem(
            "wolf_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> AXOLOTL_WHISTLE = ITEMS.registerItem(
            "axolotl_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> PANDA_WHISTLE = ITEMS.registerItem(
            "panda_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> FROG_WHISTLE = ITEMS.registerItem(
            "frog_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> RAVAGER_WHISTLE = ITEMS.registerItem(
            "ravager_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> POLAR_BEAR_WHISTLE = ITEMS.registerItem(
            "polar_bear_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> SNIFFER_WHISTLE = ITEMS.registerItem(
            "sniffer_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> CAT_WHISTLE = ITEMS.registerItem(
            "cat_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> FOX_WHISTLE = ITEMS.registerItem(
            "fox_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> RABBIT_WHISTLE = ITEMS.registerItem(
            "rabbit_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> LLAMA_WHISTLE = ITEMS.registerItem(
            "llama_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> CAMEL_WHISTLE = ITEMS.registerItem(
            "camel_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> GOAT_WHISTLE = ITEMS.registerItem(
            "goat_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> PIG_WHISTLE = ITEMS.registerItem(
            "pig_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> COW_WHISTLE = ITEMS.registerItem(
            "cow_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> SHEEP_WHISTLE = ITEMS.registerItem(
            "sheep_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> HOGLIN_WHISTLE = ITEMS.registerItem(
            "hoglin_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> STRIDER_WHISTLE = ITEMS.registerItem(
            "strider_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> BEE_WHISTLE = ITEMS.registerItem(
            "bee_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> GHAST_WHISTLE = ITEMS.registerItem(
            "ghast_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> SPIDER_WHISTLE = ITEMS.registerItem(
            "spider_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> SILVERFISH_WHISTLE = ITEMS.registerItem(
            "silverfish_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> ARMADILLO_WHISTLE = ITEMS.registerItem(
            "armadillo_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> TURTLE_WHISTLE = ITEMS.registerItem(
            "turtle_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> DOLPHIN_WHISTLE = ITEMS.registerItem(
            "dolphin_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<MountWhistleItem> PUFFERFISH_WHISTLE = ITEMS.registerItem(
            "pufferfish_whistle", MountWhistleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // Custom rideable wolf used for the (big) wolf mount; vanilla wolves have no riding controls at all.
    public static final DeferredHolder<EntityType<?>, EntityType<MountWolf>> MOUNT_WOLF = ENTITY_TYPES.register(
            "mount_wolf", () -> EntityType.Builder.of(MountWolf::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.68F)
                    .passengerAttachments(new Vec3(0.0, 0.81875, -0.0625))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_wolf"));

    // Custom rideable axolotl with actual swim controls; vanilla axolotls have no riding controls.
    public static final DeferredHolder<EntityType<?>, EntityType<MountAxolotl>> MOUNT_AXOLOTL = ENTITY_TYPES.register(
            "mount_axolotl", () -> EntityType.Builder.of(MountAxolotl::new, MobCategory.AXOLOTLS)
                    .sized(0.75F, 0.42F)
                    .eyeHeight(0.2751F)
                    .passengerAttachments(new Vec3(0.0, 0.4, 0.0))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_axolotl"));

    // Custom rideable panda with actual riding controls; vanilla pandas have no riding controls.
    public static final DeferredHolder<EntityType<?>, EntityType<MountPanda>> MOUNT_PANDA = ENTITY_TYPES.register(
            "mount_panda", () -> EntityType.Builder.of(MountPanda::new, MobCategory.CREATURE)
                    .sized(1.3F, 1.25F)
                    .passengerAttachments(new Vec3(0.0, 1.1, 0.0))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_panda"));

    // Custom rideable frog with actual riding controls; vanilla frogs have no riding controls.
    public static final DeferredHolder<EntityType<?>, EntityType<MountFrog>> MOUNT_FROG = ENTITY_TYPES.register(
            "mount_frog", () -> EntityType.Builder.of(MountFrog::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.5F)
                    .passengerAttachments(new Vec3(0.0, 0.375, -0.25))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_frog"));

    // Custom rideable ravager with actual riding controls; vanilla ravagers have no player riding
    // controls (raiders "riding" one just sit passively while its own AI drives it). Size/seat
    // height copied from vanilla's own EntityType.RAVAGER registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountRavager>> MOUNT_RAVAGER = ENTITY_TYPES.register(
            "mount_ravager", () -> EntityType.Builder.of(MountRavager::new, MobCategory.MONSTER)
                    .sized(1.95F, 2.2F)
                    .passengerAttachments(new Vec3(0.0, 2.2625, -0.0625))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_ravager"));

    // Custom rideable polar bear with actual riding controls and a storage inventory; vanilla
    // polar bears have no riding controls. Size copied from vanilla's own EntityType.POLAR_BEAR
    // registration; vanilla never sets its own passengerAttachments (it's never rideable), so this
    // reuses the same (0, height, 0) fallback vanilla would compute on its own.
    public static final DeferredHolder<EntityType<?>, EntityType<MountPolarBear>> MOUNT_POLAR_BEAR = ENTITY_TYPES.register(
            "mount_polar_bear", () -> EntityType.Builder.of(MountPolarBear::new, MobCategory.CREATURE)
                    .sized(1.4F, 1.4F)
                    .passengerAttachments(new Vec3(0.0, 1.4, 0.0))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_polar_bear"));

    // Custom rideable sniffer with actual riding controls and a storage inventory; vanilla
    // sniffers have no riding controls. Size/eye height/seat height all copied from vanilla's own
    // EntityType.SNIFFER registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountSniffer>> MOUNT_SNIFFER = ENTITY_TYPES.register(
            "mount_sniffer", () -> EntityType.Builder.of(MountSniffer::new, MobCategory.CREATURE)
                    .sized(1.9F, 1.75F)
                    .eyeHeight(1.05F)
                    .passengerAttachments(2.09375F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_sniffer"));

    // Custom rideable cat with actual riding controls; vanilla cats have no riding controls. Size/
    // eye height/seat height all copied from vanilla's own EntityType.CAT registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountCat>> MOUNT_CAT = ENTITY_TYPES.register(
            "mount_cat", () -> EntityType.Builder.of(MountCat::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.7F)
                    .eyeHeight(0.35F)
                    .passengerAttachments(0.5125F)
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_cat"));

    // Custom rideable fox with actual riding controls; vanilla foxes have no riding controls. Size/
    // eye height/seat height all copied from vanilla's own EntityType.FOX registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountFox>> MOUNT_FOX = ENTITY_TYPES.register(
            "mount_fox", () -> EntityType.Builder.of(MountFox::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.7F)
                    .eyeHeight(0.4F)
                    .passengerAttachments(new Vec3(0.0, 0.6375, -0.25))
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_fox"));

    // Custom rideable rabbit with actual riding controls; vanilla rabbits have no riding controls.
    // Size/eye height copied from vanilla's own EntityType.RABBIT registration. Unlike the other
    // mounts, the seat height is deliberately NOT vanilla's computed default (0, height, 0) - that
    // fallback puts the rider right on top of the tall ears/head, looking like they're sitting on
    // the rabbit's head instead of its back/shoulders. Lowered here instead.
    public static final DeferredHolder<EntityType<?>, EntityType<MountRabbit>> MOUNT_RABBIT = ENTITY_TYPES.register(
            "mount_rabbit", () -> EntityType.Builder.of(MountRabbit::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.5F)
                    .eyeHeight(0.425F)
                    .passengerAttachments(new Vec3(0.0, 0.35, 0.0))
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_rabbit"));

    // Custom rideable horse, only for the jump fall-damage fix (see MountHorse's class javadoc) -
    // riding controls themselves need no custom code. Size/eye height/passenger attachment copied
    // from vanilla's own EntityType.HORSE registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountHorse>> MOUNT_HORSE = ENTITY_TYPES.register(
            "mount_horse", () -> EntityType.Builder.of(MountHorse::new, MobCategory.CREATURE)
                    .sized(1.3964844F, 1.6F)
                    .eyeHeight(1.52F)
                    .passengerAttachments(1.44375F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_horse"));

    // Custom rideable llama, only to disable the vanilla spit-attack AI (see MountLlama's class
    // javadoc) - riding controls themselves need no custom code, same as the horse mount. Size/eye
    // height/seat height copied from vanilla's own EntityType.LLAMA registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountLlama>> MOUNT_LLAMA = ENTITY_TYPES.register(
            "mount_llama", () -> EntityType.Builder.of(MountLlama::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.87F)
                    .eyeHeight(1.7765F)
                    .passengerAttachments(new Vec3(0.0, 1.37, -0.3))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_llama"));

    // Custom rideable camel (no storage inventory - see MountCamel's class javadoc); vanilla
    // camels already have full riding/dash controls built in, so this custom class exists only
    // for the jump fall-damage fix and to identify it for the second-rider exception.
    // Size/eye height copied from vanilla's own EntityType.CAMEL registration; vanilla sets no
    // explicit passengerAttachments for it at all (Camel computes seats itself via an overridden
    // getPassengerAttachmentPoint, inherited unmodified by MountCamel), so none is set here either.
    public static final DeferredHolder<EntityType<?>, EntityType<MountCamel>> MOUNT_CAMEL = ENTITY_TYPES.register(
            "mount_camel", () -> EntityType.Builder.of(MountCamel::new, MobCategory.CREATURE)
                    .sized(1.7F, 2.375F)
                    .eyeHeight(2.275F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_camel"));

    // Custom rideable goat with actual riding controls; vanilla goats have no riding controls.
    // Size copied from vanilla's own EntityType.GOAT registration; vanilla sets no explicit eye
    // height, so this reuses the same computed default (height * 0.85) vanilla would fall back to.
    public static final DeferredHolder<EntityType<?>, EntityType<MountGoat>> MOUNT_GOAT = ENTITY_TYPES.register(
            "mount_goat", () -> EntityType.Builder.of(MountGoat::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F)
                    .eyeHeight(1.105F)
                    .passengerAttachments(1.1125F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_goat"));

    // Custom rideable pig with full WASD+jump control; vanilla pigs are only rideable while
    // holding a carrot on a stick, with forward-only thrust and no jump (see MountPig's class
    // javadoc). Size/seat height copied from vanilla's own EntityType.PIG registration; vanilla
    // sets no explicit eye height, so this reuses the same computed default (height * 0.85).
    public static final DeferredHolder<EntityType<?>, EntityType<MountPig>> MOUNT_PIG = ENTITY_TYPES.register(
            "mount_pig", () -> EntityType.Builder.of(MountPig::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.9F)
                    .passengerAttachments(0.86875F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_pig"));

    // Custom rideable cow with actual riding controls; vanilla cows have no riding controls at
    // all. Size/eye height/seat height copied from vanilla's own EntityType.COW registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountCow>> MOUNT_COW = ENTITY_TYPES.register(
            "mount_cow", () -> EntityType.Builder.of(MountCow::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F)
                    .eyeHeight(1.3F)
                    .passengerAttachments(1.36875F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_cow"));

    // Custom rideable sheep with actual riding controls; vanilla sheep have no riding controls at
    // all. Size/eye height/seat height copied from vanilla's own EntityType.SHEEP registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountSheep>> MOUNT_SHEEP = ENTITY_TYPES.register(
            "mount_sheep", () -> EntityType.Builder.of(MountSheep::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F)
                    .eyeHeight(1.235F)
                    .passengerAttachments(1.2375F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_sheep"));

    // Custom rideable hoglin with actual riding controls and a storage inventory; vanilla hoglins
    // have no riding controls at all (and are hostile). Size/seat height copied from vanilla's own
    // EntityType.HOGLIN registration; kept as MobCategory.MONSTER like vanilla (and MOUNT_RAVAGER),
    // since Hoglin implements Enemy. fireImmune() added (vanilla Hoglin isn't) so it never takes
    // burn damage, same reasoning as MOUNT_STRIDER's - relevant if mountInvulnerable is ever
    // disabled, since that setting alone already blanket-cancels all damage by default.
    public static final DeferredHolder<EntityType<?>, EntityType<MountHoglin>> MOUNT_HOGLIN = ENTITY_TYPES.register(
            "mount_hoglin", () -> EntityType.Builder.of(MountHoglin::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(1.3964844F, 1.4F)
                    .passengerAttachments(1.49375F)
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_hoglin"));

    // Custom rideable strider with full WASD+jump control; vanilla striders are only rideable
    // while holding a warped fungus on a stick, with forward-only thrust and no jump (see
    // MountStrider's class javadoc). Size copied from vanilla's own EntityType.STRIDER
    // registration, including fireImmune() (relevant if mountInvulnerable is ever disabled);
    // vanilla sets no explicit eye height/passengerAttachments, so this reuses the same computed
    // defaults vanilla would fall back to.
    public static final DeferredHolder<EntityType<?>, EntityType<MountStrider>> MOUNT_STRIDER = ENTITY_TYPES.register(
            "mount_strider", () -> EntityType.Builder.of(MountStrider::new, MobCategory.CREATURE)
                    .fireImmune()
                    .sized(0.9F, 1.7F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_strider"));

    // Custom rideable bee with full 3D flight control (see MountBee's class javadoc); vanilla bees
    // have no riding controls at all. Size/eye height copied from vanilla's own EntityType.BEE
    // registration; vanilla sets no explicit passengerAttachments, so this reuses the same
    // computed default (0, height, 0) vanilla would fall back to.
    public static final DeferredHolder<EntityType<?>, EntityType<MountBee>> MOUNT_BEE = ENTITY_TYPES.register(
            "mount_bee", () -> EntityType.Builder.of(MountBee::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.6F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_bee"));

    // Custom rideable ghast with full 3D flight control (see MountGhast's class javadoc); vanilla
    // ghasts have no riding controls at all. Size/eye height/seat height/riding offset all copied
    // from vanilla's own EntityType.GHAST registration; kept as MobCategory.MONSTER like vanilla,
    // and fireImmune() carried over too (Ghast already has it).
    public static final DeferredHolder<EntityType<?>, EntityType<MountGhast>> MOUNT_GHAST = ENTITY_TYPES.register(
            "mount_ghast", () -> EntityType.Builder.of(MountGhast::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(4.0F, 4.0F)
                    .eyeHeight(2.6F)
                    .passengerAttachments(4.0625F)
                    .ridingOffset(0.5F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_ghast"));

    // Custom rideable spider with actual riding controls; vanilla spiders have no riding controls
    // at all. Wall-climbing needs no extra code (see MountSpider's class javadoc). Size/eye
    // height/seat height copied from vanilla's own EntityType.SPIDER registration; kept as
    // MobCategory.MONSTER like vanilla, since Spider extends Monster.
    public static final DeferredHolder<EntityType<?>, EntityType<MountSpider>> MOUNT_SPIDER = ENTITY_TYPES.register(
            "mount_spider", () -> EntityType.Builder.of(MountSpider::new, MobCategory.MONSTER)
                    .sized(1.4F, 0.9F)
                    .eyeHeight(0.65F)
                    .passengerAttachments(0.765F)
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_spider"));

    // Custom rideable silverfish with actual riding controls; vanilla silverfish have no riding
    // controls at all. Size/eye height/seat height copied from vanilla's own
    // EntityType.SILVERFISH registration; kept as MobCategory.MONSTER like vanilla.
    public static final DeferredHolder<EntityType<?>, EntityType<MountSilverfish>> MOUNT_SILVERFISH = ENTITY_TYPES.register(
            "mount_silverfish", () -> EntityType.Builder.of(MountSilverfish::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.3F)
                    .eyeHeight(0.13F)
                    .passengerAttachments(0.2375F)
                    .clientTrackingRange(8)
                    .build("myfavoritemount:mount_silverfish"));

    // Custom rideable armadillo with actual riding controls; vanilla armadillos have no riding
    // controls at all. Size/eye height copied from vanilla's own EntityType.ARMADILLO
    // registration; vanilla sets no explicit passengerAttachments, so this reuses the same
    // computed default (0, height, 0) vanilla would fall back to.
    public static final DeferredHolder<EntityType<?>, EntityType<MountArmadillo>> MOUNT_ARMADILLO = ENTITY_TYPES.register(
            "mount_armadillo", () -> EntityType.Builder.of(MountArmadillo::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.65F)
                    .eyeHeight(0.26F)
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_armadillo"));

    // Custom rideable turtle with actual swim controls, plus land movement (kept clumsy - see
    // Config.TURTLE); vanilla turtles have no riding controls at all. Size/seat height copied from
    // vanilla's own EntityType.TURTLE registration.
    public static final DeferredHolder<EntityType<?>, EntityType<MountTurtle>> MOUNT_TURTLE = ENTITY_TYPES.register(
            "mount_turtle", () -> EntityType.Builder.of(MountTurtle::new, MobCategory.CREATURE)
                    .sized(1.2F, 0.4F)
                    .passengerAttachments(new Vec3(0.0, 0.55625, -0.25))
                    .clientTrackingRange(10)
                    .build("myfavoritemount:mount_turtle"));

    // Custom rideable dolphin with actual swim controls (and next to none on land - see
    // Config.DOLPHIN); vanilla dolphins have no riding controls at all. Size/eye height copied
    // from vanilla's own EntityType.DOLPHIN registration; vanilla sets no explicit
    // passengerAttachments/clientTrackingRange for it, so this reuses the same computed defaults
    // vanilla would fall back to. Kept as MobCategory.WATER_CREATURE like vanilla, since Dolphin
    // extends WaterAnimal.
    public static final DeferredHolder<EntityType<?>, EntityType<MountDolphin>> MOUNT_DOLPHIN = ENTITY_TYPES.register(
            "mount_dolphin", () -> EntityType.Builder.of(MountDolphin::new, MobCategory.WATER_CREATURE)
                    .sized(0.9F, 0.6F)
                    .eyeHeight(0.3F)
                    .build("myfavoritemount:mount_dolphin"));

    // Custom rideable pufferfish with actual swim controls (and next to none on land - built the
    // same way as MountDolphin, as requested); vanilla pufferfish have no riding controls at all.
    // Size/eye height/tracking range copied from vanilla's own EntityType.PUFFERFISH registration;
    // the entity is always locked to its fully-inflated STATE_FULL size (see MountPufferfish's own
    // class javadoc), so no separate size handling is needed here beyond the shared scale attribute.
    // Kept as MobCategory.WATER_AMBIENT like vanilla, since Pufferfish extends AbstractFish.
    public static final DeferredHolder<EntityType<?>, EntityType<MountPufferfish>> MOUNT_PUFFERFISH = ENTITY_TYPES.register(
            "mount_pufferfish", () -> EntityType.Builder.of(MountPufferfish::new, MobCategory.WATER_AMBIENT)
                    .sized(0.7F, 0.7F)
                    .eyeHeight(0.455F)
                    .clientTrackingRange(4)
                    .build("myfavoritemount:mount_pufferfish"));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MOUNT_TAB = CREATIVE_MODE_TABS.register(
            "mount_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.myfavoritemount"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> HORSE_WHISTLE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(HORSE_WHISTLE.get());
                        output.accept(WOLF_WHISTLE.get());
                        output.accept(AXOLOTL_WHISTLE.get());
                        output.accept(PANDA_WHISTLE.get());
                        output.accept(FROG_WHISTLE.get());
                        output.accept(RAVAGER_WHISTLE.get());
                        output.accept(POLAR_BEAR_WHISTLE.get());
                        output.accept(SNIFFER_WHISTLE.get());
                        output.accept(CAT_WHISTLE.get());
                        output.accept(FOX_WHISTLE.get());
                        output.accept(RABBIT_WHISTLE.get());
                        output.accept(LLAMA_WHISTLE.get());
                        output.accept(CAMEL_WHISTLE.get());
                        output.accept(GOAT_WHISTLE.get());
                        output.accept(PIG_WHISTLE.get());
                        output.accept(COW_WHISTLE.get());
                        output.accept(SHEEP_WHISTLE.get());
                        output.accept(HOGLIN_WHISTLE.get());
                        output.accept(STRIDER_WHISTLE.get());
                        output.accept(BEE_WHISTLE.get());
                        output.accept(GHAST_WHISTLE.get());
                        output.accept(SPIDER_WHISTLE.get());
                        output.accept(SILVERFISH_WHISTLE.get());
                        output.accept(ARMADILLO_WHISTLE.get());
                        output.accept(TURTLE_WHISTLE.get());
                        output.accept(DOLPHIN_WHISTLE.get());
                        output.accept(PUFFERFISH_WHISTLE.get());
                    }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public MyFavoriteMount(IEventBus modEventBus, ModContainer modContainer) {
        // Register the Deferred Registers to the mod event bus
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        ModDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);
        ModLootFunctions.LOOT_FUNCTIONS.register(modEventBus);

        // Register default attributes for our custom entities
        modEventBus.addListener(this::registerAttributes);

        // Register our network payload used by the summon keybind
        modEventBus.addListener(this::registerPayloads);

        // One file per mount plus one shared file, all under config/MyFavoriteMount/ - see
        // Config's class javadoc for why.
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_COMMON, "MyFavoriteMount/common.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_HORSE, "MyFavoriteMount/horse.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_WOLF, "MyFavoriteMount/wolf.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_PANDA, "MyFavoriteMount/panda.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_FROG, "MyFavoriteMount/frog.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_AXOLOTL, "MyFavoriteMount/axolotl.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_RAVAGER, "MyFavoriteMount/ravager.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_POLAR_BEAR, "MyFavoriteMount/polar_bear.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_SNIFFER, "MyFavoriteMount/sniffer.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_CAT, "MyFavoriteMount/cat.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_FOX, "MyFavoriteMount/fox.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_RABBIT, "MyFavoriteMount/rabbit.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_LLAMA, "MyFavoriteMount/llama.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_CAMEL, "MyFavoriteMount/camel.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_GOAT, "MyFavoriteMount/goat.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_PIG, "MyFavoriteMount/pig.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_COW, "MyFavoriteMount/cow.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_SHEEP, "MyFavoriteMount/sheep.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_HOGLIN, "MyFavoriteMount/hoglin.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_STRIDER, "MyFavoriteMount/strider.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_BEE, "MyFavoriteMount/bee.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_GHAST, "MyFavoriteMount/ghast.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_SPIDER, "MyFavoriteMount/spider.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_SILVERFISH, "MyFavoriteMount/silverfish.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_ARMADILLO, "MyFavoriteMount/armadillo.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_TURTLE, "MyFavoriteMount/turtle.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_DOLPHIN, "MyFavoriteMount/dolphin.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC_PUFFERFISH, "MyFavoriteMount/pufferfish.toml");
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MOUNT_WOLF.get(), MountWolf.createAttributes().build());
        event.put(MOUNT_AXOLOTL.get(), Axolotl.createAttributes().build());
        event.put(MOUNT_PANDA.get(), Panda.createAttributes().build());
        event.put(MOUNT_FROG.get(), Frog.createAttributes().build());
        event.put(MOUNT_RAVAGER.get(), MountRavager.createAttributes().build());
        event.put(MOUNT_POLAR_BEAR.get(), MountPolarBear.createAttributes().build());
        event.put(MOUNT_SNIFFER.get(), MountSniffer.createAttributes().build());
        event.put(MOUNT_CAT.get(), MountCat.createAttributes().build());
        event.put(MOUNT_FOX.get(), MountFox.createAttributes().build());
        event.put(MOUNT_RABBIT.get(), MountRabbit.createAttributes().build());
        // Llama/Camel's own createAttributes() already include everything needed (including
        // JUMP_STRENGTH, via AbstractHorse), so MountLlama/MountCamel don't need their own wrappers.
        event.put(MOUNT_HORSE.get(), AbstractHorse.createBaseHorseAttributes().build());
        event.put(MOUNT_LLAMA.get(), Llama.createAttributes().build());
        event.put(MOUNT_CAMEL.get(), Camel.createAttributes().build());
        event.put(MOUNT_GOAT.get(), MountGoat.createAttributes().build());
        event.put(MOUNT_PIG.get(), MountPig.createAttributes().build());
        event.put(MOUNT_COW.get(), MountCow.createAttributes().build());
        event.put(MOUNT_SHEEP.get(), MountSheep.createAttributes().build());
        event.put(MOUNT_HOGLIN.get(), MountHoglin.createAttributes().build());
        event.put(MOUNT_STRIDER.get(), MountStrider.createAttributes().build());
        // Bee's own createAttributes() already includes everything needed (no JUMP_STRENGTH to
        // add, since it flies instead of jumping - see MountBee's class javadoc), so no custom
        // wrapper is needed, same as Axolotl/Panda/Frog above.
        event.put(MOUNT_BEE.get(), Bee.createAttributes().build());
        event.put(MOUNT_GHAST.get(), MountGhast.createAttributes().build());
        event.put(MOUNT_SPIDER.get(), MountSpider.createAttributes().build());
        event.put(MOUNT_SILVERFISH.get(), MountSilverfish.createAttributes().build());
        event.put(MOUNT_ARMADILLO.get(), MountArmadillo.createAttributes().build());
        event.put(MOUNT_TURTLE.get(), Turtle.createAttributes().build());
        event.put(MOUNT_DOLPHIN.get(), Dolphin.createAttributes().build());
        event.put(MOUNT_PUFFERFISH.get(), AbstractFish.createAttributes().build());
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SummonMountPayload.TYPE, SummonMountPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        MountManager.toggle(serverPlayer);
                    }
                });
        registrar.playToServer(OpenMountInventoryPayload.TYPE, OpenMountInventoryPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        MountManager.openStorage(serverPlayer);
                    }
                });
    }
}
