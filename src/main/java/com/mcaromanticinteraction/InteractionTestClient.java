package com.mcaromanticinteraction;

import com.mcaromanticinteraction.client.AdoptGenderScreen;
import com.mcaromanticinteraction.client.BreakUpConfirmScreen;
import com.mcaromanticinteraction.client.CoupleInteractScreen;
import com.mcaromanticinteraction.client.CoupleSleepClientManager;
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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.player.Input;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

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
        InteractionTest.setCoupleSleepHandler(CoupleSleepClientManager::handlePayload);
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
        event.registerAbove(
                VanillaGuiLayers.SLEEP_OVERLAY,
                ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "couple_sleep_fade"),
                (guiGraphics, deltaTracker) -> {
                    float alpha = CoupleSleepClientManager.getLocalSleepFadeAlpha(deltaTracker.getGameTimeDeltaPartialTick(false));
                    if (alpha > 0.001f) {
                        int a = Math.min(255, Math.max(0, (int) (alpha * 255.0f)));
                        guiGraphics.fill(0, 0, guiGraphics.guiWidth(), guiGraphics.guiHeight(), (a << 24));
                    }
                }
        );
    }

    @SubscribeEvent
    static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.SLEEP_OVERLAY)
                && CoupleSleepClientManager.isLocalCoupleSleeping()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onScreenInitPost(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InBedChatScreen && CoupleSleepClientManager.isLocalPlayer1()) {
            for (GuiEventListener child : event.getListenersList()) {
                if (child instanceof Button button) {
                    button.active = false;
                }
            }
        }
    }

    @SubscribeEvent
    static void onScreenKeyPressedPre(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof InBedChatScreen
                && CoupleSleepClientManager.isLocalPlayer1()
                && event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onClientTickPost(ClientTickEvent.Post event) {
        CoupleSleepClientManager.onClientTick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof InBedChatScreen screen) {
            boolean locked = CoupleSleepClientManager.isLocalPlayer1();
            for (GuiEventListener child : screen.children()) {
                if (child instanceof Button button) {
                    button.active = !locked;
                }
            }
        }
    }

    @SubscribeEvent
    static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        CoupleSleepClientManager.clear();
        ProposalAnimationManager.clear();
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
