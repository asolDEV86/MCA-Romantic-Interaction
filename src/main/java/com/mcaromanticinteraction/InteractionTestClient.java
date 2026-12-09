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

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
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
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            HoldInteractHandler.reset();
            PartnerTagClientCache.clear();
            ProposalAnimationManager.clear();
        });
        MinecraftForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (ProposalAnimationManager.isLocalPlayerProposing()) {
                Input input = event.getInput();
                input.forwardImpulse = 0.0f;
                input.leftImpulse = 0.0f;
                input.up = false;
                input.down = false;
                input.left = false;
                input.right = false;
                input.jumping = false;
                input.shiftKeyDown = false;
            }
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (ProposalAnimationManager.isLocalPlayerProposing()) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (ProposalAnimationManager.isLocalPlayerProposing()) {
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.START || !ProposalAnimationManager.isLocalPlayerProposing()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            while (mc.options.keySwapOffhand.consumeClick()) {
                // Block swapping items to offhand while proposing
            }
            while (mc.options.keyDrop.consumeClick()) {
                // Block dropping held item while proposing
            }
            for (KeyMapping hotbarKey : mc.options.keyHotbarSlots) {
                while (hotbarKey.consumeClick()) {
                    // Block hotbar slot switching via number keys
                }
            }
            ProposalAnimationManager.enforceLocalSlotLock(mc.player);
        });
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
        event.enqueueWork(() -> {
            MenuScreens.register(ModRegistry.GIFT_MENU, GiftScreen::new);
            MenuScreens.register(ModRegistry.GIVE_GIFT_MENU, GiveGiftScreen::new);
            EmfCompat.register();
        });
        InteractionTest.LOGGER.info("HELLO FROM CLIENT SETUP");
        InteractionTest.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
