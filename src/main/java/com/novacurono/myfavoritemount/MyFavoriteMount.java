package com.novacurono.myfavoritemount;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.novacurono.myfavoritemount.entity.MountAxolotl;
import com.novacurono.myfavoritemount.entity.MountFrog;
import com.novacurono.myfavoritemount.entity.MountPanda;
import com.novacurono.myfavoritemount.entity.MountPolarBear;
import com.novacurono.myfavoritemount.entity.MountRavager;
import com.novacurono.myfavoritemount.entity.MountSniffer;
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
import net.minecraft.world.entity.animal.Panda;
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
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MOUNT_WOLF.get(), MountWolf.createAttributes().build());
        event.put(MOUNT_AXOLOTL.get(), Axolotl.createAttributes().build());
        event.put(MOUNT_PANDA.get(), Panda.createAttributes().build());
        event.put(MOUNT_FROG.get(), Frog.createAttributes().build());
        event.put(MOUNT_RAVAGER.get(), MountRavager.createAttributes().build());
        event.put(MOUNT_POLAR_BEAR.get(), MountPolarBear.createAttributes().build());
        event.put(MOUNT_SNIFFER.get(), MountSniffer.createAttributes().build());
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
