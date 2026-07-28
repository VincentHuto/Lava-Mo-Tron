package com.vincenthuto.lavamotron.client;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.client.screen.LavamotronScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Lavamotron.MOD_ID, value = Dist.CLIENT)
public final class LavamotronClientEvents {
    private LavamotronClientEvents() {
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(Lavamotron.MENU.get(), LavamotronScreen::new);
    }
}
