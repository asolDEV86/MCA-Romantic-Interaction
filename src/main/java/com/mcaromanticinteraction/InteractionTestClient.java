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
import com.mcaromanticinteraction.client.LetterEditScreen;
import com.mcaromanticinteraction.client.LetterViewScreen;
import com.mcaromanticinteraction.client.MarriageSurnameConfirmScreen;
import com.mcaromanticinteraction.client.MarriageSurnameScreen;
import com.mcaromanticinteraction.client.PartnerRequestScreen;
import com.mcaromanticinteraction.client.PartnerTagClientCache;
import com.mcaromanticinteraction.client.PlayerInteractionScreen;
import com.mcaromanticinteraction.client.ProposalAnimationManager;
import com.mcaromanticinteraction.compat.EmfCompat;
import com.mcaromanticinteraction.compat.McaClientCompat;
import com.mcaromanticinteraction.item.LetterItem;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = InteractionTest.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = InteractionTest.MODID, value = Dist.CLIENT)
public class InteractionTestClient {
    public InteractionTestClient(ModContainer container, IEventBus modEventBus) {
        InteractionTest.setOpenPlayerMenuHandler(PlayerInteractionScreen::open);
        InteractionTest.setPartnerRequestHandler(PartnerRequestScreen::open);
        InteractionTest.setDivorceOfferHandler(DivorceDemandScreen::open);
        InteractionTest.setDivorcePaymentHandler(DivorcePaymentScreen::open);
        InteractionTest.setDivorceSignatureHandler(DivorceSignatureScreen::open);
        InteractionTest.setPartnerTagsHandler(PartnerTagClientCache::handlePayload);
        InteractionTest.setMarriageSurnamePromptHandler(MarriageSurnameScreen::open);
        InteractionTest.setMarriageSurnameConfirmHandler(MarriageSurnameConfirmScreen::open);
        InteractionTest.setProposalAnimationHandler(ProposalAnimationManager::handlePayload);
        InteractionTest.setOpenLetterHandler((stack, hand) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.setScreen(LetterItem.isSigned(stack)
                        ? new LetterViewScreen(stack)
                        : new LetterEditScreen(mc.player, stack, hand));
            }
        });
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
        modEventBus.addListener(this::registerGuiLayers);
        modEventBus.addListener(this::registerMenuScreens);
        if (ModList.get().isLoaded("mca")) {
            NeoForge.EVENT_BUS.addListener(McaClientCompat::onItemTooltip);
            NeoForge.EVENT_BUS.addListener(McaClientCompat::onRightClickItem);
        }
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(HoldInteractHandler.LAYER_ID, HoldInteractHandler::render);
    }

    private void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistry.GIFT_MENU.get(), GiftScreen::new);
        event.register(ModRegistry.GIVE_GIFT_MENU.get(), GiveGiftScreen::new);
    }

    @SubscribeEvent
    static void onMovementInputUpdate(MovementInputUpdateEvent event) {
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
    }

    @SubscribeEvent
    static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onClientTickPre(ClientTickEvent.Pre event) {
        if (!ProposalAnimationManager.isLocalPlayerProposing()) {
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
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(EmfCompat::register);
        // Some client setup code
        InteractionTest.LOGGER.info("HELLO FROM CLIENT SETUP");
        InteractionTest.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
