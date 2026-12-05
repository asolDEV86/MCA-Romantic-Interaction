package com.mcaromanticinteraction;

import com.mcaromanticinteraction.client.AdoptGenderScreen;
import com.mcaromanticinteraction.client.DivorceDemandScreen;
import com.mcaromanticinteraction.client.DivorcePaymentScreen;
import com.mcaromanticinteraction.client.DivorceSignatureScreen;
import com.mcaromanticinteraction.client.HoldInteractHandler;
import com.mcaromanticinteraction.client.PartnerRequestScreen;
import com.mcaromanticinteraction.client.PartnerTagClientCache;
import com.mcaromanticinteraction.client.PlayerInteractionScreen;
import com.mcaromanticinteraction.compat.McaClientCompat;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = InteractionTest.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class InteractionTestClient {
    public static void init() {
        InteractionTest.setOpenPlayerMenuHandler(PlayerInteractionScreen::open);
        InteractionTest.setPartnerRequestHandler(PartnerRequestScreen::open);
        InteractionTest.setDivorceOfferHandler(DivorceDemandScreen::open);
        InteractionTest.setDivorcePaymentHandler(DivorcePaymentScreen::open);
        InteractionTest.setDivorceSignatureHandler(DivorceSignatureScreen::open);
        InteractionTest.setPartnerTagsHandler(PartnerTagClientCache::handlePayload);
        InteractionTest.setCloseInteractionMenuHandler(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof PlayerInteractionScreen || mc.screen instanceof AdoptGenderScreen) {
                mc.setScreen(null);
            }
        });
        InteractionTest.setClientPartnerInitialLookup(PartnerTagClientCache::getInitial);
        if (ModList.get().isLoaded("mca")) {
            MinecraftForge.EVENT_BUS.addListener(McaClientCompat::onItemTooltip);
            MinecraftForge.EVENT_BUS.addListener(McaClientCompat::onRightClickItem);
        }
    }

    @SubscribeEvent
    public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll(HoldInteractHandler.LAYER_ID, HoldInteractHandler::render);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        InteractionTest.LOGGER.info("HELLO FROM CLIENT SETUP");
        InteractionTest.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
