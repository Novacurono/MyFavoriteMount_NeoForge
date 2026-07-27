package com.novacurono.myfavoritemount;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A one-time chat message thanking the player for downloading the mod, shown only to the player
 * who just joined - PlayerLoggedInEvent fires once per player on their own initial join to the
 * server, not for players already online, so this never repeats or gets broadcast. Toggleable via
 * Config.SHARED.showWelcomeMessage in the shared common.toml.
 */
@EventBusSubscriber(modid = MyFavoriteMount.MODID)
public class WelcomeMessage {

    private WelcomeMessage() {
    }

    @SubscribeEvent
    static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (Config.SHARED.showWelcomeMessage.get() && event.getEntity() instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("message.myfavoritemount.welcome"));
        }
    }
}
