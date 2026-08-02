package com.novacurono.myfavoritemount;

import org.lwjgl.glfw.GLFW;

import com.novacurono.myfavoritemount.entity.MountAxolotl;
import com.novacurono.myfavoritemount.entity.MountBee;
import com.novacurono.myfavoritemount.entity.MountFrog;
import com.novacurono.myfavoritemount.entity.MountGhast;
import com.novacurono.myfavoritemount.network.OpenMountInventoryPayload;
import com.novacurono.myfavoritemount.network.SummonMountPayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AxolotlRenderer;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.CamelRenderer;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.FoxRenderer;
import net.minecraft.client.renderer.entity.FrogRenderer;
import net.minecraft.client.renderer.entity.GhastRenderer;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.HoglinRenderer;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.client.renderer.entity.LlamaRenderer;
import net.minecraft.client.renderer.entity.PandaRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.PolarBearRenderer;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.client.renderer.entity.RavagerRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.SnifferRenderer;
import net.minecraft.client.renderer.entity.StriderRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = MyFavoriteMount.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = MyFavoriteMount.MODID, value = Dist.CLIENT)
public class MyFavoriteMountClient {

    private static final String KEY_CATEGORY = "key.categories.myfavoritemount";

    // Default binding: M. Pressing it toggles the mount (summon it, or dismount if already riding it).
    public static final KeyMapping SUMMON_MOUNT_KEY =
            new KeyMapping("key.myfavoritemount.summon_mount", GLFW.GLFW_KEY_M, KEY_CATEGORY);

    // Default binding: Left Ctrl. Held to swim down while riding an axolotl or a frog - sneak
    // can't be used for this since vanilla treats sneak as "dismount the vehicle".
    public static final KeyMapping DIVE_KEY =
            new KeyMapping("key.myfavoritemount.dive", GLFW.GLFW_KEY_LEFT_CONTROL, KEY_CATEGORY);

    // Default binding: O. Opens the ravager's storage inventory while riding it. A dedicated key
    // is needed because a player can never raycast-target the entity they're currently riding, so
    // right-click-to-interact never reaches it.
    public static final KeyMapping OPEN_MOUNT_INVENTORY_KEY =
            new KeyMapping("key.myfavoritemount.open_mount_inventory", GLFW.GLFW_KEY_O, KEY_CATEGORY);

    public MyFavoriteMountClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SUMMON_MOUNT_KEY);
        event.register(DIVE_KEY);
        event.register(OPEN_MOUNT_INVENTORY_KEY);
    }

    // MountWolf/MountAxolotl/MountPanda/MountFrog/MountRavager extend their vanilla counterparts,
    // so the vanilla renderers already know how to draw them - including picking the right
    // texture for the Axolotl.Variant/Frog variant we set.
    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_WOLF.get(), WolfRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_AXOLOTL.get(), AxolotlRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_PANDA.get(), PandaRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_FROG.get(), FrogRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_RAVAGER.get(), RavagerRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_POLAR_BEAR.get(), PolarBearRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_SNIFFER.get(), SnifferRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_CAT.get(), CatRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_FOX.get(), FoxRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_RABBIT.get(), RabbitRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_HORSE.get(), HorseRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_CAMEL.get(),
                context -> new CamelRenderer(context, ModelLayers.CAMEL));
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_LLAMA.get(),
                context -> new LlamaRenderer(context, ModelLayers.LLAMA));
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_GOAT.get(), GoatRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_PIG.get(), PigRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_COW.get(), CowRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_SHEEP.get(), SheepRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_HOGLIN.get(), HoglinRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_STRIDER.get(), StriderRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_BEE.get(), BeeRenderer::new);
        event.registerEntityRenderer(MyFavoriteMount.MOUNT_GHAST.get(), GhastRenderer::new);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            return;
        }

        while (SUMMON_MOUNT_KEY.consumeClick()) {
            PacketDistributor.sendToServer(new SummonMountPayload());
        }

        while (OPEN_MOUNT_INVENTORY_KEY.consumeClick()) {
            PacketDistributor.sendToServer(new OpenMountInventoryPayload());
        }

        // Riding physics run client-side on whichever client controls the rider (see
        // Entity#isControlledByLocalInstance); the server just zeroes the vehicle's velocity and
        // waits for a position update. So this has to mutate our own local copy of the entity
        // directly - a server round-trip would only ever touch the server's non-authoritative copy.
        // Raw key state (not PlayerRideableJumping) is used deliberately: that interface only
        // fires once on release with the charged amount, not continuously while held.
        if (minecraft.player.getVehicle() instanceof MountAxolotl axolotl) {
            axolotl.setAscending(minecraft.options.keyJump.isDown());
            axolotl.setDescending(DIVE_KEY.isDown());
        } else if (minecraft.player.getVehicle() instanceof MountFrog frog) {
            frog.setAscending(minecraft.options.keyJump.isDown());
            frog.setDescending(DIVE_KEY.isDown());
        } else if (minecraft.player.getVehicle() instanceof MountBee bee) {
            bee.setAscending(minecraft.options.keyJump.isDown());
            bee.setDescending(DIVE_KEY.isDown());
        } else if (minecraft.player.getVehicle() instanceof MountGhast ghast) {
            ghast.setAscending(minecraft.options.keyJump.isDown());
            ghast.setDescending(DIVE_KEY.isDown());
        }
    }
}
