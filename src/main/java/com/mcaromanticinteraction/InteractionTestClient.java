package com.mcaromanticinteraction;

import com.mcaromanticinteraction.client.AdoptGenderScreen;
import com.mcaromanticinteraction.client.BreakUpConfirmScreen;
import com.mcaromanticinteraction.client.CoupleInteractScreen;
import com.mcaromanticinteraction.client.DivorceDemandScreen;
import com.mcaromanticinteraction.client.DivorcePaymentScreen;
import com.mcaromanticinteraction.client.DivorceSignatureScreen;
import com.mcaromanticinteraction.client.GiftScreen;
import com.mcaromanticinteraction.client.GiveGiftScreen;
import com.mcaromanticinteraction.client.HoldInteractHandler;
import com.mcaromanticinteraction.client.MarriageSurnameConfirmScreen;
import com.mcaromanticinteraction.client.MarriageSurnameScreen;
import com.mcaromanticinteraction.client.PartnerRequestScreen;
import com.mcaromanticinteraction.client.PartnerTagClientCache;
import com.mcaromanticinteraction.client.PlayerInteractionScreen;
import com.mcaromanticinteraction.client.ProposalAnimationManager;
import com.mcaromanticinteraction.compat.EmfCompat;
import com.mcaromanticinteraction.compat.McaClientCompat;

import com.mcaromanticinteraction.network.CloseInteractionMenuPayload;
import com.mcaromanticinteraction.network.DivorceOfferPayload;
import com.mcaromanticinteraction.network.DivorcePaymentPayload;
import com.mcaromanticinteraction.network.DivorceSignaturePayload;
import com.mcaromanticinteraction.network.MarriageSurnameConfirmPayload;
import com.mcaromanticinteraction.network.MarriageSurnamePromptPayload;
import com.mcaromanticinteraction.network.OpenPlayerMenuPayload;
import com.mcaromanticinteraction.network.PartnerRequestPayload;
import com.mcaromanticinteraction.network.PartnerTagsPayload;
import com.mcaromanticinteraction.network.ProposalAnimationPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

public class InteractionTestClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        InteractionTest.setOpenPlayerMenuHandler(PlayerInteractionScreen::open);
        InteractionTest.setPartnerRequestHandler(PartnerRequestScreen::open);
        InteractionTest.setDivorceOfferHandler(DivorceDemandScreen::open);
        InteractionTest.setDivorcePaymentHandler(DivorcePaymentScreen::open);
        InteractionTest.setDivorceSignatureHandler(DivorceSignatureScreen::open);
        InteractionTest.setPartnerTagsHandler(PartnerTagClientCache::handlePayload);
        InteractionTest.setMarriageSurnamePromptHandler(MarriageSurnameScreen::open);
        InteractionTest.setMarriageSurnameConfirmHandler(MarriageSurnameConfirmScreen::open);
        InteractionTest.setProposalAnimationHandler(ProposalAnimationManager::handlePayload);
        InteractionTest.setCloseInteractionMenuHandler(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof PlayerInteractionScreen
                    || mc.screen instanceof AdoptGenderScreen
                    || mc.screen instanceof CoupleInteractScreen
                    || mc.screen instanceof BreakUpConfirmScreen) {
                mc.setScreen(null);
            }
        });
        InteractionTest.setClientPartnerInitialLookup(PartnerTagClientCache::getInitial);
        InteractionTest.setClientSurnameLookup(PartnerTagClientCache::getSurname);

        MenuScreens.register(ModRegistry.GIFT_MENU, GiftScreen::new);
        MenuScreens.register(ModRegistry.GIVE_GIFT_MENU, GiveGiftScreen::new);
        EmfCompat.register();

        ClientPlayNetworking.registerGlobalReceiver(
                CloseInteractionMenuPayload.TYPE,
                (payload, context) -> context.client().execute(() -> CloseInteractionMenuPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                OpenPlayerMenuPayload.TYPE,
                (payload, context) -> context.client().execute(() -> OpenPlayerMenuPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PartnerRequestPayload.TYPE,
                (payload, context) -> context.client().execute(() -> PartnerRequestPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                DivorceOfferPayload.TYPE,
                (payload, context) -> context.client().execute(() -> DivorceOfferPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                DivorcePaymentPayload.TYPE,
                (payload, context) -> context.client().execute(() -> DivorcePaymentPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                DivorceSignaturePayload.TYPE,
                (payload, context) -> context.client().execute(() -> DivorceSignaturePayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                PartnerTagsPayload.TYPE,
                (payload, context) -> context.client().execute(() -> PartnerTagsPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                MarriageSurnamePromptPayload.TYPE,
                (payload, context) -> context.client().execute(() -> MarriageSurnamePromptPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                MarriageSurnameConfirmPayload.TYPE,
                (payload, context) -> context.client().execute(() -> MarriageSurnameConfirmPayload.handleOnClient(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(
                ProposalAnimationPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ProposalAnimationPayload.handleOnClient(payload))
        );

        ClientTickEvents.END_CLIENT_TICK.register(HoldInteractHandler::onClientTick);
        HudRenderCallback.EVENT.register(HoldInteractHandler::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            HoldInteractHandler.reset();
            PartnerTagClientCache.clear();
            ProposalAnimationManager.clear();
        });

        if (FabricLoader.getInstance().isModLoaded("mca")) {
            ItemTooltipCallback.EVENT.register(McaClientCompat::onItemTooltip);
            UseItemCallback.EVENT.register(McaClientCompat::onUseItem);
        }

        InteractionTest.LOGGER.info("HELLO FROM CLIENT SETUP");
        InteractionTest.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
